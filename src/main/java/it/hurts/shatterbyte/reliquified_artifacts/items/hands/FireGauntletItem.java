package it.hurts.shatterbyte.reliquified_artifacts.items.hands;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.api.relics.*;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.entities.SparkEntity;
import it.hurts.shatterbyte.reliquified_artifacts.init.RAEntities;
import it.hurts.shatterbyte.reliquified_artifacts.items.base.RAWearableRelicItem;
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
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Comparator;

public class FireGauntletItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("flame")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "burning_damage")
                                .rankModifier(3, "spread")
                                .rankModifier(5, "spark")
                                .stat(AbilityStatTemplate.builder("fire_duration")
                                        .stacking(StatStackingType.BEST)
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 30.0075D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("burning_damage_bonus")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("burning_damage").isEnabled())
                                                .build())
                                        .initialValue(0.15D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.00048D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("spread_radius")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("spread").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 30.0075D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("spread_fire_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("spread").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("spark_count")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("spark").isEnabled())
                                                .build())
                                        .rounding(Math::round)
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.0035D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("spark_damage")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("spark").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.0035D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("spark_fire_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("spark").isEnabled())
                                                .build())
                                        .initialValue(1D, 4D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 8.004D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("ignite_new_target").build())
                                        .source(ExperienceSourceTemplate.builder("spark_damage_hit")
                                                .rankModifierVisibilityState("spark", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("ignited_targets")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("spark_damage_dealt")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("spark", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("sparks_created")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("spark", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.THE_NETHER, LootEntries.NETHER_LIKE)
                        .build())
                .build();
    }

    private static long secondsToTicks(double seconds) {
        return Math.max(0L, Math.round(Math.max(0D, seconds) * 20D));
    }

    public static boolean igniteFromGauntlet(LivingEntity target, Player owner, double seconds) {
        if (seconds <= 0D)
            return false;

        var newlyIgnited = !target.isOnFire();

        target.igniteForSeconds((float) seconds);

        var data = target.getPersistentData();
        var expireTick = owner.level().getGameTime() + Math.max(1L, secondsToTicks(seconds));

        if (data.hasUUID("reliquified_artifacts_fire_gauntlet_owner") && owner.getUUID().equals(data.getUUID("reliquified_artifacts_fire_gauntlet_owner")))
            expireTick = Math.max(expireTick, data.getLong("reliquified_artifacts_fire_gauntlet_expire"));

        data.putUUID("reliquified_artifacts_fire_gauntlet_owner", owner.getUUID());
        data.putLong("reliquified_artifacts_fire_gauntlet_expire", expireTick);

        return newlyIgnited;
    }

    public static void awardIgniteProgress(Player owner, ItemStack stack) {
        if (!(stack.getItem() instanceof FireGauntletItem relic))
            return;

        var relicData = relic.getRelicData(owner, stack);
        var ability = relicData.getAbilitiesData().getAbilityData("flame");

        if (!ability.canPlayerUse(owner))
            return;

        relicData.getLevelingData().addExperience("flame", "ignite_new_target", 1D);
        ability.getStatisticData().getMetricData("ignited_targets").addValue(1D);
    }

    public static void awardSparkHitProgress(Player owner, ItemStack stack, float damageDealt) {
        if (!(stack.getItem() instanceof FireGauntletItem relic))
            return;

        var relicData = relic.getRelicData(owner, stack);
        var ability = relicData.getAbilitiesData().getAbilityData("flame");

        if (!ability.canPlayerUse(owner) || !ability.getRankModifierData("spark").isEnabled())
            return;

        relicData.getLevelingData().addExperience("flame", "spark_damage_hit", 1D);

        if (damageDealt > 0F)
            ability.getStatisticData().getMetricData("spark_damage_dealt").addValue(damageDealt);
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamageDealing(LivingIncomingDamageEvent event) {
            if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player || player.level().isClientSide() || event.getEntity() == player || event.getAmount() <= 0F)
                return;

            var target = event.getEntity();
            var wasOnFire = target.isOnFire();
            var lookup = RelicStacks.lookup(player, ModItems.FIRE_GAUNTLET.value(), "flame");
            if (lookup.active(ability -> TargetingUtils.canHarm(player, target, ability)).isEmpty())
                return;

            var fire = lookup.stacking("fire_duration");

            if (!fire.entries().isEmpty() && igniteFromGauntlet(target, player, fire.total().orElse(0D)))
                awardIgniteProgress(player, fire.entries().getFirst().stack());

            if (!wasOnFire)
                return;

            var burningDamageBonus = lookup.stacking("burning_damage_bonus").total().orElse(0D);

            if (burningDamageBonus > 0D)
                event.setAmount((float) (event.getAmount() * (1D + burningDamageBonus)));

            var spreadRadius = lookup.stacking("spread_radius").total().orElse(0D);
            var spread = lookup.stacking("spread_fire_duration");
            var spreadFireDuration = spread.total().orElse(0D);

            if (spreadRadius <= 0D || spreadFireDuration <= 0D)
                return;

            var source = spread.entries().getFirst().source();
            var maxDistanceSq = spreadRadius * spreadRadius;

            for (var nearby : target.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(spreadRadius), entity -> entity.isAlive() && entity != target && entity != player)) {
                if (nearby.distanceToSqr(target) > maxDistanceSq || !TargetingUtils.canHarm(player, nearby, source.ability()))
                    continue;

                if (igniteFromGauntlet(nearby, player, spreadFireDuration))
                    awardIgniteProgress(player, source.stack());
            }
        }

        @SubscribeEvent
        public static void onLivingDeath(LivingDeathEvent event) {
            var entity = event.getEntity();
            var level = entity.level();

            if (level.isClientSide() || !entity.isOnFire())
                return;

            var data = entity.getPersistentData();

            if (!data.hasUUID("reliquified_artifacts_fire_gauntlet_owner"))
                return;

            var expireTick = data.getLong("reliquified_artifacts_fire_gauntlet_expire");

            if (level.getGameTime() > expireTick)
                return;

            var owner = level.getServer() == null ? null : level.getServer().getPlayerList().getPlayer(data.getUUID("reliquified_artifacts_fire_gauntlet_owner"));

            if (owner == null || !owner.isAlive())
                return;

            var sparks = RelicStacks.lookup(owner, ModItems.FIRE_GAUNTLET.value(), "flame").stacking("spark_count");
            var sparkCount = (int) sparks.total().orElse(0D);

            if (sparkCount <= 0)
                return;

            var ability = sparks.entries().getFirst().source().ability();

            if (!TargetingUtils.canHarm(owner, entity, ability))
                return;

            var targets = level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(10D),
                    target -> target.isAlive() && target != entity && TargetingUtils.canHarm(owner, target, ability))
                    .stream()
                    .sorted(Comparator.comparingDouble(target -> target.distanceToSqr(entity)))
                    .limit(sparkCount)
                    .toList();

            if (targets.isEmpty())
                return;

            var startPos = entity.position().add(0D, entity.getBbHeight() / 2F, 0D);
            var remaining = targets.iterator();

            for (var entry : sparks.entries()) {
                var source = entry.source();
                var damage = source.stat("spark_damage");

                if (damage <= 0D)
                    continue;

                var fireDuration = source.stat("spark_fire_duration");

                for (var i = 0; i < (int) entry.contribution() && remaining.hasNext(); i++) {
                    var target = remaining.next();
                    var spark = new SparkEntity(RAEntities.SPARK.get(), level);

                    spark.setOwner(owner);
                    spark.setTarget(target);
                    spark.setDamage((float) damage);
                    spark.setFireDuration((float) fireDuration);
                    spark.setRelicStack(entry.stack());
                    spark.setPos(startPos.x(), startPos.y(), startPos.z());
                    spark.setFlawless(source.relicData().isFlawless());

                    var direction = target.position().add(0D, target.getBbHeight() / 2F, 0D).subtract(startPos);

                    if (direction.lengthSqr() > 1.0E-6D)
                        spark.setDeltaMovement(direction.normalize().scale(0.2D));

                    if (level.addFreshEntity(spark))
                        source.addMetric("sparks_created", 1D);
                }
            }
        }
    }
}

