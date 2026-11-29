package it.hurts.shatterbyte.reliquified_artifacts.items.necklace;

import it.hurts.sskirillss.relics.utils.RelicStacks;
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
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.MathUtils;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public class CrossNecklaceItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("protection")
                                .rankModifier(1, "holy_fire")
                                .rankModifier(3, "smite")
                                .rankModifier(5, "salvation")
                                .stat(AbilityStatTemplate.builder("invulnerability")
                                        .stacking(StatStackingType.BEST)
                                        .initialValue(0.05D, 0.1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.99985D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("fire_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("holy_fire").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 30.0075D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("undead_damage")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("smite").isEnabled())
                                                .build())
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 2.49963D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("survival_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("salvation").isEnabled())
                                                .build())
                                        .initialValue(0.05D, 0.1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.25015D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("damage_taken").build())
                                        .source(ExperienceSourceTemplate.builder("holy_fire_ignite")
                                                .rankModifierVisibilityState("holy_fire", VisibilityState.OBFUSCATED)
                                                .build())
                                        .source(ExperienceSourceTemplate.builder("smite_hit")
                                                .rankModifierVisibilityState("smite", VisibilityState.OBFUSCATED)
                                                .build())
                                        .source(ExperienceSourceTemplate.builder("salvation_save")
                                                .rankModifierVisibilityState("salvation", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("invulnerability_time")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("holy_fire_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("holy_fire", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("smite_bonus_damage")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("smite", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("fatal_cancels")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("salvation", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.DESERT, LootEntries.VILLAGE)
                        .build())
                .build();
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
            var entity = event.getEntity();

            if (entity.level().isClientSide() || event.getNewDamage() <= 0F)
                return;

            var lethalThreshold = entity.getHealth() + entity.getAbsorptionAmount();

            if (event.getNewDamage() < lethalThreshold)
                return;

            var best = RelicStacks.forStat(entity, ModItems.CROSS_NECKLACE.value(), "protection", "survival_chance").best(entry -> entry.stat("survival_chance"));

            if (best == null || entity.getRandom().nextDouble() > best.value())
                return;

            var originalDamage = event.getNewDamage();
            var safeDamage = Math.max(0F, lethalThreshold - 1F);
            var newDamage = Math.min(originalDamage, safeDamage);
            var canceledDamage = Math.max(0F, originalDamage - newDamage);

            event.setNewDamage(newDamage);

            if (canceledDamage > 0F)
                best.entry().addExperience("salvation_save", canceledDamage);

            best.entry().addMetric("fatal_cancels", 1D);
        }

        @SubscribeEvent
        public static void onLivingDamagePost(LivingDamageEvent.Post event) {
            var entity = event.getEntity();

            if (entity.level().isClientSide() || event.getNewDamage() <= 0F)
                return;

            var attacker = event.getSource().getEntity() instanceof LivingEntity living ? living : null;
            var lookup = RelicStacks.lookup(entity, ModItems.CROSS_NECKLACE.value(), "protection");
            var invulnerability = lookup.forStat("invulnerability").best(entry -> entry.stat("invulnerability"));

            if (invulnerability != null) {
                invulnerability.entry().addExperience("damage_taken", 1D);
                invulnerability.entry().addMetric("invulnerability_time", invulnerability.value());
            }

            if (attacker == null || !attacker.isInvertedHealAndHarm())
                return;

            var fire = lookup.stacking("fire_duration");
            var seconds = fire.total().orElse(0D);

            if (seconds <= 0D)
                return;

            attacker.igniteForSeconds((float) seconds);

            for (var entry : fire.entries()) {
                if (entry.contribution() <= 0D)
                    continue;

                entry.source().addExperience("holy_fire_ignite", 1D);
                entry.source().addMetric("holy_fire_duration", entry.contribution());
            }
        }

        @SubscribeEvent
        public static void onLivingIncomingDamageDefending(LivingIncomingDamageEvent event) {
            var entity = event.getEntity();

            if (entity.level().isClientSide() || event.getAmount() <= 0F)
                return;

            var duration = RelicStacks.lookup(entity, ModItems.CROSS_NECKLACE.value(), "protection").stacking("invulnerability").total().orElse(0D);
            var bonusTicks = (int) Math.round(duration * 20D);

            if (bonusTicks <= 0)
                return;

            var baseTicks = Math.max(0, event.getContainer().getPostAttackInvulnerabilityTicks());
            event.setInvulnerabilityTicks(baseTicks + bonusTicks);
        }

        @SubscribeEvent
        public static void onLivingIncomingDamageDealing(LivingIncomingDamageEvent event) {
            if (!(event.getSource().getEntity() instanceof LivingEntity source) || source.level().isClientSide() || event.getEntity() == source)
                return;

            if (!event.getEntity().isInvertedHealAndHarm())
                return;

            var bonus = 0D;
            var baseDamage = event.getAmount();

            for (var entry : RelicStacks.of(source, ModItems.CROSS_NECKLACE.value(), "protection").withRank("smite")) {
                var value = Math.max(0D, entry.stackedStat("undead_damage"));

                bonus += value;

                if (value > 0D) {
                    entry.addExperience("smite_hit", 1D);
                    entry.addMetric("smite_bonus_damage", baseDamage * value);
                }
            }

            if (bonus <= 0D)
                return;

            event.setAmount((float) (baseDamage * (1D + bonus)));
        }
    }
}

