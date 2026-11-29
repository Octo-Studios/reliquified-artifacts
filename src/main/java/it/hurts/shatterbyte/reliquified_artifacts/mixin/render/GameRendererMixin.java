package it.hurts.shatterbyte.reliquified_artifacts.mixin.render;

import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.items.hat.NightVisionGogglesItem;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.StatStacking;
import it.hurts.sskirillss.relics.utils.RelicStacks;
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

        var copies = RelicStacks.forStat(player, ModItems.NIGHT_VISION_GOGGLES.value(), "vision", "amount")
                .filter(entry -> entry.ability().getOverallProgress() >= 1D || ((NightVisionGogglesItem) entry.relic()).isNightVision(player.getActiveEffects()));

        StatStacking.fromParticipants(copies, "amount").total().ifPresent(scale -> cir.setReturnValue((float) scale));
    }
}
