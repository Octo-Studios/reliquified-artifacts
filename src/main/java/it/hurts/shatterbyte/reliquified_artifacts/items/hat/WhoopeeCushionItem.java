package it.hurts.shatterbyte.reliquified_artifacts.items.hat;

import it.hurts.sskirillss.relics.utils.RelicStacks;
import artifacts.registry.ModItems;
import artifacts.registry.ModSoundEvents;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.entities.WhoopeeCloudEntity;
import it.hurts.shatterbyte.reliquified_artifacts.handlers.KnockbackHelper;
import it.hurts.shatterbyte.reliquified_artifacts.init.RADataComponent;
import it.hurts.shatterbyte.reliquified_artifacts.init.RAEntities;
import it.hurts.shatterbyte.reliquified_artifacts.items.base.RAWearableRelicItem;
import it.hurts.sskirillss.relics.api.relics.*;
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
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import top.theillusivec4.curios.api.SlotContext;

import java.util.HashSet;
import java.util.UUID;

public class WhoopeeCushionItem extends RAWearableRelicItem {
    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("push")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "retaliation")
                                .rankModifier(3, "toxic_cloud")
                                .rankModifier(5, "paralysis")
                                .stat(AbilityStatTemplate.builder("chance")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(0.1D, 0.35D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.00048D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("distance")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 4.995D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("retaliation_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("retaliation").isEnabled())
                                                .build())
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("paralysis_radius")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("paralysis").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 4.995D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("paralysis_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("paralysis").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 4.995D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("cloud_spawn_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("paralysis").isEnabled())
                                                .build())
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.50025D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("cooldown")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(10D, 7.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.2955D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("activation").build())
                                        .source(ExperienceSourceTemplate.builder("cloud_created")
                                                .rankModifierVisibilityState("toxic_cloud", VisibilityState.OBFUSCATED)
                                                .build())
                                        .source(ExperienceSourceTemplate.builder("paralyzed_target")
                                                .rankModifierVisibilityState("paralysis", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("triggers")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("targets_hit")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("clouds_created")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("toxic_cloud", VisibilityState.OBFUSCATED)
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

        if (getCooldownTicks(stack) > 0)
            addCooldownTicks(stack, -1);

        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("push");

        if (!ability.canPlayerUse(player)) {
            stack.set(RADataComponent.TOGGLED, false);
            return;
        }

        var crouching = player.isCrouching();
        var wasCrouching = stack.getOrDefault(RADataComponent.TOGGLED, false);

        if (crouching && !wasCrouching && getCooldownTicks(stack) <= 0) {
            var chance = Math.max(0D, Math.min(1D, ability.getStatData("chance").getValue()));

            if (chance > 0D && player.getRandom().nextDouble() <= chance)
                activateAbility(player, stack);
        }

        stack.set(RADataComponent.TOGGLED, crouching);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);

        if (stack.getItem() == newStack.getItem())
            return;

        stack.set(RADataComponent.TOGGLED, false);
    }

    public boolean activateFromCloudSynergy(Player player, ItemStack stack) {
        if (player.level().isClientSide())
            return false;

        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("push");

        if (!ability.canPlayerUse(player))
            return false;

        return activateAbility(player, stack);
    }

    private boolean activateAbility(Player player, ItemStack stack) {
        var relicData = this.getRelicData(player, stack);
        var ability = relicData.getAbilitiesData().getAbilityData("push");

        if (!ability.canPlayerUse(player) || getCooldownTicks(stack) > 0)
            return false;

        var distance = Math.max(0D, ability.getStatData("distance").getValue());

        if (distance <= 0D)
            return false;

        var level = player.level();
        var affectedTargets = new HashSet<UUID>();
        var cloudsCreated = 0;
        var paralyzedTargets = 0;

        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSoundEvents.FART, SoundSource.PLAYERS, 1F,
                0.9F + player.getRandom().nextFloat() * 0.2F);

        var maxDistanceSq = distance * distance;
        var strength = Math.max(0.2D, distance * 0.35D);

        for (var target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(distance), entity -> entity.isAlive() && entity != player)) {
            if (target.distanceToSqr(player) > maxDistanceSq || !TargetingUtils.canHarm(player, target, ability))
                continue;

            KnockbackHelper.apply(target, strength, new Vec3(player.getX() - target.getX(), player.getY() - target.getY(), player.getZ() - target.getZ()));
            affectedTargets.add(target.getUUID());

            if (target instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }

        if (ability.getRankModifierData("toxic_cloud").isEnabled()) {
            var spawnCloud = true;

            if (ability.getRankModifierData("paralysis").isEnabled()) {
                var cloudChance = Math.max(0D, Math.min(1D, ability.getStatData("cloud_spawn_chance").getValue()));
                spawnCloud = player.getRandom().nextDouble() <= cloudChance;
            }

            if (spawnCloud) {
                spawnToxicCloud(player, stack, Math.max(1.5F, (float) Math.min(6D, distance * 0.75D)));
                cloudsCreated = 1;
            }
        }

        if (ability.getRankModifierData("paralysis").isEnabled()) {
            var radius = Math.max(0D, ability.getStatData("paralysis_radius").getValue());
            var durationTicks = secondsToTicks(ability.getStatData("paralysis_duration").getValue());

            if (radius > 0D && durationTicks > 0) {
                var maxRadiusSq = radius * radius;

                for (var target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), entity -> entity.isAlive() && entity != player)) {
                    if (target.distanceToSqr(player) > maxRadiusSq || !TargetingUtils.canHarm(player, target, ability))
                        continue;

                    if (target.addEffect(new MobEffectInstance(RelicsMobEffects.PARALYSIS, durationTicks, 0, false, true)))
                        paralyzedTargets++;

                    affectedTargets.add(target.getUUID());

                    if (target instanceof Mob mob) {
                        mob.setTarget(null);
                        mob.getNavigation().stop();
                    }
                }
            }
        }

        relicData.getLevelingData().addExperience("push", "activation", 1D);
        ability.getStatisticData().getMetricData("triggers").addValue(1D);

        if (!affectedTargets.isEmpty())
            ability.getStatisticData().getMetricData("targets_hit").addValue(affectedTargets.size());

        if (cloudsCreated > 0) {
            relicData.getLevelingData().addExperience("push", "cloud_created", cloudsCreated);
            ability.getStatisticData().getMetricData("clouds_created").addValue(cloudsCreated);
        }

        if (paralyzedTargets > 0)
            relicData.getLevelingData().addExperience("push", "paralyzed_target", paralyzedTargets);

        var cooldownTicks = Math.max(0, (int) Math.round(Math.max(0D, ability.getStatData("cooldown").getValue()) * 20D));

        if (cooldownTicks > 0)
            setCooldownTicks(stack, cooldownTicks);

        return true;
    }

    private static void spawnToxicCloud(Player player, ItemStack stack, float radius) {
        var level = player.level();
        var cloud = new WhoopeeCloudEntity(RAEntities.WHOOPEE_CLOUD.get(), level);

        cloud.setPos(player.getX(), player.getY(), player.getZ());
        cloud.configure(player, Math.max(0.5F, radius), 120);
        cloud.setFlawless(((IRelicItem) stack.getItem()).getRelicData(player, stack).isFlawless());

        level.addFreshEntity(cloud);
    }

    private static int secondsToTicks(double seconds) {
        return Math.max(0, (int) Math.round(Math.max(0D, seconds) * 20D));
    }

    private int getCooldownTicks(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(RADataComponent.WHOOPEE_CUSHION_COOLDOWN_TICKS.get(), 0));
    }

    private void setCooldownTicks(ItemStack stack, int ticks) {
        stack.set(RADataComponent.WHOOPEE_CUSHION_COOLDOWN_TICKS.get(), Math.max(0, ticks));
    }

    private void addCooldownTicks(ItemStack stack, int ticks) {
        setCooldownTicks(stack, getCooldownTicks(stack) + ticks);
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onLivingDamagePost(LivingDamageEvent.Post event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || event.getNewDamage() <= 0F)
                return;

            for (var entry : RelicStacks.of(player, ModItems.WHOOPEE_CUSHION.value(), "push").withRank("retaliation")) {
                var relic = (WhoopeeCushionItem) entry.relic();

                if (relic.getCooldownTicks(entry.stack()) > 0
                        || event.getSource().getEntity() instanceof LivingEntity attacker && !TargetingUtils.canHarm(player, attacker, entry.ability()))
                    continue;

                var chance = Math.max(0D, Math.min(1D, entry.stat("retaliation_chance")));

                if (chance > 0D && player.getRandom().nextDouble() <= chance)
                    relic.activateAbility(player, entry.stack());
            }
        }
    }
}

