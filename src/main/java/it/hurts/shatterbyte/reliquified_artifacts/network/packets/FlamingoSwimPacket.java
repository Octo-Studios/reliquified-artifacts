package it.hurts.shatterbyte.reliquified_artifacts.network.packets;

import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.items.charm.HeliumFlamingoItem;
import lombok.AllArgsConstructor;
import lombok.Data;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@Data
@AllArgsConstructor
public class FlamingoSwimPacket implements CustomPacketPayload {
    private final boolean toggled;

    public static final CustomPacketPayload.Type<FlamingoSwimPacket> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ReliquifiedArtifacts.MODID, "swim"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FlamingoSwimPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, FlamingoSwimPacket::isToggled,
            FlamingoSwimPacket::new);

    public void handle(IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var player = ctx.player();
            if (!HeliumFlamingoItem.trySetHoveringAll(player, toggled))
                return;

            if (toggled && !player.isInLiquid()) {
                player.setDeltaMovement(player.getDeltaMovement().add(player.getLookAngle().scale(0.6F)));
                player.hasImpulse = true;
                player.fallDistance = 0F;
            }
        });
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
