package it.hurts.shatterbyte.reliquified_artifacts.items.hat;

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
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import top.theillusivec4.curios.api.SlotContext;

public class VillagerHatItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("trade_surge")
                                .rankModifier(3, "preserve")
                                .rankModifier(5, "multicast")
                                .stat(AbilityStatTemplate.builder("discount")
                                        .stacking(StatStackingType.SEQUENTIAL)
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.74963D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("multicast")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("multicast").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.0035D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("preserve_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.SEQUENTIAL)
                                                .condition(ability -> ability.getRankModifierData("preserve").isEnabled())
                                                .build())
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("trade").build())
                                        .source(ExperienceSourceTemplate.builder("multicast_bonus")
                                                .rankModifierVisibilityState("multicast", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("trades_done")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("trades_preserved")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("preserve", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("multicast_bonus_results")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("multicast", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .ability(AbilityTemplate.builder("golem_guard")
                                .requiredLevel(5)
                                .rankModifier(1, "protection")
                                .stat(AbilityStatTemplate.builder("damage_reduction_per_golem")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("protection").isEnabled())
                                                .build())
                                        .initialValue(0.05D, 0.15D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.24975D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("radius")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("protection").isEnabled())
                                                .build())
                                        .initialValue(5D, 10D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 50.005D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("max_damage_reduction")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("protection").isEnabled())
                                                .build())
                                        .initialValue(0.15D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.74963D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("protection_trigger")
                                                .rankModifierVisibilityState("protection", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("golem_damage_reduced")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("protection", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.VILLAGE)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player) || player.level().isClientSide())
            return;

        if (!this.getRelicData(player, stack).getAbilitiesData().getAbilityData("golem_guard").canPlayerUse(player))
            return;

        if (player.tickCount % 20 != 0)
            return;

        for (var golem : player.level().getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(24D), golem -> golem.getTarget() == player))
            golem.setTarget(null);
    }

    public static void onTradePreserved(Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof VillagerHatItem relic) || player.level().isClientSide())
            return;

        var ability = relic.getRelicData(player, stack).getAbilitiesData().getAbilityData("trade_surge");

        if (!ability.canPlayerUse(player) || !ability.getRankModifierData("preserve").isEnabled())
            return;

        ability.getStatisticData().getMetricData("trades_preserved").addValue(1D);
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
            if (!(event.getEntity() instanceof IronGolem golem) || golem.level().isClientSide() || !(event.getNewAboutToBeSetTarget() instanceof Player player))
                return;

            if (RelicStacks.of(player, ModItems.VILLAGER_HAT.value(), "golem_guard").isEmpty())
                return;

            event.setNewAboutToBeSetTarget(null);
        }

        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            var lookup = RelicStacks.lookup(player, ModItems.VILLAGER_HAT.value(), "golem_guard");

            if (lookup.active(ability -> true).isEmpty())
                return;

            var best = lookup.forStat("damage_reduction_per_golem").best(entry -> entry.stat("damage_reduction_per_golem"));

            if (best != null) {
                var radius = lookup.stacking("radius").total().orElse(0D);
                var limit = lookup.stacking("max_damage_reduction").total().orElse(0D);
                var golems = player.level().getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(radius), IronGolem::isAlive).size();
                var previous = event.getAmount();
                var reduced = (float) (previous * (1D - Math.min(1D, Math.min(limit, best.value() * golems))));
                var prevented = previous - reduced;

                if (prevented > 0F) {
                    event.setAmount(reduced);

                    best.entry().addMetric("golem_damage_reduced", prevented);
                    best.entry().addExperience("protection_trigger", 1D);
                }
            }

            if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == player)
                return;

            for (var golem : player.level().getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(32D), golem -> golem.isAlive() && golem != attacker))
                golem.setTarget(attacker);
        }

        @SubscribeEvent
        public static void onTradeWithVillager(TradeWithVillagerEvent event) {
            var player = event.getEntity();

            if (player == null || player.level().isClientSide())
                return;

            var entries = RelicStacks.of(player, ModItems.VILLAGER_HAT.value(), "trade_surge");

            for (var entry : entries) {
                entry.addMetric("trades_done", 1D);
                entry.addExperience("trade", 1D);
            }

            var result = event.getMerchantOffer().getResult();

            if (result.isEmpty())
                return;

            for (var entry : entries.withRank("multicast")) {
                var multicast = Math.max(0, (int) MathUtils.round(entry.stat("multicast"), 0));

                if (multicast <= 0)
                    continue;

                var casts = MathUtils.multicast(player.getRandom(), 0.5D, multicast);

                if (casts <= 0)
                    continue;

                for (var i = 0; i < casts; i++) {
                    var bonus = result.copy();

                    if (!player.addItem(bonus))
                        player.drop(bonus, false);
                }

                entry.addMetric("multicast_bonus_results", casts);
                entry.addExperience("multicast_bonus", casts);
            }
        }
    }
}

