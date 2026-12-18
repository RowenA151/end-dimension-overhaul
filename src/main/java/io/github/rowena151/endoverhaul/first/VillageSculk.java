package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkCatalystBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SculkCatalystBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;

/**
 * Sculk in the First's places (T19; sculk is First residue). Two uses, both through vanilla sculk so they read as it:
 * <ul>
 * <li>A village's Sculk Catalyst (set in the well court at generation) drinks the XP its First pour into the well, a
 * Gatherer's orbs and every answered Bottle o' Enchanting, and blooms: vanilla's sculk spread, charged by that XP.
 * That makes real sculk renewable in the End, at the pace the First take in XP.</li>
 * <li>A sculk shrieker near a well calls the village's Wellkeeper rather than a Warden: it phases to the shrieker and
 * stands watching whoever set it off. Such a shrieker can never summon (its {@code can_summon} is cleared).</li>
 * </ul>
 */
public final class VillageSculk {
    private VillageSculk() {}

    /** Game time each well last answered a shriek (by its heart), so one shrieker can't keep a Wellkeeper hopping. */
    private static final Map<WellHeartBlockEntity, Long> CALLED = new WeakHashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VillageSculk::onGameEvent);
    }

    /**
     * The well at {@code well} took {@code charge} worth of XP: its nearest catalyst within
     * {@code sculk.catalystRadius} blooms with that much sculk charge. Returns the catalyst, or null if none.
     */
    @Nullable
    public static BlockPos bloom(ServerLevel level, BlockPos well, int charge) {
        int c = Math.min(charge, EndOverhaulConfig.catalystMaxCharge());
        if (c <= 0) return null;
        BlockPos at = nearest(level, well, EndOverhaulConfig.catalystRadius(), SculkCatalystBlockEntity.class);
        if (at == null || !(level.getBlockEntity(at) instanceof SculkCatalystBlockEntity catalyst)) return null;
        catalyst.getListener().getSculkSpreader().addCursors(start(level, at), c);
        BlockState s = level.getBlockState(at);
        // Vanilla's bloom, with the well's own sound: a pulse, souls rising, and the catalyst drinking.
        level.setBlock(at, s.setValue(SculkCatalystBlock.PULSE, true), Block.UPDATE_ALL);
        level.scheduleTick(at, s.getBlock(), 8);
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.getX() + 0.5, at.getY() + 1.15, at.getZ() + 0.5, 2, 0.2, 0.0, 0.2, 0.0);
        level.playSound(null, at, ModSounds.CATALYST_WELL_BLOOM.get(), SoundSource.BLOCKS, 1.0F, 0.9F + level.random.nextFloat() * 0.2F);
        return at;
    }

    /**
     * Where a bloom's charge starts: in the air over the ground beside the catalyst, as a mob dying there would leave it.
     * Sculk veins never cover a catalyst, so a charge set over the catalyst itself finds nothing to cling to in an open
     * court and dies within two updates. Ground sculk can take (or sculk already) comes first, then any sturdy floor, which still holds veins; failing all four sides,
     * over the catalyst (which still works where a wall or sculk stands beside it).
     */
    static BlockPos start(ServerLevel level, BlockPos at) {
        java.util.List<Direction> sides = Direction.Plane.HORIZONTAL.shuffledCopy(level.random);
        BlockPos sturdy = null;
        for (Direction d : sides) {
            BlockPos ground = at.relative(d), over = ground.above();
            BlockState g = level.getBlockState(ground), o = level.getBlockState(over);
            if (!o.isAir() && !o.is(Blocks.SCULK_VEIN)) continue;
            if (g.is(BlockTags.SCULK_REPLACEABLE) || g.is(Blocks.SCULK)) return over;
            // Ground sculk can't take (loams, crusted stone, a player's bricks) still holds veins, as under a dying mob.
            if (sturdy == null && g.isFaceSturdy(level, ground, Direction.UP)) sturdy = over;
        }
        return sturdy != null ? sturdy : at.above();
    }

    /** Whether a catalyst at {@code pos} stands by a First well (within {@code sculk.catalystRadius}): it is the village's. */
    public static boolean byWell(ServerLevel level, BlockPos pos) {
        return nearest(level, pos, EndOverhaulConfig.catalystRadius(), WellHeartBlockEntity.class) != null;
    }

    /** XP poured into a well becomes catalyst charge ({@code sculk.catalystChargePerXp} a point). */
    public static int chargeFor(int xp) {
        return (int) Math.round(Math.max(0, xp) * EndOverhaulConfig.catalystChargePerXp());
    }

    private static void onGameEvent(VanillaGameEvent e) {
        if (!e.getVanillaEvent().is(GameEvent.SHRIEK) || !(e.getLevel() instanceof ServerLevel level)) return;
        shrieked(level, BlockPos.containing(e.getEventPosition()), e.getCause());
    }

    /**
     * A shrieker at {@code pos} shrieked, set off by {@code cause}: if a well lies within {@code sculk.shriekCallRadius},
     * its Wellkeeper phases beside the shrieker and watches {@code cause}. Returns the Wellkeeper that came, or null.
     */
    @Nullable
    public static TheFirst shrieked(ServerLevel level, BlockPos pos, @Nullable Entity cause) {
        int r = EndOverhaulConfig.shriekCallRadius();
        if (r <= 0) return null;
        BlockPos at = nearest(level, pos, r, WellHeartBlockEntity.class);
        if (at == null || !(level.getBlockEntity(at) instanceof WellHeartBlockEntity heart)) return null;
        // Near a well a shrieker never brings a Warden: the Wellkeeper is its answer.
        BlockState s = level.getBlockState(pos);
        if (s.hasProperty(SculkShriekerBlock.CAN_SUMMON) && s.getValue(SculkShriekerBlock.CAN_SUMMON))
            level.setBlock(pos, s.setValue(SculkShriekerBlock.CAN_SUMMON, false), Block.UPDATE_CLIENTS);
        long now = level.getGameTime();
        Long last = CALLED.get(heart);
        if (last != null && now - last < EndOverhaulConfig.shriekCallCooldown() && now >= last) return null;
        if (heart.keeper() == null || heart.quiet(now)) return null;
        TheFirst keeper = null;
        for (TheFirst f : heart.first(level)) if (heart.keeper().equals(f.getUUID())) keeper = f;
        if (keeper == null || !keeper.isAlive() || keeper.mourning()) return null;
        CALLED.put(heart, now);
        Vec3 c = Vec3.atBottomCenterOf(pos);
        if (keeper.distanceToSqr(c) > 9 && !comeTo(level, keeper, pos)) return null;
        keeper.watch(EndOverhaulConfig.shriekCallWatchTicks(), cause);
        keeper.playSound(ModSounds.THE_FIRST_ANSWER.get(), 1.0F, 1.0F);
        keeper.speak();
        return keeper;
    }

    /**
     * Phases {@code keeper} to stand two or three blocks from {@code pos}: a few random spots round it first, then every
     * spot on that ring in turn (at its level, a step up, two up), so a shrieker by a wall, a drop or a corner of the
     * court is still answered while any spot is free. (Random spots alone, a third of them started inside the ground,
     * missed all sixteen tries now and then beside a wall.) False if there is no spot to stand on.
     */
    static boolean comeTo(ServerLevel level, TheFirst keeper, BlockPos pos) {
        Vec3 c = Vec3.atBottomCenterOf(pos);
        for (int i = 0; i < 16; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, d = 2 + level.random.nextDouble();
            // From its own level or a block up it settles onto the ground below (randomTeleport looks down).
            if (keeper.phaseTo(c.x + Math.cos(a) * d, pos.getY() + level.random.nextInt(2), c.z + Math.sin(a) * d)) return true;
        }
        for (int dy = 0; dy <= 2; dy++)
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++) {
                    int r2 = dx * dx + dz * dz;
                    if (r2 >= 4 && r2 <= 9 && keeper.phaseTo(c.x + dx, pos.getY() + dy, c.z + dz)) return true;
                }
        return false;
    }

    /** The nearest block entity of {@code type} within {@code r} (a cube) of {@code pos}, among loaded chunks; or null. */
    @Nullable
    static BlockPos nearest(Level level, BlockPos pos, int r, Class<? extends BlockEntity> type) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        ChunkPos lo = new ChunkPos(pos.offset(-r, 0, -r)), hi = new ChunkPos(pos.offset(r, 0, r));
        for (int cx = lo.x; cx <= hi.x; cx++)
            for (int cz = lo.z; cz <= hi.z; cz++) {
                if (!(level.getChunkSource().getChunkNow(cx, cz) instanceof LevelChunk chunk)) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!type.isInstance(be) || be.isRemoved()) continue;
                    BlockPos p = be.getBlockPos();
                    if (Math.abs(p.getX() - pos.getX()) > r || Math.abs(p.getY() - pos.getY()) > r || Math.abs(p.getZ() - pos.getZ()) > r) continue;
                    double d = p.distSqr(pos);
                    if (d < bestD) {
                        bestD = d;
                        best = p;
                    }
                }
            }
        return best;
    }
}
