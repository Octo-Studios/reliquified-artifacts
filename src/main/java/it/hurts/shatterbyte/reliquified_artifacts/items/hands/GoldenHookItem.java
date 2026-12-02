package it.hurts.shatterbyte.reliquified_artifacts.items.hands;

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
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public class GoldenHookItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("hook")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "boat_guard")
                                .rankModifier(3, "crowd_pull")
                                .rankModifier(5, "disarm")
                                .stat(AbilityStatTemplate.builder("experience_bonus")
                                        .stacking(StatStackingType.ADDITIVE)
                                        .initialValue(0.15D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 2.49987D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("experience_pull_radius")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("boat_guard").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("entities_pull_radius")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("crowd_pull").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("steal_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("disarm").isEnabled())
                                                .build())
                                        .initialValue(0.01D, 0.025D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.05003D)
                                        .formatValue(value -> MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("xp_drop").build())
                                        .source(ExperienceSourceTemplate.builder("crowd_pull_target")
                                                .rankModifierVisibilityState("crowd_pull", VisibilityState.OBFUSCATED)
                                                .build())
                                        .source(ExperienceSourceTemplate.builder("disarm_item")
                                                .rankModifierVisibilityState("disarm", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("bonus_experience_gained")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("xp_orbs_picked")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("boat_guard", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("disarmed_items")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("disarm", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.AQUATIC)
                        .build())
                .build();
    }

    private static boolean tryStealItem(Player player, LivingEntity target) {
        if (target instanceof Player targetPlayer && targetPlayer.getAbilities().instabuild)
            return false;

        var main = target.getMainHandItem();
        var off = target.getOffhandItem();
        InteractionHand hand = null;

        if (!main.isEmpty() && !off.isEmpty())
            hand = player.getRandom().nextBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        else if (!main.isEmpty())
            hand = InteractionHand.MAIN_HAND;
        else if (!off.isEmpty())
            hand = InteractionHand.OFF_HAND;

        if (hand == null)
            return false;

        var stolen = target.getItemInHand(hand).copy();

        if (stolen.isEmpty())
            return false;

        target.setItemInHand(hand, ItemStack.EMPTY);

        if (!player.addItem(stolen))
            player.drop(stolen, false);

        return true;
    }

    private static void tryAutoPickupExperience(Player player) {
        var ranges = RelicStacks.lookup(player, ModItems.GOLDEN_HOOK.value(), "hook").stacking("experience_pull_radius").entries();

        if (ranges.isEmpty() || ranges.getFirst().value() <= 0D)
            return;

        var radius = ranges.getFirst().value();
        var radiusSq = radius * radius;
        var pickedOrbs = 0;

        for (var orb : player.level().getEntitiesOfClass(ExperienceOrb.class, player.getBoundingBox().inflate(radius), entity -> entity.isAlive())) {
            if (orb.distanceToSqr(player) > radiusSq)
                continue;

            var aliveBefore = orb.isAlive();
            orb.playerTouch(player);

            if (aliveBefore && !orb.isAlive())
                pickedOrbs++;
        }

        if (pickedOrbs > 0)
            ranges.getFirst().source().addMetric("xp_orbs_picked", pickedOrbs);
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLevelTickPost(LevelTickEvent.Post event) {
            var level = event.getLevel();

            if (level.isClientSide())
                return;

            for (var player : level.players()) {
                if (!player.isAlive() || player.isSpectator())
                    continue;

                tryAutoPickupExperience(player);
            }
        }

        @SubscribeEvent
        public static void onLivingExperienceDrop(LivingExperienceDropEvent event) {
            var player = event.getAttackingPlayer();

            if (player == null)
                return;

            var stacking = RelicStacks.lookup(player, ModItems.GOLDEN_HOOK.value(), "hook").stacking("experience_bonus");
            var bonus = stacking.total().orElse(0D);

            if (bonus <= 0D)
                return;

            var droppedExperience = Math.max(0, event.getDroppedExperience());
            var boostedExperience = Math.max(0, (int) Math.round(droppedExperience * (1D + bonus)));

            event.setDroppedExperience(boostedExperience);

            var gainedExperience = Math.max(0, boostedExperience - droppedExperience);

            for (var entry : stacking.entries()) {
                var share = entry.contribution() / bonus;

                if (share <= 0D)
                    continue;

                entry.source().addExperience("xp_drop", share);

                if (gainedExperience > 0)
                    entry.source().addMetric("bonus_experience_gained", gainedExperience * share);
            }
        }

        @SubscribeEvent
        public static void onLivingIncomingDamageDealing(LivingIncomingDamageEvent event) {
            if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player || player.level().isClientSide() || event.getEntity() == player || event.getAmount() <= 0F)
                return;

            var lookup = RelicStacks.lookup(player, ModItems.GOLDEN_HOOK.value(), "hook");
            var pull = lookup.stacking("entities_pull_radius");
            var pullRadius = pull.total().orElse(0D);

            var fullyChargedAttack = player.getAttackStrengthScale(0.5F) > 0.9F;

            if (pullRadius > 0D && fullyChargedAttack) {
                var center = event.getEntity();
                var centerPos = center.position().add(0D, center.getBbHeight() * 0.5D, 0D);
                var maxDistanceSq = pullRadius * pullRadius;
                var source = pull.entries().getFirst().source();
                var pulledTargets = 0;

                for (var nearby : center.level().getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(pullRadius), entity -> entity.isAlive() && entity != center && entity != player)) {
                    var nearbyPos = nearby.position().add(0D, nearby.getBbHeight() * 0.5D, 0D);

                    if (nearbyPos.distanceToSqr(centerPos) > maxDistanceSq || !TargetingUtils.canHarm(player, nearby, source.ability()))
                        continue;

                    var direction = centerPos.subtract(nearbyPos);

                    if (direction.lengthSqr() <= 1.0E-6D)
                        continue;

                    var velocity = nearby.getDeltaMovement().add(direction.normalize().scale(0.28D));

                    nearby.setDeltaMovement(velocity);
                    nearby.hasImpulse = true;
                    pulledTargets++;

                    if (nearby instanceof Mob mob) {
                        mob.setTarget(null);
                        mob.getNavigation().stop();
                    }
                }

                if (pulledTargets > 0)
                    source.addExperience("crowd_pull_target", pulledTargets);
            }

            var target = event.getEntity();

            for (var entry : lookup.forStat("steal_chance")) {
                if (!TargetingUtils.canHarm(player, target, entry.ability()))
                    continue;

                var stealChance = Math.max(0D, Math.min(1D, entry.stat("steal_chance")));

                if (stealChance <= 0D || player.getRandom().nextDouble() > stealChance || !tryStealItem(player, target))
                    continue;

                entry.addExperience("disarm_item", 1D);
                entry.addMetric("disarmed_items", 1D);
            }
        }
    }
}

