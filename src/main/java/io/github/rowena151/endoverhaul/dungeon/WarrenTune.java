package io.github.rowena151.endoverhaul.dungeon;

import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlock;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.under.CrystalBars;
import io.github.rowena151.endoverhaul.under.CrystalChoir;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * The tune a walled-up store of the Chime Warren waits for (docs/23). It hangs before the doorway as a row of chimes, each as far
 * down as its bar beside the door is tall; it hums itself to whoever comes near or touches it, and played on the bars it brings
 * the wall down. The store's vault keeps it ({@link CrackedVaultBlockEntity#tune}) and stays shut until then, so digging in gains nothing.
 *
 * <p>Everything is told from the vault: {@code u} to the right of whoever stands at it looking out, {@code v} into the store from
 * its doorway's inner side, y over the floor, as in the store's own room ({@code structure.HallsVoice} builds it).
 */
public final class WarrenTune {
    /** The vault's v, the wall's and the chimes'; the highest the chimes hang; and how far from its vault anything of a store lies. */
    public static final int VAULT_V = 4, WALL_V = -1, CHIME_V = -2, TOP = 6;
    private static final int REACH = 9;
    /** A held button rings a bar over and over: the same note again within this many ticks is still the one. */
    private static final int HELD = 12;

    private final int[] notes;
    private boolean played;
    private int heard, lastNote;
    /** When a bar was last played, when it last hummed, when the tune that sounds now began (-1: none does). */
    private long last = Long.MIN_VALUE / 2, hummed = Long.MIN_VALUE / 2, sounding = -1;
    private final Set<UUID> near = new HashSet<>();

    public WarrenTune(int[] notes, boolean played) {
        this.notes = notes.clone();
        this.played = played;
    }

    public int[] notes() {
        return notes.clone();
    }

    /** Whether it has been played, and the wall is coming down. */
    public boolean played() {
        return played;
    }

    /** How many of its notes have been played in a row. */
    public int heard() {
        return heard;
    }

    // ---------------------------------------------------------------- where things are

    /** The {@code u} of bar {@code length} (1 to 4): the longest to the left of whoever looks at the door, two on either side with wall between them. */
    public static int barU(int length) {
        return switch (length) {
            case 4 -> 5;
            case 3 -> 3;
            case 2 -> -3;
            default -> -5;
        };
    }

    /** The {@code u} of the {@code i}th chime, read from the left. */
    public static int chimeU(int i) {
        return Tune.NOTES / 2 - i;
    }

    /** What the doorway was walled up with: all that falls. */
    public static boolean fill(BlockState b) {
        return b.is(ModEndStone.END_COBBLESTONE.get()) || b.is(ModEndStone.CRACKED_END_STONE_BRICKS.get());
    }

    private static BlockPos cell(BlockPos vault, Direction out, int u, int y, int v) {
        return vault.relative(out, VAULT_V - v).relative(out.getClockWise(), u).above(y - 1);
    }

    /** Where the bar {@code length} blocks tall has its foot, for the store whose vault stands at {@code vault} and faces {@code out}. */
    public static BlockPos bar(BlockPos vault, Direction out, int length) {
        return cell(vault, out, barU(length), 1, WALL_V);
    }

    public BlockPos chime(BlockPos vault, Direction out, int i) {
        return cell(vault, out, chimeU(i), TOP + 1 - notes[i], CHIME_V);
    }

    /** The walled-up doorway, from the top course down. */
    public static List<BlockPos> wall(BlockPos vault, Direction out) {
        List<BlockPos> cells = new ArrayList<>();
        for (int y = TrialHalls.DOOR_HIGH; y >= 1; y--) for (int u = -TrialHalls.DOOR_HALF; u <= TrialHalls.DOOR_HALF; u++) cells.add(cell(vault, out, u, y, WALL_V));
        return cells;
    }

    private interface Found {
        boolean at(BlockPos vault, Direction out, CrackedVaultBlockEntity store, WarrenTune tune);
    }

