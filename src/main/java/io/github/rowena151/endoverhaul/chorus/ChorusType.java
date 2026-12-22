package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The three kinds of chorus (Rowen, 2026-12-16): plain (vanilla's chorus), stable (Stabilised Chorus) and unstable
 * (hot pink to near-black, blinks). Each has its own stem, flower, fruit, Grove Sprout, Chorus Litter (with an item
 * tag of its own) and two pith-tree shapes ({@link ChorusTreeFeature.Shape}).
 */
public enum ChorusType implements net.minecraft.util.StringRepresentable {
    PLAIN, STABLE, UNSTABLE;

    /** Every kind of Chorus Litter (all three types). */
    public static final TagKey<Item> ANY_LITTER = TagKey.create(Registries.ITEM, EndOverhaul.id("chorus_litter"));

    @Override
    public String getSerializedName() {
        return id();
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** This type's own Chorus Litter item tag, {@code endoverhaul:chorus_litter/<type>}. */
    public TagKey<Item> litterTag() {
        return TagKey.create(Registries.ITEM, EndOverhaul.id("chorus_litter/" + id()));
    }

    public Block plant() {
        return switch (this) {
            case PLAIN -> Blocks.CHORUS_PLANT;
            case STABLE -> ModChorus.STABILISED_CHORUS_PLANT.get();
            case UNSTABLE -> ModChorus.UNSTABLE_CHORUS_PLANT.get();
        };
    }

    public Block flower() {
        return switch (this) {
            case PLAIN -> Blocks.CHORUS_FLOWER;
            case STABLE -> ModChorus.STABILISED_CHORUS_FLOWER.get();
            case UNSTABLE -> ModChorus.UNSTABLE_CHORUS_FLOWER.get();
        };
    }

    public Item fruit() {
        return switch (this) {
            case PLAIN -> Items.CHORUS_FRUIT;
            case STABLE -> ModItems.STABILISED_CHORUS_FRUIT.get();
            case UNSTABLE -> ModChorus.UNSTABLE_CHORUS_FRUIT.get();
        };
    }

    public Block sprout() {
        return switch (this) {
            case PLAIN -> ModBloom.GROVE_SPROUT.get();
            case STABLE -> ModChorus.STABLE_GROVE_SPROUT.get();
            case UNSTABLE -> ModChorus.UNSTABLE_GROVE_SPROUT.get();
        };
    }

    public Block litter() {
        return switch (this) {
            case PLAIN -> ModChorusWood.CHORUS_LITTER.get();
            case STABLE -> ModChorus.STABLE_CHORUS_LITTER.get();
            case UNSTABLE -> ModChorus.UNSTABLE_CHORUS_LITTER.get();
        };
    }

    /** The type of a chorus stem or flower, or null if {@code s} is neither. */
    public static @Nullable ChorusType of(BlockState s) {
        for (ChorusType t : values()) if (s.is(t.plant()) || s.is(t.flower())) return t;
        return null;
    }

    /** The type of anything that turns with the grove: a stem, a flower or a pith tree's fronds; or null. */
    public static @Nullable ChorusType living(BlockState s) {
        return s.getBlock() instanceof ChorusFrondsBlock ? s.getValue(ChorusFrondsBlock.TYPE) : of(s);
    }

    /** {@code s} (living chorus) as {@code to}, keeping its shape: joins, flower age, bloom. */
    public static BlockState turned(BlockState s, ChorusType to) {
        if (s.getBlock() instanceof ChorusFrondsBlock) return s.setValue(ChorusFrondsBlock.TYPE, to);
        ChorusType t = of(s);
        return t == null ? s : (s.is(t.flower()) ? to.flower() : to.plant()).withPropertiesOf(s);
    }

    /** Whether {@code s} is any type's Chorus Litter carpet. */
    public static boolean isLitter(BlockState s) {
        for (ChorusType t : values()) if (s.is(t.litter())) return true;
        return false;
    }
}
