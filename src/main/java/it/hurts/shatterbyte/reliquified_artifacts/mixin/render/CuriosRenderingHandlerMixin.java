package it.hurts.shatterbyte.reliquified_artifacts.mixin.render;

import artifacts.neoforge.integration.curios.CuriosRenderingHandler;
import it.hurts.shatterbyte.reliquified_artifacts.items.base.RAWearableRelicItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = CuriosRenderingHandler.class, remap = false)
public class CuriosRenderingHandlerMixin {
    @Redirect(
            method = "lambda$renderArm$1",
            at = @At(value = "CONSTANT", args = "classValue=artifacts.item.WearableArtifactItem")
    )
    private static boolean reliquified_artifacts$canRenderArtifactInFirstPerson(Object item, Class<?> wearableType) {
        return wearableType.isInstance(item) || item instanceof RAWearableRelicItem;
    }
}
