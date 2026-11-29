package it.hurts.shatterbyte.reliquified_artifacts.items.hat;

import it.hurts.sskirillss.relics.items.relics.base.data.loot.LootTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.loot.misc.LootEntries;
import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.items.base.RAWearableRelicItem;
import it.hurts.sskirillss.relics.utils.RelicStacks;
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
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

import java.util.List;

public class AnglersHatItem extends RAWearableRelicItem {
    private static final TagKey<Item> ANGLERS_HAT_VALUABLES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ReliquifiedArtifacts.MODID, "anglers_hat_valuables"));

    @Override
    public RelicTemplate constructDefaultRelicTemplate() {
        return RelicTemplate.builder()
                .abilities(AbilitiesTemplate.builder()
                        .ability(AbilityTemplate.builder("catch")
                                .rankModifier(1, "quick_bite")
                                .rankModifier(3, "healing")
                                .rankModifier(5, "treasure")
                                .stat(AbilityStatTemplate.builder("chance")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(0.1D, 0.25D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.74963D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("heal")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.ADDITIVE)
                                                .condition(ability -> ability.getRankModifierData("healing").isEnabled())
                                                .build())
                                        .initialValue(0.5D, 2.5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 9.99875D)
                                        .formatValue(value -> MathUtils.round(value, 1))
                                        .build())
                                .stat(AbilityStatTemplate.builder("treasure_chance")
                                        .stacking(AbilityStatStackingTemplate.builder(StatStackingType.PARALLEL)
                                                .condition(ability -> ability.getRankModifierData("treasure").isEnabled())
                                                .build())
                                        .initialValue(0.05D, 0.1D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 0.25015D)
                                        .formatValue(value -> (int) MathUtils.round(value * 100D, 0))
                                        .build())
                                .stat(AbilityStatTemplate.builder("max_casts")
                                        .stacking(StatStackingType.PARALLEL)
                                        .initialValue(1D, 5D)
                                        .targetValue(RelicsScalingModels.MULTIPLICATIVE_BASE.get(), 49.9925D)
                                        .formatValue(value -> (int) MathUtils.round(value, 0))
                                        .build())
                                .experienceSources(ExperienceSourcesTemplate.builder()
                                        .source(ExperienceSourceTemplate.builder("catch").build())
                                        .source(ExperienceSourceTemplate.builder("fish_eaten").build())
                                        .source(ExperienceSourceTemplate.builder("treasure_catch")
                                                .rankModifierVisibilityState("treasure", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .statistic(AbilityStatisticTemplate.builder()
                                        .metric(AbilityMetricTemplate.builder("fish_caught")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("fish_eaten")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("healing_restored")
                                                .formatValue(value -> String.valueOf(MathUtils.round(value, 1)))
                                                .rankModifierVisibilityState("healing", VisibilityState.OBFUSCATED)
                                                .build())
                                        .metric(AbilityMetricTemplate.builder("treasures_caught")
                                                .formatValue(value -> String.valueOf(Math.max(0, (int) MathUtils.round(value, 0))))
                                                .rankModifierVisibilityState("treasure", VisibilityState.OBFUSCATED)
                                                .build())
                                        .build())
                                .build())
                        .build())
                .loot(LootTemplate.builder()
                        .entry(LootEntries.AQUATIC)
                        .build())
                .build();
    }

    @EventBusSubscriber
    public static class CommonEvents {
        @SubscribeEvent
        public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            var item = event.getItem();

            if (!item.is(ItemTags.FISHES) || item.getUseAnimation() != UseAnim.EAT)
                return;

            var quickBite = RelicStacks.of(player, ModItems.ANGLERS_HAT.value(), "catch").any("quick_bite");

            if (!quickBite)
                return;

            var duration = event.getDuration();

            if (duration > 1)
                event.setDuration(Math.max(1, duration / 2));
        }

        @SubscribeEvent
        public static void onUseItemFinish(LivingEntityUseItemEvent.Finish event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide())
                return;

            var item = event.getItem();

            if (!item.is(ItemTags.FISHES) || item.getUseAnimation() != UseAnim.EAT)
                return;

            var lookup = RelicStacks.lookup(player, ModItems.ANGLERS_HAT.value(), "catch");
            var hats = lookup.active(ability -> true);

            if (hats.isEmpty())
                return;

            var quickBite = hats.withRank("quick_bite");
            var source = quickBite.isEmpty() ? hats.getController() : quickBite.getController();

            source.addMetric("fish_eaten", 1D);
            source.addExperience("fish_eaten", 1D);

            for (var entry : lookup.stacking("heal").entries()) {
                var heal = (float) entry.contribution();

                if (heal <= 0F)
                    continue;

                var beforeHealth = player.getHealth();

                player.heal(heal);

                var restoredHealth = Math.max(0F, player.getHealth() - beforeHealth);

                if (restoredHealth > 0F)
                    entry.source().addMetric("healing_restored", restoredHealth);
            }
        }

        @SubscribeEvent
        public static void onItemFished(ItemFishedEvent event) {
            var player = event.getEntity();
            var level = player.getCommandSenderWorld();

            if (!(level instanceof ServerLevel serverLevel))
                return;

            var entries = RelicStacks.of(player, ModItems.ANGLERS_HAT.value(), "catch");
            var best = entries.best(entry -> entry.stat("chance"));
            var source = best == null ? entries.getControllerStack() : best.entry().stack();

            for (var entry : entries)
                handleFished(event, player, serverLevel, entry, entry.stack() == source ? event.getDrops().size() : 0);
        }

        private static void handleFished(ItemFishedEvent event, Player player, ServerLevel serverLevel, RelicStacks.Entry entry, int catches) {
            var stack = entry.stack();
            var ability = entry.ability();
            var relicData = entry.relicData();
            var random = serverLevel.getRandom();
            var treasures = 0;
            var treasureChance = 0D;
            var valuables = List.<Item>of();

            if (ability.getRankModifierData("treasure").isEnabled()) {
                treasureChance = Math.max(0D, Math.min(1D, ability.getStatData("treasure_chance").getValue()));

                if (treasureChance > 0D) {
                    valuables = BuiltInRegistries.ITEM.getTag(ANGLERS_HAT_VALUABLES)
                            .stream()
                            .flatMap(holderSet -> holderSet.stream().map(Holder::value))
                            .filter(item -> !item.getDefaultInstance().is(ItemTags.FISHES))
                            .toList();

                    if (!valuables.isEmpty())
                        for (var i = 0; i < event.getDrops().size(); i++) {
                            var drop = event.getDrops().get(i);

                            if (!drop.is(ItemTags.FISHES) || random.nextDouble() > treasureChance)
                                continue;

                            var replacement = valuables.get(random.nextInt(valuables.size())).getDefaultInstance();

                            if (replacement.is(ItemTags.FISHES))
                                continue;

                            replacement.setCount(drop.getCount());
                            event.getDrops().set(i, replacement);
                            treasures++;
                        }
                }
            }

            var chance = Math.max(0D, Math.min(1D, ability.getStatData("chance").getValue()));
            var maxCasts = Math.max(0, (int) MathUtils.round(ability.getStatData("max_casts").getValue(), 0));

            if (chance > 0D && maxCasts > 0) {
                var rolls = MathUtils.multicast(random, chance, maxCasts);

                if (rolls > 0) {
                    var lootTable = serverLevel.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);

                    var lootParams = new LootParams.Builder(serverLevel)
                            .withParameter(LootContextParams.ORIGIN, player.position())
                            .withParameter(LootContextParams.TOOL, stack)
                            .withParameter(LootContextParams.THIS_ENTITY, player)
                            .create(LootContextParamSets.FISHING);

                    var fishingHook = event.getHookEntity();

                    for (var i = 0; i < rolls; i++)
                        for (var itemstack : lootTable.getRandomItems(lootParams)) {
                            catches++;

                            var reward = itemstack;

                            if (!valuables.isEmpty() && reward.is(ItemTags.FISHES) && random.nextDouble() <= treasureChance) {
                                var replacement = valuables.get(random.nextInt(valuables.size())).getDefaultInstance();

                                if (!replacement.is(ItemTags.FISHES)) {
                                    replacement.setCount(reward.getCount());
                                    reward = replacement;
                                    treasures++;
                                }
                            }

                            var itementity = new ItemEntity(serverLevel, fishingHook.getX(), fishingHook.getY(), fishingHook.getZ(), reward);

                            var x = player.getX() - fishingHook.getX();
                            var y = player.getY() - fishingHook.getY();
                            var z = player.getZ() - fishingHook.getZ();

                            itementity.setDeltaMovement(x * 0.1, y * 0.1 + Math.sqrt(Math.sqrt(x * x + y * y + z * z)) * 0.08, z * 0.1);

                            serverLevel.addFreshEntity(itementity);
                            serverLevel.addFreshEntity(new ExperienceOrb(serverLevel, player.getX(), player.getY() + 0.5, player.getZ() + 0.5, random.nextInt(6) + 1));
                        }
                }
            }

            if (catches > 0) {
                ability.getStatisticData().getMetricData("fish_caught").addValue(catches);
                relicData.getLevelingData().addExperience("catch", "catch", catches);
            }

            if (treasures > 0) {
                ability.getStatisticData().getMetricData("treasures_caught").addValue(treasures);
                relicData.getLevelingData().addExperience("catch", "treasure_catch", treasures);
            }
        }
    }
}

