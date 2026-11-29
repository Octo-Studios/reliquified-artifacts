package it.hurts.shatterbyte.reliquified_artifacts.items.bracelet;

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
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import top.theillusivec4.curios.api.SlotContext;

public class OnionRingItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("hunger_mining")
                                .rankModifier(1, "food_rush")
                                .rankModifier(3, "sustenance")
                                .rankModifier(5, "perfect_focus")
                                .stat(AbilityStatTemplate.builder("speed_per_hunger")
                                        .stacking(StatStackingType.ADDITIVE)
                                        .initialValue(0.01D, 0.05D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.10005D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("food_boost")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("food_rush").isEnabled()
                                                        && getFoodBoostTicks(ability.getAbilitiesData().getRelicData().getStack()) > 0)
                                                .build())
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.99988D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("food_boost_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("food_rush").isEnabled())
                                                .build())
                                        .initialValue(3D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("hunger_restore_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("sustenance").isEnabled())
                                                .build())
                                        .initialValue(0.05D, 0.1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50005D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("mined_block").build())
                                        .source(ExperienceSourceTemplate.builder("sustenance_hunger")
                                                .rankModifierVisibilityState("sustenance", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("mined_blocks")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("sustenance_hunger_restored")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("sustenance", VisibilityState.OBFUSCATED)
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

        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("hunger_mining");

        if (!ability.canPlayerUse(player)) {
            setFoodBoostTicks(stack, 0);
            return;
        }

        var ticks = getFoodBoostTicks(stack);

        if (ticks > 0)
            setFoodBoostTicks(stack, ticks - 1);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);

        if (stack.getItem() == newStack.getItem())
            return;

        setFoodBoostTicks(stack, 0);
    }

    private static int getFoodBoostTicks(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(RADataComponent.ONION_RING_FOOD_BOOST_TICKS.get(), 0));
    }

    private void setFoodBoostTicks(ItemStack stack, int ticks) {
        stack.set(RADataComponent.ONION_RING_FOOD_BOOST_TICKS.get(), Math.max(0, ticks));
    }

    private static int secondsToTicks(double seconds) {
        return Math.max(0, (int) Math.round(Math.max(0D, seconds) * 20D));
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
            var player = event.getEntity();

            if (event.getNewSpeed() <= 0F)
                return;

            var hunger = Math.max(0, player.getFoodData().getFoodLevel());
            var lookup = RelicStacks.lookup(player, ModItems.ONION_RING.value(), "hunger_mining");
            var speedPerHunger = lookup.stacking("speed_per_hunger").total().orElse(0D);
            var foodRushBonus = lookup.stacking("food_boost").total().orElse(0D);
            var instantBreak = hunger >= 20 && !lookup.active(ability -> ability.getRankModifierData("perfect_focus").isEnabled()).isEmpty();

            var multiplier = 1D + speedPerHunger * hunger + foodRushBonus;

            if (multiplier > 1D)
                event.setNewSpeed((float) Math.max(0D, event.getNewSpeed() * multiplier));

            if (!instantBreak)
                return;

            var pos = event.getPosition().orElse(null);

            if (pos == null)
                return;

            if (event.getState().getDestroySpeed(player.level(), pos) < 0F)
                return;

            event.setNewSpeed(Float.MAX_VALUE);
        }

        @SubscribeEvent
        public static void onUseItemFinish(LivingEntityUseItemEvent.Finish event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            if (event.getItem().getUseAnimation() != UseAnim.EAT)
                return;

            for (var entry : RelicStacks.forStat(player, ModItems.ONION_RING.value(), "hunger_mining", "food_boost_duration")) {
                var ticks = secondsToTicks(entry.stat("food_boost_duration"));

                if (ticks > 0)
                    ((OnionRingItem) entry.relic()).setFoodBoostTicks(entry.stack(), Math.max(getFoodBoostTicks(entry.stack()), ticks));
            }
        }

        @SubscribeEvent
        public static void onBlockBreak(BlockEvent.BreakEvent event) {
            var player = event.getPlayer();

            if (player.level().isClientSide() || event.isCanceled())
                return;

            var instantBreakBlock = event.getState().getDestroySpeed(player.level(), event.getPos()) <= 0F;
            var lookup = RelicStacks.lookup(player, ModItems.ONION_RING.value(), "hunger_mining");
            var entries = lookup.active(ability -> true);

            if (!instantBreakBlock && !entries.isEmpty()) {
                var focus = entries.withRank("perfect_focus");
                var source = focus.getController();

                if (source == null || player.getFoodData().getFoodLevel() < 20) {
                    var hunger = player.getFoodData().getFoodLevel();
                    var speeds = lookup.stacking("speed_per_hunger");
                    var boosts = lookup.stacking("food_boost");
                    var best = entries.best(entry -> speeds.contribution(entry.stack()).orElse(0D) * hunger + boosts.contribution(entry.stack()).orElse(0D));

                    source = best == null ? null : best.entry();
                }

                if (source != null) {
                    source.addMetric("mined_blocks", 1D);

                    if (player.getRandom().nextFloat() < 0.1F)
                        source.addExperience("mined_block", 1D);
                }
            }

            for (var entry : entries.withRank("sustenance")) {
                var chance = Math.max(0D, Math.min(1D, entry.stat("hunger_restore_chance")));

                if (chance <= 0D || player.getRandom().nextDouble() > chance)
                    continue;

                var foodData = player.getFoodData();
                var beforeHunger = foodData.getFoodLevel();

                foodData.eat(1, 0F);

                var restored = Math.max(0, foodData.getFoodLevel() - beforeHunger);

                if (restored <= 0)
                    continue;

                entry.addExperience("sustenance_hunger", restored);
                entry.addMetric("sustenance_hunger_restored", restored);
            }
        }
    }
}