    /** Goes through the stores still walled up round {@code pos} until {@code f} says it was the one. */
    private static boolean find(ServerLevel level, BlockPos pos, Found f) {
        for (int cx = pos.getX() - REACH >> 4; cx <= pos.getX() + REACH >> 4; cx++)
            for (int cz = pos.getZ() - REACH >> 4; cz <= pos.getZ() + REACH >> 4; cz++) {
                LevelChunk c = level.getChunkSource().getChunkNow(cx, cz);
                if (c == null) continue;
                for (var be : c.getBlockEntities().values())
                    if (be instanceof CrackedVaultBlockEntity v && v.tune() != null && !v.tune().played && v.getBlockPos().closerThan(pos, REACH * 2)
                            && f.at(v.getBlockPos(), v.getBlockState().getValue(CrackedVaultBlock.FACING), v, v.tune())) return true;
            }
        return false;
    }

    // ---------------------------------------------------------------- playing

    /** Whether the block at {@code pos} is one of the chimes of a tune, which then sounds. */
    public static boolean touch(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.AMETHYST_BLOCK) && find(level, pos, (vault, out, store, t) -> {
            for (int i = 0; i < t.notes.length; i++) if (t.chime(vault, out, i).equals(pos)) {
                if (t.sounding < 0) t.sounding = level.getGameTime() + 1;
                return true;
            }
            return false;
        });
    }

    /** The bar of a walled-up store that {@code pos} is part of, if somebody took the crystal off its end; or null. */
    public static CrystalBars.Bar bare(ServerLevel level, BlockPos pos) {
        CrystalBars.Bar[] out = {null};
        find(level, pos, (vault, facing, store, t) -> {
            for (int k = 1; k <= Tune.BARS; k++) {
                BlockPos foot = bar(vault, facing, k);
                if (foot.getX() != pos.getX() || foot.getZ() != pos.getZ()) continue;
                CrystalBars.Bar b = CrystalBars.bare(level, foot);
                if (b != null && pos.getY() >= foot.getY() && pos.getY() < foot.getY() + b.tall()) out[0] = b;
            }
            return out[0] != null;
        });
        return out[0];
    }

    /** Tells the store it belongs to that the bar standing on {@code foot} was played: {@code length} is the note it gave. */
    public static void play(ServerLevel level, BlockPos foot, int length) {
        find(level, foot, (vault, out, store, t) -> {
            for (int k = 1; k <= Tune.BARS; k++) if (bar(vault, out, k).equals(foot)) {
                t.hear(level, vault, out, store, length);
                return true;
            }
            return false;
        });
    }

    private void hear(ServerLevel level, BlockPos vault, Direction out, CrackedVaultBlockEntity store, int note) {
        long now = level.getGameTime();
        boolean held = note == lastNote && now - last < HELD;
        last = hummed = now;
        lastNote = note;
        sounding = -1; // it listens
        if (held) return;
        int before = heard;
        heard = Tune.next(notes, heard, note);
        // every note that fits lights its chime; one that doesn't puts the others out
        dim(level, vault, out, heard, before);
        if (heard <= before && before > 0) level.playSound(null, cell(vault, out, 0, TOP, CHIME_V), ModSounds.CRYSTAL_RING.get(), SoundSource.BLOCKS, 0.7F, 0.55F);
        if (heard > before || heard == 1) light(level, vault, out, heard - 1, DungeonConfig.tunePause() * notes.length, 1);
        if (heard < notes.length) return;
        played = true;
        store.setChanged();
    }

    private void dim(ServerLevel level, BlockPos vault, Direction out, int from, int to) {
        for (int i = from; i < to; i++) light(level, vault, out, i, 1, 0.35F);
    }

    private void light(ServerLevel level, BlockPos vault, Direction out, int i, int hold, float glow) {
        BlockPos at = chime(vault, out, i);
        if (level.getBlockState(at).is(Blocks.AMETHYST_BLOCK)) CrystalChoir.light(level, at, new long[] {at.asLong()}, hold, glow);
    }

    /** Someone tries the vault before the tune was played: it stays shut, and hums what it waits for. */
    public void refuse(ServerLevel level, BlockPos vault) {
        level.playSound(null, vault, ModSounds.VAULT_REFUSE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!played && sounding < 0) sounding = level.getGameTime() + DungeonConfig.tuneBeat();
    }

    public void tick(ServerLevel level, BlockPos vault, Direction out, CrackedVaultBlockEntity store) {
        long now = level.getGameTime();
        if (played && heard >= 0) { // also after a reload in the middle of it
            heard = -1;
            sounding = now + DungeonConfig.tuneBeat() * 2L;
        }
        if (heard > 0 && now - last > DungeonConfig.tunePause()) {
            dim(level, vault, out, 0, heard);
            heard = 0;
        }
        if (sounding >= 0) sound(level, vault, out, store, now - sounding);
        else if (now % 20 == 11) listen(level, vault, out, now);
    }

    /** Hums when somebody comes near, and now and then while they stay. */
    private void listen(ServerLevel level, BlockPos vault, Direction out, long now) {
        BlockPos door = cell(vault, out, 0, 1, CHIME_V - 1);
        double r = DungeonConfig.tuneNear();
        Set<UUID> here = new HashSet<>();
        for (ServerPlayer p : level.players()) if (!p.isSpectator() && p.distanceToSqr(door.getCenter()) <= r * r) here.add(p.getUUID());
        boolean came = !near.containsAll(here);
        near.clear();
        near.addAll(here);
        if (here.isEmpty() || heard > 0 || now - last < DungeonConfig.tunePause()) return;
        if (came && now - hummed > DungeonConfig.tunePause() || now - hummed > DungeonConfig.tuneHum()) sounding = now + 1;
    }

    /** One tick of the tune by itself, {@code t} ticks after it began; the played one is louder and brings the wall down. */
    private void sound(ServerLevel level, BlockPos vault, Direction out, CrackedVaultBlockEntity store, long t) {
        int beat = DungeonConfig.tuneBeat();
        if (t < 0) return;
        if (t < (long) beat * notes.length) {
            if (t % beat != 0) return;
            int i = (int) (t / beat), hold = played ? beat * (notes.length - i) + 40 : beat * 2;
            BlockPos at = chime(vault, out, i);
            // one that was taken away is heard, not seen
            long[] lit = level.getBlockState(at).is(Blocks.AMETHYST_BLOCK) ? new long[] {at.asLong()} : new long[0];
            CrystalBars.sound(level, at, notes[i], lit, hold, played ? 1.5F : 1, played ? 1.8F : 0.9F);
            return;
        }
        if (!played) {
            sounding = -1;
            hummed = level.getGameTime();
            return;
        }
        long after = t - (long) beat * notes.length;
        int course = DungeonConfig.tuneFall();
        if (after % course != 0) return;
        if (after / course < TrialHalls.DOOR_HIGH) {
            int y = TrialHalls.DOOR_HIGH - (int) (after / course);
            for (int u = -TrialHalls.DOOR_HALF; u <= TrialHalls.DOOR_HALF; u++) crumble(level, cell(vault, out, u, y, WALL_V));
            return;
        }
        open(level, vault, out, store);
    }

    private static void crumble(ServerLevel level, BlockPos p) {
        BlockState b = level.getBlockState(p);
        if (!fill(b)) return; // what somebody else has set there stays
        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 24, 0.3, 0.3, 0.3, 0.05);
        var s = b.getSoundType(level, p, null);
        level.playSound(null, p, s.getBreakSound(), SoundSource.BLOCKS, 0.6F, s.getPitch() * (0.7F + level.random.nextFloat() * 0.2F));
    }

    /** The wall is down and the vault's lock lets go. */
    public void open(ServerLevel level, BlockPos vault, Direction out, CrackedVaultBlockEntity store) {
        for (BlockPos p : wall(vault, out)) if (fill(level.getBlockState(p))) crumble(level, p);
        store.setTune(null);
        BlockPos door = cell(vault, out, 0, 1, CHIME_V - 1);
        double r = DungeonConfig.tuneCredit();
        for (ServerPlayer p : level.players()) if (!p.isSpectator() && p.distanceToSqr(door.getCenter()) <= r * r) ModAdvancements.moment(p, Moment.WARREN_PLAYED);
    }
}
