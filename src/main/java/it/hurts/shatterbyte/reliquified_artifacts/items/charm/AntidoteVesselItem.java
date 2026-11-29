package it.hurts.shatterbyte.reliquified_artifacts.items.charm;

import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.init.RADataComponent;
import it.hurts.shatterbyte.reliquified_artifacts.items.base.RAWearableRelicItem;
import it.hurts.sskirillss.relics.api.relics.AbilityMetricTemplate;
import it.hurts.sskirillss.relics.api.relics.AbilityStatisticTemplate;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.VisibilityState;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourceTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatStackingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStackingType;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AntidoteVesselItem extends RAWearableRelicItem {

    private static final ThreadLocal<Boolean> INTERNAL_EFFECT_APPLICATION = ThreadLocal.withInitial(() -> false);

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("antidote")
                                .rankModifier(1, "resilience")
                                .rankModifier(3, "recovery")
                                .rankModifier(5, "limiter")
                                .stat(AbilityStatTemplate.builder("duration_reduction")
                                        .stacking(StatStackingType.SEQUENTIAL)
                                        .thresholdValue(0D, 1D)
                                        .initialValue(0.15D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("resistance_per_effect")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("resilience").isEnabled())
                                                .build())
                                        .initialValue(0.025D, 0.05D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.10005D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("immunity_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("recovery").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("negative_effect").build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("negative_effects_received")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("reduced_effect_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("damage_reduced")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("resilience", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("recovery_dodges")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("recovery", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.SWAMP, LootEntries.TROPIC)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player) || player.level().isClientSide())
            return;

        var gameTime = player.level().getGameTime();

        if (player.tickCount % 20 == 0)
            pruneImmunityMap(stack, gameTime);

        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("antidote");

        if (!ability.canPlayerUse(player) || !ability.getRankModifierData("limiter").isEnabled())
            return;

        enforceNegativeAmplifierCap(player);
    }

    private Map<ResourceLocation, Long> getImmunityMap(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.ANTIDOTE_VESSEL_IMMUNITY_UNTIL.get(), Map.of());
    }

    private void setImmunityMap(ItemStack stack, Map<ResourceLocation, Long> value) {
        stack.set(RADataComponent.ANTIDOTE_VESSEL_IMMUNITY_UNTIL.get(), Map.copyOf(value));
    }

    private long getImmunityUntil(ItemStack stack, ResourceLocation effectId) {
        return getImmunityMap(stack).getOrDefault(effectId, 0L);
    }

    private void setImmunityUntil(ItemStack stack, ResourceLocation effectId, long gameTime) {
        var map = new HashMap<>(getImmunityMap(stack));
        map.put(effectId, gameTime);

        setImmunityMap(stack, map);
    }

    private void pruneImmunityMap(ItemStack stack, long gameTime) {
        var map = new HashMap<>(getImmunityMap(stack));

        if (!map.entrySet().removeIf(entry -> entry.getValue() <= gameTime))
            return;

        setImmunityMap(stack, map);
    }

    private void enforceNegativeAmplifierCap(Player player) {
        var replacements = new ArrayList<MobEffectInstance>();

        for (var effect : player.getActiveEffects()) {
            if (!isNegative(effect) || effect.getAmplifier() <= 0)
                continue;

            replacements.add(copyEffectWithAdjustedValues(effect, effect.getDuration(), 0));
        }

        if (replacements.isEmpty())
            return;

        INTERNAL_EFFECT_APPLICATION.set(true);

        try {
            for (var effect : replacements) {
                player.removeEffect(effect.getEffect());
                player.addEffect(effect, null);
            }
        } finally {
            INTERNAL_EFFECT_APPLICATION.set(false);
        }
    }

    private static void applyEffectInternally(Player player, MobEffectInstance effect, @Nullable Entity source) {
        INTERNAL_EFFECT_APPLICATION.set(true);

        try {
            player.addEffect(effect, source);
        } finally {
            INTERNAL_EFFECT_APPLICATION.set(false);
        }
    }

    private static MobEffectInstance copyEffectWithAdjustedValues(MobEffectInstance source, int duration, int amplifier) {
        var copy = new MobEffectInstance(source.getEffect(), duration, amplifier, source.isAmbient(), source.isVisible(), source.showIcon());

        copy.getCures().clear();
        copy.getCures().addAll(source.getCures());

        return copy;
    }

    @Nullable
    private static ResourceLocation getEffectId(MobEffectInstance effect) {
        return effect.getEffect().unwrapKey().map(key -> key.location()).orElse(null);
    }

    private static int countNegativeEffects(Player player) {
        var count = 0;

        for (var effect : player.getActiveEffects()) {
            if (isNegative(effect))
                count++;
        }

        return count;
    }

    private static boolean isNegative(MobEffectInstance effect) {
        return effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
    }

    private static long secondsToTicks(double seconds) {
        return Math.max(0L, Math.round(Math.max(0D, seconds) * 20D));
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onMobEffectApplicable(MobEffectEvent.Applicable event) {
            if (INTERNAL_EFFECT_APPLICATION.get())
                return;

            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            var effect = event.getEffectInstance();

            if (effect == null || !isNegative(effect))
                return;

            var effectId = getEffectId(effect);

            if (effectId == null)
                return;

            var gameTime = player.level().getGameTime();
            var lookup = RelicStacks.lookup(player, ModItems.ANTIDOTE_VESSEL.value(), "antidote");
            var immunity = lookup.forStat("immunity_duration").best(entry -> ((AntidoteVesselItem) entry.relic()).getImmunityUntil(entry.stack(), effectId) - gameTime);

            if (immunity != null) {
                immunity.entry().addMetric("recovery_dodges", 1D);

                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);

                return;
            }

            var reductions = lookup.stacking("duration_reduction");
            var durationReduction = Math.clamp(reductions.total().orElse(0D), 0D, 1D);
            var limiter = lookup.active(ability -> ability.getRankModifierData("limiter").isEnabled()).getController();

            if (durationReduction <= 0D && limiter == null)
                return;

            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);

            var duration = effect.getDuration();
            var originalDuration = duration;

            if (durationReduction > 0D && duration > 0)
                duration = Math.max(1, (int) Math.round(duration * (1D - durationReduction)));

            var amplifier = limiter == null ? effect.getAmplifier() : 0;
            var adjusted = copyEffectWithAdjustedValues(effect, duration, amplifier);

            applyEffectInternally(player, adjusted, event.getEffectSource());

            var reducedTicks = Math.max(0, originalDuration - duration);

            var source = durationReduction > 0D ? reductions.entries().getFirst().source() : limiter;

            source.addExperience("negative_effect", 1D);
            source.addMetric("negative_effects_received", 1D);

            if (reducedTicks > 0) {
                var remaining = 1D;

                for (var entry : reductions.entries()) {
                    var share = remaining * Math.clamp(entry.contribution(), 0D, 1D);

                    if (share > 0D)
                        entry.source().addMetric("reduced_effect_duration", reducedTicks * share / durationReduction / 20D);

                    remaining -= share;
                }
            }
        }

        @SubscribeEvent
        public static void onMobEffectExpired(MobEffectEvent.Expired event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            var effect = event.getEffectInstance();

            if (effect == null || !isNegative(effect))
                return;

            var effectId = getEffectId(effect);

            if (effectId == null)
                return;

            var gameTime = player.level().getGameTime();

            for (var entry : RelicStacks.of(player, ModItems.ANTIDOTE_VESSEL.value(), "antidote").withRank("recovery")) {
                var protectionTicks = secondsToTicks(entry.stat("immunity_duration"));

                if (protectionTicks <= 0L)
                    continue;

                ((AntidoteVesselItem) entry.relic()).setImmunityUntil(entry.stack(), effectId, gameTime + protectionTicks);
            }
        }

        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getAmount() <= 0F)
                return;

            var negativeEffects = countNegativeEffects(player);

            if (negativeEffects <= 0)
                return;

            var resistance = RelicStacks.lookup(player, ModItems.ANTIDOTE_VESSEL.value(), "antidote").stacking("resistance_per_effect");

            if (resistance.entries().isEmpty())
                return;

            var baseDamage = event.getAmount();
            var reducedDamage = (float) Math.max(0D, baseDamage * (1D - Math.clamp(resistance.total().orElseThrow() * negativeEffects, 0D, 1D)));
            var blockedDamage = Math.max(0F, baseDamage - reducedDamage);

            event.setAmount(reducedDamage);

            if (blockedDamage > 0F)
                resistance.entries().getFirst().source().addMetric("damage_reduced", blockedDamage);
        }
    }
}


