package it.hurts.shatterbyte.reliquified_artifacts.items.bracelet;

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
import it.hurts.shatterbyte.reliquified_artifacts.init.RADataComponent;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStackingType;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.AbilityTargetingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.SelectorType;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Comparator;

public class WitheredBraceletItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("withering")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "resistance")
                                .rankModifier(3, "spread")
                                .rankModifier(5, "leech")
                                .stat(AbilityStatTemplate.builder("chance")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(0.05D, 0.15D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.99997D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("wither_duration")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 30.0075D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("wither_level")
                                        .stacking(StatStackingType.PARALLEL)
                                        .rounding(Math::round)
                                        .initialValue(1D, 1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 5.0005D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("spread_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("spread").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("spread_radius")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("spread").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 30.0075D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("new_wither_target").build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("withered_targets")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("leech_healing_done")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("leech", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.THE_NETHER, LootEntries.NETHER_LIKE)
                        .build())
                .build();
    }

    private static int secondsToTicks(double seconds) {
        return Math.max(0, (int) Math.round(Math.max(0D, seconds) * 20D));
    }

    private static boolean isWitherDamage(LivingIncomingDamageEvent event) {
        return event.getSource().is(DamageTypes.WITHER) || event.getSource().is(DamageTypes.WITHER_SKULL);
    }

    private static void applyWitherFromBracelet(LivingEntity target, Player owner, RelicStacks.Entry source, int ticks, int amplifier) {
        var current = target.getEffect(MobEffects.WITHER);

        if (ticks <= 0 || current != null && (current.getAmplifier() > amplifier || current.getAmplifier() == amplifier && current.getDuration() >= ticks))
            return;

        if (!target.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks, amplifier, false, true)))
            return;

        var data = target.getPersistentData();

        data.putUUID("reliquified_artifacts_withered_bracelet_owner", owner.getUUID());
        data.putUUID("reliquified_artifacts_withered_bracelet_source", getOrCreateEffectSourceId(source.stack()));
        data.putLong("reliquified_artifacts_withered_bracelet_expire", owner.level().getGameTime() + ticks);

        if (current == null) {
            source.addExperience("new_wither_target", 1D);
            source.addMetric("withered_targets", 1D);
        }
    }

    private static Player getActiveOwner(LivingEntity target) {
        var level = target.level();

        if (level.isClientSide())
            return null;

        var data = target.getPersistentData();

        if (!data.hasUUID("reliquified_artifacts_withered_bracelet_owner"))
            return null;

        var expireTick = data.getLong("reliquified_artifacts_withered_bracelet_expire");

        if (level.getGameTime() > expireTick)
            return null;

        var server = level.getServer();

        if (server == null)
            return null;

        return server.getPlayerList().getPlayer(data.getUUID("reliquified_artifacts_withered_bracelet_owner"));
    }

    private static RelicStacks.Entry getSource(LivingEntity target, Player owner) {
        var data = target.getPersistentData();

        if (!data.hasUUID("reliquified_artifacts_withered_bracelet_source"))
            return null;

        var id = data.getUUID("reliquified_artifacts_withered_bracelet_source");

        var copies = RelicStacks.of(owner, ModItems.WITHERED_BRACELET.value(), "withering")
                .filter(entry -> id.equals(entry.stack().get(RADataComponent.EFFECT_SOURCE_ID.get())));

        return copies.size() == 1 ? copies.getController() : null;
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            var entity = event.getEntity();

            if (entity.level().isClientSide() || event.getAmount() <= 0F)
                return;

            if (isWitherDamage(event)) {
                if (RelicStacks.of(entity, ModItems.WITHERED_BRACELET.value(), "withering").any("resistance")) {
                    event.setAmount(0F);
                    event.setCanceled(true);
                }

                return;
            }

            if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player || event.getEntity() == player)
                return;

            var source = RelicStacks.of(player, ModItems.WITHERED_BRACELET.value(), "withering").getEntries().stream()
                    .filter(entry -> TargetingUtils.canHarm(player, entity, entry.ability()) && player.getRandom().nextDouble() < entry.stat("chance"))
                    .max(Comparator.comparingDouble((RelicStacks.Entry entry) -> entry.stat("wither_level"))
                            .thenComparingDouble(entry -> entry.stat("wither_duration")));

            source.ifPresent(entry -> applyWitherFromBracelet(entity, player, entry, secondsToTicks(entry.stat("wither_duration")),
                    Math.max(0, (int) entry.stat("wither_level") - 1)));
        }

        @SubscribeEvent
        public static void onLivingDeath(LivingDeathEvent event) {
            var entity = event.getEntity();
            var level = entity.level();

            if (level.isClientSide() || !entity.hasEffect(MobEffects.WITHER))
                return;

            var owner = getActiveOwner(entity);

            if (owner == null || !owner.isAlive())
                return;

            var source = getSource(entity, owner);

            if (source == null || !source.rank("spread") || !TargetingUtils.canHarm(owner, entity, source.ability()))
                return;

            var radius = source.stat("spread_radius");
            var ticks = secondsToTicks(source.stat("spread_duration"));
            var amplifier = Math.max(0, (int) source.stat("wither_level") - 1);

            for (var nearby : level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(radius), target -> target.isAlive() && target != entity && target != owner)) {
                if (nearby.distanceToSqr(entity) <= radius * radius && TargetingUtils.canHarm(owner, nearby, source.ability()))
                    applyWitherFromBracelet(nearby, owner, source, ticks, amplifier);
            }
        }

        @SubscribeEvent
        public static void onLivingDamagePost(LivingDamageEvent.Post event) {
            var target = event.getEntity();

            if (target.level().isClientSide() || event.getNewDamage() <= 0F || !event.getSource().is(DamageTypes.WITHER))
                return;

            var owner = getActiveOwner(target);

            if (owner == null || !owner.isAlive())
                return;

            var source = getSource(target, owner);

            if (source == null || !source.rank("leech") || !TargetingUtils.canHarm(owner, target, source.ability()))
                return;

            var healthBefore = owner.getHealth();

            owner.heal(event.getNewDamage());

            var healed = owner.getHealth() - healthBefore;

            if (healed > 0F)
                source.addMetric("leech_healing_done", healed);
        }
    }
}

