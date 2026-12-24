package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlock;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.dungeon.Tune;
import io.github.rowena151.endoverhaul.dungeon.WarrenTune;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The Chime Warren's walled-up store (docs/23) and what stands before it in the work room it opens from: four bars let into the
 * wall beside its doorway, from the longest to the shortest, and over the doorway a row of chimes, each hung as low as its bar is
 * tall. {@link WarrenTune} is what they do.
 */
final class HallsVoice {
    private HallsVoice() {}

    static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/chime_warren"));

    /** The bars' places in the wall it shares with the work room, in its own frame. */
    static List<BoundingBox> cuts() {
        List<BoundingBox> out = new ArrayList<>();
        for (int k = 1; k <= Tune.BARS; k++) out.add(new BoundingBox(WarrenTune.barU(k), 1, WarrenTune.WALL_V, WarrenTune.barU(k), Tune.BARS + 1, WarrenTune.WALL_V));
        return out;
    }

    private static BlockState crystal(Block block, Direction to) {
        return block.defaultBlockState().setValue(AmethystClusterBlock.FACING, to);
    }

    static void wall(TrialHallsPiece p) {
        int door = WarrenTune.WALL_V, half = TrialHalls.DOOR_HALF, high = TrialHalls.DOOR_HIGH;
        // nothing of the work room's own stands before it, nor crystal pillars in its corners beside the bars
        int wide = WarrenTune.barU(Tune.BARS);
        for (int u = -wide; u <= wide; u++) for (int v = WarrenTune.CHIME_V - 1; v <= WarrenTune.CHIME_V; v++) for (int y = 1; y <= WarrenTune.TOP; y++) p.set(u, y, v, RuinBuild.AIR);
        // its frame is dark, not crystal like every other door's: only the bars are
        for (int u = -half - 1; u <= half + 1; u++) for (int y = 1; y <= high + 1; y++) {
            boolean way = Math.abs(u) <= half && y <= high;
            p.set(u, y, door, !way ? p.look.worn() : p.roll(u, y, door, 150) < 0.45 ? ModEndStone.CRACKED_END_STONE_BRICKS.get().defaultBlockState() : ModEndStone.END_COBBLESTONE.get().defaultBlockState());
        }
        for (int k = 1; k <= Tune.BARS; k++) {
            int u = WarrenTune.barU(k);
            for (int y = 1; y <= Tune.BARS + 1; y++) {
                p.set(u > 0 ? wide - 1 : 1 - wide, y, door, p.look.dado()); // pale between the two
                p.set(u, y, door, y <= k ? Blocks.AMETHYST_BLOCK.defaultBlockState() : y == k + 1 ? crystal(Blocks.AMETHYST_CLUSTER, Direction.UP) : RuinBuild.AIR);
                p.set(u, y, door + 1, p.look.dado());
            }
        }
        int[] notes = Tune.of(p.room.salt() * 0x9E3779B97F4A7C15L ^ p.at(0, 0, 0).asLong());
        for (int i = 0; i < notes.length; i++) {
            int u = WarrenTune.chimeU(i), low = WarrenTune.TOP + 1 - notes[i];
            p.set(u, low, WarrenTune.CHIME_V, Blocks.AMETHYST_BLOCK.defaultBlockState());
            for (int y = low + 1; y <= WarrenTune.TOP; y++) p.set(u, y, WarrenTune.CHIME_V, p.chain());
        }
        inside(p, notes);
    }

    /** What they put by: finished crystal on its stands, two urns, and the vault. */
    private static void inside(TrialHallsPiece p, int[] notes) {
        int back = WarrenTune.VAULT_V, half = TrialHalls.Kind.VOICE.half;
        for (int s = -1; s <= 1; s += 2) {
            for (int y = 1; y <= 2; y++) p.set(half * s, y, back, Blocks.AMETHYST_BLOCK.defaultBlockState());
            p.set(half * s, 3, back, crystal(Blocks.AMETHYST_CLUSTER, Direction.UP));
            p.set(s, 1, back, RuinBuild.slab(p.look.slab(), false));
            p.set(half * s, 1, 2, p.look.worn());
            p.set(half * s, 2, 2, crystal(s < 0 ? Blocks.LARGE_AMETHYST_BUD : Blocks.AMETHYST_CLUSTER, Direction.UP));
            p.urn(half * s, 1, 1);
        }
        // a prize is never in the dark, but one soft light is enough: froglights in so small and pale a room blind whoever opens it
        p.set(0, 3, back + 1, ModGravity.UPFALL_CRYSTAL.get().defaultBlockState());
        BlockPos at = p.at(0, 1, back);
        p.set(0, 1, back, ModEnchanting.CRACKED_VAULT.get().defaultBlockState().setValue(CrackedVaultBlock.FACING, Direction.NORTH));
        if (p.inClip(0, 1, back) && p.level().getBlockEntity(at) instanceof CrackedVaultBlockEntity v) {
            v.setLoot(LOOT);
            v.setTune(new WarrenTune(notes, false));
        }
    }
}
