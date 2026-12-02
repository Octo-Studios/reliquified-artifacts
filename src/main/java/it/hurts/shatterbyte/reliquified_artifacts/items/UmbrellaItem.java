package it.hurts.shatterbyte.reliquified_artifacts.items;

import artifacts.network.NetworkHandler;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.handlers.KnockbackHelper;
import it.hurts.shatterbyte.reliquified_artifacts.init.RADataComponent;
import it.hurts.shatterbyte.reliquified_artifacts.items.base.RARelicItem;
import it.hurts.shatterbyte.reliquified_artifacts.network.packets.UmbrellaBouncePacket;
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
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import it.hurts.sskirillss.relics.utils.FlawlessUtils;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.ParticleUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.awt.*;

public class UmbrellaItem extends RARelicItem {
    private static final int BOUNCE_COOLDOWN_TICKS = 10;

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .activeContainers(RelicsRelicContainers.HANDS.get())
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("glider")
                                .rankModifier(1, "bounce")
                                .rankModifier(5, "vanishing")
                                .stat(AbilityStatTemplate.builder("bounces")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("bounce").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 15.0015D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("strength")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("bounce").isEnabled())
                                                .build())
                                        .initialValue(0.5D, 0.75D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.99938D)
                                        .formatValue(value -> MathUtils.round(value, 2))
                                        .build())
                                .stat(AbilityStatTemplate.builder("vanishing_duration")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("vanishing").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 10.0035D)
                                        .formatValue(value -> MathUtils.round(value, 2))
                                        .build())
                                .stat(AbilityStatTemplate.builder("fall_speed")
                                        .stacking(StatStackingType.BEST)
                                        .thresholdValue(0.01D, Double.MAX_VALUE)
                                        .initialValue(0.35D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.15033D)
                                        .formatValue(value -> MathUtils.round(value, 3))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("slow_fall_distance").build())
                                        .source(ExperienceSourceTemplate.builder("bounce")
                                                .rankModifierVisibilityState("bounce", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("flight_duration")
                                                .formatValue(value -> MathUtils.formatTime(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("bounces_done")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("bounce", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .ability(AbilityTemplate.builder("shield")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(3, "repel")
                                .stat(AbilityStatTemplate.builder("hits")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(2D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 25.0025D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("repel_distance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("repel").isEnabled())
                                                .build())
                                        .initialValue(0.5D, 1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 2.001D)
                                        .formatValue(value -> MathUtils.round(value, 2))
                                        .build())
                                .stat(AbilityStatTemplate.builder("cooldown")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(15D, 10D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.9825D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("blocked_hit").build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("blocked_hits")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);

        if (getShieldCooldown(stack) > 0)
            return InteractionResultHolder.pass(stack);

        if (!canUseShield(player, stack))
            return InteractionResultHolder.pass(stack);

        syncShieldData(player, stack);

        if (!hasShieldHits(player, stack))
            return InteractionResultHolder.fail(stack);

        player.startUsingItem(hand);

        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility itemAbility) {
        return ItemAbilities.DEFAULT_SHIELD_ACTIONS.contains(itemAbility) || super.canPerformAction(stack, itemAbility);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);

        if (!(entity instanceof Player player)) {
            setShowShieldBar(stack, false);
            return;
        }

        var shieldCooldown = getShieldCooldown(stack);
        var bounceCooldown = getBounceCooldown(stack);

        if (shieldCooldown > 0)
            stack.set(RADataComponent.UMBRELLA_COOLDOWN.get(), shieldCooldown - 1);

        if (bounceCooldown > 0)
            stack.set(RADataComponent.UMBRELLA_BOUNCE_COOLDOWN.get(), bounceCooldown - 1);

        setShowShieldBar(stack, isUsingShield(player, stack));

        syncBounceData(player, stack);
        syncShieldData(player, stack);

        var isFalling = (player.getMainHandItem() == stack || player.getOffhandItem() == stack) && isFalling(player);

        if (isFalling) {
            setFallTicks(stack, getFallTicks(stack) + 1);
        } else {
            setFallTicks(stack, 0);
        }

        if (player.onGround()) {
            setBounceCount(stack, 0);
            setBounceLandingRequired(stack, false);
            setFallTicks(stack, 0);
        }

        if (isBounceLandingRequired(stack)) {
            if (isFalling && hasSlowFallDelayPassed(stack))
                applySlowFall(player, stack);

            return;
        }

        if (isFalling && hasSlowFallDelayPassed(stack))
            applySlowFall(player, stack);
    }

    private boolean hasSlowFallDelayPassed(ItemStack stack) {
        return getFallTicks(stack) >= 3;
    }

    private void applySlowFall(Player player, ItemStack stack) {
        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("glider");

        if (!ability.canPlayerUse(player) || player.isInLiquid() || player.getDeltaMovement().y > 0)
            return;

        var speeds = RelicStacks.lookup(player, this, "glider").stacking("fall_speed");

        if (speeds.entries().isEmpty() || speeds.entries().getFirst().stack() != stack)
            return;

        if (!player.isShiftKeyDown() && !isUsingShield(player, stack)) {
            var fallSpeed = speeds.total().orElse(0D);

            if (fallSpeed <= 0D)
                return;

            var motion = new Vec3(player.getDeltaMovement().x(), -fallSpeed, player.getDeltaMovement().z());

            player.setDeltaMovement(motion.x(), motion.y(), motion.z());

            if (!player.level().isClientSide()) {
                if (getSlowFallProcessedTick(stack) != player.tickCount) {
                    var distance = 0D;

                    if (getSlowFallPosTick(stack) == player.tickCount - 1) {
                        var lastX = getSlowFallPosX(stack);
                        var lastY = getSlowFallPosY(stack);
                        var lastZ = getSlowFallPosZ(stack);

                        distance = player.position().distanceTo(new Vec3(lastX, lastY, lastZ));
                    }

                    if (distance > 0D)
                        this.getRelicData(player, stack).getLevelingData().addExperience("glider", "slow_fall_distance", distance);

                    if (player.tickCount % 20 == 0)
                        ability.getStatisticData().getMetricData("flight_duration").addValue(1D);

                    setSlowFallProcessedTick(stack, player.tickCount);
                    setSlowFallPosTick(stack, player.tickCount);
                    setSlowFallPosX(stack, player.getX());
                    setSlowFallPosY(stack, player.getY());
                    setSlowFallPosZ(stack, player.getZ());
                }
            }
        }

        player.fallDistance = 0;
    }

    public static boolean tryBounce(Player player) {
        return tryBounce(player, player.getLookAngle(), player.getYRot());
    }

    public static boolean tryBounce(Player player, Vec3 look, float yaw) {
        var stack = getHeldUmbrella(player);

        if (!(stack.getItem() instanceof UmbrellaItem relic))
            return false;

        return relic.tryBounce(player, stack, look, yaw);
    }

    private boolean tryBounce(Player player, ItemStack stack, Vec3 look, float yaw) {
        if (player.level().isClientSide())
            return false;

        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("glider");
        var force = Math.max(0D, ability.getStatData("strength").getValue()) * 1.5D;

        if (force <= 0D)
            return false;

        var direction = calculateBounceDirection(look, yaw);

        if (direction.lengthSqr() <= 1.0E-6D)
            return false;

        var motion = player.getDeltaMovement().add(direction.scale(force));

        player.setDeltaMovement(motion);
        player.hasImpulse = true;
        player.fallDistance = 0F;
        spawnBounceParticles(player, stack, direction, force);

        setBounceCount(stack, getBounceCount(stack) + 1);
        setBounceLandingRequired(stack, true);

        stack.set(RADataComponent.UMBRELLA_BOUNCE_COOLDOWN.get(), BOUNCE_COOLDOWN_TICKS);

        applyVanishingOnBounce(player, stack);

        ability.getStatisticData().getMetricData("bounces_done").addValue(1D);

        this.getRelicData(player, stack).getLevelingData().addExperience("glider", "bounce", 1D);

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.MASTER, 1F, 2F);

        return true;
    }

    private static void spawnBounceParticles(Player player, ItemStack stack, Vec3 direction, double force) {
        if (!(player.level() instanceof ServerLevel level))
            return;

        var random = player.getRandom();
        var normal = direction.normalize();

        var referenceAxis = Math.abs(normal.y) > 0.98D ? new Vec3(1D, 0D, 0D) : new Vec3(0D, 1D, 0D);
        var side = normal.cross(referenceAxis).normalize();
        var up = normal.cross(side).normalize();

        var origin = player.position().add(0D, player.getBbHeight() * 0.55D, 0D);
        var center = origin.add(normal.scale(0.65D));

        var radius = 1D + Math.min(0.6D, force * 0.4D);
        var count = 100;

        for (var i = 0; i < count; i++) {
            var angle = (Math.PI * 2D) * (i / (double) count);

            var radial = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));

            var pos = center.add(radial.scale(radius + (random.nextDouble() - 0.5D) * 0.06D));

            level.sendParticles(ParticleUtils.constructSimpleSpark(FlawlessUtils.getColor(player, stack, new Color(255, 255, 255)), 1.25F + random.nextFloat() * 0.55F, 18 + random.nextInt(6), 0.95F), pos.x, pos.y, pos.z, 1, 0, 0, 0, 0D);
        }
    }

    private static Vec3 calculateBounceDirection(Vec3 look, float yaw) {
        var push = new Vec3(-look.x, Math.max(-look.y, 0D), -look.z);

        if (push.lengthSqr() <= 1.0E-6D)
            return Vec3.ZERO;

        return push.normalize();
    }

    private void syncBounceData(Player player, ItemStack stack) {
        var maxBounces = getMaxBounces(player, stack);

        setMaxBounces(stack, maxBounces);

        if (getBounceCount(stack) > maxBounces)
            setBounceCount(stack, maxBounces);

        if (getBounceCount(stack) <= 0)
            setBounceLandingRequired(stack, false);
    }

    private void syncShieldData(Player player, ItemStack stack) {
        var maxHits = getMaxShieldHits(player, stack);

        setShieldMaxHits(stack, maxHits);

        if (!isUsingShield(player, stack)) {
            var spentHits = getShieldHitCount(stack);

            if (!player.level().isClientSide() && spentHits > 0) {
                var cooldownTicks = getShieldCooldownTicks(player, stack);

                if (cooldownTicks > 0)
                    startShieldCooldown(stack, cooldownTicks);
            }

            setShieldHitCount(stack, 0);
            return;
        }

        if (getShieldHitCount(stack) > maxHits)
            setShieldHitCount(stack, maxHits);
    }

    private boolean canUseBounce(Player player, ItemStack stack) {
        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("glider");

        return ability.canPlayerUse(player) && ability.getRankModifierData("bounce").isEnabled();
    }

    private void applyVanishingOnBounce(Player player, ItemStack stack) {
        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("glider");

        if (!ability.canPlayerUse(player) || !ability.getRankModifierData("vanishing").isEnabled())
            return;

        var durationSeconds = Math.max(0D, ability.getStatData("vanishing_duration").getValue());
        var durationTicks = Math.max(0, (int) Math.round(durationSeconds * 20D));

        if (durationTicks <= 0)
            return;

        player.addEffect(new MobEffectInstance(RelicsMobEffects.VANISHING, durationTicks, 0, false, false));
    }

    private boolean canUseShield(Player player, ItemStack stack) {
        return this.getRelicData(player, stack).getAbilitiesData().getAbilityData("shield").canPlayerUse(player);
    }

    private boolean hasBounceCharges(Player player, ItemStack stack) {
        var max = getMaxBounces(player, stack);

        return max > 0 && getBounceCount(stack) < max;
    }

    private boolean hasShieldHits(Player player, ItemStack stack) {
        var max = getMaxShieldHits(player, stack);

        return max > 0 && getShieldHitCount(stack) < max;
    }

    private int getMaxBounces(Player player, ItemStack stack) {
        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("glider");

        if (!ability.canPlayerUse(player) || !ability.getRankModifierData("bounce").isEnabled())
            return 0;

        return Math.max(0, (int) MathUtils.round(ability.getStatData("bounces").getValue(), 0));
    }

    private int getMaxShieldHits(Player player, ItemStack stack) {
        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("shield");

        if (!ability.canPlayerUse(player))
            return 0;

        return Math.max(0, (int) MathUtils.round(ability.getStatData("hits").getValue(), 0));
    }

    private int getShieldCooldownTicks(Player player, ItemStack stack) {
        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("shield");

        if (!ability.canPlayerUse(player))
            return 0;

        var seconds = Math.max(0D, ability.getStatData("cooldown").getValue());

        return Math.max(0, (int) Math.round(seconds * 20D));
    }

    private boolean isUsingShield(Player player, ItemStack stack) {
        if (!player.isUsingItem() || !(player.getUseItem().getItem() instanceof UmbrellaItem))
            return false;

        return switch (player.getUsedItemHand()) {
            case MAIN_HAND -> player.getMainHandItem() == stack;
            case OFF_HAND -> player.getOffhandItem() == stack;
        };
    }

    private static int getBounceCooldown(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_BOUNCE_COOLDOWN.get(), 0);
    }

    private static int getShieldCooldown(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_COOLDOWN.get(), 0);
    }

    private static void startShieldCooldown(ItemStack stack, int ticks) {
        stack.set(RADataComponent.UMBRELLA_COOLDOWN.get(), ticks);
        stack.set(RADataComponent.UMBRELLA_COOLDOWN_DURATION.get(), ticks);
    }

    private static ItemStack getHeldUmbrella(Player player) {
        for (var stack : player.getHandSlots()) {
            if (stack.getItem() instanceof UmbrellaItem relic && getBounceCooldown(stack) == 0
                    && relic.canUseBounce(player, stack) && relic.hasBounceCharges(player, stack))
                return stack;
        }

        return ItemStack.EMPTY;
    }

    private static boolean isFalling(Player player) {
        return !player.onGround()
                && !player.isInWaterOrBubble()
                && !player.onClimbable()
                && !player.getAbilities().flying
                && !player.isFallFlying()
                && (player.getDeltaMovement().y < -0.01D || player.fallDistance > 0F);
    }

    private int getBounceCount(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_BOUNCE_COUNT.get(), 0);
    }

    private void setBounceCount(ItemStack stack, int count) {
        stack.set(RADataComponent.UMBRELLA_BOUNCE_COUNT.get(), Math.max(0, count));
    }

    private boolean isBounceLandingRequired(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_BOUNCE_NEEDS_LANDING.get(), false);
    }

    private void setBounceLandingRequired(ItemStack stack, boolean value) {
        stack.set(RADataComponent.UMBRELLA_BOUNCE_NEEDS_LANDING.get(), value);
    }

    private int getMaxBounces(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_MAX_BOUNCES.get(), 0);
    }

    private void setMaxBounces(ItemStack stack, int maxBounces) {
        stack.set(RADataComponent.UMBRELLA_MAX_BOUNCES.get(), Math.max(0, maxBounces));
    }

    private int getShieldHitCount(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_SHIELD_HITS.get(), 0);
    }

    private void setShieldHitCount(ItemStack stack, int count) {
        stack.set(RADataComponent.UMBRELLA_SHIELD_HITS.get(), Math.max(0, count));
    }

    private int getShieldMaxHits(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_SHIELD_MAX_HITS.get(), 0);
    }

    private void setShieldMaxHits(ItemStack stack, int maxHits) {
        stack.set(RADataComponent.UMBRELLA_SHIELD_MAX_HITS.get(), Math.max(0, maxHits));
    }

    private boolean isShowingShieldBar(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_SHOW_SHIELD_BAR.get(), false);
    }

    private void setShowShieldBar(ItemStack stack, boolean value) {
        stack.set(RADataComponent.UMBRELLA_SHOW_SHIELD_BAR.get(), value);
    }

    private int getFallTicks(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_FALL_TICKS.get(), 0);
    }

    private void setFallTicks(ItemStack stack, int ticks) {
        stack.set(RADataComponent.UMBRELLA_FALL_TICKS.get(), Math.max(0, ticks));
    }

    private long getSlowFallProcessedTick(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_SLOW_FALL_PROCESSED_TICK.get(), Long.MIN_VALUE);
    }

    private void setSlowFallProcessedTick(ItemStack stack, long tick) {
        stack.set(RADataComponent.UMBRELLA_SLOW_FALL_PROCESSED_TICK.get(), tick);
    }

    private long getSlowFallPosTick(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_SLOW_FALL_POS_TICK.get(), Long.MIN_VALUE);
    }

    private void setSlowFallPosTick(ItemStack stack, long tick) {
        stack.set(RADataComponent.UMBRELLA_SLOW_FALL_POS_TICK.get(), tick);
    }

    private double getSlowFallPosX(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_SLOW_FALL_POS_X.get(), 0D);
    }

    private void setSlowFallPosX(ItemStack stack, double value) {
        stack.set(RADataComponent.UMBRELLA_SLOW_FALL_POS_X.get(), value);
    }

    private double getSlowFallPosY(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_SLOW_FALL_POS_Y.get(), 0D);
    }

    private void setSlowFallPosY(ItemStack stack, double value) {
        stack.set(RADataComponent.UMBRELLA_SLOW_FALL_POS_Y.get(), value);
    }

    private double getSlowFallPosZ(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.UMBRELLA_SLOW_FALL_POS_Z.get(), 0D);
    }

    private void setSlowFallPosZ(ItemStack stack, double value) {
        stack.set(RADataComponent.UMBRELLA_SLOW_FALL_POS_Z.get(), value);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        if (getShieldCooldown(stack) > 0)
            return true;

        if (isShowingShieldBar(stack))
            return getShieldMaxHits(stack) > 0;

        return getBounceCooldown(stack) > 0 || getMaxBounces(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        var cooldown = getShieldCooldown(stack);

        if (cooldown > 0)
            return Math.round(13F * (1F - (float) cooldown / stack.get(RADataComponent.UMBRELLA_COOLDOWN_DURATION.get())));

        if (isShowingShieldBar(stack)) {
            var maxHits = getShieldMaxHits(stack);

            if (maxHits <= 0)
                return 0;

            var remaining = Math.max(0, maxHits - getShieldHitCount(stack));

            return Math.max(0, Math.min(13, Math.round(13F * remaining / (float) maxHits)));
        }

        var bounceCooldown = getBounceCooldown(stack);

        if (bounceCooldown > 0)
            return Math.round(13F * (1F - (float) bounceCooldown / BOUNCE_COOLDOWN_TICKS));

        var maxBounces = getMaxBounces(stack);

        if (maxBounces <= 0)
            return 0;

        var remaining = Math.max(0, maxBounces - getBounceCount(stack));

        return Math.max(0, Math.min(13, Math.round(13F * remaining / (float) maxBounces)));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x51D64E;
    }

    public static boolean isHoldingUmbrella(LivingEntity entity, InteractionHand hand) {
        return entity.getItemInHand(hand).getItem() instanceof UmbrellaItem;
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class CommonEvents {
        @SubscribeEvent
        public static void onShieldBlock(LivingShieldBlockEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide() || !event.getBlocked())
                return;

            var stack = player.getUseItem();

            if (!(stack.getItem() instanceof UmbrellaItem relic))
                return;

            if (!relic.canUseShield(player, stack)) {
                event.setBlocked(false);
                player.stopUsingItem();
                return;
            }

            relic.syncShieldData(player, stack);

            var maxHits = relic.getShieldMaxHits(stack);

            if (maxHits <= 0) {
                event.setBlocked(false);
                player.stopUsingItem();
                return;
            }

            var hits = relic.getShieldHitCount(stack);

            if (hits >= maxHits) {
                event.setBlocked(false);
                player.stopUsingItem();
                return;
            }

            event.setShieldDamage(0F);
            relic.setShieldHitCount(stack, hits + 1);

            var ability = relic.getRelicData(player, stack).getAbilitiesData().getAbilityData("shield");
            ability.getStatisticData().getMetricData("blocked_hits").addValue(1D);
            relic.getRelicData(player, stack).getLevelingData().addExperience("shield", "blocked_hit", 1D);

            if (ability.getRankModifierData("repel").isEnabled() && event.getDamageSource().getDirectEntity() instanceof LivingEntity target
                    && TargetingUtils.canHarm(player, target, ability)) {
                var distance = Math.max(0D, ability.getStatData("repel_distance").getValue());

                if (distance > 0D) {
                    var direction = target.position().subtract(player.position());
                    var horizontal = new Vec3(direction.x, 0D, direction.z);

                    if (horizontal.lengthSqr() <= 1.0E-6D) {
                        var look = player.getLookAngle();

                        horizontal = new Vec3(look.x, 0D, look.z);
                    }

                    if (horizontal.lengthSqr() > 1.0E-6D) {
                        var normalized = horizontal.normalize();

                        KnockbackHelper.apply(target, distance, new Vec3(-normalized.x, player.getY() - target.getY(), -normalized.z));
                    }
                }
            }

            if (hits + 1 >= maxHits) {
                var cooldownTicks = relic.getShieldCooldownTicks(player, stack);

                if (cooldownTicks > 0)
                    startShieldCooldown(stack, cooldownTicks);

                relic.setShieldHitCount(stack, 0);

                player.stopUsingItem();
            }
        }
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID, value = Dist.CLIENT)
    public static class ClientEvents {
        @SubscribeEvent
        public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
            handleLeftClick(event);
        }

        @SubscribeEvent
        public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
            if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START && event.getEntity().level().isClientSide())
                handleLeftClick(event);
        }

        private static void handleLeftClick(PlayerInteractEvent event) {
            var player = event.getEntity();
            var stack = getHeldUmbrella(player);

            if (!(stack.getItem() instanceof UmbrellaItem relic))
                return;

            var look = player.getLookAngle();
            var yaw = player.getYRot();

            NetworkHandler.sendToServer(new UmbrellaBouncePacket(look, yaw));

            var ability = relic.getRelicData(player, stack).getAbilitiesData().getAbilityData("glider");
            var force = Math.max(0D, ability.getStatData("strength").getValue()) * 1.5D;

            if (force <= 0D)
                return;

            var direction = calculateBounceDirection(look, yaw);

            if (direction.lengthSqr() <= 1.0E-6D)
                return;

            var motion = player.getDeltaMovement().add(direction.scale(force));

            player.setDeltaMovement(motion);
            player.hasImpulse = true;
            player.fallDistance = 0F;

            stack.set(RADataComponent.UMBRELLA_BOUNCE_COOLDOWN.get(), BOUNCE_COOLDOWN_TICKS);
        }

        @SubscribeEvent
        public static void onLivingRender(RenderLivingEvent.Pre<?, ?> event) {
            if (!(event.getEntity() instanceof Player player) || !(event.getRenderer().getModel() instanceof HumanoidModel<?> humanoidModel))
                return;

            var isHoldingOffHand = isHoldingUmbrella(player, InteractionHand.OFF_HAND);
            var isHoldingMainHand = isHoldingUmbrella(player, InteractionHand.MAIN_HAND);

            var isRightHanded = player.getMainArm() == HumanoidArm.RIGHT;

            if (player.isShiftKeyDown() && !player.onGround() && (isHoldingMainHand || isHoldingOffHand))
                return;

            if (player.isUsingItem() && player.getUseItem().getItem() instanceof UmbrellaItem)
                return;

            if ((isHoldingMainHand && isRightHanded) || (isHoldingOffHand && !isRightHanded))
                humanoidModel.rightArmPose = HumanoidModel.ArmPose.THROW_SPEAR;

            if ((isHoldingMainHand && !isRightHanded) || (isHoldingOffHand && isRightHanded))
                humanoidModel.leftArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
        }
    }
}

