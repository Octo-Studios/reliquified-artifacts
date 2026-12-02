package it.hurts.shatterbyte.reliquified_artifacts.items.feet;

import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.handlers.KnockbackHelper;
import it.hurts.shatterbyte.reliquified_artifacts.init.RADataComponent;
import it.hurts.shatterbyte.reliquified_artifacts.items.base.RAWearableRelicItem;
import it.hurts.shatterbyte.reliquified_artifacts.network.packets.BunnyJumpReleasePacket;
import it.hurts.shatterbyte.reliquified_artifacts.network.packets.PowerJumpPacket;
import it.hurts.sskirillss.relics.api.relics.*;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourceTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatStackingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStacking;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStackingType;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.AbilityTargetingTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.targeting.SelectorType;
import it.hurts.sskirillss.relics.api.relics.synergies.SynergyTemplate;
import it.hurts.sskirillss.relics.api.relics.synergies.conditions.AbilityConditionTemplate;
import it.hurts.sskirillss.relics.api.relics.synergies.conditions.RelicConditionTemplate;
import it.hurts.sskirillss.relics.init.RelicsRelicContainers;
import it.hurts.sskirillss.relics.init.RelicsScalingModels;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import it.hurts.sskirillss.relics.network.NetworkHandler;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import it.hurts.sskirillss.relics.utils.FlawlessUtils;
import it.hurts.sskirillss.relics.utils.MathUtils;
import it.hurts.sskirillss.relics.utils.ParticleUtils;
import it.hurts.sskirillss.relics.utils.TargetingUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import top.theillusivec4.curios.api.SlotContext;

