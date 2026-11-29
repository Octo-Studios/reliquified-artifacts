package it.hurts.shatterbyte.reliquified_artifacts.items.feet;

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
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStacking;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStackingType;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.utils.MathUtils;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import top.theillusivec4.curios.api.SlotContext;

public class KittySlippersItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("feline_aura")
                                .rankModifier(1, "crouch_speed")
                                .rankModifier(3, "soft_landing")
                                .stat(AbilityStatTemplate.builder("radius")
                                        .stacking(StatStackingType.BEST)
                                        .initialValue(8D, 16D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 32.016D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("crouch_speed_bonus")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("crouch_speed").isEnabled())
                                                .build())
                                        .initialValue(0.15D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.00048D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("fall_damage_reduction")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("soft_landing").isEnabled())
                                                .build())
                                        .initialValue(0.35D, 0.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.0005D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("crouch_movement_time")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("crouch_speed", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("fall_damage_reduced")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("soft_landing", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .ability(AbilityTemplate.builder("nine_lives")
                                .rankModifier(5, "evasion")
                                .stat(AbilityStatTemplate.builder("survival_chance")
                                        .stacking(StatStackingType.BEST)
                                        .initialValue(0.025D, 0.1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50005D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("evasion_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.BEST)
                                                .condition(ability -> ability.getRankModifierData("evasion").isEnabled())
                                                .build())
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("survival_trigger").build())
                                        .source(ExperienceSourceTemplate.builder("evasion_miss")
                                                .rankModifierVisibilityState("evasion", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("survival_triggers")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("evasion_misses")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("evasion", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.VILLAGE, LootEntries.PLAINS)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player) || player.level().isClientSide())
            return;

        var aura = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("feline_aura");

        if (aura.canPlayerUse(player) && player.tickCount % 10 == 0) {
            var radii = aura.getStatData("radius").getStacking().entries();

            if (!radii.isEmpty() && radii.getFirst().stack() == stack && radii.getFirst().value() > 0D)
                applyFelineAura(player, radii.getFirst().value());
        }

        if (aura.canPlayerUse(player) && aura.getRankModifierData("crouch_speed").isEnabled()) {
            var bonus = Math.max(0D, aura.getStatData("crouch_speed_bonus").getStackedValue());

            if (bonus > 0D)
                EntityUtils.resetAttribute(slotContext, stack, Attributes.SNEAKING_SPEED, (float) (bonus * 0.3D), AttributeModifier.Operation.ADD_VALUE);
            else
                EntityUtils.removeAttribute(slotContext, stack, Attributes.SNEAKING_SPEED, AttributeModifier.Operation.ADD_VALUE);

            if (player.tickCount % 20 == 0 && player.isShiftKeyDown() && player.getKnownMovement().multiply(1D, 0D, 1D).length() > 1.0E-4D)
                aura.getStatisticData().getMetricData("crouch_movement_time").addValue(1D);
        } else {
            EntityUtils.removeAttribute(slotContext, stack, Attributes.SNEAKING_SPEED, AttributeModifier.Operation.ADD_VALUE);
        }

        var nineLives = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("nine_lives");

        if (!nineLives.canPlayerUse(player)) {
            setDodgeReady(stack, false);
            return;
        }

        if (!nineLives.getRankModifierData("evasion").isEnabled())
            setDodgeReady(stack, false);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);

        if (stack.getItem() == newStack.getItem() || !(slotContext.entity() instanceof Player player) || player.level().isClientSide())
            return;

        setDodgeReady(stack, false);
        EntityUtils.removeAttribute(slotContext, stack, Attributes.SNEAKING_SPEED, AttributeModifier.Operation.ADD_VALUE);
    }

    private boolean isDodgeReady(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.KITTY_SLIPPERS_DODGE_READY.get(), false);
    }

    private void setDodgeReady(ItemStack stack, boolean value) {
        stack.set(RADataComponent.KITTY_SLIPPERS_DODGE_READY.get(), value);
    }

    private static void applyFelineAura(Player player, double radius) {
        var level = player.level();
        var maxDistanceSq = radius * radius;

        for (var creeper : level.getEntitiesOfClass(Creeper.class, player.getBoundingBox().inflate(radius), entity -> entity.isAlive())) {
            if (creeper.distanceToSqr(player) > maxDistanceSq)
                continue;

            makeMobAvoidPlayer(creeper, player);
            creeper.setSwellDir(-1);
        }

        for (var phantom : level.getEntitiesOfClass(Phantom.class, player.getBoundingBox().inflate(radius), entity -> entity.isAlive())) {
            if (phantom.distanceToSqr(player) > maxDistanceSq)
                continue;

            makeMobAvoidPlayer(phantom, player);
        }
    }

    public static boolean shouldSuppressCreeperExplosion(Creeper creeper) {
        if (creeper == null || !creeper.isAlive() || creeper.level().isClientSide())
            return false;

        var level = creeper.level();

        for (var player : level.players()) {
            if (!player.isAlive() || player.isSpectator())
                continue;

            var radius = RelicStacks.lookup(player, ModItems.KITTY_SLIPPERS.value(), "feline_aura").stacking("radius").total().orElse(0D);

            if (radius > 0D && creeper.distanceToSqr(player) <= radius * radius)
                return true;
        }

        return false;
    }

    private static void makeMobAvoidPlayer(Mob mob, Player player) {
        if (mob.getTarget() == player)
            mob.setTarget(null);

        var awayPos = mob instanceof PathfinderMob pathfinderMob
                ? DefaultRandomPos.getPosAway(pathfinderMob, 16, 7, player.position())
                : null;

        if (awayPos == null) {
            var awayDirection = mob.position().subtract(player.position());

            if (awayDirection.lengthSqr() > 1.0E-6D)
                awayPos = mob.position().add(awayDirection.normalize().scale(8D));
        }

        if (awayPos != null)
            mob.getNavigation().moveTo(awayPos.x, awayPos.y, awayPos.z, 1.25D);

        var direction = mob.position().subtract(player.position());

        if (direction.lengthSqr() > 1.0E-6D) {
            var push = direction.normalize().scale(0.18D);

            mob.setDeltaMovement(mob.getDeltaMovement().add(push.x, mob.onGround() ? 0.1D : 0D, push.z));
        }
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getAmount() <= 0F)
                return;

            var originalAmount = event.getAmount();
            var ready = RelicStacks.forStat(player, ModItems.KITTY_SLIPPERS.value(), "nine_lives", "evasion_chance")
                    .filter(entry -> ((KittySlippersItem) entry.relic()).isDodgeReady(entry.stack()));
            var dodge = StatStacking.fromParticipants(ready, "evasion_chance");

            for (var entry : ready)
                ((KittySlippersItem) entry.relic()).setDodgeReady(entry.stack(), false);

            if (!dodge.entries().isEmpty() && player.getRandom().nextDouble() < dodge.total().orElse(0D)) {
                var dodgeEntry = dodge.entries().getFirst().source();

                event.setAmount(0F);
                event.setCanceled(true);

                dodgeEntry.addExperience("evasion_miss", 1D);
                dodgeEntry.addMetric("evasion_misses", 1D);

                return;
            }

            if (!event.getSource().is(DamageTypes.FALL))
                return;

            var fall = RelicStacks.lookup(player, ModItems.KITTY_SLIPPERS.value(), "feline_aura").stacking("fall_damage_reduction");
            var reduction = Math.clamp(fall.total().orElse(0D), 0D, 1D);

            if (reduction > 0D) {
                var newAmount = (float) (originalAmount * (1D - reduction));

                event.setAmount(newAmount);

                fall.entries().getFirst().source().addMetric("fall_damage_reduced", originalAmount - newAmount);
            }
        }

        @SubscribeEvent
        public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
            var entity = event.getEntity();

            if (!(entity instanceof Player player) || entity.level().isClientSide() || event.getNewDamage() <= 0F)
                return;

            var lethalThreshold = entity.getHealth() + entity.getAbsorptionAmount();

            if (event.getNewDamage() < lethalThreshold)
                return;

            var survival = RelicStacks.lookup(player, ModItems.KITTY_SLIPPERS.value(), "nine_lives").stacking("survival_chance");

            if (survival.entries().isEmpty() || entity.getRandom().nextDouble() >= survival.total().orElse(0D))
                return;

            var survived = survival.entries().getFirst().source();
            var originalDamage = event.getNewDamage();
            var safeDamage = Math.max(0F, lethalThreshold - 1F);
            var newDamage = Math.min(originalDamage, safeDamage);
            var canceledDamage = Math.max(0F, originalDamage - newDamage);

            event.setNewDamage(newDamage);

            if (canceledDamage > 0F)
                survived.addExperience("survival_trigger", canceledDamage);

            survived.addMetric("survival_triggers", 1D);
        }

        @SubscribeEvent
        public static void onLivingDamagePost(LivingDamageEvent.Post event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getNewDamage() <= 0F)
                return;

            for (var stack : EntityUtils.findEquippedCurios(player, ModItems.KITTY_SLIPPERS.value())) {
                if (!(stack.getItem() instanceof KittySlippersItem relic))
                    continue;

                var ability = relic.getRelicData(player, stack).getAbilitiesData().getAbilityData("nine_lives");

                if (!ability.canPlayerUse(player) || !ability.getRankModifierData("evasion").isEnabled()) {
                    relic.setDodgeReady(stack, false);
                    continue;
                }

                relic.setDodgeReady(stack, true);
            }
        }
    }
}