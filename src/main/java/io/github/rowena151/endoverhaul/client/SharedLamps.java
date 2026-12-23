package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.under.TearspoutBlock;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Fewer lamps for the shader packs that trace the light of every glowing block (Rethinking Voxels and its kin, Better
 * Voxels). The End glows in sheets, not in torches: the crying obsidian of one view of the Obsidian Wastes took such a pack
 * from 50 frames a second to 15 (Rowen's desktop, 2026-12-23), a cluster of Upfall Crystals another. How the blocks
 * themselves look does not change.
 * <ul>
 * <li>Crying obsidian: the pack knows it by its number and draws the three numbers after it, which it gives to no block,
 * just the same but takes only the number itself for a lamp. So a few keep theirs, chosen so that the ground
 * keeps most of its light, and the others go by such a number ({@link LampPick#light}).
 * <li>This mod's glowing blocks may look as bright as the light the pack is told, so most stay lamps. But it enters a lamp at
 * the middle of the block, which Iris tells it with every vertex: neighbours name the same middle, of one of them or of the open place between them, and are one lamp
 * ({@link LampPick#share}).
 * <li>A Duskcap Forest's caps would still be thousands of lamps (4,000 in one view, 2026-12-23). In their usual mode these packs draw a
 * glowing block by its picture alone, as bright under any light but 0, so there one lamp, told as brighter, stands for
 * several ({@link LampPick#gather}), and the other caps are told a light too low for a lamp. That alone would make walls of them:
 * a lamp lets light through, any other block stops it, and caps that stop it leave each other and the ground dark (and each
 * ray creeps along them: 26 frames a second became 21). But these packs leave out a full face whose block is told to be the
 * one before it, taking it for the inside of a hull. So each face of such a cap names the place it looks at.
 * </ul>
 * Read while sections are built, on their threads ({@code mixin/SodiumSharedLampsMixin}).
 */
public final class SharedLamps {
    private SharedLamps() {}

    /** Packs whose name holds this trace every lamp. */
    private static final String TRACING = "voxel";
    /** Light from which on such a pack takes a block for a lamp. */
    static final int LAMP = 7;
    /** A light that glows but is no lamp. */
    private static final int GLOW = 5;

    /** Crying obsidian's number in these packs (one family, one table), and one drawn like it that is no lamp. */
    private static final int CRYING = 10476, UNLIT = CRYING + 2;

    private static volatile boolean on;
    /** Whether the pack draws a glowing block as bright under any light: in its own materials ("Integrated PBR"), not a resource pack's. */
    private static volatile boolean bright;
    private static volatile Level world;

    static void register() {
        // before any section of this frame is built; a change of pack builds them all anew
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> {
            world = Minecraft.getInstance().level;
            boolean trace = LookConfig.LAMPS_SHARED.get() >= 1 && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.dimension() == Level.END && DeckMesh.shaderPackInUse()
                && PackScale.packName().toLowerCase(java.util.Locale.ROOT).contains(TRACING);
            boolean own = trace && "1".equals(PackScale.materials());
            boolean anew = on && trace && own != bright;
            bright = own;
            on = trace;
            if (anew) Minecraft.getInstance().levelRenderer.allChanged(); // Iris keeps the sections when only this option changes
        });
    }

    private static volatile boolean told;

    /** Says once that it works: nothing else shows that Sodium and Iris are as the mixin knows them. */
    public static void shared() {
        if (told) return;
        told = true;
        EndOverhaul.LOGGER.info("Glowing blocks share lamps under this shader pack");
    }

    public static boolean on() {
        return on;
    }

    /** The number under which crying obsidian told as {@code id} is no lamp, or -1 when it isn't told by the number we know. */
    public static int unlit(int id) {
        return id == CRYING ? UNLIT : -1;
    }

    /** Only blocks as bright as each other share a lamp: the pack takes its strength from any one of them. */
    private record Glow(Block block, int light) {
        static Glow of(BlockState state) {
            return new Glow(state.getBlock(), state.getLightEmission());
        }
    }

    /**
     * The place of the lamp a block uses, and the light the pack is told of it. {@code clear}: a cap that is neither a lamp nor
     * a wall, each face of which is to name the place before it as its block.
     */
    public record Told(BlockPos lamp, int light, boolean clear) {
        Told(BlockPos lamp, int light) {
            this(lamp, light, false);
        }
    }

    /** The lamps of one section, worked out when its first glowing block is built. */
    public static final class Section {
        private Set<LampPick.Spot> kept;
        private final Map<Glow, Map<LampPick.Spot, LampPick.Spot>> shared = new HashMap<>();
        /** Of the Duskcaps' lamps, those that stay, and for how many each stands. */
        private Map<LampPick.Spot, Integer> gathered;

        /** The block whose lamp {@code state} at {@code pos} uses: {@code pos} itself for a lamp of its own, null for crying obsidian without one. */
        public Told lamp(BlockGetter level, BlockState state, BlockPos pos, boolean canBeUnlit) {
            if (state.getLightEmission() < LAMP || !ours(state)) return new Told(pos, state.getLightEmission());
            LampPick.Spot here = new LampPick.Spot(pos.getX(), pos.getY(), pos.getZ());
            if (canBeUnlit && state.is(Blocks.CRYING_OBSIDIAN)) {
                if (kept == null) kept = brightest(level, pos);
                return kept.contains(here) ? new Told(pos, state.getLightEmission()) : null;
            }
            Glow glow = Glow.of(state);
            Map<LampPick.Spot, LampPick.Spot> of = shared.get(glow);
            boolean cap = bright && state.is(ModPatchBiomes.DUSKCAP) && LookConfig.LAMPS_GATHER.get() > 0;
            if (of == null) {
                Map<LampPick.Spot, Integer> open = glowing(level, pos, glow);
                of = LampPick.share(open, p -> clear(level, new BlockPos(p.x(), p.y(), p.z()), glow));
                shared.put(glow, of);
                if (cap) gathered = LampPick.gather(of, open, (int) LookConfig.LAMPS_GATHER.get(), LampPick.most(glow.light, (int) LookConfig.LAMPS_STRONGEST.get()));
            }
            LampPick.Spot lamp = of.getOrDefault(here, here);
            int light = glow.light;
            if (cap && gathered != null) {
                Integer many = gathered.get(lamp);
                if (many == null) return new Told(pos, GLOW, true);
                light = LampPick.asOne(light, many, (int) LookConfig.LAMPS_STRONGEST.get());
            }
            return new Told(lamp.equals(here) ? pos : new BlockPos(lamp.x(), lamp.y(), lamp.z()), light);
        }
    }

    /** Whether a lamp may stand there between the blocks that share it: in the air, or on a vine without berries, but not where blocks of another glow could want theirs too: one place holds one lamp. */
    private static boolean clear(BlockGetter level, BlockPos at, Glow kind) {
        BlockState s = level.getBlockState(at);
        if (!s.isAir() && (s.getLightEmission() != 0 || s.isSolidRender(level, at) || !s.getFluidState().isEmpty())) return false;
        for (BlockPos by : BlockPos.betweenClosed(at.getX() - 1, at.getY() - 1, at.getZ() - 1, at.getX() + 1, at.getY() + 1, at.getZ() + 1)) {
            BlockState there = level.getBlockState(by);
            if (there.getLightEmission() >= LAMP && !there.is(Blocks.CRYING_OBSIDIAN) && ours(there) && !Glow.of(there).equals(kind)) return false;
        }
        return true;
    }

    /** The blocks of one glow in the section of {@code in}, each with its open sides. */
    private static Map<LampPick.Spot, Integer> glowing(BlockGetter level, BlockPos in, Glow kind) {
        Map<LampPick.Spot, Integer> found = new HashMap<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4096; i++) {
            at.set((in.getX() & ~15) + (i & 15), (in.getY() & ~15) + (i >> 8), (in.getZ() & ~15) + (i >> 4 & 15));
            BlockState there = level.getBlockState(at);
            if (there.is(kind.block) && there.getLightEmission() == kind.light && ours(there)) found.put(new LampPick.Spot(at.getX(), at.getY(), at.getZ()), open(level, at));
        }
        return found;
    }

    private static Set<LampPick.Spot> brightest(BlockGetter level, BlockPos in) {
        int x0 = (in.getX() & ~15) - LampPick.REACH, y0 = (in.getY() & ~15) - LampPick.REACH, z0 = (in.getZ() & ~15) - LampPick.REACH;
        Level all = world;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        byte[] box = new byte[LampPick.EDGE * LampPick.EDGE * LampPick.EDGE];
        int near = LampPick.REACH - 2, far = LampPick.REACH + 18;
        for (int x = 0; x < LampPick.EDGE; x++) for (int y = 0; y < LampPick.EDGE; y++) for (int z = 0; z < LampPick.EDGE; z++) {
            at.set(x0 + x, y0 + y, z0 + z);
            // what Sodium hands a builder ends two blocks past its section, and light goes further
            boolean handed = x >= near && y >= near && z >= near && x < far && y < far && z < far;
            box[LampPick.at(x, y, z)] = what(handed || all == null ? level.getBlockState(at) : beyond(all, at));
        }
        Set<LampPick.Spot> lit = new HashSet<>();
        for (int i : LampPick.light(box, LookConfig.LAMPS_LEAST.get(), LookConfig.LAMPS_DARK.get()))
            lit.add(new LampPick.Spot(x0 + i / LampPick.EDGE / LampPick.EDGE, y0 + i / LampPick.EDGE % LampPick.EDGE, z0 + i % LampPick.EDGE));
        return lit;
    }

    /** Read from the world itself, off the game's thread: a block just changing may be missed, which costs at most a lamp too many or few. */
    private static BlockState beyond(Level level, BlockPos at) {
        if (level.isOutsideBuildHeight(at)) return Blocks.AIR.defaultBlockState();
        try {
            return level.getChunk(at.getX() >> 4, at.getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) instanceof LevelChunk c
                    ? c.getSection(c.getSectionIndex(at.getY())).getBlockState(at.getX() & 15, at.getY() & 15, at.getZ() & 15) : Blocks.AIR.defaultBlockState();
        } catch (RuntimeException e) {
            return Blocks.AIR.defaultBlockState();
        }
    }

    private static byte what(BlockState state) {
        if (state.is(Blocks.CRYING_OBSIDIAN)) return LampPick.LAMP;
        if (state.isAir() || !state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) return LampPick.OPEN;
        return state.is(Blocks.OBSIDIAN) ? LampPick.DARK : LampPick.GROUND;
    }

    private static boolean ours(BlockState state) {
        // the spray on a Tearspout's top stands so high over its block that a neighbour's middle is out of reach for Iris (two blocks)
        return state.is(Blocks.CRYING_OBSIDIAN)
                || BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(EndOverhaul.MODID) && !(state.getBlock() instanceof TearspoutBlock && state.getValue(TearspoutBlock.CROWN));
    }

    /** The faces of it that can be seen, a bit for each. */
    private static int open(BlockGetter level, BlockPos at) {
        int open = 0;
        for (Direction d : Direction.values()) {
            BlockPos beside = at.relative(d);
            if (!level.getBlockState(beside).isSolidRender(level, beside)) open |= 1 << d.ordinal();
        }
        return open;
    }
}
