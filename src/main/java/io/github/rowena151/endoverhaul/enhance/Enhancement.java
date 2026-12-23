package io.github.rowena151.endoverhaul.enhance;

import com.mojang.serialization.Codec;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModPinstone;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The seven enhancements (Rowen, 2026-12-23), each with the material that gives it once a creature has charged it. */
public enum Enhancement implements StringRepresentable {
    ANCHORED(0x7A5AA8, ModItems.DRAGON_SCALE),
    DRIFT(0x6FD8D8, ModShelf.DRIFT_CRYSTAL_ITEM),
    UPFALL(0xC9A8E8, ModGravity.UPFALL_SHARD),
    CHAINED(0x9AA3B5, () -> Items.CHAIN),
    PINNED(0x8C93A0, ModPinstone.PINSTONE_ITEM),
    REBOUND(0xB07CC6, () -> Items.SHULKER_SHELL),
    HUSHED(0xD8D2E0, ModPrey.MOTH_DUST);

    public static final Codec<Enhancement> CODEC = StringRepresentable.fromEnum(Enhancement::values);
    public static final StreamCodec<ByteBuf, Enhancement> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], Enhancement::ordinal);

    /** The highest an enhancement goes, however often it is put on. */
    public static final int MOST = 3;

    private final String id = name().toLowerCase(Locale.ROOT);
    private final int color;
    private final Supplier<? extends Item> material;

    Enhancement(int color, Supplier<? extends Item> material) {
        this.color = color;
        this.material = material;
    }

    public Item material() {
        return material.get().asItem();
    }

    public int color() {
        return color;
    }

    /** The one {@code stack}'s item gives, charged or not; null for anything else. */
    @Nullable
    public static Enhancement of(ItemStack stack) {
        if (!stack.isEmpty()) for (Enhancement e : values()) if (stack.is(e.material())) return e;
        return null;
    }

    /** Its name, with the level in roman figures from II on. */
    public MutableComponent title(int level) {
        MutableComponent name = Component.translatable("enhancement.endoverhaul." + id);
        return level > 1 ? name.append(" ").append(Component.translatable("enchantment.level." + level)) : name;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
