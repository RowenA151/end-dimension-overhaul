package io.github.rowena151.endoverhaul.rift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What a loose Rift Gate half carries as an item component: its pair, side, generation and wear. */
public record RiftHalfData(UUID pair, int side, int generation, int moves, boolean broken, String tuning) {
    public static final Codec<RiftHalfData> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("pair").forGetter(RiftHalfData::pair),
            Codec.intRange(0, 1).fieldOf("side").forGetter(RiftHalfData::side),
            Codec.INT.fieldOf("generation").forGetter(RiftHalfData::generation),
            Codec.INT.optionalFieldOf("moves", 0).forGetter(RiftHalfData::moves),
            Codec.BOOL.optionalFieldOf("broken", false).forGetter(RiftHalfData::broken),
            Codec.STRING.optionalFieldOf("tuning", RiftNetwork.END).forGetter(RiftHalfData::tuning)).apply(i, RiftHalfData::new));

    public static final StreamCodec<ByteBuf, RiftHalfData> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RiftHalfData::pair,
            ByteBufCodecs.VAR_INT, RiftHalfData::side,
            ByteBufCodecs.VAR_INT, RiftHalfData::generation,
            ByteBufCodecs.VAR_INT, RiftHalfData::moves,
            ByteBufCodecs.BOOL, RiftHalfData::broken,
            ByteBufCodecs.STRING_UTF8, RiftHalfData::tuning,
            RiftHalfData::new);

    public RiftNetwork.Loose loose() {
        return new RiftNetwork.Loose(pair, side, generation, moves, broken);
    }

    public static RiftHalfData of(RiftNetwork.Loose l, String tuning) {
        return new RiftHalfData(l.pair(), l.side(), l.generation(), l.moves(), l.broken(), tuning);
    }
}
