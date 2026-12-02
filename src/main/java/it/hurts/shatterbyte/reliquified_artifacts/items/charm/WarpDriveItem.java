package it.hurts.shatterbyte.reliquified_artifacts.items.charm;

import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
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
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public class WarpDriveItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("warp")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "protection")
                                .rankModifier(3, "disorientation")
                                .rankModifier(5, "weightless")
                                .stat(AbilityStatTemplate.builder("cooldown")
                                        .stacking(StatStackingType.BEST)
                                        .initialValue(5D, 3.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.5025D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("blind_radius")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("disorientation").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("blind_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("disorientation").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("pearl_use").build())
                                        .source(ExperienceSourceTemplate.builder("disorient_target")
                                                .rankModifierVisibilityState("disorientation", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("pearl_uses")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("protection_damage_avoided")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("protection", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("disoriented_targets")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("disorientation", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.THE_END, LootEntries.END_LIKE)
                        .build())
                .build();
    }

    private static int secondsToTicks(double seconds) {
        return Math.max(0, (int) Math.round(Math.max(0D, seconds) * 20D));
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
        public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
            var player = event.getEntity();
            var stack = event.getItemStack();

            if (!stack.is(Items.ENDER_PEARL))
                return;

            var lookup = RelicStacks.lookup(player, ModItems.WARP_DRIVE.value(), "warp");
            var cooldown = lookup.stacking("cooldown");

            if (cooldown.entries().isEmpty())
                return;

            if (player.getCooldowns().isOnCooldown(Items.ENDER_PEARL))
                return;

            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);

            if (player.level().isClientSide())
                return;

            var level = player.level();
            var pearl = new ThrownEnderpearl(level, player);
            var visualStack = stack.copy();

            visualStack.setCount(1);
            pearl.setItem(visualStack);

            if (!lookup.active(ability -> ability.getRankModifierData("weightless").isEnabled()).isEmpty())
                pearl.setNoGravity(true);

            pearl.shootFromRotation(player, player.getXRot(), player.getYRot(), 0F, 1.5F, 1F);
            level.addFreshEntity(pearl);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_PEARL_THROW, SoundSource.NEUTRAL, 0.5F,
                    0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));

            var cooldownTicks = secondsToTicks(cooldown.total().orElseThrow());

            if (cooldownTicks > 0)
                player.getCooldowns().addCooldown(Items.ENDER_PEARL, cooldownTicks);

            player.awardStat(Stats.ITEM_USED.get(Items.ENDER_PEARL));

            var source = cooldown.entries().getFirst().source();

            source.addExperience("pearl_use", 1D);
            source.addMetric("pearl_uses", 1D);
        }

        @SubscribeEvent
        public static void onEnderPearlTeleport(EntityTeleportEvent.EnderPearl event) {
            var player = event.getPlayer();

            if (player.level().isClientSide())
                return;

            var lookup = RelicStacks.lookup(player, ModItems.WARP_DRIVE.value(), "warp");

            var pearlDamage = Math.max(0F, event.getAttackDamage());
            var protecting = lookup.active(ability -> ability.getRankModifierData("protection").isEnabled());

            if (pearlDamage > 0F && !protecting.isEmpty()) {
                event.setAttackDamage(0F);

                protecting.getController().addMetric("protection_damage_avoided", pearlDamage);
            }

            var duration = lookup.stacking("blind_duration");

            if (duration.entries().isEmpty())
                return;

            var radius = lookup.stacking("blind_radius").total().orElse(0D);
            var source = duration.entries().getFirst().source();
            var affectedTargets = applyBlindnessAndForget(player, source.ability(), event.getTarget(), radius, secondsToTicks(duration.total().orElseThrow()));

            if (affectedTargets > 0) {
                source.addExperience("disorient_target", affectedTargets);
                source.addMetric("disoriented_targets", affectedTargets);
            }
        }
    }
}
