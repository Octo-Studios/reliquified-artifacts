package it.hurts.shatterbyte.reliquified_artifacts.items.hat;

import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import artifacts.registry.ModAttributes;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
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
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import it.hurts.sskirillss.relics.utils.MathUtils;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import top.theillusivec4.curios.api.SlotContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DrinkingHatItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("drinking")
                                .rankModifier(1, "breathing")
                                .rankModifier(3, "nutrition")
                                .rankModifier(5, "healing")
                                .stat(AbilityStatTemplate.builder("speed")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.MULTIPLICATIVE)
                                                .group(ReliquifiedArtifacts.MODID, "drinking", "speed")
                                                .build())
                                        .initialValue(0.25D, 0.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 2.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("hunger")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .group(ReliquifiedArtifacts.MODID, "drinking", "hunger")
                                                .condition(ability -> ability.getRankModifierData("nutrition").isEnabled())
                                                .build())
                                        .rounding(Math::round)
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.0035D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("health")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .group(ReliquifiedArtifacts.MODID, "drinking", "health")
                                                .condition(ability -> ability.getRankModifierData("healing").isEnabled())
                                                .build())
                                        .initialValue(2.5D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 19.9975D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("air")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .group(ReliquifiedArtifacts.MODID, "drinking", "air")
                                                .condition(ability -> ability.getRankModifierData("breathing").isEnabled())
                                                .build())
                                        .rounding(Math::round)
                                        .initialValue(25D, 75D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 250.0875D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("consume").build())
                                        .source(ExperienceSourceTemplate.builder("breathing")
                                                .rankModifierVisibilityState("breathing", VisibilityState.OBFUSCATED)
                                                .build())
                                        .source(ExperienceSourceTemplate.builder("nutrition")
                                                .rankModifierVisibilityState("nutrition", VisibilityState.OBFUSCATED)
                                                .build())
                                        .source(ExperienceSourceTemplate.builder("healing")
                                                .rankModifierVisibilityState("healing", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("consumed_items")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("consumed_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("air_restored")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("breathing", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("hunger_restored")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("nutrition", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("health_restored")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 1)))
                                                .rankModifierVisibilityState("healing", VisibilityState.OBFUSCATED)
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
        var entity = slotContext.entity();

        if (entity.level().isClientSide())
            return;

        var ability = getRelicData(entity, stack).getAbilitiesData().getAbilityData("drinking");
        var speed = (float) ability.getStatData("speed").getStackedValue();

        if (speed > 0F)
            EntityUtils.resetAttribute(slotContext, stack, ModAttributes.DRINKING_SPEED, speed, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        else
            EntityUtils.removeAttribute(slotContext, stack, ModAttributes.DRINKING_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        if (slotContext.entity().level().isClientSide() || newStack.getItem() == stack.getItem())
            return;

        EntityUtils.removeAttribute(slotContext, stack, ModAttributes.DRINKING_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @EventBusSubscriber
    public static class HatEvents {
        private static final Map<UUID, Long> DRINK_START_TICKS = new HashMap<>();

        private static RelicStacks getEquippedDrinkingHats(Player player) {
            return RelicStacks.lookup(player, stack -> stack.getItem() instanceof DrinkingHatItem, "drinking").active(ability -> true);
        }

        @SubscribeEvent
        public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getItem().getUseAnimation() != UseAnim.DRINK)
                return;

            if (getEquippedDrinkingHats(player).isEmpty())
                return;

            DRINK_START_TICKS.put(player.getUUID(), player.level().getGameTime());
        }

        @SubscribeEvent
        public static void onUseItemStop(LivingEntityUseItemEvent.Stop event) {
            if (event.getEntity() instanceof Player player)
                DRINK_START_TICKS.remove(player.getUUID());
        }

        @SubscribeEvent
        public static void onUseItem(LivingEntityUseItemEvent.Finish event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            var startTick = DRINK_START_TICKS.remove(player.getUUID());

            if (startTick == null && event.getItem().getUseAnimation() != UseAnim.DRINK)
                return;

            for (var entry : getEquippedDrinkingHats(player))
                applyDrinking(player, entry, startTick);
        }

        private static void applyDrinking(Player player, RelicStacks.Entry entry, Long startTick) {
            var ability = entry.ability();
            var relicData = entry.relicData();

            ability.getStatisticData().getMetricData("consumed_items").addValue(1D);
            relicData.getLevelingData().addExperience("drinking", "consume", 1D);

            if (startTick != null) {
                var durationSeconds = Math.max(0D, (player.level().getGameTime() - startTick) / 20D);

                if (durationSeconds > 0D)
                    ability.getStatisticData().getMetricData("consumed_duration").addValue(durationSeconds);
            }

            if (ability.getRankModifierData("breathing").isEnabled()) {
                var air = Math.max(0, (int) MathUtils.round(ability.getStatData("air").getStackedValue(), 0));

                if (air > 0) {
                    var beforeAir = player.getAirSupply();
                    var beforeBubbles = getAirBubbleCount(beforeAir, player.getMaxAirSupply());

                    player.setAirSupply(Math.min(player.getMaxAirSupply(), beforeAir + air));

                    var afterBubbles = getAirBubbleCount(player.getAirSupply(), player.getMaxAirSupply());
                    var restoredBubbles = Math.max(0, afterBubbles - beforeBubbles);

                    if (restoredBubbles > 0) {
                        ability.getStatisticData().getMetricData("air_restored").addValue(restoredBubbles);
                        relicData.getLevelingData().addExperience("drinking", "breathing", restoredBubbles);
                    }
                }
            }

            if (ability.getRankModifierData("nutrition").isEnabled()) {
                var hunger = Math.max(0, (int) MathUtils.round(ability.getStatData("hunger").getStackedValue(), 0));

                if (hunger > 0) {
                    var beforeFood = player.getFoodData().getFoodLevel();

                    player.getFoodData().eat(hunger, 0F);

                    var restoredHunger = Math.max(0, player.getFoodData().getFoodLevel() - beforeFood);

                    if (restoredHunger > 0) {
                        ability.getStatisticData().getMetricData("hunger_restored").addValue(restoredHunger);
                        relicData.getLevelingData().addExperience("drinking", "nutrition", restoredHunger);
                    }
                }
            }

            if (ability.getRankModifierData("healing").isEnabled()) {
                var heal = (float) Math.max(0D, ability.getStatData("health").getStackedValue());

                if (heal > 0F) {
                    var beforeHealth = player.getHealth();

                    player.heal(heal);

                    var restoredHealth = Math.max(0F, player.getHealth() - beforeHealth);

                    if (restoredHealth > 0F) {
                        ability.getStatisticData().getMetricData("health_restored").addValue(restoredHealth);
                        relicData.getLevelingData().addExperience("drinking", "healing", restoredHealth);
                    }
                }
            }
        }

        private static int getAirBubbleCount(int airSupply, int maxAirSupply) {
            if (maxAirSupply <= 0)
                return 0;

            var airPerBubble = Math.max(1, maxAirSupply / 10);

            return Math.max(0, airSupply / airPerBubble);
        }
    }
}