import java.awt.*;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BunnyHoppersItem extends RAWearableRelicItem {
    private static final Set<UUID> CLIENT_JUMP_LOCK = new HashSet<>();

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("jump")
                                .targeting(AbilityTargetingTemplate.builder(SelectorType.HARMFUL).build())
                                .rankModifier(1, "repel")
                                .rankModifier(3, "safe_landing")
                                .rankModifier(5, "impact")
                                .stat(AbilityStatTemplate.builder("duration")
                                        .stacking(StatStackingType.ADDITIVE)
                                        .initialValue(0.5, 1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 5.0005D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("repel_radius")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("repel").isEnabled())
                                                .build())
                                        .initialValue(1D, 3D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 4.995D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("impact_damage_bonus")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("impact").isEnabled())
                                                .build())
                                        .initialValue(0.25D, 0.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 1.49925D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("jump_height").build())
                                        .source(ExperienceSourceTemplate.builder("impact_hit")
                                                .rankModifierVisibilityState("impact", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("high_jumps_done")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("jump_duration")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 1)))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("impact_bonus_damage")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 2)))
                                                .rankModifierVisibilityState("impact", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .synergy(SynergyTemplate.builder("cloud_jump")
                                .condition(RelicConditionTemplate.builder(() -> (IRelicItem) ModItems.BUNNY_HOPPERS.value())
                                        .container(RelicsRelicContainers.CURIOS.get())
                                        .condition(AbilityConditionTemplate.builder("jump").build())
                                        .build())
                                .condition(RelicConditionTemplate.builder(() -> (IRelicItem) ModItems.CLOUD_IN_A_BOTTLE.value())
                                        .container(RelicsRelicContainers.CURIOS.get())
                                        .condition(AbilityConditionTemplate.builder("jump").build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.PLAINS, LootEntries.FOREST)
                        .build())
                .build();
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player))
            return;

        if (player.level().isClientSide() && player.onGround())
            setClientJumpLocked(player, false);

        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("jump");

        if (!ability.canPlayerUse(player)) {
            if (!player.level().isClientSide())
                clearRuntimeState(stack);

            return;
        }

        if (!player.level().isClientSide()) {
            if (getTime(stack) > 0)
                setJumpPeakY(stack, Math.max(getJumpPeakY(stack), player.getY()));

            var waitingForFallProcessing = getTime(stack) > 0 && player.fallDistance > 0F;

            if (player.onGround() && !waitingForFallProcessing) {
                setToggled(stack, false);
                setTime(stack, 0);
                setUsedMaxDuration(stack, false);
                setJumpStartY(stack, 0D);
                setJumpPeakY(stack, 0D);
                setJumpLocked(stack, false);
                setFallingStarted(stack, false);
                return;
            }

            if (!getFallingStarted(stack) && player.getKnownMovement().y < -0.01D)
                setFallingStarted(stack, true);

            if (!getFallingStarted(stack) && getToggled(stack) && getTime(stack) > 0 && !player.onGround() && !player.isFallFlying() && !player.getAbilities().flying && jumpSources(player).isController(stack))
                spawnJumpParticles(player, stack);

            return;
        }

        if (!(player instanceof LocalPlayer) || player.onGround() || player.isFallFlying() || player.getAbilities().flying || !getToggled(stack))
            return;

        if (!Minecraft.getInstance().options.keyJump.isDown()) {
            if (!isClientJumpLocked(player) && !getJumpLocked(stack)) {
                setClientJumpLocked(player, true);
                NetworkHandler.sendToServer(new BunnyJumpReleasePacket());
            }

            return;
        }

        if (isClientJumpLocked(player) || getJumpLocked(stack))
            return;

        var sources = jumpSources(player);

        if (!sources.isController(stack))
            return;

        var maxDurationTicks = getMaxDurationTicks(sources);

        if (maxDurationTicks <= 0 || getTime(stack) >= maxDurationTicks)
            return;

        NetworkHandler.sendToServer(new PowerJumpPacket());

        player.setDeltaMovement(new Vec3(player.getDeltaMovement().x, 0.6D, player.getDeltaMovement().z));
    }

    private static void spawnJumpParticles(Player player, ItemStack stack) {
        if (!(player.level() instanceof ServerLevel level))
            return;

        var random = player.getRandom();

        var centerX = player.getX();
        var centerY = player.getBoundingBox().minY + 0.04D;
        var centerZ = player.getZ();

        var particle = ParticleUtils.constructSimpleSpark(
                FlawlessUtils.getColor(player, stack, new Color(235 + random.nextInt(12), 242 + random.nextInt(10), 255)),
                0.48F + random.nextFloat() * 0.16F,
                16 + random.nextInt(6),
                0.92F);

        for (var i = 0; i < 16; i++) {
            var angle = random.nextDouble() * Math.PI * 2D;
            var radius = Math.pow(random.nextDouble(), 0.6D) * 0.42D;

            var x = centerX + Math.cos(angle) * radius;
            var z = centerZ + Math.sin(angle) * radius;
            var y = centerY + random.nextDouble() * 0.10D;

            level.sendParticles(
                    particle,
                    x,
                    y,
                    z,
                    1,
                    0.03D,
                    0.02D,
                    0.03D,
                    0D
            );
        }
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        super.onUnequip(slotContext, newStack, stack);

        if (stack.getItem() == newStack.getItem())
            return;

        if (!slotContext.entity().level().isClientSide())
            clearRuntimeState(stack);
    }

    public void registerPowerJumpTick(Player player, ItemStack stack, int maxDurationTicks) {
        var ability = this.getRelicData(player, stack).getAbilitiesData().getAbilityData("jump");

        if (!ability.canPlayerUse(player)) {
            clearRuntimeState(stack);
            return;
        }

        if (maxDurationTicks <= 0)
            return;

        if (getTime(stack) <= 0) {
            setJumpStartY(stack, player.getY());
            setJumpPeakY(stack, player.getY());
        }

        var next = Math.min(maxDurationTicks, getTime(stack) + 1);

        setTime(stack, next);
        setJumpPeakY(stack, Math.max(getJumpPeakY(stack), player.getY()));
        setFallingStarted(stack, false);

        if (next >= maxDurationTicks)
            setUsedMaxDuration(stack, true);
    }

    public static RelicStacks jumpSources(Player player) {
        return RelicStacks.forStat(player, ModItems.BUNNY_HOPPERS.value(), "jump", "duration")
                .filter(entry -> ((BunnyHoppersItem) entry.relic()).getToggled(entry.stack()));
    }

    public static int getMaxDurationTicks(RelicStacks sources) {
        var seconds = StatStacking.fromParticipants(sources, "duration").total().orElse(0D);

        return Math.max(0, (int) Math.round(Math.max(0D, seconds) * 20D));
    }

    private void clearRuntimeState(ItemStack stack) {
        setTime(stack, 0);
        setToggled(stack, false);
        setUsedMaxDuration(stack, false);
        setJumpStartY(stack, 0D);
        setJumpPeakY(stack, 0D);
        setJumpLocked(stack, false);
        setFallingStarted(stack, false);
    }

    public void armHighJump(Player player, ItemStack stack) {
        if (player.level().isClientSide()) {
            setClientJumpLocked(player, false);
            return;
        }

        setToggled(stack, true);
        setTime(stack, 0);
        setUsedMaxDuration(stack, false);
        setJumpStartY(stack, player.getY());
        setJumpPeakY(stack, player.getY());
        setJumpLocked(stack, false);
        setFallingStarted(stack, false);
    }

    public void armHighJumpFromCloudSynergy(Player player, ItemStack stack) {
        var abilities = this.getRelicData(player, stack).getAbilitiesData();
        var ability = abilities.getAbilityData("jump");

        if (!ability.canPlayerUse(player))
            return;

        var synergy = abilities.getSynergyData("cloud_jump");

        if (synergy == null || synergy.getPairing().kit(stack) == null)
            return;

        armHighJump(player, stack);
    }

    public static void setClientJumpLocked(Player player, boolean locked) {
        if (player == null)
            return;

        if (locked)
            CLIENT_JUMP_LOCK.add(player.getUUID());
        else
            CLIENT_JUMP_LOCK.remove(player.getUUID());
    }

    public static boolean isClientJumpLocked(Player player) {
        return player != null && CLIENT_JUMP_LOCK.contains(player.getUUID());
    }

    public void setTime(ItemStack stack, int value) {
        stack.set(RADataComponent.TIME, Math.max(0, value));
    }

    public int getTime(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(RADataComponent.TIME, 0));
    }

    public void setToggled(ItemStack stack, boolean value) {
        stack.set(RADataComponent.TOGGLED, value);
    }

    public boolean getToggled(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.TOGGLED, false);
    }

    public void setJumpLocked(ItemStack stack, boolean value) {
        stack.set(RADataComponent.BUNNY_HOPPERS_JUMP_LOCKED.get(), value);
    }

    public boolean getJumpLocked(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.BUNNY_HOPPERS_JUMP_LOCKED.get(), false);
    }

    public void setFallingStarted(ItemStack stack, boolean value) {
        stack.set(RADataComponent.BUNNY_HOPPERS_FALLING_STARTED.get(), value);
    }

    public boolean getFallingStarted(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.BUNNY_HOPPERS_FALLING_STARTED.get(), false);
    }

    private void setUsedMaxDuration(ItemStack stack, boolean value) {
        stack.set(RADataComponent.BUNNY_HOPPERS_USED_MAX_DURATION.get(), value);
    }

    private boolean getUsedMaxDuration(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.BUNNY_HOPPERS_USED_MAX_DURATION.get(), false);
    }

    private void setJumpStartY(ItemStack stack, double value) {
        stack.set(RADataComponent.BUNNY_HOPPERS_JUMP_START_Y.get(), value);
    }

    private double getJumpStartY(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.BUNNY_HOPPERS_JUMP_START_Y.get(), 0D);
    }

    private void setJumpPeakY(ItemStack stack, double value) {
        stack.set(RADataComponent.BUNNY_HOPPERS_JUMP_PEAK_Y.get(), value);
    }

    private double getJumpPeakY(ItemStack stack) {
        return stack.getOrDefault(RADataComponent.BUNNY_HOPPERS_JUMP_PEAK_Y.get(), 0D);
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID, value = Dist.CLIENT)
    public static class ClientEvents {
        @SubscribeEvent
        public static void onJumpKeyRelease(InputEvent.Key event) {
            var minecraft = Minecraft.getInstance();
            var player = minecraft.player;

            if (player == null || player.onGround() || player.isFallFlying() || player.getAbilities().flying || event.getAction() != 0
                    || event.getKey() != minecraft.options.keyJump.getKey().getValue())
                return;

            if (!(EntityUtils.findEquippedCurio(player, ModItems.BUNNY_HOPPERS.value()).getItem() instanceof BunnyHoppersItem))
                return;

            setClientJumpLocked(player, true);
            NetworkHandler.sendToServer(new BunnyJumpReleasePacket());
        }
    }

    @EventBusSubscriber(modid = ReliquifiedArtifacts.MODID)
    public static class BunnyHoppersEvent {
        @SubscribeEvent
        public static void onPlayerJumping(LivingEvent.LivingJumpEvent event) {
            if (!(event.getEntity() instanceof Player player))
                return;

            for (var stack : EntityUtils.findEquippedCurios(player, ModItems.BUNNY_HOPPERS.value())) {
                if (!(stack.getItem() instanceof BunnyHoppersItem relic))
                    continue;

                var ability = relic.getRelicData(player, stack).getAbilitiesData().getAbilityData("jump");

                if (!ability.canPlayerUse(player)) {
                    if (!player.level().isClientSide())
                        relic.clearRuntimeState(stack);
                    continue;
                }

                if (player.level().isClientSide()) {
                    if (player.onGround())
                        setClientJumpLocked(player, false);
                } else if (player.onGround()) {
                    relic.armHighJump(player, stack);
                }

            }

            if (player.level().isClientSide())
                return;

            var repel = RelicStacks.lookup(player, ModItems.BUNNY_HOPPERS.value(), "jump").stacking("repel_radius");
            var repelRadius = repel.total().orElse(0D);

            if (repelRadius <= 0D)
                return;

            var ability = repel.entries().getFirst().source().ability();
            var maxDistanceSq = repelRadius * repelRadius;

            for (var nearby : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(repelRadius), entity -> entity.isAlive() && entity != player)) {
                if (nearby.distanceToSqr(player) > maxDistanceSq || !TargetingUtils.canHarm(player, nearby, ability))
                    continue;

                KnockbackHelper.apply(nearby, 1D, new Vec3(player.getX() - nearby.getX(), player.getY() - nearby.getY(), player.getZ() - nearby.getZ()));

                if (nearby instanceof Mob mob) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                }
            }
        }

        @SubscribeEvent
        public static void onPlayerFall(LivingFallEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            var totalSafeHeight = 0F;
            var safeLanding = false;
            var participants = RelicStacks.forStat(player, ModItems.BUNNY_HOPPERS.value(), "jump", "duration")
                    .filter(entry -> ((BunnyHoppersItem) entry.relic()).getTime(entry.stack()) > 0);
            var duration = StatStacking.fromParticipants(participants, "duration");
            var totalDuration = duration.total().orElse(0D);

            for (var stack : EntityUtils.findEquippedCurios(player, ModItems.BUNNY_HOPPERS.value())) {
                if (!(stack.getItem() instanceof BunnyHoppersItem relic))
                    continue;

                var ability = relic.getRelicData(player, stack).getAbilitiesData().getAbilityData("jump");

                if (!ability.canPlayerUse(player)) {
                    relic.clearRuntimeState(stack);
                    continue;
                }

                var spentTicks = relic.getTime(stack);

                if (spentTicks <= 0)
                    continue;

                var jumpStartY = relic.getJumpStartY(stack);
                var jumpPeakY = Math.max(jumpStartY, relic.getJumpPeakY(stack));
                var jumpHeight = (float) Math.max(0D, jumpPeakY - jumpStartY);
                var jumpDurationSeconds = spentTicks / 20D;

                if (totalDuration > 0D) {
                    var share = duration.contribution(stack).orElse(0D) / totalDuration;

                    if (duration.entries().getFirst().stack() == stack)
                        ability.getStatisticData().getMetricData("high_jumps_done").addValue(1D);

                    ability.getStatisticData().getMetricData("jump_duration").addValue(jumpDurationSeconds * share);

                    if (jumpHeight > 0F && share > 0D)
                        relic.getRelicData(player, stack).getLevelingData().addExperience("jump", "jump_height", jumpHeight * 0.1D * share);
                }

                totalSafeHeight = Math.max(totalSafeHeight, jumpHeight * 1.1F);
                safeLanding |= ability.getRankModifierData("safe_landing").isEnabled();

                relic.setTime(stack, 0);
                relic.setUsedMaxDuration(stack, false);
                relic.setToggled(stack, false);
                relic.setJumpStartY(stack, 0D);
                relic.setJumpPeakY(stack, 0D);
                relic.setFallingStarted(stack, false);
            }

            if (totalSafeHeight <= 0F && !safeLanding)
                return;

            event.setDistance(Math.max(0F, event.getDistance() - totalSafeHeight));

            if (safeLanding)
                event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onLivingIncomingDamageDealing(LivingIncomingDamageEvent event) {
            if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player || player.level().isClientSide() || event.getEntity() == player || event.getAmount() <= 0F)
                return;

            if (player.onGround() || player.isFallFlying() || player.getAbilities().flying)
                return;

            var bonus = 0D;
            var baseDamage = event.getAmount();

            var impacts = RelicStacks.lookup(player, ModItems.BUNNY_HOPPERS.value(), "jump").stacking("impact_damage_bonus");

            for (var entry : impacts.entries()) {
                var stack = entry.stack();
                var relic = (BunnyHoppersItem) entry.source().relic();

                var jumpStartY = relic.getJumpStartY(stack);
                var jumpPeakY = Math.max(jumpStartY, relic.getJumpPeakY(stack));

                if (relic.getTime(stack) <= 0 || jumpPeakY <= jumpStartY || !TargetingUtils.canHarm(player, event.getEntity(), entry.source().ability()))
                    continue;

                var perBlockBonus = Math.max(0D, entry.contribution());
                var climbedBlocks = jumpPeakY - jumpStartY;
                var localBonus = perBlockBonus * climbedBlocks;

                if (localBonus <= 0D)
                    continue;

                bonus += localBonus;

                entry.source().addExperience("impact_hit", 1D);
                entry.source().addMetric("impact_bonus_damage", baseDamage * localBonus);
            }

            if (bonus <= 0D)
                return;

            event.setAmount((float) (baseDamage * (1D + bonus)));
        }
    }
}

