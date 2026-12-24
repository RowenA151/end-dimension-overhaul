package io.github.rowena151.endoverhaul.enhance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** A creature at work on a material: what it was given, by whom, when it began (game time) and when it is done. Saved, so nothing is lost with the world shut halfway. */
public record Charge(ItemStack of, Optional<UUID> giver, long from, long until) {
    public static final Charge NONE = new Charge(ItemStack.EMPTY, Optional.empty(), 0, 0);
    public static final Codec<Charge> CODEC = RecordCodecBuilder.create(i -> i.group(ItemStack.OPTIONAL_CODEC.fieldOf("of").forGetter(Charge::of),
            UUIDUtil.CODEC.optionalFieldOf("giver").forGetter(Charge::giver), Codec.LONG.fieldOf("from").forGetter(Charge::from),
            Codec.LONG.fieldOf("until").forGetter(Charge::until)).apply(i, Charge::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Charge> STREAM_CODEC = StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, Charge::of,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Charge::giver, ByteBufCodecs.VAR_LONG, Charge::from, ByteBufCodecs.VAR_LONG, Charge::until, Charge::new);

    /** How far along it is, 0 to 1. */
    public float done(double now) {
        return until <= from ? 1 : (float) Math.clamp((now - from) / (until - from), 0, 1);
    }
}
