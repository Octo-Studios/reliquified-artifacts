package it.hurts.shatterbyte.reliquified_artifacts.items.hat;

import it.hurts.shatterbyte.reliquified_artifacts.init.RADataComponent;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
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
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.AbilityTargetingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.SelectorType;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.LevelingTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import top.theillusivec4.curios.api.SlotContext;

import java.util.Collection;

public class NightVisionGogglesItem extends RAWearableRelicItem {

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("vision")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .modes("enabled", "disabled")
                                .rankModifier(1, "clarity")
                                .rankModifier(3, "evasion")
                                .rankModifier(5, "ambush")
                                .stat(AbilityStatTemplate.builder("amount")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getMode().equals("enabled"))
                                                .build())
                                        .initialValue(0.05D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.99988D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("miss_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getMode().equals("enabled") && ability.getRankModifierData("evasion").isEnabled())
                                                .build())
                                        .initialValue(0.05D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("damage_bonus")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getMode().equals("enabled") && ability.getRankModifierData("ambush").isEnabled())
                                                .build())
                                        .initialValue(0.15D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 2.49987D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("vision").build())
                                        .source(ExperienceSourceTemplate.builder("evasion_miss")
                                                .rankModifierVisibilityState("evasion", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("darkness_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("evasion_misses")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("evasion", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("evasion_damage_avoided")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("evasion", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("ambush_bonus_damage")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("ambush", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .leveling(LevelingTemplate.builder()
                        .initialCost(100)
                        .step(100)
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.CAVE, LootEntries.MINESHAFT)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player))
            return;

        var best = RelicStacks.forStat(player, this, "vision", "amount").best(entry -> entry.stat("amount"));

        if (best == null) {
            if (isNightVision(player.getActiveEffects()))
                player.removeEffect(MobEffects.NIGHT_VISION);

            return;
        }

        if (best.entry().stack() != stack)
            return;

        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 10, 0, false, false));

        if (player.level().isClientSide())
            return;

        var darknessFactor = getDarknessFactor(player);

        if (darknessFactor <= 0D)
            return;

        if (player.tickCount % 20 == 0)
            best.entry().addMetric("darkness_duration", 1D);

        if (!isMoving(player))
            return;

        var movementTicks = stack.getOrDefault(RADataComponent.TIME, 0) + 1;

        while (movementTicks >= 100) {
            best.entry().addExperience("vision", 1D);
            movementTicks -= 100;
        }

        stack.set(RADataComponent.TIME, movementTicks);
    }

    public boolean isNightVision(Collection<MobEffectInstance> activeEffects) {
        return !activeEffects.isEmpty() && activeEffects.stream().anyMatch(mobEffectInstance -> mobEffectInstance.is(MobEffects.NIGHT_VISION)
                && mobEffectInstance.getDuration() <= 10);
    }

    private static double getDarknessFactor(LivingEntity entity) {
        var level = entity.getCommandSenderWorld();
        var pos = entity.blockPosition();

        var blockBrightness = level.getBrightness(LightLayer.BLOCK, pos);
        var skyBrightness = level.getBrightness(LightLayer.SKY, pos);
        var maxBrightness = Math.max(1, level.getMaxLightLevel());
        var skyDarken = level.getSkyDarken();
        var maxSkyDarken = 11D;

        var normalizedBlock = Math.max(0D, Math.min(1D, blockBrightness / (double) maxBrightness));
        var normalizedSky = Math.max(0D, Math.min(1D, skyBrightness / (double) maxBrightness));
        var skyFactor = Math.max(0D, Math.min(1D, 1D - (skyDarken / maxSkyDarken)));

        var ambientBrightness = Math.max(normalizedBlock, normalizedSky * skyFactor);
        var rawDarkness = Math.max(0D, Math.min(1D, 1D - ambientBrightness));

        var activationThreshold = 0.5D;

        if (rawDarkness <= activationThreshold)
            return 0D;

        return Math.max(0D, Math.min(1D, (rawDarkness - activationThreshold) / (1D - activationThreshold)));
    }

    private static boolean isMoving(Player player) {
        var motion = player.getDeltaMovement();

        return motion.x() * motion.x() + motion.z() * motion.z() > 1.0E-4D;
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity))
                return;

            var darkness = getDarknessFactor(player);
            var best = RelicStacks.forStat(player, ModItems.NIGHT_VISION_GOGGLES.value(), "vision", "miss_chance")
                    .best(entry -> Math.clamp(entry.stat("miss_chance"), 0D, 1D) * darkness);

            if (best == null || player.getRandom().nextDouble() > best.value())
                return;

            event.setCanceled(true);

            best.entry().addMetric("evasion_misses", 1D);
            best.entry().addMetric("evasion_damage_avoided", event.getAmount());
            best.entry().addExperience("evasion_miss", 1D);
        }

        @SubscribeEvent
        public static void onLivingIncomingDamageDealing(LivingIncomingDamageEvent event) {
            if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide() || event.getEntity() == player)
                return;

            var darkness = getDarknessFactor(player);
            var baseDamage = event.getAmount();
            var bonus = 0D;

            for (var entry : RelicStacks.lookup(player, ModItems.NIGHT_VISION_GOGGLES.value(), "vision").stacking("damage_bonus").entries()) {
                if (!TargetingUtils.canHarm(player, event.getEntity(), entry.source().ability()))
                    continue;

                var localBonus = Math.max(0D, entry.contribution()) * darkness;

                if (localBonus <= 0D)
                    continue;

                bonus += localBonus;

                entry.source().addMetric("ambush_bonus_damage", baseDamage * localBonus);
            }

            if (bonus > 0D)
                event.setAmount((float) (baseDamage * (1D + bonus)));
        }
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID, value = Dist.CLIENT)
    public static class ClientEvents {
        @SubscribeEvent
        public static void onRenderFog(ViewportEvent.RenderFog event) {
            if (!(event.getCamera().getEntity() instanceof Player player))
                return;

            if (RelicStacks.of(player, ModItems.NIGHT_VISION_GOGGLES.value(), "vision", data -> data.getMode().equals("enabled")).withRank("clarity").isEmpty())
                return;

            event.setNearPlaneDistance(-8F);
            event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), 512F));
            event.setCanceled(true);
        }
    }
}

