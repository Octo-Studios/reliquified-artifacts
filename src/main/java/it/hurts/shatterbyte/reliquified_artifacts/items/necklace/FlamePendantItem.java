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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import top.theillusivec4.curios.api.SlotContext;

public class FlamePendantItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("fire")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "burning_damage")
                                .rankModifier(3, "resistance")
                                .rankModifier(5, "healing")
                                .stat(AbilityStatTemplate.builder("chance")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(0.1D, 0.2D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.5003D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("fire_duration")
                                        .stacking(StatStackingType.ADDITIVE)
                                        .initialValue(1D, 5D)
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
                                .stat(AbilityStatTemplate.builder("healing")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("healing").isEnabled())
                                                .build())
                                        .initialValue(0.5D, 2.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 12.50125D)
                                        .formatValue(value -> MathUtils.round(value, 2))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("ignite").build())
                                        .source(ExperienceSourceTemplate.builder("burning_hit").build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("ignited_targets")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("ignited_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("burning_bonus_damage")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("burning_damage", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("healing_restored")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("healing", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.THE_NETHER, LootEntries.NETHER_LIKE)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        var living = slotContext.entity();

        if (living.level().isClientSide())
            return;

        var ability = this.getRelicData(living, stack).getAbilitiesData().getAbilityData("fire");

        if (!ability.canPlayerUse(living) || !ability.getRankModifierData("healing").isEnabled() || !living.isOnFire())
            return;

        if (living.tickCount % 20 != 0)
            return;

        var heal = (float) Math.max(0D, ability.getStatData("healing").getStackedValue());

        if (heal <= 0F)
            return;

        var beforeHealth = living.getHealth();

        living.heal(heal);

        var restored = Math.max(0F, living.getHealth() - beforeHealth);

        if (restored > 0F)
            ability.getStatisticData().getMetricData("healing_restored").addValue(restored);
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            var entity = event.getEntity();

            if (entity.level().isClientSide() || event.getAmount() <= 0F)
                return;

            var attacker = event.getSource().getEntity() instanceof LivingEntity living && living != entity ? living : null;
            var fireImmune = false;
            var totalDuration = 0F;

            for (var entry : RelicStacks.of(entity, ModItems.FLAME_PENDANT.value(), "fire")) {
                var ability = entry.ability();

                if (ability.getRankModifierData("resistance").isEnabled())
                    fireImmune = true;

                if (attacker == null || !TargetingUtils.canHarm(entity, attacker, ability))
                    continue;

                var chance = Math.max(0D, Math.min(1D, ability.getStatData("chance").getValue()));

                if (chance <= 0D || entity.getRandom().nextDouble() > chance)
                    continue;

                var duration = (float) Math.max(0D, ability.getStatData("fire_duration").getStackedValue());

                if (duration <= 0F)
                    continue;

                totalDuration += duration;

                entry.addExperience("ignite", 1D);

                ability.getStatisticData().getMetricData("ignited_targets").addValue(1D);
                ability.getStatisticData().getMetricData("ignited_duration").addValue(duration);
            }

            if (attacker != null && totalDuration > 0F)
                attacker.igniteForSeconds(totalDuration);

            if (fireImmune && event.getSource().is(DamageTypeTags.IS_FIRE) && !event.getSource().is(DamageTypes.LAVA)) {
                event.setAmount(0F);

                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onLivingIncomingDamageDealing(LivingIncomingDamageEvent event) {
            if (!(event.getSource().getEntity() instanceof LivingEntity source) || source.level().isClientSide() || event.getEntity() == source || event.getAmount() <= 0F)
                return;

            if (!event.getEntity().isOnFire())
                return;

            var bonus = 0D;
            var baseDamage = event.getAmount();
            var entries = RelicStacks.of(source, ModItems.FLAME_PENDANT.value(), "fire")
                    .filter(entry -> TargetingUtils.canHarm(source, event.getEntity(), entry.ability()));

            for (var entry : entries)
                entry.addExperience("burning_hit", 1D);

            for (var entry : entries.withRank("burning_damage")) {
                var value = Math.max(0D, entry.stackedStat("burning_damage_bonus"));

                if (value <= 0D)
                    continue;

                bonus += value;

                entry.addMetric("burning_bonus_damage", baseDamage * value);
            }

            if (bonus <= 0D)
                return;

            event.setAmount((float) (baseDamage * (1D + bonus)));
        }
    }
}
