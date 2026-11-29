package it.hurts.shatterbyte.reliquified_artifacts.network.packets;

import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.items.feet.BunnyHoppersItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import javax.annotation.Nonnull;

public class PowerJumpPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PowerJumpPacket> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ReliquifiedArtifacts.MODID, "power_jump"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PowerJumpPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public void encode(RegistryFriendlyByteBuf buf, PowerJumpPacket packet) {
        }

        @Nonnull
        @Override
        public PowerJumpPacket decode(@Nonnull RegistryFriendlyByteBuf buf) {
            return new PowerJumpPacket();
        }
    };

    public void handle(IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var player = ctx.player();
            var sources = BunnyHoppersItem.jumpSources(player);
            var duration = BunnyHoppersItem.getMaxDurationTicks(sources);

            for (var entry : sources)
                ((BunnyHoppersItem) entry.relic()).registerPowerJumpTick(player, entry.stack(), duration);
        });
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
