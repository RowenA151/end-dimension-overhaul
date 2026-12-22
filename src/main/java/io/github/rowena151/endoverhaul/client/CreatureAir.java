package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * What a creature does to the world round it, as the mod's films show it (Rowen 2026-12-22): grit falls from a Lith and chunks as it dies, a Void
 * Drifter leaves a furrow on the tears and throws up a crown of them as it breaks the surface, a dragon's wings raise dust
 * off the land under it, and loose stones fly to a Threshold Keeper as it puts itself together. Looks only, on the client
 * alone ({@code look.creatureAir}).
 */
public final class CreatureAir {
    private CreatureAir() {}

    /** Past this none of it shows. */
    private static final double SIGHT = 96;

    /** What was last seen of a creature: its place, and whether it was in the tears (a Drifter) or awake (a Keeper). */
    private record Seen(Vec3 at, boolean state, int since) {}

    private static Int2ObjectOpenHashMap<Seen> seen = new Int2ObjectOpenHashMap<>();
    private static ClientLevel in;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != in) {
            seen.clear();
            in = level;
        }
        if (level == null || level.dimension() != Level.END || mc.isPaused() || !level.tickRateManager().runsNormally()) return;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        Int2ObjectOpenHashMap<Seen> now = new Int2ObjectOpenHashMap<>();
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof Lith || e instanceof VoidDrifter || e instanceof ThresholdKeeper || e instanceof EnderDragon || e instanceof SkyDragon)
                    || !e.isAlive() && !(e instanceof Lith) || e.isInvisible() || e.position().distanceToSqr(eye) > SIGHT * SIGHT) continue;
            Seen was = seen.get(e.getId());
            Vec3 moved = was == null ? Vec3.ZERO : e.position().subtract(was.at);
            boolean state = switch (e) {
                case VoidDrifter d -> !Double.isNaN(d.tearsSurface()) && d.getY() < d.tearsSurface() + 0.3;
                case ThresholdKeeper k -> k.syncedPhase() != ThresholdKeeper.DORMANT;
                default -> false;
            };
            int since = was == null ? 1000 : was.state == state ? was.since + 1 : 0;
            now.put(e.getId(), new Seen(e.position(), state, since));
            RandomSource r = level.random;
            switch (e) {
                case Lith l -> grit(level, l, r);
                case VoidDrifter d -> drifter(level, d, moved, state, since, r);
                case ThresholdKeeper k -> {
                    if (state && since < LookConfig.KEEPER_STONE_TICKS.i()) stones(level, k, r);
                }
                default -> wash(level, e, r);
            }
        }
        seen = now;
    }

    private static int count(double rate, RandomSource r) {
        return (int) rate + (r.nextDouble() < rate % 1 ? 1 : 0);
    }

    /** A little of it is always coming off its underside. */
    private static void grit(ClientLevel level, Lith l, RandomSource r) {
        double half = l.getBbWidth() * 0.5 + 1;
        if (l.deathTime > 0) {
            // it breaks up: chunks come off all over it
            var chunk = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.END_STONE.defaultBlockState());
            for (int n = count(LookConfig.LITH_CRUMBLE.get() * l.growth(), r); n > 0; n--)
                level.addParticle(chunk, l.getX() + (r.nextDouble() - 0.5) * 2 * half, l.getY() + r.nextDouble() * l.getBbHeight(), l.getZ() + (r.nextDouble() - 0.5) * 2 * half,
                        (r.nextDouble() - 0.5) * 0.3, 0.05 * r.nextDouble(), (r.nextDouble() - 0.5) * 0.3);
        }
        var dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.END_STONE.defaultBlockState());
        for (int n = count(LookConfig.LITH_GRIT.get() * l.growth(), r); n > 0; n--)
            level.addParticle(dust, l.getX() + (r.nextDouble() - 0.5) * 2 * half, l.getY() - 0.1, l.getZ() + (r.nextDouble() - 0.5) * 2 * half, 0, 0, 0);
    }

    private static void drifter(ClientLevel level, VoidDrifter d, Vec3 moved, boolean wet, int since, RandomSource r) {
        double surface = d.tearsSurface(), wide = d.getBbWidth();
        if (Double.isNaN(surface)) return;
        double speed = moved.horizontalDistance();
        if (since == 0 && Math.abs(moved.y) > 0.12) {
            // through the surface, out of it or back in: a crown of tears, thrown up and outward
            int n = (int) (LookConfig.DRIFTER_CROWN.get() * wide * Math.min(2, 0.6 + Math.abs(moved.y)));
            for (int i = 0; i < n; i++) {
                double a = r.nextDouble() * Math.PI * 2, out = 0.05 + 0.09 * r.nextDouble(), up = 0.22 + 0.3 * r.nextDouble();
                level.addParticle(ModWeather.TEAR_SPRAY.get(), d.getX() + Math.cos(a) * wide * 0.55, surface + 0.1, d.getZ() + Math.sin(a) * wide * 0.55,
                        Math.cos(a) * out + moved.x * 0.4, up, Math.sin(a) * out + moved.z * 0.4);
            }
        }
        if (!wet || speed < 0.08 || d.getY() + d.getBbHeight() < surface - 0.3) return; // deep under, it leaves none
        // the furrow: spray off both shoulders, opening behind it
        Vec3 way = new Vec3(moved.x / speed, 0, moved.z / speed);
        for (int n = count(LookConfig.DRIFTER_WAKE.get() * Math.min(2, speed * 4), r); n > 0; n--) {
            int side = r.nextBoolean() ? 1 : -1;
            double sx = -way.z * side, sz = way.x * side, back = (r.nextDouble() - 0.35) * wide;
            double ax = d.getX() + sx * wide * 0.5 - way.x * back, az = d.getZ() + sz * wide * 0.5 - way.z * back;
            double out = 0.04 + 0.06 * r.nextDouble();
            level.addParticle(ModWeather.TEAR_SPRAY.get(), ax, surface + 0.05, az, sx * out + moved.x * 0.25, 0.06 + 0.1 * r.nextDouble() + speed * 0.12, sz * out + moved.z * 0.25);
        }
    }

    /** The wind of its wings on the land under it: dust driven outward in a ring, more the lower it flies. */
    private static void wash(ClientLevel level, Entity dragon, RandomSource r) {
        double reach = LookConfig.WASH_HEIGHT.get(), rate = LookConfig.WASH.get();
        if (rate <= 0 || reach <= 0) return;
        if (dragon.onGround() || dragon instanceof EnderDragon d && d.getPhaseManager().getCurrentPhase().isSitting()) return;
        int x = Mth.floor(dragon.getX()), z = Mth.floor(dragon.getZ());
        int ground = SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z);
        if (dragon.getY() > io.github.rowena151.endoverhaul.config.SkyConfig.groundCeiling()) ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        double over = dragon.getY() - (dragon instanceof ClusterDragon ? ClusterDragon.DROP : 0) - ground;
        if (over < -1 || over > reach || ground <= level.getMinBuildHeight()) return;
        double near = 1 - Math.max(0, over) / reach, wide = Math.min(10, dragon.getBbWidth() * 0.6);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int n = count(rate * near, r); n > 0; n--) {
            double a = r.nextDouble() * Math.PI * 2, from = wide * (0.5 + 0.7 * r.nextDouble()), v = 0.18 + 0.25 * near * r.nextDouble();
            double px = dragon.getX() + Math.cos(a) * from, pz = dragon.getZ() + Math.sin(a) * from;
            p.set(Mth.floor(px), ground + 2, Mth.floor(pz));
            for (int down = 0; down < 5 && level.getBlockState(p).isAir(); down++) p.move(0, -1, 0);
            var under = level.getBlockState(p);
            if (under.isAir()) continue; // off the edge there is nothing to raise
            if (n % 3 == 0) level.addParticle(ParticleTypes.POOF, px, p.getY() + 1.2, pz, Math.cos(a) * v, 0.02, Math.sin(a) * v);
            else level.addParticle(dark(under.getMapColor(level, p).col) ? ModWeather.WIND_ASH.get() : ModWeather.WIND_DUST.get(), px, p.getY() + 1.1 + 0.4 * r.nextDouble(), pz,
                    Math.cos(a) * v, 0.015 + 0.03 * r.nextDouble(), Math.sin(a) * v);
        }
    }

    private static boolean dark(int c) {
        return (c >> 16 & 255) + (c >> 8 & 255) + (c & 255) < 240;
    }

    /** Small stones shake loose of the floor round it, rise, and go into it. */
    private static void stones(ClientLevel level, ThresholdKeeper k, RandomSource r) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int n = count(LookConfig.KEEPER_STONES.get(), r); n > 0; n--) {
            double a = r.nextDouble() * Math.PI * 2, far = 2.5 + 3.5 * r.nextDouble();
            double x = k.getX() + Math.cos(a) * far, z = k.getZ() + Math.sin(a) * far;
            p.set(Mth.floor(x), Mth.floor(k.getY() + 1), Mth.floor(z));
            for (int down = 0; down < 4 && level.getBlockState(p).isAir(); down++) p.move(0, -1, 0);
            var floor = level.getBlockState(p);
            if (floor.isAir() || !floor.getFluidState().isEmpty()) continue;
            Minecraft.getInstance().particleEngine.add(new DrawnStone(level, x, p.getY() + 1.05, z, k, floor, p));
        }
    }
}
