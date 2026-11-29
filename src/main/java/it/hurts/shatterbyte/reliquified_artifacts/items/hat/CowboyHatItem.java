package it.hurts.shatterbyte.reliquified_artifacts.items.hat;

import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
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
import it.hurts.sskirillss.relics.utils.EntityUtils;
import it.hurts.sskirillss.relics.utils.MathUtils;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import top.theillusivec4.curios.api.SlotContext;


public class CowboyHatItem extends RAWearableRelicItem {
    private static final int NO_MOUNT = -1;

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("riding")
                                .rankModifier(1, "taming")
                                .rankModifier(3, "reach")
                                .rankModifier(5, "mounted_absorption")
                                .stat(AbilityStatTemplate.builder("amount")
                                        .stacking(StatStackingType.MULTIPLICATIVE)
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 2D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("reach")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.MULTIPLICATIVE)
                                                .condition(ability -> ability.getRankModifierData("reach").isEnabled())
                                                .build())
                                        .initialValue(0.15D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 5D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("absorption")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("mounted_absorption").isEnabled())
                                                .build())
                                        .rounding(Math::round)
                                        .initialValue(2D, 6D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 20D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("mounted_distance").build())
                                        .source(ExperienceSourceTemplate.builder("tamed_mount")
                                                .rankModifierVisibilityState("taming", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("mounted_distance")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("tamed_mounts")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("taming", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("absorbed_damage")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("mounted_absorption", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.SAVANNA, LootEntries.VILLAGE)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player) || player.level().isClientSide())
            return;

        var relicData = this.getRelicData(player, stack);
        var ability = relicData.getAbilitiesData().getAbilityData("riding");

        if (!ability.canPlayerUse(player)) {
            clearMountBuff(slotContext, stack);
            removeRiderReachBuff(slotContext, stack);
            removeRiderAbsorptionBonus(slotContext, stack);
            return;
        }

        if (!(player.getVehicle() instanceof LivingEntity mounted)) {
            clearMountBuff(slotContext, stack);
            removeRiderReachBuff(slotContext, stack);
            removeRiderAbsorptionBonus(slotContext, stack);
            return;
        }

        var mountedChanged = syncMountedEntity(slotContext, stack, mounted);

        trackMountedDistance(slotContext, stack, mounted, mountedChanged);

        var amount = Math.max(0F, (float) ability.getStatData("amount").getStackedValue());

        if (amount > 0F) {
            applyMountedBuff(slotContext, stack, mounted, amount);
        } else {
            removeMountedBuff(slotContext, stack, mounted);
        }

        if (!ability.getRankModifierData("reach").isEnabled()) {
            removeRiderReachBuff(slotContext, stack);
        } else {
            var reach = Math.max(0F, (float) ability.getStatData("reach").getStackedValue());

            if (reach > 0F)
                applyRiderReachBuff(slotContext, stack, reach);
            else
                removeRiderReachBuff(slotContext, stack);
        }

        if (!ability.getRankModifierData("mounted_absorption").isEnabled()) {
            removeRiderAbsorptionBonus(slotContext, stack);
            return;
        }

        var absorption = (int) ability.getStatData("absorption").getStackedValue();

        if (absorption > 0)
            applyRiderAbsorptionBonus(slotContext, stack, absorption, mountedChanged);
        else
            removeRiderAbsorptionBonus(slotContext, stack);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player) || player.level().isClientSide() || stack.getItem() == newStack.getItem())
            return;

        clearMountBuff(slotContext, stack);
        removeRiderReachBuff(slotContext, stack);
        removeRiderAbsorptionBonus(slotContext, stack);
    }

    private void trackMountedDistance(SlotContext slotContext, ItemStack stack, LivingEntity mounted, boolean mountedChanged) {
        var player = (Player) slotContext.entity();

        if (mountedChanged)
            return;

        var distance = Math.sqrt(mounted.distanceToSqr(mounted.xOld, mounted.yOld, mounted.zOld));

        if (distance <= 1.0E-4D)
            return;

        var relicData = this.getRelicData(player, stack);
        var ability = relicData.getAbilitiesData().getAbilityData("riding");

        ability.getStatisticData().getMetricData("mounted_distance").addValue(distance);

        var remainder = getRidingDistanceRemainder(stack) + distance;
        var experience = (int) Math.floor(remainder / 10D);

        if (experience > 0) {
            relicData.getLevelingData().addExperience("riding", "mounted_distance", experience);
            remainder -= experience * 10D;
        }

        setRidingDistanceRemainder(stack, remainder);
    }

    private boolean syncMountedEntity(SlotContext slotContext, ItemStack stack, LivingEntity mounted) {
        var lastMountId = getLastMountId(stack);

        if (lastMountId == mounted.getId())
            return false;

        removeMountBuffById(slotContext, stack, lastMountId);
        setLastMountId(stack, mounted.getId());
        return true;
    }

    private void clearMountBuff(SlotContext slotContext, ItemStack stack) {
        removeMountBuffById(slotContext, stack, getLastMountId(stack));
        setLastMountId(stack, NO_MOUNT);
    }

    private void removeMountBuffById(SlotContext slotContext, ItemStack stack, int entityId) {
        var player = (Player) slotContext.entity();

        if (entityId == NO_MOUNT)
            return;

        if (player.level().getEntity(entityId) instanceof LivingEntity mounted)
            removeMountedBuff(slotContext, stack, mounted);
    }

    private void applyMountedBuff(SlotContext slotContext, ItemStack stack, LivingEntity mounted, float amount) {
        resetMountedMaxHealthKeepingRatio(slotContext, mounted, stack, amount);
        resetLivingAttribute(slotContext, mounted, stack, Attributes.MOVEMENT_SPEED, amount);
        resetLivingAttribute(slotContext, mounted, stack, Attributes.JUMP_STRENGTH, amount);
        resetLivingAttribute(slotContext, mounted, stack, Attributes.ATTACK_DAMAGE, amount);
        resetLivingAttribute(slotContext, mounted, stack, Attributes.ATTACK_KNOCKBACK, amount);
        resetLivingAttribute(slotContext, mounted, stack, Attributes.FLYING_SPEED, amount);
        resetLivingAttribute(slotContext, mounted, stack, Attributes.ARMOR, amount);
        resetLivingAttribute(slotContext, mounted, stack, Attributes.ARMOR_TOUGHNESS, amount);
        resetLivingAttribute(slotContext, mounted, stack, Attributes.KNOCKBACK_RESISTANCE, amount);
    }

    private void removeMountedBuff(SlotContext slotContext, ItemStack stack, LivingEntity mounted) {
        removeMountedMaxHealthKeepingRatio(slotContext, mounted, stack);
        removeLivingAttribute(slotContext, mounted, stack, Attributes.MOVEMENT_SPEED);
        removeLivingAttribute(slotContext, mounted, stack, Attributes.JUMP_STRENGTH);
        removeLivingAttribute(slotContext, mounted, stack, Attributes.ATTACK_DAMAGE);
        removeLivingAttribute(slotContext, mounted, stack, Attributes.ATTACK_KNOCKBACK);
        removeLivingAttribute(slotContext, mounted, stack, Attributes.FLYING_SPEED);
        removeLivingAttribute(slotContext, mounted, stack, Attributes.ARMOR);
        removeLivingAttribute(slotContext, mounted, stack, Attributes.ARMOR_TOUGHNESS);
        removeLivingAttribute(slotContext, mounted, stack, Attributes.KNOCKBACK_RESISTANCE);
    }

    private void resetMountedMaxHealthKeepingRatio(SlotContext slotContext, LivingEntity mounted, ItemStack stack, float amount) {
        var oldMaxHealth = Math.max(1.0E-4F, mounted.getMaxHealth());
        var healthRatio = Math.max(0D, Math.min(1D, mounted.getHealth() / oldMaxHealth));

        resetLivingAttribute(slotContext, mounted, stack, Attributes.MAX_HEALTH, amount);

        var newMaxHealth = mounted.getMaxHealth();

        if (newMaxHealth <= 0F)
            return;

        mounted.setHealth((float) Math.max(0F, Math.min(newMaxHealth, newMaxHealth * healthRatio)));
    }

    private void removeMountedMaxHealthKeepingRatio(SlotContext slotContext, LivingEntity mounted, ItemStack stack) {
        var oldMaxHealth = Math.max(1.0E-4F, mounted.getMaxHealth());
        var healthRatio = Math.max(0D, Math.min(1D, mounted.getHealth() / oldMaxHealth));

        removeLivingAttribute(slotContext, mounted, stack, Attributes.MAX_HEALTH);

        var newMaxHealth = mounted.getMaxHealth();

        if (newMaxHealth <= 0F)
            return;

        mounted.setHealth((float) Math.max(0F, Math.min(newMaxHealth, newMaxHealth * healthRatio)));
    }

    private void applyRiderReachBuff(SlotContext slotContext, ItemStack stack, float amount) {
        var player = (Player) slotContext.entity();

        resetLivingAttribute(slotContext, player, stack, Attributes.ENTITY_INTERACTION_RANGE, amount);
        resetLivingAttribute(slotContext, player, stack, Attributes.BLOCK_INTERACTION_RANGE, amount);
    }

    private void removeRiderReachBuff(SlotContext slotContext, ItemStack stack) {
        var player = (Player) slotContext.entity();

        removeLivingAttribute(slotContext, player, stack, Attributes.ENTITY_INTERACTION_RANGE);
        removeLivingAttribute(slotContext, player, stack, Attributes.BLOCK_INTERACTION_RANGE);
    }

    private void applyRiderAbsorptionBonus(SlotContext slotContext, ItemStack stack, double bonus, boolean grantOnMount) {
        var player = (Player) slotContext.entity();

        var remaining = getRiderAbsorptionRemaining(stack);

        if (remaining > bonus) {
            player.setAbsorptionAmount((float) Math.max(0D, player.getAbsorptionAmount() - (remaining - bonus)));

            setRiderAbsorptionRemaining(stack, bonus);
        }

        setRiderMaxAbsorption(slotContext, stack, bonus);

        if (grantOnMount) {
            var previous = player.getAbsorptionAmount();

            player.setAbsorptionAmount((float) (previous + bonus));

            setRiderAbsorptionRemaining(stack, getRiderAbsorptionRemaining(stack) + player.getAbsorptionAmount() - previous);
        }
    }

    private void removeRiderAbsorptionBonus(SlotContext slotContext, ItemStack stack) {
        var player = (Player) slotContext.entity();

        var remaining = getRiderAbsorptionRemaining(stack);
        var current = Math.max(0D, player.getAbsorptionAmount());

        removeRiderMaxAbsorption(slotContext, stack);

        if (remaining > 0D)
            player.setAbsorptionAmount((float) Math.max(0D, current - remaining));

        setRiderAbsorptionRemaining(stack, 0D);
    }

    private void setRiderMaxAbsorption(SlotContext slotContext, ItemStack stack, double value) {
        var player = (Player) slotContext.entity();

        if (player.getAttribute(Attributes.MAX_ABSORPTION) != null)
            EntityUtils.resetAttribute(slotContext, stack, Attributes.MAX_ABSORPTION, (float) Math.max(0D, value), AttributeModifier.Operation.ADD_VALUE);
    }

    private void removeRiderMaxAbsorption(SlotContext slotContext, ItemStack stack) {
        var player = (Player) slotContext.entity();

        if (player.getAttribute(Attributes.MAX_ABSORPTION) != null)
            EntityUtils.removeAttribute(slotContext, stack, Attributes.MAX_ABSORPTION, AttributeModifier.Operation.ADD_VALUE);
    }

    private void resetLivingAttribute(SlotContext slotContext, LivingEntity entity, ItemStack stack, Holder<Attribute> attribute, float amount) {
        if (entity.getAttribute(attribute) != null)
            EntityUtils.resetAttribute(entity, attribute, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, EntityUtils.getAttributeId(slotContext, stack, attribute.value()));
    }

    private void removeLivingAttribute(SlotContext slotContext, LivingEntity entity, ItemStack stack, Holder<Attribute> attribute) {
        if (entity.getAttribute(attribute) != null)
            EntityUtils.removeAttribute(entity, attribute, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, EntityUtils.getAttributeId(slotContext, stack, attribute.value()));
    }

    private int getLastMountId(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.COWBOY_HAT_LAST_MOUNT_ID.get(), NO_MOUNT);
    }

    private void setLastMountId(ItemStack stack, int id) {
        stack.set(RADataComponent.COWBOY_HAT_LAST_MOUNT_ID.get(), id);
    }

    private double getRiderAbsorptionRemaining(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.COWBOY_HAT_ABSORPTION_REMAINING.get(), 0D);
    }

    private void setRiderAbsorptionRemaining(ItemStack stack, double value) {
        stack.set(RADataComponent.COWBOY_HAT_ABSORPTION_REMAINING.get(), Math.max(0D, value));
    }

    private double getRidingDistanceRemainder(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.COWBOY_HAT_RIDING_DISTANCE_REMAINDER.get(), 0D);
    }

    private void setRidingDistanceRemainder(ItemStack stack, double value) {
        stack.set(RADataComponent.COWBOY_HAT_RIDING_DISTANCE_REMAINDER.get(), Math.max(0D, value));
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingDamagePost(LivingDamageEvent.Post event) {
            var absorbed = event.getReduction(DamageContainer.Reduction.ABSORPTION);

            if (absorbed <= 0F || !(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            var hats = RelicStacks.forStat(player, ModItems.COWBOY_HAT.value(), "riding", "absorption");
            var spent = Math.min(absorbed, hats.sum(entry -> ((CowboyHatItem) entry.relic()).getRiderAbsorptionRemaining(entry.stack())) - player.getAbsorptionAmount());

            for (var entry : hats) {
                if (spent <= 0D)
                    break;

                var hat = (CowboyHatItem) entry.relic();
                var remaining = hat.getRiderAbsorptionRemaining(entry.stack());
                var consumed = Math.min(remaining, spent);

                if (consumed > 0D) {
                    hat.setRiderAbsorptionRemaining(entry.stack(), remaining - consumed);

                    entry.addMetric("absorbed_damage", consumed);

                    spent -= consumed;
                }
            }
        }

        @SubscribeEvent
        public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
            tryInstantTame(event.getEntity(), event.getTarget());
        }

        @SubscribeEvent
        public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
            tryInstantTame(event.getEntity(), event.getTarget());
        }

        private static void tryInstantTame(Player player, Entity target) {
            if (player.level().isClientSide() || !(target instanceof AbstractHorse horse) || horse.isTamed())
                return;

            var entries = RelicStacks.of(player, ModItems.COWBOY_HAT.value(), "riding").withRank("taming");

            if (entries.isEmpty())
                return;

            horse.tameWithName(player);

            if (!horse.isTamed())
                return;

            var source = entries.getController();

            source.addMetric("tamed_mounts", 1D);
            source.addExperience("tamed_mount", 1D);
        }
    }
}

