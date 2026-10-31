package it.hurts.shatterbyte.reliquified_artifacts.items.charm;

import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.init.RADataComponent;
import it.hurts.shatterbyte.reliquified_artifacts.items.base.RAWearableRelicItem;
import it.hurts.sskirillss.relics.utils.RelicStackingUtils;
import it.hurts.sskirillss.relics.api.relics.AbilityMetricTemplate;
import it.hurts.sskirillss.relics.api.relics.AbilityStatisticTemplate;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.VisibilityState;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourceTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.MathUtils;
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
                                        .initialValue(0.15D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("resistance_per_effect")
                                        .initialValue(0.025D, 0.05D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.10005D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("immunity_duration")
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
            var durationReduction = 0D;
            var hasAmplifierCap = false;
            var blockedByImmunity = false;
            var entries = RelicStackingUtils.stacks(player, ModItems.ANTIDOTE_VESSEL.value(), "antidote");

            for (var entry : entries) {
                durationReduction += Math.max(0D, Math.min(1D, entry.stat("duration_reduction")));

                if (entry.rank("recovery") && ((AntidoteVesselItem) entry.relic()).getImmunityUntil(entry.stack(), effectId) > gameTime) {
                    blockedByImmunity = true;
                    entry.addMetric("recovery_dodges", 1D);
                }

                if (entry.rank("limiter"))
                    hasAmplifierCap = true;
            }

            durationReduction = Math.min(1D, durationReduction);

            if (!blockedByImmunity && durationReduction <= 0D && !hasAmplifierCap)
                return;

            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);

            if (blockedByImmunity)
                return;

            var duration = effect.getDuration();
            var originalDuration = duration;

            if (durationReduction > 0D && duration > 0)
                duration = Math.max(1, (int) Math.round(duration * (1D - durationReduction)));

            var amplifier = hasAmplifierCap ? Math.min(effect.getAmplifier(), 1) : effect.getAmplifier();
            var adjusted = copyEffectWithAdjustedValues(effect, duration, amplifier);

            applyEffectInternally(player, adjusted, event.getEffectSource());

            var reducedTicks = Math.max(0, originalDuration - duration);

            for (var entry : entries) {
                entry.addExperience("negative_effect", 1D);
                entry.addMetric("negative_effects_received", 1D);

                if (reducedTicks > 0)
                    entry.addMetric("reduced_effect_duration", reducedTicks / 20D);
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

            for (var entry : RelicStackingUtils.stacks(player, ModItems.ANTIDOTE_VESSEL.value(), "antidote").withRank("recovery")) {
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

            var entries = RelicStackingUtils.stacks(player, ModItems.ANTIDOTE_VESSEL.value(), "antidote").withRank("resilience");
            var reduction = entries.sum(entry -> Math.max(0D, Math.min(1D, Math.max(0D, Math.min(1D, entry.stat("resistance_per_effect"))) * negativeEffects)));

            if (reduction <= 0D)
                return;

            var baseDamage = event.getAmount();
            var reducedDamage = (float) Math.max(0D, baseDamage * (1D - Math.min(1D, reduction)));
            var blockedDamage = Math.max(0F, baseDamage - reducedDamage);

            event.setAmount(reducedDamage);

            if (blockedDamage <= 0F)
                return;

            for (var entry : entries)
                entry.addMetric("damage_reduced", blockedDamage * Math.max(0D, Math.min(1D, Math.max(0D, Math.min(1D, entry.stat("resistance_per_effect"))) * negativeEffects)) / reduction);
        }
    }
}


