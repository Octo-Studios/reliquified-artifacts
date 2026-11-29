package it.hurts.shatterbyte.reliquified_artifacts.items.necklace;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.init.RADataComponent;
import it.hurts.shatterbyte.reliquified_artifacts.items.base.RAWearableRelicItem;
import it.hurts.sskirillss.relics.utils.RelicStacks;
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
import it.hurts.sskirillss.relics.entities.ElectricSparkEntity;
import it.hurts.sskirillss.relics.init.RelicsEntities;
import it.hurts.sskirillss.relics.init.RelicsMobEffects;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.MathUtils;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.LinkedHashMap;

public class ShockPendantItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("shock")
                                .rankModifier(1, "resistance")
                                .rankModifier(3, "conductor")
                                .rankModifier(5, "tremor")
                                .stat(AbilityStatTemplate.builder("chance")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(0.1D, 0.2D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.5003D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("distance")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("bounces")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.0035D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("damage")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(1D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 19.9975D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("damage_modifier")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("conductor").isEnabled())
                                                .build())
                                        .initialValue(0.15D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.00048D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("tremor_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("tremor").isEnabled())
                                                .build())
                                        .initialValue(0.05D, 0.1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.25015D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("tremor_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("tremor").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 4.995D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("spark_created").build())
                                        .source(ExperienceSourceTemplate.builder("lightning_resist")
                                                .rankModifierVisibilityState("resistance", VisibilityState.OBFUSCATED)
                                                .build())
                                        .source(ExperienceSourceTemplate.builder("tremor_applied")
                                                .rankModifierVisibilityState("tremor", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("sparks_created")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("spark_targets_hit")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("spark_damage_dealt")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("lightning_resists")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("resistance", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("tremor_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("tremor", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.MOUNTAIN)
                        .build())
                .build();
    }

    private long getLastLightningExperienceTick(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.SHOCK_PENDANT_LAST_LIGHTNING_XP_TICK.get(), -20L);
    }

    private void setLastLightningExperienceTick(ItemStack stack, long gameTime) {
        stack.set(RADataComponent.SHOCK_PENDANT_LAST_LIGHTNING_XP_TICK.get(), gameTime);
    }

    private boolean canAwardLightningExperience(ItemStack stack, long gameTime) {
        return gameTime - getLastLightningExperienceTick(stack) >= 20L;
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onSparkHit(LivingDamageEvent.Post event) {
            if (event.getEntity().level().isClientSide() || event.getNewDamage() <= 0F || !(event.getSource().getDirectEntity() instanceof ElectricSparkEntity spark)
                    || !(spark.getOwner() instanceof LivingEntity owner) || !(spark.getStack().getItem() instanceof ShockPendantItem relic))
                return;

            var source = owner instanceof Player player ? resolveEffectSource(player, spark.getStack(), "shock") : spark.getStack();

            if (source.isEmpty())
                return;

            var ability = relic.getRelicData(owner, source).getAbilitiesData().getAbilityData("shock");

            ability.getStatisticData().getMetricData("spark_targets_hit").addValue(1D);
            ability.getStatisticData().getMetricData("spark_damage_dealt").addValue(event.getNewDamage());
        }

        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            var entity = event.getEntity();

            if (entity.level().isClientSide() || event.getAmount() <= 0F)
                return;

            var attacker = event.getSource().getEntity() instanceof LivingEntity living && living != entity ? living : null;
            var lightningDamage = event.getSource().is(DamageTypes.LIGHTNING_BOLT);
            var gameTime = entity.level().getGameTime();
            var entries = RelicStacks.of(entity, ModItems.SHOCK_PENDANT.value(), "shock");
            var tremorDuration = 0D;
            var tremorEntries = new LinkedHashMap<RelicStacks.Entry, Double>();

            for (var entry : entries) {
                var stack = entry.stack();
                var ability = entry.ability();
                var relicData = entry.relicData();

                if (attacker != null) {
                    var chance = Math.max(0D, Math.min(1D, ability.getStatData("chance").getValue()));

                    if (chance > 0D && entity.getRandom().nextDouble() <= chance) {
                        var distance = (float) Math.max(0D, ability.getStatData("distance").getValue());
                        var bounces = Math.max(0, (int) MathUtils.round(ability.getStatData("bounces").getValue(), 0));
                        var damage = (float) Math.max(0D, ability.getStatData("damage").getValue());

                        if (distance > 0F && bounces > 0 && damage > 0F) {
                            var spark = new ElectricSparkEntity(RelicsEntities.ELECTRIC_SPARK.get(), entity.level());

                            if (ability.getRankModifierData("conductor").isEnabled())
                                spark.setDamageModifier((float) Math.max(0D, ability.getStatData("damage_modifier").getValue()));

                            spark.setDistance(distance);
                            spark.setBounces(bounces);
                            spark.setDamage(damage);
                            spark.setPos(entity.position().add(0D, entity.getBbHeight() / 2F, 0D));
                            spark.setFlawless(relicData.isFlawless());
                            spark.setTarget(attacker);
                            spark.setOwner(entity);
                            spark.setStack(stack);

                            getOrCreateEffectSourceId(stack);

                            entity.level().addFreshEntity(spark);

                            relicData.getLevelingData().addExperience("shock", "spark_created", 1D);
                            ability.getStatisticData().getMetricData("sparks_created").addValue(1D);
                        }
                    }
                }

                if (ability.getRankModifierData("tremor").isEnabled()) {
                    var currentChance = Math.max(0D, Math.min(1D, ability.getStatData("tremor_chance").getValue()));
                    var currentDuration = Math.max(0D, ability.getStatData("tremor_duration").getStackedValue());

                    if (attacker != null && currentChance > 0D && currentDuration > 0D && entity.getRandom().nextDouble() <= currentChance) {
                        tremorDuration += currentDuration;
                        tremorEntries.put(entry, currentDuration);
                    }
                }
            }

            var resistance = entries.withRank("resistance").getController();

            if (lightningDamage && resistance != null) {
                event.setAmount(0F);
                event.setCanceled(true);

                var relic = (ShockPendantItem) resistance.relic();

                if (relic.canAwardLightningExperience(resistance.stack(), gameTime)) {
                    resistance.addExperience("lightning_resist", 1D);
                    resistance.addMetric("lightning_resists", 1D);

                    relic.setLastLightningExperienceTick(resistance.stack(), gameTime);
                }
            }

            if (attacker != null && tremorDuration > 0D) {
                var durationTicks = Math.max(1, (int) Math.round(tremorDuration * 20D));
                if (!attacker.addEffect(new MobEffectInstance(RelicsMobEffects.TREMOR, durationTicks, 0, false, true)))
                    return;

                for (var contribution : tremorEntries.entrySet()) {
                    contribution.getKey().addExperience("tremor_applied", 1D);
                    contribution.getKey().addMetric("tremor_duration", contribution.getValue());
                }
            }
        }
    }
}
