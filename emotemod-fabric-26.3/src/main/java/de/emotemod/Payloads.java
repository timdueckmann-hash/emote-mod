package de.emotemod;

import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Leeres json = Emote stoppen. */
public final class Payloads {
    public record Play(String json) implements CustomPacketPayload {
        public static final Type<Play> ID = new Type<>(Identifier.fromNamespaceAndPath("emotemod", "play"));
        public static final StreamCodec<ByteBuf, Play> CODEC =
                ByteBufCodecs.stringUtf8(Emote.MAX_JSON).map(Play::new, Play::json);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record Sync(UUID player, String json, int elapsed) implements CustomPacketPayload {
        public static final Type<Sync> ID = new Type<>(Identifier.fromNamespaceAndPath("emotemod", "sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Sync::player,
                ByteBufCodecs.stringUtf8(Emote.MAX_JSON), Sync::json,
                ByteBufCodecs.VAR_INT, Sync::elapsed,
                Sync::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }
}
