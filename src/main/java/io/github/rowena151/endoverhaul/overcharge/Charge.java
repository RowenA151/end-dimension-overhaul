package io.github.rowena151.endoverhaul.overcharge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * An item's Overcharge: the uses left (each would-be point of durability spent is one use), the full charge it was
 * given, the id of the charge (a player holds one charge at a time: an item whose id is no longer its holder's is
 * drained), the altar's rune, which {@code PERMANENT} mode raises when a charge taken at the cap is used up, whether it
 * was taken at the cap ({@code capped}), and the item's own glint override from before the charge, put back on drain.
 */
public record Charge(int uses, int full, long id, Optional<ResourceKey<Enchantment>> rune, boolean capped, Optional<Boolean> glint) {
    public static final Codec<Charge> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("uses").forGetter(Charge::uses),
            Codec.INT.fieldOf("full").forGetter(Charge::full),
            Codec.LONG.fieldOf("id").forGetter(Charge::id),
            ResourceKey.codec(Registries.ENCHANTMENT).optionalFieldOf("rune").forGetter(Charge::rune),
            Codec.BOOL.optionalFieldOf("capped", false).forGetter(Charge::capped),
            Codec.BOOL.optionalFieldOf("glint").forGetter(Charge::glint)).apply(i, Charge::new));
    public static final StreamCodec<ByteBuf, Charge> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Charge::uses,
            ByteBufCodecs.VAR_INT, Charge::full,
            ByteBufCodecs.VAR_LONG, Charge::id,
            ByteBufCodecs.optional(ResourceKey.streamCodec(Registries.ENCHANTMENT)), Charge::rune,
            ByteBufCodecs.BOOL, Charge::capped,
            ByteBufCodecs.optional(ByteBufCodecs.BOOL), Charge::glint,
            Charge::new);

    /** This charge with {@code n} more uses spent. */
    public Charge used(int n) {
        return new Charge(Math.max(0, uses - n), full, id, rune, capped, glint);
    }

    /** Uses a charge of {@code levels} gives: {@code base} at {@code cap} levels, in proportion below, times {@code share}. */
    public static int uses(int levels, int cap, int base, double share) {
        if (levels <= 0 || cap <= 0 || share <= 0) return 0;
        double u = (double) base * Math.min(levels, cap) / cap * share;
        return Math.max(1, (int) Math.round(u));
    }
}
