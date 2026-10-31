package it.hurts.shatterbyte.reliquified_artifacts.mixin.render;

import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.items.hat.NightVisionGogglesItem;
import it.hurts.sskirillss.relics.utils.RelicStackingUtils;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getNightVisionScale", at = @At("HEAD"), cancellable = true)
    private static void getNightVisionScale(LivingEntity entity, float gamma, CallbackInfoReturnable<Float> cir) {
        if (!(entity instanceof Player player))
            return;

        var scale = 0D;
        var found = false;

        for (var entry : RelicStackingUtils.stacks(player, ModItems.NIGHT_VISION_GOGGLES.value(), "vision", data -> data.getMode().equals("enabled"))) {
            if (!entry.ability().isMaxLevel() && !((NightVisionGogglesItem) entry.relic()).isNightVision(player.getActiveEffects()))
                continue;

            found = true;
            scale = Math.max(scale, entry.stat("amount"));
        }

        if (found)
            cir.setReturnValue((float) scale);
    }
}