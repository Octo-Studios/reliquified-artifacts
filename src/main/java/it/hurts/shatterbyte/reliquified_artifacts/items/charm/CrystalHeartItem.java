package it.hurts.shatterbyte.reliquified_artifacts.items.charm;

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
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStacking;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStackingType;
import it.hurts.sskirillss.relics.init.RelicsMobEffects;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import top.theillusivec4.curios.api.SlotContext;


public class CrystalHeartItem extends RAWearableRelicItem {


    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("heart")
                                .rankModifier(1, "bastion")
                                .rankModifier(3, "recuperation")
                                .rankModifier(5, "survival")
                                .stat(AbilityStatTemplate.builder("bonus_health")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> getCooldownTicks(ability.getAbilitiesData().getRelicData().getStack()) <= 0)
                                                .build())
                                        .initialValue(2D, 6D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 20.007D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("cooldown")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(60D, 50D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.041D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("full_health_resistance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("bastion").isEnabled()
                                                        && getCooldownTicks(ability.getAbilitiesData().getRelicData().getStack()) <= 0)
                                                .build())
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.64988D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("low_health_heal_bonus")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("recuperation").isEnabled()
                                                        && getCooldownTicks(ability.getAbilitiesData().getRelicData().getStack()) <= 0)
                                                .build())
                                        .initialValue(0.15D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.00048D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("heavy_hit_threshold")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("survival").isEnabled()
                                                        && getCooldownTicks(ability.getAbilitiesData().getRelicData().getStack()) <= 0)
                                                .build())
                                        .initialValue(0.75D, 0.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.24975D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("immortality_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("survival").isEnabled()
                                                        && getCooldownTicks(ability.getAbilitiesData().getRelicData().getStack()) <= 0)
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.0035D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("bonus_health_healed").build())
                                        .source(ExperienceSourceTemplate.builder("immortality_trigger")
                                                .rankModifierVisibilityState("survival", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("immortality_triggers")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("survival", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.CAVE, LootEntries.MINESHAFT)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player) || player.level().isClientSide())
            return;

        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("heart");

        if (!ability.canPlayerUse(player)) {
            removeBonusHealth(slotContext, stack);
            setLastHealth(stack, player.getHealth());
            return;
        }

        var cooldown = getCooldownTicks(stack);

        if (cooldown > 0) {
            setCooldownTicks(stack, cooldown - 1);
            removeBonusHealth(slotContext, stack);
            setLastHealth(stack, player.getHealth());
            return;
        }

        var health = ability.getStatData("bonus_health").getStacking();
        var bonusHealth = health.contribution(stack).orElse(0D);

        applyBonusHealth(slotContext, stack, bonusHealth);

        var currentHealth = player.getHealth();
        var lastHealth = getLastHealth(stack);

        if (lastHealth < 0F)
            lastHealth = currentHealth;

        var baseHealthThreshold = (float) Math.max(0D, player.getMaxHealth() - health.total().orElse(0D));

        if (currentHealth < lastHealth && currentHealth <= baseHealthThreshold + 1.0E-3F) {
            var cooldownTicks = secondsToTicks(ability.getStatData("cooldown").getValue());

            if (cooldownTicks > 0)
                setCooldownTicks(stack, (int) cooldownTicks);

            removeBonusHealth(slotContext, stack);
        }

        setLastHealth(stack, currentHealth);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);

        if (stack.getItem() == newStack.getItem())
            return;

        if (slotContext.entity() instanceof Player player && !player.level().isClientSide())
            removeBonusHealth(slotContext, stack);

        setLastHealth(stack, -1F);
    }

    private static int getCooldownTicks(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(RADataComponent.CRYSTAL_HEART_COOLDOWN_TICKS.get(), 0));
    }

    private void setCooldownTicks(ItemStack stack, int ticks) {
        stack.set(RADataComponent.CRYSTAL_HEART_COOLDOWN_TICKS.get(), Math.max(0, ticks));
    }

    private float getLastHealth(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.CRYSTAL_HEART_LAST_HEALTH.get(), -1D).floatValue();
    }

    private void setLastHealth(ItemStack stack, float health) {
        stack.set(RADataComponent.CRYSTAL_HEART_LAST_HEALTH.get(), (double) health);
    }

    private static void applyBonusHealth(SlotContext slotContext, ItemStack stack, double bonusHealth) {
        var player = slotContext.entity();

        if (player.getAttribute(Attributes.MAX_HEALTH) == null)
            return;

        if (bonusHealth > 0D)
            EntityUtils.resetAttribute(slotContext, stack, Attributes.MAX_HEALTH, (float) bonusHealth, AttributeModifier.Operation.ADD_VALUE);
        else
            EntityUtils.removeAttribute(slotContext, stack, Attributes.MAX_HEALTH, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void removeBonusHealth(SlotContext slotContext, ItemStack stack) {
        var player = slotContext.entity();

        var attribute = player.getAttribute(Attributes.MAX_HEALTH);

        if (attribute == null)
            return;

        EntityUtils.removeAttribute(slotContext, stack, Attributes.MAX_HEALTH, AttributeModifier.Operation.ADD_VALUE);

        var maxHealth = (float) player.getMaxHealth();

        if (player.getHealth() > maxHealth)
            player.setHealth(maxHealth);
    }

    private static long secondsToTicks(double seconds) {
        return Math.max(0L, Math.round(Math.max(0D, seconds) * 20D));
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getAmount() <= 0F)
                return;

            var incomingAmount = event.getAmount();
            var lookup = RelicStacks.lookup(player, ModItems.CRYSTAL_HEART.value(), "heart");

            if (player.getHealth() >= player.getMaxHealth()) {
                var reduction = Math.clamp(lookup.stacking("full_health_resistance").total().orElse(0D), 0D, 1D);

                event.setAmount((float) (incomingAmount * (1D - reduction)));
            }

            var candidates = lookup.forStat("immortality_duration").filter(entry ->
                    incomingAmount >= player.getMaxHealth() * entry.stat("heavy_hit_threshold"));
            var duration = StatStacking.fromParticipants(candidates, "immortality_duration");
            var ticks = (int) secondsToTicks(duration.total().orElse(0D));

            if (ticks > 0 && player.addEffect(new MobEffectInstance(RelicsMobEffects.IMMORTALITY, ticks, 0, false, false))) {
                var source = duration.entries().getFirst().source();

                source.addExperience("immortality_trigger", 1D);
                source.addMetric("immortality_triggers", 1D);
            }
        }

        @SubscribeEvent
        public static void onLivingHeal(LivingHealEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getAmount() <= 0F)
                return;

            var currentHealth = player.getHealth();
            var maxHealth = player.getMaxHealth();
            var incomingHeal = Math.min(event.getAmount(), Math.max(0F, maxHealth - currentHealth));
            var lookup = RelicStacks.lookup(player, ModItems.CRYSTAL_HEART.value(), "heart");
            var health = lookup.stacking("bonus_health");
            var totalHealth = health.total().orElse(0D);

            if (totalHealth <= 0D || incomingHeal <= 0F)
                return;

            var baseHealthThreshold = Math.max(0D, maxHealth - totalHealth);
            var healedInBonusRange = Math.max(0D, currentHealth + incomingHeal - Math.max(currentHealth, baseHealthThreshold));
            var bonusExtraHeal = healedInBonusRange * lookup.stacking("low_health_heal_bonus").total().orElse(0D);

            if (bonusExtraHeal > 0D)
                event.setAmount((float) (event.getAmount() + bonusExtraHeal));

            var healApplied = Math.min(event.getAmount(), Math.max(0F, maxHealth - currentHealth));

            if (healApplied <= 0F)
                return;

            var end = Math.min(maxHealth, currentHealth + healApplied);
            var healedInBonusHealth = Math.max(0D, end - Math.max(currentHealth, baseHealthThreshold));

            if (healedInBonusHealth <= 0D)
                return;

            for (var entry : health.entries()) {
                if (entry.contribution() > 0D)
                    entry.source().addExperience("bonus_health_healed", healedInBonusHealth * entry.contribution() / totalHealth);
            }
        }
    }
}

