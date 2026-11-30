package it.hurts.shatterbyte.reliquified_artifacts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.hurts.shatterbyte.reliquified_artifacts.items.charm.HeliumFlamingoItem;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public class PlayerMixin {
    @ModifyExpressionValue(
            method = "updatePlayerPose",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSwimming()Z")
    )
    private boolean reliquified_artifacts$useHoverPose(boolean swimming) {
        return swimming || HeliumFlamingoItem.isAnyHovering((Player) (Object) this);
    }
}
