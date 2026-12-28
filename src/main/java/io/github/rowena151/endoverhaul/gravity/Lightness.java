package io.github.rowena151.endoverhaul.gravity;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GravityConfig;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * The low gravity of the big crystals (Rowen, 2026-12-28: "even outside of a domain they need to provide the low gravity"):
 * whoever is near a block of {@link #CRYSTALS} weighs {@code gravity.crystalGravity} of what they did, so they jump higher,
 * sink slowly and take no harm from a fall, in any dimension, whoever set the block. One block reaches
 * {@code crystalReach} blocks, and every other one near makes it more, up to {@code crystalReachMost}.
 *
 * <p>No block ticks and nothing is kept: each living thing looks at the blocks round it now and then, and passes over the
 * chunk sections whose palette holds no crystal, which is nearly all of them. A Drift Crystal's field or an Upfall flip goes
 * before this one; they never add up. The weight is an attribute the server sets and every client is told; how fast a
 * falling thing sinks is braked on the side that moves it ({@link #steady}), a player's own client.
 */
public final class Lightness {
    private Lightness() {}

    public static final ResourceLocation MODIFIER = EndOverhaul.id("crystal_lightness");
    public static final TagKey<Block> CRYSTALS = TagKey.create(Registries.BLOCK, EndOverhaul.id("lightens"));
    /** Blocks past the reach that still hold whoever is in it already, so nobody flickers at its edge. */
    private static final double HOLD = 0.75;

    static void register() {
        NeoForge.EVENT_BUS.addListener(Lightness::onTick);
        NeoForge.EVENT_BUS.addListener(Lightness::onFall);
    }

    /** How many crystal blocks are near {@code at}, and the way to the nearest, squared. */
    private record Near(int blocks, double nearest) {}

    private static final Near NONE = new Near(0, Double.MAX_VALUE);

    /**
     * Looks at the blocks within {@code crystalReachMost} of {@code at}, on either side; chunks not there count as empty.
     * {@code extra} from 0 on: only whether they lighten {@code at} is asked, so it stops at the crystal that settles it.
     */
    private static Near look(Level level, Vec3 at, double extra) {
        double most = GravityConfig.lightReachMost() + HOLD;
        int x0 = Mth.floor(at.x - most), x1 = Mth.floor(at.x + most), z0 = Mth.floor(at.z - most), z1 = Mth.floor(at.z + most);
        int y0 = Math.max(level.getMinBuildHeight(), Mth.floor(at.y - most)), y1 = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(at.y + most));
        int n = 0;
        double best = Double.MAX_VALUE;
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (int cy = y0 >> 4; cy <= y1 >> 4; cy++) {
                    LevelChunkSection s = chunk.getSection(chunk.getSectionIndexFromSectionY(cy));
                    if (s.hasOnlyAir() || !s.maybeHas(b -> b.is(CRYSTALS))) continue;
                    int bx = SectionPos.sectionToBlockCoord(cx), by = SectionPos.sectionToBlockCoord(cy), bz = SectionPos.sectionToBlockCoord(cz);
                    for (int y = Math.max(y0, by); y <= Math.min(y1, by + 15); y++)
                        for (int z = Math.max(z0, bz); z <= Math.min(z1, bz + 15); z++)
                            for (int x = Math.max(x0, bx); x <= Math.min(x1, bx + 15); x++) {
                                if (!s.getBlockState(x & 15, y & 15, z & 15).is(CRYSTALS)) continue;
                                double d = FlipMath.toBlock(at.x, at.y, at.z, x, y, z);
                                if (d > most * most) continue;
                                n++;
                                best = Math.min(best, d);
                                if (extra >= 0 && best <= Mth.square(reach(n) + extra)) return new Near(n, best);
                            }
                }
            }
        return n == 0 ? NONE : new Near(n, best);
    }

    /** Blocks {@code n} crystal blocks together reach. */
    private static double reach(int n) {
        return FlipMath.lightReach(n, GravityConfig.lightReach(), GravityConfig.lightReachMost(), GravityConfig.lightFull());
    }

    /** Whether the crystals round it lighten what stands at {@code at}. On either side. */
    public static boolean at(Level level, Vec3 at) {
        return at(level, at, false);
    }

    private static boolean at(Level level, Vec3 at, boolean was) {
        if (GravityConfig.lightGravity() >= 1) return false;
        double extra = was ? HOLD : 0;
        Near n = look(level, at, extra);
        return n.blocks() > 0 && n.nearest() <= Mth.square(reach(n.blocks()) + extra);
    }

    /** How far the crystal at {@code p} and those round it reach, in blocks (0: they are turned off). For Jade and tests. */
    public static double reachOf(Level level, BlockPos p) {
        if (GravityConfig.lightGravity() >= 1) return 0;
        return reach(Math.max(1, look(level, Vec3.atCenterOf(p), -1).blocks()));
    }

    /** Whether {@code e} is lightened now (on either side). */
    public static boolean on(Entity e) {
        return has(e, MODIFIER);
    }

    private static boolean has(Entity e, ResourceLocation modifier) {
        return e instanceof LivingEntity le && le.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance g && g.getModifier(modifier) != null;
    }

    /** What else has a hold on {@code e}'s gravity: a Drift Crystal's field, or a flip. */
    private static boolean taken(Entity e) {
        return has(e, DriftFields.MODIFIER) || has(e, Upfall.MODIFIER);
    }

    private static void onTick(EntityTickEvent.Post e) {
        // the bottom vehicle answers for everything riding it
        Entity ent = e.getEntity();
        if (ent.isPassenger() || !(ent.level() instanceof ServerLevel level)) return;
        boolean living = ent instanceof LivingEntity, riders = ent.isVehicle();
        if (!living && !riders) return;
        boolean was = on(ent), taken = taken(ent);
        if (was && taken) set(ent, false);
        if ((ent.tickCount + ent.getId()) % (ent instanceof Player || ent.hasPassenger(r -> r instanceof Player) ? GravityConfig.lightCheckTicks() : GravityConfig.lightCheckTicksCreatures()) != 0) return;
        if (!was && !riders && ent.isNoGravity()) return;
        boolean now = !taken && at(level, ent.position(), was);
        set(ent, now);
        if (riders) for (Entity r : ent.getIndirectPassengers()) set(r, now && !taken(r));
    }

    private static void set(Entity e, boolean now) {
        if (!(e instanceof LivingEntity le) || !(le.getAttribute(Attributes.GRAVITY) instanceof AttributeInstance g)) return;
        AttributeModifier had = g.getModifier(MODIFIER);
        double amount = GravityConfig.lightGravity() - 1.0;
        if (now ? had != null && had.amount() == amount : had == null) return;
        g.removeModifier(MODIFIER);
        if (now) g.addTransientModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        le.resetFallDistance(); // what it fell before, and what it sank in here, count for nothing after
    }

    /** Nobody is hurt by landing among the crystals, however far they fell: a long drop is through the field before the next look. */
    private static void onFall(LivingFallEvent e) {
        LivingEntity le = e.getEntity();
        if (le.level().isClientSide || e.getDistance() <= 0) return;
        if (on(le) || e.getDistance() > le.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) && at(le.level(), le.position())) e.setDistance(0);
    }

    /** One tick of {@code e}'s own motion, on the side that moves it: among the crystals nothing falls faster than {@code crystalSinkSpeed}. */
    static void steady(LivingEntity e) {
        Vec3 v = e.getDeltaMovement();
        double sink = GravityConfig.lightSinkSpeed();
        if (sink <= 0 || v.y >= -sink || !e.isControlledByLocalInstance() || e.isFallFlying() || e.isInLiquid() || e.getGravity() <= 0) return;
        if (e instanceof Player p && p.getAbilities().flying || !on(e) && !at(e.level(), e.position())) return;
        e.setDeltaMovement(v.x, Math.min(-sink, v.y * (1 - GravityConfig.lightBrake())), v.z);
    }
}
