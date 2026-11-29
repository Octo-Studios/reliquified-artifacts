package it.hurts.shatterbyte.reliquified_artifacts.items.charm;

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
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStacking;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStackingType;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import top.theillusivec4.curios.api.SlotContext;

public class ObsidianSkullItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("lava")
                                .rankModifier(1, "lava_launch")
                                .rankModifier(3, "heat_surge")
                                .rankModifier(5, "obsidian_skin")
                                .stat(AbilityStatTemplate.builder("duration")
                                        .stacking(StatStackingType.ADDITIVE)
                                        .initialValue(5D, 15D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 59.9925D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("low_reserve_speed_bonus")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("heat_surge").isEnabled()
                                                        && isHeatSurgeActive(ability.getAbilitiesData().getRelicData().getStack()))
                                                .build())
                                        .initialValue(0.15D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.99988D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("damage_reduction")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("obsidian_skin").isEnabled()
                                                        && getLavaTicks(ability.getAbilitiesData().getRelicData().getStack()) > 0)
                                                .build())
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.74963D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("lava_second").build())
                                        .source(ExperienceSourceTemplate.builder("safe_fall")
                                                .rankModifierVisibilityState("lava_launch", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("lava_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("safe_falls")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("lava_launch", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("heat_surge_procs")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("heat_surge", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("damage_reduced")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("obsidian_skin", VisibilityState.OBFUSCATED)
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
        if (!(slotContext.entity() instanceof Player player) || player.level().isClientSide())
            return;

        var lookup = RelicStacks.lookup(player, this, "lava");
        var copies = lookup.forStat("duration");

        if (!copies.isController(stack)) {
            if (!copies.contains(stack) && isHeatSurgeActive(stack))
                setHeatSurgeActive(stack, false);

            return;
        }

        var durations = StatStacking.fromParticipants(copies, "duration");
        var consumed = false;

        for (var duration : durations.entries()) {
            var entry = duration.source();
            var source = entry.stack();
            var capacity = (int) Math.round(duration.contribution() * 20D);
            var remaining = Math.min(capacity, source.getOrDefault(RADataComponent.OBSIDIAN_SKULL_LAVA_TICKS.get(), capacity));
            var protecting = player.isInLava() && remaining > 0 && !consumed;
            var surge = protecting && entry.rank("heat_surge") && remaining <= Math.max(1, capacity / 4);

            if (surge && !isHeatSurgeActive(source))
                entry.addMetric("heat_surge_procs", 1D);

            setHeatSurgeActive(source, surge);

            if (protecting) {
                consumed = true;
                remaining--;
                player.clearFire();

                if (player.tickCount % 20 == 0) {
                    entry.addExperience("lava_second", 1D);
                    entry.addMetric("lava_duration", 1D);
                }
            } else if (!player.isInLava() && remaining < capacity)
                remaining++;

            setLavaTicks(source, remaining);
        }
    }

    private static int getLavaTicks(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(RADataComponent.OBSIDIAN_SKULL_LAVA_TICKS.get(), 0));
    }

    private void setLavaTicks(ItemStack stack, int ticks) {
        stack.set(RADataComponent.OBSIDIAN_SKULL_LAVA_TICKS.get(), Math.max(0, ticks));
    }

    private static boolean isHeatSurgeActive(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.OBSIDIAN_SKULL_HEAT_SURGE_ACTIVE.get(), false);
    }

    private void setHeatSurgeActive(ItemStack stack, boolean active) {
        stack.set(RADataComponent.OBSIDIAN_SKULL_HEAT_SURGE_ACTIVE.get(), active);
    }

    public static double getHeatSurgeLavaSpeedBonus(Player player) {
        if (player == null || !player.isInLava())
            return 0D;

        return RelicStacks.lookup(player, ModItems.OBSIDIAN_SKULL.value(), "lava").stacking("low_reserve_speed_bonus").total().orElse(0D);
    }

    private static boolean isLandingInLava(Player player) {
        if (player.isInLava())
            return true;

        var level = player.level();
        var box = player.getBoundingBox();
        var y = Mth.floor(box.minY - 0.05D);
        var minX = Mth.floor(box.minX + 1.0E-4D);
        var maxX = Mth.floor(box.maxX - 1.0E-4D);
        var minZ = Mth.floor(box.minZ + 1.0E-4D);
        var maxZ = Mth.floor(box.maxZ - 1.0E-4D);

        for (var x = minX; x <= maxX; x++) {
            for (var z = minZ; z <= maxZ; z++) {
                if (level.getFluidState(new BlockPos(x, y, z)).is(FluidTags.LAVA))
                    return true;
            }
        }

        var feetPos = player.blockPosition();

        return level.getFluidState(feetPos).is(FluidTags.LAVA) || level.getFluidState(feetPos.below()).is(FluidTags.LAVA);
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || !player.isInLava())
                return;

            var lookup = RelicStacks.lookup(player, ModItems.OBSIDIAN_SKULL.value(), "lava");
            var entries = lookup.forStat("duration").filter(entry -> getLavaTicks(entry.stack()) > 0);

            if (entries.isEmpty())
                return;

            if (event.getSource().is(DamageTypes.LAVA) || event.getSource().is(DamageTypes.IN_FIRE) || event.getSource().is(DamageTypes.ON_FIRE)) {
                event.setCanceled(true);

                return;
            }

            var resistance = lookup.stacking("damage_reduction");

            if (resistance.entries().isEmpty())
                return;

            var baseDamage = event.getAmount();
            var reducedDamage = (float) Math.max(0D, baseDamage * (1D - Math.clamp(resistance.total().orElseThrow(), 0D, 1D)));
            var blockedDamage = Math.max(0F, baseDamage - reducedDamage);

            event.setAmount(reducedDamage);

            if (blockedDamage > 0F)
                resistance.entries().getFirst().source().addMetric("damage_reduced", blockedDamage);
        }

        @SubscribeEvent
        public static void onLivingFall(LivingFallEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getDistance() <= 0F)
                return;

            if (!isLandingInLava(player))
                return;

            var source = RelicStacks.lookup(player, ModItems.OBSIDIAN_SKULL.value(), "lava").stacking("duration").entries().stream()
                    .map(StatStacking.Entry::source).filter(entry -> entry.rank("lava_launch") && getLavaTicks(entry.stack()) > 0)
                    .findFirst().orElse(null);

            if (source == null)
                return;

            event.setCanceled(true);

            source.addExperience("safe_fall", 1D);
            source.addMetric("safe_falls", 1D);
        }
    }
}

