package it.hurts.shatterbyte.reliquified_artifacts.items.charm;

import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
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
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.AbilityTargetingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.SelectorType;
import it.hurts.sskirillss.relics.init.RelicsMobEffects;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import top.theillusivec4.curios.api.SlotContext;

import java.util.Comparator;

public class ChorusTotemItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("chorus")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "recovery")
                                .rankModifier(3, "disorient")
                                .rankModifier(5, "vanishing")
                                .stat(AbilityStatTemplate.builder("cooldown")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(100D, 75D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 33.5D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("regen_boost")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("recovery").isEnabled())
                                                .build())
                                        .initialValue(0.15D, 0.4D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.52D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("regen_boost_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("recovery").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("blind_radius")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("disorient").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("blind_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("disorient").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.0035D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("vanishing_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("vanishing").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("trigger").build())
                                        .source(ExperienceSourceTemplate.builder("disorient_target")
                                                .rankModifierVisibilityState("disorient", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("triggers")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("recovery_healed")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("recovery", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("disoriented_targets")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("disorient", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.THE_END, LootEntries.END_LIKE)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player) || player.level().isClientSide())
            return;

        if (getCooldownTicks(stack) > 0)
            setCooldownTicks(stack, getCooldownTicks(stack) - 1);

        if (getRegenBoostTicks(stack) > 0)
            setRegenBoostTicks(stack, getRegenBoostTicks(stack) - 1);
    }

    private int getCooldownTicks(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(RADataComponent.CHORUS_TOTEM_COOLDOWN_TICKS.get(), 0));
    }

    private void setCooldownTicks(ItemStack stack, int ticks) {
        stack.set(RADataComponent.CHORUS_TOTEM_COOLDOWN_TICKS.get(), Math.max(0, ticks));
    }

    private int getRegenBoostTicks(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(RADataComponent.CHORUS_TOTEM_REGEN_BOOST_TICKS.get(), 0));
    }

    private void setRegenBoostTicks(ItemStack stack, int ticks) {
        stack.set(RADataComponent.CHORUS_TOTEM_REGEN_BOOST_TICKS.get(), Math.max(0, ticks));
    }

    private static long secondsToTicks(double seconds) {
        return Math.max(0L, Math.round(Math.max(0D, seconds) * 20D));
    }

    private boolean teleportToSafeLocation(Player player, Vec3 origin) {
        var level = player.level();
        var random = player.getRandom();
        var minY = level.getMinBuildHeight() + 1;
        var maxY = level.getMaxBuildHeight() - 2;

        for (var attempt = 0; attempt < 40; attempt++) {
            var angle = random.nextDouble() * Math.PI * 2D;
            var distance = 32D * (0.35D + random.nextDouble() * 0.65D);
            var x = origin.x + Math.cos(angle) * distance;
            var z = origin.z + Math.sin(angle) * distance;
            var surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
            var y = Math.max(minY, Math.min(maxY, surfaceY + 1D));

            if (player.randomTeleport(x + 0.5D, y, z + 0.5D, true)) {
                player.fallDistance = 0F;
                return true;
            }
        }

        var fallbackY = Math.max(minY, Math.min(maxY, origin.y + 1D));

        if (player.randomTeleport(origin.x, fallbackY, origin.z, true)) {
            player.fallDistance = 0F;
            return true;
        }

        return false;
    }

    private static int applyBlindnessAndForget(Player player, AbilityData ability, Vec3 center, double radius, int durationTicks) {
        if (radius <= 0D || durationTicks <= 0)
            return 0;

        var box = new AABB(center, center).inflate(radius);
        var maxDistanceSq = radius * radius;
        var affectedTargets = 0;

        for (var entity : player.level().getEntitiesOfClass(LivingEntity.class, box, entity -> entity.isAlive() && entity != player)) {
            if (entity.distanceToSqr(center) > maxDistanceSq || !TargetingUtils.canHarm(player, entity, ability))
                continue;

            if (entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, durationTicks, 0, false, true)))
                affectedTargets++;

            if (entity instanceof Mob mob && mob.getTarget() == player)
                mob.setTarget(null);
        }

        return affectedTargets;
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getNewDamage() <= 0F)
                return;

            var lethalThreshold = player.getHealth() + player.getAbsorptionAmount();

            if (event.getNewDamage() < lethalThreshold)
                return;

            var triggerPos = player.position();

            var source = RelicStacks.forStat(player, ModItems.CHORUS_TOTEM.value(), "chorus", "cooldown").getEntries().stream()
                    .filter(entry -> ((ChorusTotemItem) entry.relic()).getCooldownTicks(entry.stack()) == 0)
                    .min(Comparator.comparingDouble(entry -> entry.stat("cooldown"))).orElse(null);

            if (source == null)
                return;

            var relic = (ChorusTotemItem) source.relic();
            var stack = source.stack();
            var ability = source.ability();

            var disorientedTargets = 0;

            if (ability.getRankModifierData("disorient").isEnabled()) {
                var radius = Math.max(0D, ability.getStatData("blind_radius").getValue());
                var durationTicks = Math.max(0, (int) secondsToTicks(ability.getStatData("blind_duration").getValue()));

                disorientedTargets = applyBlindnessAndForget(player, ability, triggerPos, radius, durationTicks);
            }

            var safeDamage = Math.max(0F, lethalThreshold - 1F);

            event.setNewDamage(Math.min(event.getNewDamage(), safeDamage));
            relic.teleportToSafeLocation(player, triggerPos);

            var cooldownTicks = Math.max(0, (int) secondsToTicks(ability.getStatData("cooldown").getValue()));

            if (cooldownTicks > 0)
                relic.setCooldownTicks(stack, cooldownTicks);

            if (ability.getRankModifierData("recovery").isEnabled()) {
                var regenBoostTicks = Math.max(0, (int) secondsToTicks(ability.getStatData("regen_boost_duration").getValue()));

                relic.setRegenBoostTicks(stack, regenBoostTicks);
            } else {
                relic.setRegenBoostTicks(stack, 0);
            }

            if (ability.getRankModifierData("vanishing").isEnabled()) {
                var vanishingTicks = Math.max(0, (int) secondsToTicks(ability.getStatData("vanishing_duration").getValue()));

                if (vanishingTicks > 0)
                    player.addEffect(new MobEffectInstance(RelicsMobEffects.VANISHING, vanishingTicks, 0, false, false));
            }

            source.addExperience("trigger", 1D);
            source.addMetric("triggers", 1D);

            if (disorientedTargets > 0) {
                source.addExperience("disorient_target", disorientedTargets);
                source.addMetric("disoriented_targets", disorientedTargets);
            }
        }

        @SubscribeEvent
        public static void onLivingHeal(LivingHealEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getAmount() <= 0F)
                return;

            var active = RelicStacks.forStat(player, ModItems.CHORUS_TOTEM.value(), "chorus", "regen_boost")
                    .filter(entry -> ((ChorusTotemItem) entry.relic()).getRegenBoostTicks(entry.stack()) > 0);
            var bonus = active.sum("regen_boost");

            if (bonus <= 0D)
                return;

            var baseHeal = event.getAmount();
            var extra = baseHeal * bonus;
            var restored = Math.min(extra, Math.max(0F, player.getMaxHealth() - player.getHealth() - baseHeal));

            event.setAmount((float) (baseHeal + extra));

            if (restored > 0D) {
                for (var entry : active)
                    entry.addMetric("recovery_healed", restored * entry.stat("regen_boost") / bonus);
            }
        }
    }
}
