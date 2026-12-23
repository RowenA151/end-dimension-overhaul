package io.github.rowena151.endoverhaul.enhance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a shot carries of the weapon that sent it: its enhancements, whether it was a full draw, walls it may still bounce
 * off, and whether it hangs in the air. Clients know it too, or they would see it stick and drop where it doesn't.
 */
public record Shot(Enhancements on, boolean full, int bounces, boolean hung) {
    public static final Shot NONE = new Shot(Enhancements.NONE, false, 0, false);
    public static final Codec<Shot> CODEC = RecordCodecBuilder.create(i -> i.group(
            Enhancements.CODEC.fieldOf("on").forGetter(Shot::on), Codec.BOOL.fieldOf("full").forGetter(Shot::full),
            Codec.INT.fieldOf("bounces").forGetter(Shot::bounces), Codec.BOOL.fieldOf("hung").forGetter(Shot::hung)).apply(i, Shot::new));
    public static final StreamCodec<ByteBuf, Shot> STREAM_CODEC = StreamCodec.composite(Enhancements.STREAM_CODEC, Shot::on, ByteBufCodecs.BOOL, Shot::full,
            ByteBufCodecs.VAR_INT, Shot::bounces, ByteBufCodecs.BOOL, Shot::hung, Shot::new);

    public Shot bounced() {
        return new Shot(on, full, bounces - 1, hung);
    }

    public Shot hang(boolean hangs) {
        return new Shot(on, full, bounces, hangs);
    }
}
