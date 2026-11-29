package it.hurts.shatterbyte.reliquified_artifacts.items.hands;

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
import it.hurts.sskirillss.relics.utils.EntityUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.utils.MathUtils;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import top.theillusivec4.curios.api.SlotContext;

import java.util.LinkedHashMap;

public class VampiricGloveItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("vampire")
                                .rankModifier(1, "streak")
                                .rankModifier(3, "execution_heal")
                                .rankModifier(5, "overheal_absorption")
                                .stat(AbilityStatTemplate.builder("lifesteal")
                                        .stacking(StatStackingType.ADDITIVE)
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.99988D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("streak_heal_bonus")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("streak").isEnabled())
                                                .build())
                                        .initialValue(0.01D, 0.025D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.07496D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("streak_window")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("streak").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 4.995D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("max_streak_bonuses")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("streak").isEnabled())
                                                .build())
                                        .rounding(Math::round)
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 4.995D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("kill_heal")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("execution_heal").isEnabled())
                                                .build())
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("overheal_absorption_cap")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("overheal_absorption").isEnabled())
                                                .build())
                                        .initialValue(2D, 6D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 20.007D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("healing_done").build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("healing_done")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("absorption_gained")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value / 2D, 2)))
                                                .rankModifierVisibilityState("overheal_absorption", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.SWAMP)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player) || player.level().isClientSide())
            return;

        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("vampire");

        if (!ability.canPlayerUse(player)) {
            clearState(stack);
            removeAbsorptionCap(slotContext, stack);
            return;
        }

        if (!ability.getRankModifierData("overheal_absorption").isEnabled()) {
            removeAbsorptionCap(slotContext, stack);
            return;
        }

        var cap = Math.max(0D, ability.getStatData("overheal_absorption_cap").getStackedValue());

        if (cap <= 0D)
            removeAbsorptionCap(slotContext, stack);
        else
            setAbsorptionCap(slotContext, stack, cap);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);

        if (!(slotContext.entity() instanceof Player player) || stack.getItem() == newStack.getItem())
            return;

        clearState(stack);
        removeAbsorptionCap(slotContext, stack);

        if (player.level().isClientSide())
            return;

        if (!EntityUtils.findEquippedCurios(player, ModItems.VAMPIRIC_GLOVE.value()).isEmpty())
            return;

        if (player.getAbsorptionAmount() > 0F)
            player.setAbsorptionAmount(0F);
    }

    private int getStreakCount(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(RADataComponent.VAMPIRIC_GLOVE_STREAK_COUNT.get(), 0));
    }

    private void setStreakCount(ItemStack stack, int value) {
        stack.set(RADataComponent.VAMPIRIC_GLOVE_STREAK_COUNT.get(), Math.max(0, value));
    }

    private long getLastAttackTick(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.VAMPIRIC_GLOVE_LAST_ATTACK_TICK.get(), -1L);
    }

    private void setLastAttackTick(ItemStack stack, long value) {
        stack.set(RADataComponent.VAMPIRIC_GLOVE_LAST_ATTACK_TICK.get(), Math.max(-1L, value));
    }

    private void clearState(ItemStack stack) {
        setStreakCount(stack, 0);
        setLastAttackTick(stack, -1L);
    }

    private void setAbsorptionCap(SlotContext slotContext, ItemStack stack, double cap) {
        var player = slotContext.entity();

        if (player.getAttribute(Attributes.MAX_ABSORPTION) != null)
            EntityUtils.resetAttribute(slotContext, stack, Attributes.MAX_ABSORPTION, (float) Math.max(0D, cap), AttributeModifier.Operation.ADD_VALUE);
    }

    private void removeAbsorptionCap(SlotContext slotContext, ItemStack stack) {
        var player = slotContext.entity();

        if (player.getAttribute(Attributes.MAX_ABSORPTION) != null)
            EntityUtils.removeAttribute(slotContext, stack, Attributes.MAX_ABSORPTION, AttributeModifier.Operation.ADD_VALUE);
    }

    private static long secondsToTicks(double seconds) {
        return Math.max(0L, Math.round(Math.max(0D, seconds) * 20D));
    }

    private record HealResult(double healedHealth, double gainedAbsorption) {
    }

    private static HealResult healWithOverflow(Player player, double amount, double absorptionCap) {
        if (amount <= 0D)
            return new HealResult(0D, 0D);

        var healthBefore = player.getHealth();
        var absorptionBefore = Math.max(0D, player.getAbsorptionAmount());

        if (absorptionCap <= 0D || player.getAttribute(Attributes.MAX_ABSORPTION) == null) {
            player.heal((float) amount);

            return new HealResult(
                    Math.max(0D, player.getHealth() - healthBefore),
                    Math.max(0D, player.getAbsorptionAmount() - absorptionBefore)
            );
        }

        var health = player.getHealth();
        var maxHealth = player.getMaxHealth();
        var missing = Math.max(0D, maxHealth - health);
        var directHeal = Math.min(amount, missing);

        if (directHeal > 0D)
            player.heal((float) directHeal);

        var overflow = amount - directHeal;

        if (overflow > 0D) {
            var currentAbsorption = Math.max(0D, player.getAbsorptionAmount());

            if (currentAbsorption < absorptionCap)
                player.setAbsorptionAmount((float) Math.min(absorptionCap, currentAbsorption + overflow));
        }

        return new HealResult(
                Math.max(0D, player.getHealth() - healthBefore),
                Math.max(0D, player.getAbsorptionAmount() - absorptionBefore)
        );
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingDamagePost(LivingDamageEvent.Post event) {
            if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player || player.level().isClientSide() || event.getEntity() == player || event.getNewDamage() <= 0F)
                return;

            var gameTime = player.level().getGameTime();
            var killed = !event.getEntity().isAlive() || event.getEntity().getHealth() <= 0F;
            var totalHealing = 0D;
            var caps = RelicStacks.lookup(player, ModItems.VAMPIRIC_GLOVE.value(), "vampire").stacking("overheal_absorption_cap");
            var totalOverhealCap = caps.total().orElse(0D);
            var healingEntries = new LinkedHashMap<RelicStacks.Entry, Double>();

            for (var stack : EntityUtils.findEquippedCurios(player, ModItems.VAMPIRIC_GLOVE.value())) {
                if (!(stack.getItem() instanceof VampiricGloveItem relic))
                    continue;

                var ability = relic.getRelicData(player, stack).getAbilitiesData().getAbilityData("vampire");

                if (!ability.canPlayerUse(player)) {
                    relic.clearState(stack);
                    continue;
                }

                var streak = 0;

                if (ability.getRankModifierData("streak").isEnabled()) {
                    var windowTicks = secondsToTicks(ability.getStatData("streak_window").getValue());
                    var maxStacks = Math.max(0, (int) MathUtils.round(ability.getStatData("max_streak_bonuses").getValue(), 0));

                    if (maxStacks > 0) {
                        var lastTick = relic.getLastAttackTick(stack);
                        var previousStreak = relic.getStreakCount(stack);

                        streak = lastTick >= 0L && gameTime - lastTick <= windowTicks ? Math.min(maxStacks, previousStreak + 1) : 0;
                    }

                    relic.setStreakCount(stack, streak);
                    relic.setLastAttackTick(stack, gameTime);
                } else {
                    relic.clearState(stack);
                }

                var healingPercent = Math.max(0D, ability.getStatData("lifesteal").getStackedValue());

                if (ability.getRankModifierData("streak").isEnabled() && streak > 0) {
                    var streakBonus = Math.max(0D, ability.getStatData("streak_heal_bonus").getStackedValue());

                    healingPercent += streakBonus * streak;
                }

                var healing = Math.max(0D, event.getNewDamage()) * healingPercent;

                if (killed && ability.getRankModifierData("execution_heal").isEnabled()) {
                    var killHeal = Math.max(0D, Math.min(1D, ability.getStatData("kill_heal").getStackedValue()));

                    healing += player.getMaxHealth() * killHeal;
                }

                if (healing <= 0D)
                    continue;

                totalHealing += healing;

                healingEntries.put(new RelicStacks.Entry(player, stack, relic, ability), healing);
            }

            if (totalHealing <= 0D)
                return;

            var result = healWithOverflow(player, totalHealing, totalOverhealCap);
            var healedHealth = Math.max(0D, result.healedHealth());
            var gainedAbsorption = Math.max(0D, result.gainedAbsorption());

            if (gainedAbsorption > 0D && totalOverhealCap > 0D) {
                for (var entry : caps.entries())
                    entry.source().addMetric("absorption_gained", gainedAbsorption * entry.contribution() / totalOverhealCap);
            }

            for (var contribution : healingEntries.entrySet()) {
                var share = contribution.getValue() / totalHealing;

                if (healedHealth > 0D) {
                    contribution.getKey().addExperience("healing_done", healedHealth * share);
                    contribution.getKey().addMetric("healing_done", healedHealth * share);
                }

            }
        }
    }
}

