package it.hurts.shatterbyte.reliquified_artifacts.items.base;

import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.init.RADataComponent;
import it.hurts.sskirillss.relics.items.relics.base.WearableRelicItem;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public abstract class RAWearableRelicItem extends WearableRelicItem {
    // Probably need to find a better way to do this thing
    public static UUID getOrCreateEffectSourceId(ItemStack stack) {
        var id = stack.get(RADataComponent.EFFECT_SOURCE_ID.get());

        if (id == null) {
            id = UUID.randomUUID();

            stack.set(RADataComponent.EFFECT_SOURCE_ID.get(), id);
        }

        return id;
    }

    public static ItemStack resolveEffectSource(Player owner, ItemStack source, String ability) {
        var id = source.get(RADataComponent.EFFECT_SOURCE_ID.get());

        if (id == null)
            return ItemStack.EMPTY;

        var copies = RelicStacks.lookup(owner, source.getItem(), ability).located();

        if (copies.contains(source))
            return source;

        var matching = copies.filter(entry -> id.equals(entry.stack().get(RADataComponent.EFFECT_SOURCE_ID.get())));

        return matching.size() == 1 ? matching.getControllerStack() : ItemStack.EMPTY;
    }

    @Override
    public String getConfigRoute() {
        return ReliquifiedArtifacts.MODID;
    }

    @Override
    public @Nullable String getURI(LivingEntity entity, ItemStack stack) {
        return "https://shatterbyte.com/docs/mods/reliquified-artifacts/relics/" + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() + "/";
    }
}