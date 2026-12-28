package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.AmbienceConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.weather.WeatherKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Domain weather's sounds (T19), from what {@link WeatherClient} shows: a Dragon Storm's low bed with far rumbles, the
 * Hush's soft onset (then nothing, which the Hush already does), Ember Fall's crackle and a Mote Swarm's chimes. All
 * quiet and made from recordings (scripts/world-sounds.py), faded with the weather and with the rock overhead: in a cave
 * the embers and motes are not heard, and a storm only faintly ({@link AmbienceConfig#stormUnderRoof}).
 */
public final class WeatherSounds {
    private WeatherSounds() {}

    private static StormLoop loop;
    private static boolean hushHeard;
    private static int retry;
    /** 1 under open sky, 0 with rock over every side; {@code open} eases after {@code openNow}. */
    private static float open = 1, openNow = 1;
    private static final int[][] LOOK_UP = {{0, 0}, {5, 0}, {-5, 0}, {0, 5}, {0, -5}};

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (mc.level.dimension() == Level.END) { // also with these sounds switched off: the wind (OpenAir) goes by it
            if (mc.level.getGameTime() % 10 == 0) openNow = openness(mc.level, mc.player.blockPosition());
            open += Mth.clamp(openNow - open, -0.05F, 0.05F);
        }
        boolean on = EndOverhaulConfig.weatherSounds() && mc.level.dimension() == Level.END;
        float storm = on ? WeatherClient.factor(WeatherKind.DRAGON_STORM) : 0;
        // (Re)start the bed if there is none, or if the engine dropped it; a second's wait between tries.
        if (storm > 0.01F && (loop == null || loop.isStopped() || !mc.getSoundManager().isActive(loop) && ++retry > 20)) {
            retry = 0;
            loop = new StormLoop();
            mc.getSoundManager().play(loop);
        }
        if (!on) {
            hushHeard = false;
            return;
        }
        RandomSource r = mc.level.random;
        if (r.nextDouble() < EndOverhaulConfig.stormRumbleChance() * storm) play(ModSounds.WEATHER_STORM_RUMBLE.get(), storm * share(), r);
        float ember = WeatherClient.factor(WeatherKind.EMBER_FALL) * open;
        if (r.nextDouble() < EndOverhaulConfig.emberCrackleChance() * ember) play(ModSounds.WEATHER_EMBER_CRACKLE.get(), ember, r);
        float swarm = WeatherClient.factor(WeatherKind.MOTE_SWARM) * open;
        if (r.nextDouble() < EndOverhaulConfig.swarmChimeChance() * swarm) play(ModSounds.WEATHER_SWARM_CHIME.get(), swarm, r);
        // The Hush comes in with a soft muffle, once, before its silence takes the ambient channel.
        float hush = WeatherClient.factor(WeatherKind.HUSH);
        if (hush > 0.02F && !hushHeard) {
            hushHeard = true;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forAmbientAddition(ModSounds.WEATHER_HUSH_ONSET.get()));
        } else if (hush <= 0) hushHeard = false;
    }

    static float open() {
        return open;
    }

    /** How much of the weather outside is heard where the player stands: all of it under open sky, a part of it indoors. */
    static float share() {
        return Mth.lerp(open, AmbienceConfig.stormUnderRoof(), 1.0F);
    }

    /**
     * How much of the sky just above {@code from} is open, over five columns around it. Only the nearest blocks count, so
     * an island far overhead is no roof, and leaves let sound through.
     */
    private static float openness(Level level, BlockPos from) {
        int clear = 0, reach = AmbienceConfig.roofReach();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int[] o : LOOK_UP) {
            boolean roof = false;
            for (int y = 1; y <= reach && !roof; y++) {
                BlockState s = level.getBlockState(p.setWithOffset(from, o[0], y, o[1]));
                roof = s.blocksMotion() && !s.is(BlockTags.LEAVES);
            }
            if (!roof) clear++;
        }
        return (float) clear / LOOK_UP.length;
    }

    /** A one-shot a few blocks off, in a random direction, as loud as the weather is strong. */
    private static void play(SoundEvent sound, float strength, RandomSource r) {
        Minecraft mc = Minecraft.getInstance();
        double a = r.nextDouble() * Math.PI * 2, d = 3 + r.nextDouble() * 5;
        mc.getSoundManager().play(new SimpleSoundInstance(sound, SoundSource.WEATHER, strength, 0.9F + r.nextFloat() * 0.2F, r,
                mc.player.getX() + Math.cos(a) * d, mc.player.getEyeY() + r.nextDouble() * 4 - 1, mc.player.getZ() + Math.sin(a) * d));
    }

    /** The storm's bed: follows the player, its volume the storm's strength; ends when the storm has gone. */
    private static final class StormLoop extends AbstractTickableSoundInstance {
        StormLoop() {
            super(ModSounds.WEATHER_STORM_LOOP.get(), SoundSource.WEATHER, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            relative = true;
            volume = 0.01F;
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            float f = mc.level == null || mc.level.dimension() != Level.END || !EndOverhaulConfig.weatherSounds() ? 0
                    : WeatherClient.factor(WeatherKind.DRAGON_STORM);
            if (f <= 0.005F) {
                stop();
                return;
            }
            volume = f * share();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
