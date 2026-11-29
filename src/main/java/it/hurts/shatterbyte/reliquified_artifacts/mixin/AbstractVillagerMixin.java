package it.hurts.shatterbyte.reliquified_artifacts.mixin;

import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.items.hat.VillagerHatItem;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractVillager.class)
public abstract class AbstractVillagerMixin {
    @Shadow
    private Player tradingPlayer;

    @Redirect(method = "notifyTrade", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/trading/MerchantOffer;increaseUses()V"))
    private void reliquified_artifacts$preserveTradeUse(MerchantOffer offer) {
        var player = this.tradingPlayer;

        if (player == null || player.level().isClientSide()) {
            offer.increaseUses();
            return;
        }

        for (var entry : RelicStacks.lookup(player, ModItems.VILLAGER_HAT.value(), "trade_surge").stacking("preserve_chance").entries()) {
            var chance = entry.contribution();

            if (chance > 0D && player.getRandom().nextDouble() < chance) {
                VillagerHatItem.onTradePreserved(player, entry.stack());

                return;
            }
        }

        offer.increaseUses();
    }
}

