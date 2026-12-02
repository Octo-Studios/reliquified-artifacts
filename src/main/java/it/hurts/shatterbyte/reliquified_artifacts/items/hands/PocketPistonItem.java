package it.hurts.shatterbyte.reliquified_artifacts.items.hands;

import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.handlers.KnockbackHelper;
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
import it.hurts.sskirillss.relics.init.RelicsMobEffects;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import top.theillusivec4.curios.api.SlotContext;

public class PocketPistonItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("piston")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "repulse")
                                .rankModifier(3, "distance_power")
                                .rankModifier(5, "long_reach_stun")
                                .stat(AbilityStatTemplate.builder("range_bonus")
                                        .stacking(StatStackingType.MULTIPLICATIVE)
                                        .initialValue(0.25D, 0.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 2.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("empty_hand_knockback")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("repulse").isEnabled())
                                                .build())
                                        .initialValue(0.25D, 0.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 2.50025D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("distance_bonus_per_block")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("distance_power").isEnabled())
                                                .build())
                                        .initialValue(0.01D, 0.025D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.09999D)
                                        .formatValue(value -> MathUtils.round(value * 100D, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("stun_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("long_reach_stun").isEnabled())
                                                .build())
                                        .initialValue(1D, 2D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 5.003D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("extended_hit").build())
                                        .source(ExperienceSourceTemplate.builder("extended_break").build())
                                        .source(ExperienceSourceTemplate.builder("extended_place").build())
                                        .source(ExperienceSourceTemplate.builder("long_reach_stun_hit")
                                                .rankModifierVisibilityState("long_reach_stun", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("extended_breaks")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("extended_damage_dealt")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("extended_places")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("distance_power_bonus_damage")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("distance_power", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("stunned_targets")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("long_reach_stun", VisibilityState.OBFUSCATED)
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

        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("piston");

        if (!ability.canPlayerUse(player)) {
            removeRangeBonuses(slotContext, stack);
            return;
        }

        var rangeBonus = Math.max(0D, ability.getStatData("range_bonus").getStackedValue());

        if (rangeBonus <= 0D)
            removeRangeBonuses(slotContext, stack);
        else
            applyRangeBonuses(slotContext, stack, rangeBonus);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);

        if (!(slotContext.entity() instanceof Player player) || stack.getItem() == newStack.getItem())
            return;

        removeRangeBonuses(slotContext, stack);
    }

    private void applyRangeBonuses(SlotContext slotContext, ItemStack stack, double amount) {
        var player = slotContext.entity();

        if (player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE) != null)
            EntityUtils.resetAttribute(slotContext, stack, Attributes.ENTITY_INTERACTION_RANGE, (float) amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        if (player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE) != null)
            EntityUtils.resetAttribute(slotContext, stack, Attributes.BLOCK_INTERACTION_RANGE, (float) amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private void removeRangeBonuses(SlotContext slotContext, ItemStack stack) {
        var player = slotContext.entity();

        if (player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE) != null)
            EntityUtils.removeAttribute(slotContext, stack, Attributes.ENTITY_INTERACTION_RANGE, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        if (player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE) != null)
            EntityUtils.removeAttribute(slotContext, stack, Attributes.BLOCK_INTERACTION_RANGE, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static double distanceToBlock(Player player, BlockPos pos) {
        return player.getEyePosition().distanceTo(pos.getCenter());
    }

    private static RelicStacks.Entry extendedReachSource(Player player, double range, double distance) {
        var stacking = RelicStacks.lookup(player, ModItems.POCKET_PISTON.value(), "piston").stacking("range_bonus");
        var reach = range / (1D + stacking.total().orElse(0D));

        if (distance <= reach + 1.0E-3D)
            return null;

        for (var entry : stacking.entries()) {
            reach *= 1D + entry.contribution();

            if (distance <= reach + 1.0E-3D)
                return entry.source();
        }

        return null;
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamageDealing(LivingIncomingDamageEvent event) {
            if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player || player.level().isClientSide() || event.getEntity() == player || event.getAmount() <= 0F)
                return;

            var target = event.getEntity();
            var lookup = RelicStacks.lookup(player, ModItems.POCKET_PISTON.value(), "piston");

            if (lookup.active(ability -> TargetingUtils.canHarm(player, target, ability)).isEmpty())
                return;

            var distance = player.distanceTo(target);
            var distanceStacking = lookup.stacking("distance_bonus_per_block");
            var distanceBonusPerBlock = distanceStacking.total().orElse(0D);
            var emptyHandKnockback = player.getMainHandItem().isEmpty() ? lookup.stacking("empty_hand_knockback").total().orElse(0D) : 0D;
            var stun = lookup.stacking("stun_duration");
            var stunTicks = (int) Math.round(stun.total().orElse(0D) * 20D);

            if (distanceBonusPerBlock > 0D) {
                var baseDamage = event.getAmount();

                event.setAmount((float) (baseDamage * (1D + distanceBonusPerBlock * distance)));

                for (var entry : distanceStacking.entries()) {
                    var local = entry.contribution();

                    if (local > 0D)
                        entry.source().addMetric("distance_power_bonus_damage", baseDamage * local * distance);
                }
            }

            if (emptyHandKnockback > 0D)
                KnockbackHelper.apply(target, emptyHandKnockback, new Vec3(player.getX() - target.getX(), player.getY() - target.getY(), player.getZ() - target.getZ()));

            if (stunTicks <= 0 || player.getAttackStrengthScale(0.5F) < 1F)
                return;

            var maxRange = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);

            if (maxRange > 0D && distance >= maxRange * 0.9D && target.addEffect(new MobEffectInstance(RelicsMobEffects.STUN, stunTicks, 0, false, true))) {
                var source = stun.entries().getFirst().source();

                source.addExperience("long_reach_stun_hit", 1D);
                source.addMetric("stunned_targets", 1D);
            }
        }

        @SubscribeEvent
        public static void onLivingDamagePost(LivingDamageEvent.Post event) {
            if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player || player.level().isClientSide() || event.getEntity() == player || event.getNewDamage() <= 0F)
                return;

            var currentRange = player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
            var distance = player.distanceTo(event.getEntity());

            var source = extendedReachSource(player, currentRange, distance);

            if (source == null)
                return;

            if (!TargetingUtils.canHarm(player, event.getEntity(), source.ability()))
                return;

            source.addExperience("extended_hit", 1D);
            source.addMetric("extended_damage_dealt", event.getNewDamage());
        }

        @SubscribeEvent
        public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
            var player = event.getEntity();

            if (player.level().isClientSide() || event.getNewSpeed() <= 0F)
                return;

            var pos = event.getPosition().orElse(null);

            if (pos == null)
                return;

            var distance = distanceToBlock(player, pos);
            var bonusPerBlock = RelicStacks.lookup(player, ModItems.POCKET_PISTON.value(), "piston").stacking("distance_bonus_per_block").total().orElse(0D);

            if (bonusPerBlock > 0D)
                event.setNewSpeed((float) Math.max(0D, event.getNewSpeed() * (1D + bonusPerBlock * distance)));
        }

        @SubscribeEvent
        public static void onBlockBreak(BlockEvent.BreakEvent event) {
            var player = event.getPlayer();

            if (player.level().isClientSide() || event.isCanceled())
                return;

            var currentRange = player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
            var distance = distanceToBlock(player, event.getPos());

            var source = extendedReachSource(player, currentRange, distance);

            if (source == null)
                return;

            source.addExperience("extended_break", 1D);
            source.addMetric("extended_breaks", 1D);
        }

        @SubscribeEvent
        public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
            if (event.isCanceled() || !(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            var currentRange = player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
            var distance = distanceToBlock(player, event.getPos());

            var source = extendedReachSource(player, currentRange, distance);

            if (source == null)
                return;

            source.addExperience("extended_place", 1D);
            source.addMetric("extended_places", 1D);
        }
    }
}

