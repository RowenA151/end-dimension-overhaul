package io.github.rowena151.endoverhaul.stray;

import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** What a doorway and its hall are built of: the cave they strayed into shows in both. */
public enum StraySkin {
    GROTTO(UnderBiomes.WEEPING_GROTTO, StrayGround.Lie.BASINS, ModGround.VOID_SLATE_TILES, ModGround.POLISHED_VOID_SLATE, ModGround.COBBLED_VOID_SLATE, () -> Blocks.END_STONE,
            ModUnder.WEEPING_STONE, ModGround.VOID_SLATE_BRICKS, ModGround.VOID_SLATE_BRICK_WALL, ModTearPond.PALE_FROGLIGHT),
    CRYSTAL(UnderBiomes.CRYSTAL_HOLLOW, StrayGround.Lie.PLATES, () -> Blocks.END_STONE_BRICKS, () -> Blocks.CALCITE, ModEndStone.CRACKED_END_STONE_BRICKS, () -> Blocks.END_STONE,
            () -> Blocks.AMETHYST_BLOCK, () -> Blocks.END_STONE_BRICKS, () -> Blocks.END_STONE_BRICK_WALL, ModTearPond.VIOLET_FROGLIGHT),
    LANTERN(UnderBiomes.LANTERN_HOLLOW, StrayGround.Lie.ROOT, () -> Blocks.END_STONE_BRICKS, ModEndStone.CHISELED_END_STONE_BRICKS, ModEndStone.MOSSY_END_STONE_BRICKS, () -> Blocks.END_STONE,
            ModGround.CHORUS_LOAM, ModEndStone.MOSSY_END_STONE_BRICKS, ModEndStone.MOSSY_END_STONE_BRICK_WALL, ModTearPond.VIOLET_FROGLIGHT),
    HEART(UnderBiomes.HEART_HOLLOW, StrayGround.Lie.CHAMBERS, () -> Blocks.END_STONE_BRICKS, ModGround.VOID_SLATE_TILES, ModEndStone.CRACKED_END_STONE_BRICKS, () -> Blocks.END_STONE,
            ModGround.VOID_SLATE, ModGround.POLISHED_VOID_SLATE, ModGround.POLISHED_VOID_SLATE_WALL, ModTearPond.VIOLET_FROGLIGHT),
    BREACH(UnderBiomes.DEEP_BREACH, StrayGround.Lie.TEAR, ModGround.VOID_SLATE_BRICKS, ModGround.VOID_SLATE_TILES, ModGround.COBBLED_VOID_SLATE, ModGround.VOID_SLATE,
            () -> Blocks.SCULK, ModGround.POLISHED_VOID_SLATE, ModGround.POLISHED_VOID_SLATE_WALL, ModTearPond.TEAL_FROGLIGHT);

    /** The cave biome's id. */
    public final String biome;
    /** How its arena's floor lies. */
    public final StrayGround.Lie lie;
    private final Supplier<? extends Block> floor, accent, worn, rock, vein, pillar, wall, lamp;

    StraySkin(String biome, StrayGround.Lie lie, Supplier<? extends Block> floor, Supplier<? extends Block> accent, Supplier<? extends Block> worn, Supplier<? extends Block> rock,
            Supplier<? extends Block> vein, Supplier<? extends Block> pillar, Supplier<? extends Block> wall, Supplier<? extends Block> lamp) {
        this.biome = biome;
        this.lie = lie;
        this.floor = floor;
        this.accent = accent;
        this.worn = worn;
        this.rock = rock;
        this.vein = vein;
        this.pillar = pillar;
        this.wall = wall;
        this.lamp = lamp;
    }

    /** The ground its Trial Core names, for the hall's own themes. */
    public String ground() {
        return biome.replace(":", ":strayed/");
    }

    /** The skin of a cave biome, or null for any other place. */
    public static StraySkin of(String biome) {
        for (StraySkin s : values()) if (s.biome.equals(biome)) return s;
        return null;
    }

    public BlockState floor() {
        return floor.get().defaultBlockState();
    }

    /** Rings, plates and thresholds. */
    public BlockState accent() {
        return accent.get().defaultBlockState();
    }

    /** What the floor turns into where it has crumbled. */
    public BlockState worn() {
        return worn.get().defaultBlockState();
    }

    /** The torn rock under a platform. */
    public BlockState rock() {
        return rock.get().defaultBlockState();
    }

    /** The cave's own stone, in patches through rock and floor. */
    public BlockState vein() {
        return vein.get().defaultBlockState();
    }

    public BlockState pillar() {
        return pillar.get().defaultBlockState();
    }

    /** The ribs of the domes: pale wherever the walls are dark, or nobody would see them against the void. */
    public BlockState rib() {
        return this == GROTTO || this == HEART ? Blocks.END_STONE_BRICKS.defaultBlockState() : pillar();
    }

    public BlockState wall() {
        return wall.get().defaultBlockState();
    }

    public BlockState lamp() {
        return lamp.get().defaultBlockState();
    }
}
