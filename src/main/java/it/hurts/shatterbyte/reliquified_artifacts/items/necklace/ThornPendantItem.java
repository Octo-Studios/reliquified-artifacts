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
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.AbilityTargetingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.SelectorType;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;


public class ThornPendantItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("poison")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "poison")
                                .rankModifier(3, "damage")
                                .rankModifier(5, "resistance")
                                .stat(AbilityStatTemplate.builder("reflect_damage")
                                        .stacking(StatStackingType.ADDITIVE)
                                        .initialValue(0.1D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.00048D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("poison_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("poison").isEnabled())
                                                .build())
                                        .initialValue(1D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 30.0075D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("poison_level")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("poison").isEnabled())
                                                .build())
                                        .rounding(Math::round)
                                        .initialValue(1D, 1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 5.0005D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("poisoned_damage_bonus")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("damage").isEnabled())
                                                .build())
                                        .initialValue(0.1D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.00048D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("reflect_proc").build())
                                        .source(ExperienceSourceTemplate.builder("poisoned_hit")
                                                .rankModifierVisibilityState("poison", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("procs")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("poison_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("poison", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("poisoned_bonus_damage")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("damage", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.TROPIC, LootEntries.SWAMP)
                        .build())
                .build();
    }

    private static boolean isPoisonDamage(LivingIncomingDamageEvent event, LivingEntity entity) {
        if (event.getSource().is(NeoForgeMod.POISON_DAMAGE))
            return true;

        return event.getSource().is(DamageTypes.MAGIC)
                && entity.hasEffect(MobEffects.POISON)
                && event.getSource().getEntity() == null
                && event.getSource().getDirectEntity() == null;
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            var entity = event.getEntity();

            if (entity.level().isClientSide() || event.getAmount() <= 0F || event.getSource().is(DamageTypes.THORNS))
                return;

            var attacker = event.getSource().getEntity() instanceof LivingEntity living && living != entity ? living : null;
            var lookup = RelicStacks.lookup(entity, ModItems.THORN_PENDANT.value(), "poison");
            var reflection = lookup.stacking("reflect_damage");
            var reflectedDamage = (float) (event.getAmount() * reflection.total().orElse(0D));

            if (attacker != null && reflectedDamage > 0F
                    && TargetingUtils.canHarm(entity, attacker, reflection.entries().getFirst().source().ability())
                    && attacker.hurt(entity.damageSources().thorns(entity), reflectedDamage)) {
                for (var entry : reflection.entries()) {
                    if (entry.contribution() > 0D) {
                        entry.source().addExperience("reflect_proc", 1D);
                        entry.source().addMetric("procs", 1D);
                    }
                }

                var duration = lookup.stacking("poison_duration");
                var ticks = (int) Math.round(duration.total().orElse(0D) * 20D);
                var level = (int) lookup.stacking("poison_level").total().orElse(0D);

                if (ticks > 0 && level > 0 && attacker.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, level - 1, false, true))) {
                    for (var entry : duration.entries())
                        entry.source().addMetric("poison_duration", entry.contribution());
                }
            }

            if (isPoisonDamage(event, entity) && !lookup.active(ability -> ability.getRankModifierData("resistance").isEnabled()).isEmpty()) {
                event.setAmount(0F);
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onLivingIncomingDamageDealing(LivingIncomingDamageEvent event) {
            if (!(event.getSource().getEntity() instanceof LivingEntity source) || source.level().isClientSide() || event.getEntity() == source || event.getAmount() <= 0F)
                return;

            if (!event.getEntity().hasEffect(MobEffects.POISON))
                return;

            var bonus = 0D;
            var baseDamage = event.getAmount();
            var entries = RelicStacks.of(source, ModItems.THORN_PENDANT.value(), "poison")
                    .filter(entry -> TargetingUtils.canHarm(source, event.getEntity(), entry.ability()));

            for (var entry : entries.withRank("poison"))
                entry.addExperience("poisoned_hit", 1D);

            for (var entry : entries.withRank("damage")) {
                var value = Math.max(0D, entry.stackedStat("poisoned_damage_bonus"));

                if (value <= 0D)
                    continue;

                bonus += value;

                entry.addMetric("poisoned_bonus_damage", baseDamage * value);
            }

            if (bonus <= 0D)
                return;

            event.setAmount((float) (baseDamage * (1D + bonus)));
        }
    }
}
