package it.hurts.shatterbyte.reliquified_artifacts.network.packets;

import artifacts.registry.ModItems;
import it.hurts.shatterbyte.reliquified_artifacts.ReliquifiedArtifacts;
import it.hurts.shatterbyte.reliquified_artifacts.items.feet.SteadfastSpikesItem;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import lombok.AllArgsConstructor;
import lombok.Data;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import javax.annotation.Nonnull;

@Data
@AllArgsConstructor
public class SteadfastSpikesPacket implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SteadfastSpikesPacket> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ReliquifiedArtifacts.MODID, "spikes"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SteadfastSpikesPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public void encode(RegistryFriendlyByteBuf buf, SteadfastSpikesPacket packet) {
        }

        @Nonnull
        @Override
        public SteadfastSpikesPacket decode(@Nonnull RegistryFriendlyByteBuf buf) {
            return new SteadfastSpikesPacket();
        }
    };

    public void handle(IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var player = ctx.player();

            var lookup = RelicStacks.lookup(player, ModItems.STEADFAST_SPIKES.value(), "wall_slide");
            var stacks = lookup.active(data -> data.getMode().equals("enabled"));

            if (stacks.isEmpty())
                return;

            player.fallDistance = 0;

            var gameTime = player.level().getGameTime();

            var protection = lookup.stacking("damage_resistance").entries();
            var source = protection.isEmpty() ? stacks.getController() : protection.getFirst().source();

            for (var entry : stacks) {
                var relic = (SteadfastSpikesItem) entry.relic();
                var stack = entry.stack();

                if (relic.getLastSlideTick(stack) == gameTime)
                    continue;

                relic.setLastSlideTick(stack, gameTime);

                if (stack != source.stack())
                    continue;

                var ticks = relic.getSlideTicks(stack) + 1;
                var seconds = ticks / 20;

                if (seconds > 0) {
                    entry.addExperience("wall_slide_time", seconds);
                    entry.addMetric("wall_slide_time", seconds);

                    ticks %= 20;
                }

                relic.setSlideTicks(stack, ticks);
            }
        });
    }
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
