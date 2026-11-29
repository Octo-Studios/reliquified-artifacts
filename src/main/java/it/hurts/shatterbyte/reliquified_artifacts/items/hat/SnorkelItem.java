package it.hurts.shatterbyte.reliquified_artifacts.items.hat;

import it.hurts.sskirillss.relics.utils.RelicStacks;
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
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import top.theillusivec4.curios.api.SlotContext;


public class SnorkelItem extends RAWearableRelicItem {

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("snorkeling")
                                .rankModifier(1, "vision")
                                .rankModifier(3, "reserve")
                                .rankModifier(5, "resistance")
                                .stat(AbilityStatTemplate.builder("water_depth")
                                        .stacking(StatStackingType.BEST)
                                        .rounding(Math::round)
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 15.0015D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("reserve_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("reserve").isEnabled())
                                                .build())
                                        .initialValue(5D, 10D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 60.015D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("drowning_resistance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("resistance").isEnabled())
                                                .build())
                                        .initialValue(0.05D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("air_spent").build())
                                        .source(ExperienceSourceTemplate.builder("reserve_unique")
                                                .rankModifierVisibilityState("reserve", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("safe_underwater_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("reserve_breathing_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("reserve", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("drowning_damage_reduced")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("resistance", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.AQUATIC)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        var entity = slotContext.entity();

        if (!(entity instanceof Player player) || player.level().isClientSide())
            return;

        var lookup = RelicStacks.lookup(player, this, "snorkeling");
        var depth = lookup.forStat("water_depth").best(entry -> entry.stat("water_depth"));

        if (depth == null)
            return;

        var underwater = player.isEyeInFluid(FluidTags.WATER);
        var safe = isSafeBreathingHeight(player, (int) depth.value());

        if (safe && isReserveTriggered(stack))
            setReserveTriggered(stack, false);

        if (depth.entry().stack() == stack) {
            if (underwater) {
                if (safe) {
                    player.setAirSupply(Math.min(player.getAirSupply() + 4, player.getMaxAirSupply()));

                    if (player.tickCount % 20 == 0)
                        depth.entry().addMetric("safe_underwater_duration", 1D);
                }

                var air = player.getAirSupply();
                var previous = stack.getOrDefault(RADataComponent.COUNT, air);
                var spent = getAirBubbleCount(previous, player.getMaxAirSupply()) - getAirBubbleCount(air, player.getMaxAirSupply());

                if (spent > 0)
                    depth.entry().addExperience("air_spent", spent);

                stack.set(RADataComponent.COUNT, air);
            } else {
                stack.remove(RADataComponent.COUNT);
            }
        } else {
            stack.remove(RADataComponent.COUNT);
        }

        if (safe || isReserveTriggered(stack))
            return;

        var reserve = lookup.forStat("reserve_duration").best(entry -> entry.stat("reserve_duration"));

        if (reserve == null || reserve.entry().stack() != stack)
            return;

        var duration = (int) Math.round(reserve.value() * 20D);
        var previous = player.getEffect(MobEffects.WATER_BREATHING);
        var previousDuration = previous == null ? 0 : previous.getDuration();

        if (duration > 0 && player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, duration, 0, false, false))) {
            var gained = player.getEffect(MobEffects.WATER_BREATHING).getDuration() - previousDuration;

            if (gained > 0)
                reserve.entry().addMetric("reserve_breathing_duration", gained / 20D);

            if (previous == null)
                reserve.entry().addExperience("reserve_unique", 1D);
        }

        for (var entry : lookup.forStat("reserve_duration"))
            setReserveTriggered(entry.stack(), true);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);

        if (stack.getItem() != newStack.getItem())
            stack.remove(RADataComponent.COUNT);
    }

    private boolean isSafeBreathingHeight(Player player, int maxWaterDepth) {
        if (!player.isEyeInFluid(FluidTags.WATER))
            return true;

        var level = player.level();
        var eyePos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());

        for (var depth = 1; depth <= maxWaterDepth + 1; depth++) {
            var pos = eyePos.above(depth);
            var blockState = level.getBlockState(pos);

            if (blockState.isAir())
                return true;

            if (!blockState.is(Blocks.WATER))
                return false;
        }

        return false;
    }

    private static int getAirBubbleCount(int airSupply, int maxAirSupply) {
        if (maxAirSupply <= 0)
            return 0;

        var airPerBubble = Math.max(1, maxAirSupply / 10);

        return Math.max(0, airSupply / airPerBubble);
    }

    private boolean isReserveTriggered(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.SNORKEL_RESERVE_TRIGGERED.get(), false);
    }

    private void setReserveTriggered(ItemStack stack, boolean triggered) {
        stack.set(RADataComponent.SNORKEL_RESERVE_TRIGGERED.get(), triggered);
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || !event.getSource().is(DamageTypes.DROWN))
                return;

            var best = RelicStacks.of(player, ModItems.SNORKEL.value(), "snorkeling").withRank("resistance").best(entry -> Math.max(0D, Math.min(1D, entry.stat("drowning_resistance"))));

            if (best == null)
                return;

            var incomingDamage = event.getAmount();
            var reducedDamage = (float) Math.max(0D, incomingDamage * (1D - best.value()));

            event.setAmount(reducedDamage);

            var preventedDamage = Math.max(0F, incomingDamage - reducedDamage);

            if (preventedDamage > 0F)
                best.entry().addMetric("drowning_damage_reduced", preventedDamage);
        }
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID, value = Dist.CLIENT)
    public static class ClientEvents {
        @SubscribeEvent
        public static void onRenderFog(ViewportEvent.RenderFog event) {
            if (event.getType() != FogType.WATER || !(event.getCamera().getEntity() instanceof Player player))
                return;

            if (RelicStacks.of(player, ModItems.SNORKEL.value(), "snorkeling").withRank("vision").isEmpty())
                return;

            event.setNearPlaneDistance(-8F);
            event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), 512F));
            event.setCanceled(true);
        }
    }
}
