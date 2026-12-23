package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.air.BlockSpots;
import io.github.rowena151.endoverhaul.config.BlockAirConfig;
import io.github.rowena151.endoverhaul.fen.FenSiltBlock;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.under.MothRoostBlock;
import java.util.Arrays;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The blocks round the camera that give the End's places their air (docs/THEME.md: what a place does comes from the
 * things in it). A mist, a mote or a fleck asks here how much of its block is near ({@link Kind#here}) and which one to
 * come from ({@link Kind#pick}): never the biome. Mine the block and it stops within a second or two; build with it and
 * it starts. A new effect adds a {@link Kind}. The End only. All on the client thread.
 */
public final class BlockAir {
    private BlockAir() {}

    public enum Kind {
        KELP(s -> s.is(ModWorldgen.VOID_TENDRIL.get()) || s.is(ModWorldgen.TENDRIL_MAT.get()), BlockAirConfig::kelp),
        DUSKCAP(s -> s.is(ModPatchBiomes.DUSKCAP.get()), BlockAirConfig::duskcap),
        /** Only what hangs: a cluster that points another way pushes that way and shows it itself. */
        UPFALL(s -> s.is(ModGravity.UPFALL_CRYSTAL.get()) || s.is(ModGravity.UPFALL_CLUSTER.get())
                && s.getValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.FACING) == net.minecraft.core.Direction.DOWN, BlockAirConfig::upfall),
        FEN_POOL(s -> s.is(ModFen.FEN_SILT.get()) && !s.getValue(FenSiltBlock.DRY), BlockAirConfig::pools),
        /** What a fen's motes lift from, once its pools give it a haze. */
        FEN_GREEN(s -> FEN_POOL.is.test(s) || s.is(ModBloom.BREATH_MOSS.get()) || s.is(ModGround.BREATH_MOSS_CARPET.get()), () -> 1),
        FEN_ASH(s -> s.is(ModFen.FEN_ASH.get()) || s.is(ModFen.ASHEN_MOSS.get()) || s.is(ModFen.FEN_SILT.get()) && s.getValue(FenSiltBlock.DRY), BlockAirConfig::ash),
        ROOST(s -> s.is(ModUnder.MOTH_ROOST.get()) && s.getValue(MothRoostBlock.MOTHS) > 0, BlockAirConfig::roosts),
        AMETHYST(s -> s.is(Blocks.AMETHYST_BLOCK), BlockAirConfig::amethyst),
        SLATE(s -> s.is(ModUnder.BREATHING_SLATE.get()), BlockAirConfig::slate),
        SHELF_CRYSTAL(s -> s.is(ModShelf.SHELF_CRYSTAL.get()), () -> 1);

        private final Predicate<BlockState> is;
        private final IntSupplier full;
        private float here;

        Kind(Predicate<BlockState> is, IntSupplier full) {
            this.is = is;
            this.full = full;
        }

        /** How much of it is round the camera, 0 (none) .. 1 (enough for the whole effect). */
        public float here() {
            return here;
        }

        /** One of its blocks within {@code range} of a spot, into {@code out}; false for none (this time). */
        public boolean pick(ClientLevel level, RandomSource r, double x, double y, double z, double range, BlockPos.MutableBlockPos out) {
            return here > 0 && spots().pick(ordinal(), level, r, x, y, z, range, out);
        }

        /** Blocks of open air under its block at {@code from}, up to {@code most}, its own kind passed over: nothing it lets fall goes through a floor. */
        public int under(ClientLevel level, BlockPos from, int most) {
            BlockPos.MutableBlockPos m = from.mutable();
            BlockState s = level.getBlockState(m);
            while (is.test(s) && from.getY() - m.getY() < most) s = level.getBlockState(m.move(0, -1, 0));
            int foot = m.getY();
            while (s.isAir() && from.getY() - m.getY() < most) s = level.getBlockState(m.move(0, -1, 0));
            return foot == m.getY() ? 0 : from.getY() - m.getY();
        }
    }

    private static BlockSpots spots;
    private static ClientLevel in;

    private static BlockSpots spots() {
        if (spots == null) spots = new BlockSpots(Arrays.stream(Kind.values()).map(k -> k.is).toList());
        return spots;
    }

    /** Before the effects that ask it, so they see this tick's blocks. */
    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || level.dimension() != Level.END) {
            if (in != null) {
                in = null;
                spots().clear();
                for (Kind k : Kind.values()) k.here = 0;
            }
            return;
        }
        if (level != in) {
            in = level;
            spots().clear();
        }
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        spots().step(level, BlockPos.containing(eye), BlockAirConfig.sections());
        int reach = BlockAirConfig.reach();
        for (Kind k : Kind.values()) k.here = (float) Math.min(1, spots().near(k.ordinal(), eye.x, eye.y, eye.z, reach) / k.full.getAsInt());
    }

    /** Dev, the screenshot tour: how many of each kind are near, weighed by distance. */
    static String report() {
        if (in == null) return "";
        var eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        StringBuilder out = new StringBuilder();
        for (Kind k : Kind.values()) {
            double n = spots().near(k.ordinal(), eye.x, eye.y, eye.z, BlockAirConfig.reach());
            if (n > 0) out.append(' ').append(k).append('=').append(Math.round(n * 10) / 10.0);
        }
        return out.toString();
    }
}
