package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lift.WindLift;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.shelf.ShelfCrystalBlock;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The open biomes' air (Dec 22), on the client: gusts of the End's one wind ({@link io.github.rowena151.endoverhaul.terrain.Gusts}) cross the Ribbons, the End
 * Wastes, the Obsidian Wastes and the First Margin, streaming dust over the ground and out off the edges, with the sound
 * of the wind rising and falling to match. The dust over the ground is its own: loose ground sheds it, and off obsidian and scorched
 * stone it is dark ash. Shelf Crystals glint wherever they stand. Where
 * the wind meets a wall it streams up the face, which is where a glider is lifted ({@link WindLift}). Looks and sound only.
 */
public final class OpenAir {
    private OpenAir() {}

    private static final ResourceKey<Biome> RIBBONS = key("ribbons");
    /** Loose ground the wind lifts dust off: stone, soil and sand, not a floor of planks or a bed of moss. */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> SHEDS_DUST =
            net.minecraft.tags.TagKey.create(Registries.BLOCK, EndOverhaul.id("sheds_dust")),
            /** Burnt or glassy ground, whose dust is dark ash. */
            SHEDS_ASH = net.minecraft.tags.TagKey.create(Registries.BLOCK, EndOverhaul.id("sheds_ash"));
    /** How hard it blows on the player, eased, 0..1. */
    private static float blowing;
    /** The same for {@link Howl}: 0 on the Ribbons, whose own bed is the wind there and swells with the gusts instead. */
    private static float howling;
    private static Howl howl;
    /** Dev, the screenshot tour: how hard it blows everywhere, or below 0 for the weather's own gusts. */
    static volatile double tourGust = -1;

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, EndOverhaul.id(path));
    }

    /** How loud the Ribbons' bed is now: its floor in a lull, whole at a gust's height. */
    static float bedSwell() {
        float floor = (float) OpenLandConfig.gustBedFloor();
        return floor + (1 - floor) * Math.min(1, blowing);
    }

    private static double gust(ClientLevel level, double x, double z) {
        return tourGust >= 0 ? tourGust : WindLift.gust(level, x, z);
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || level.dimension() != Level.END) {
            blowing = howling = 0; // the howl ends itself
            return;
        }
        if (mc.isPaused() || !level.tickRateManager().runsNormally()) return; // particles added while ticks are frozen pile up and burst
        double px = mc.player.getX(), py = mc.player.getEyeY(), pz = mc.player.getZ();
        BlockPos at = BlockPos.containing(px, py, pz);
        double wind = Math.toRadians(OpenLandConfig.windDegrees()), wx = Math.cos(wind), wz = Math.sin(wind);
        double here = WindLift.exposure(level, at), gust = here <= 0 ? 0 : here * gust(level, px, pz);
        // out of the wind under rock: a cave or an island's lee side is still, and one closed over silent
        if (gust > 0 && py < SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) - 24) gust *= 0.25 * WeatherSounds.open();
        blowing += (float) (gust - blowing) * 0.04F;
        howling += (float) ((level.getBiome(at).is(RIBBONS) ? 0 : gust * WeatherSounds.share()) - howling) * 0.04F;
        if (howling > 0.03F && level.getGameTime() % 20 == 0 && OpenLandConfig.gustVolume() > 0 && (howl == null || howl.isStopped() || !mc.getSoundManager().isActive(howl))) {
            howl = new Howl();
            mc.getSoundManager().play(howl);
        }
        if (here > 0) dust(level, px, py, pz, wx, wz);
        updraft(level, px, py, pz, wx, wz);
        if (BlockAir.Kind.SHELF_CRYSTAL.here() > 0) glints(level, at);
        ring(level, at);
    }

    /** Ticks until a crystal may ring again, so a thick stand of them is a few clear notes and no din. */
    private static int hush;

    /**
     * A gust rings the standing Shelf Crystals it passes, wherever they stand under open sky: the tip flares and sounds a soft note, the
     * taller the crystal the lower.
     */
    private static void ring(ClientLevel level, BlockPos at) {
        if (hush > 0) hush--;
        var r = level.random;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0, n = OpenLandConfig.ringTries(); i < n; i++) {
            m.setWithOffset(at, r.nextInt(41) - 20, r.nextInt(29) - 10, r.nextInt(41) - 20);
            BlockState s = level.getBlockState(m);
            if (!s.is(ModShelf.SHELF_CRYSTAL.get()) || s.getValue(ShelfCrystalBlock.PART) != ShelfCrystalBlock.Part.TIP) continue;
            if (SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, m.getX(), m.getZ()) > m.getY() + 1) continue; // no wind in a cave or a room
            double x = m.getX() + 0.5, y = m.getY() + 1.05, z = m.getZ() + 0.5;
            if (r.nextDouble() >= gust(level, x, z) * 1.4 - 0.4) continue;
            for (int k = 0; k < 5; k++)
                level.addParticle(ParticleTypes.END_ROD, x + (r.nextDouble() - 0.5) * 0.9, y - r.nextDouble() * 0.8, z + (r.nextDouble() - 0.5) * 0.9,
                        (r.nextDouble() - 0.5) * 0.02, 0.02 + r.nextDouble() * 0.04, (r.nextDouble() - 0.5) * 0.02);
            if (hush > 0 || OpenLandConfig.ringVolume() <= 0) continue;
            hush = OpenLandConfig.ringGap() + r.nextInt(OpenLandConfig.ringGap() + 1);
            int tall = 1;
            while (tall < 16 && level.getBlockState(m.move(Direction.DOWN)).is(ModShelf.SHELF_CRYSTAL.get())) tall++;
            level.playLocalSound(x, y, z, ModSounds.SHELF_CRYSTAL_RING.get(), SoundSource.AMBIENT, (float) OpenLandConfig.ringVolume(),
                    1.6F - 0.055F * tall + 0.06F * r.nextFloat(), false);
        }
    }

    /** Dust off the ground round the player, each speck as thick and fast as the gust over its own column. */
    private static void dust(ClientLevel level, double px, double py, double pz, double wx, double wz) {
        double most = OpenLandConfig.gustDust(), speed = OpenLandConfig.gustSpeed();
        int range = OpenLandConfig.gustRange();
        var r = level.random;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0, n = Mth.ceil(most); i < n; i++) {
            // more of it upwind, so it blows past the player rather than starting behind them
            double x = px + (r.nextDouble() - 0.5) * 2 * range - wx * range * 0.35, z = pz + (r.nextDouble() - 0.5) * 2 * range - wz * range * 0.35;
            double s = gust(level, x, z);
            if (r.nextDouble() * n >= most * s) continue;
            int bx = Mth.floor(x), bz = Mth.floor(z), ground = SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, bx, bz);
            if (ground <= 0 || Math.abs(ground - py) > 24) continue; // the open sea, or another island far over or under
            double open = WindLift.exposure(level, m.set(bx, ground, bz));
            if (r.nextDouble() >= open || !level.getBlockState(m.set(bx, ground - 1, bz)).is(SHEDS_DUST)) continue;
            double v = speed * (0.45 + 0.55 * s) * (0.75 + 0.5 * r.nextDouble()), u = r.nextDouble();
            boolean dark = ashy(level, m, x, z, -wx, -wz, r.nextDouble());
            level.addParticle(dark ? ModWeather.WIND_ASH.get() : ModWeather.WIND_DUST.get(), x, ground + 0.1 + u * u * 2.2, z,
                    wx * v + (r.nextDouble() - 0.5) * 0.05, 0.005 + r.nextDouble() * 0.02, wz * v + (r.nextDouble() - 0.5) * 0.05);
        }
    }

    /** Whether a speck at (x, z) came off burnt ground: some lies within {@code gustAshReach} blocks along the way it blew from. */
    private static boolean ashy(ClientLevel level, BlockPos.MutableBlockPos m, double x, double z, double dx, double dz, double shift) {
        for (double far = 3 * shift; far <= OpenLandConfig.gustAshReach(); far += 3) {
            int bx = Mth.floor(x + dx * far), bz = Mth.floor(z + dz * far);
            if (level.getBlockState(m.set(bx, SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, bx, bz) - 1, bz)).is(SHEDS_ASH)) return true;
        }
        return false;
    }

    /** Dust streaming up the walls the wind meets, only where it would lift a glider. */
    private static void updraft(ClientLevel level, double px, double py, double pz, double wx, double wz) {
        if (py - 24 > SkyConfig.groundCeiling() + 1) return; // up in the sky: no wall's top is within sight
        int range = OpenLandConfig.gustRange();
        var r = level.random;
        for (int i = 0, n = Mth.ceil(OpenLandConfig.gustDust() * 2); i < n; i++) { // most tries miss: only the strip along a wall's foot counts
            double x = px + (r.nextDouble() - 0.5) * 2 * range, z = pz + (r.nextDouble() - 0.5) * 2 * range;
            WindLift.Wall w = WindLift.wall(level, x, z);
            if (w.turn() <= 0 || Math.abs(w.top() - py) > 24 || !WindLift.atFace(level, x, z, w)) continue;
            double y = w.top() - 6 + r.nextDouble() * 8;
            BlockPos at = BlockPos.containing(x, y, z);
            if (!level.getBlockState(at).isAir()) continue;
            double s = tourGust >= 0 ? w.turn() : WindLift.strength(level, x, y, z);
            if (r.nextDouble() >= s) continue;
            boolean dark = ashy(level, new BlockPos.MutableBlockPos(), x, z, wx, wz, r.nextDouble()); // off the top of the wall it is about to cross
            level.addParticle(dark ? ModWeather.WIND_ASH.get() : ModWeather.WIND_DUST.get(), x, y, z, wx * 0.12, 0.22 + 0.25 * s * r.nextDouble(), wz * 0.12);
        }
    }

    /** A glint now and then on an open face of a Shelf Crystal near the player, on the Crystal Shelf or wherever one was put. */
    private static void glints(ClientLevel level, BlockPos at) {
        var r = level.random;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0, n = OpenLandConfig.shelfGlints(); i < n; i++) {
            m.setWithOffset(at, r.nextInt(33) - 16, r.nextInt(21) - 8, r.nextInt(33) - 16);
            if (!level.getBlockState(m).is(ModShelf.SHELF_CRYSTAL.get()) || r.nextInt(3) != 0) continue;
            Direction d = Direction.getRandom(r);
            if (!level.getBlockState(m.relative(d)).isAir()) continue;
            level.addParticle(ParticleTypes.WAX_OFF, m.getX() + 0.5 + d.getStepX() * 0.56 + (d.getStepX() == 0 ? r.nextDouble() - 0.5 : 0),
                    m.getY() + 0.5 + d.getStepY() * 0.56 + (d.getStepY() == 0 ? r.nextDouble() - 0.5 : 0),
                    m.getZ() + 0.5 + d.getStepZ() * 0.56 + (d.getStepZ() == 0 ? r.nextDouble() - 0.5 : 0), 0, 0, 0);
        }
    }

    /** The wind's voice: as loud and as high as it blows on the player, and gone once it dies down or they leave. */
    private static final class Howl extends AbstractTickableSoundInstance {
        Howl() {
            super(ModSounds.AMBIENT_WIND_GUST.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            volume = 0.001F;
            relative = true;
            attenuation = Attenuation.NONE;
        }

        @Override
        public void tick() {
            if (howling < 0.01F) {
                stop();
                return;
            }
            // the Hush silences it and music pushes it down, as they do the biomes' beds
            volume = Math.max(0.001F, howling * (float) OpenLandConfig.gustVolume() * AmbientBeds.volume(ModSounds.AMBIENT_WIND_GUST.getId()));
            pitch = 0.85F + 0.35F * howling;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
