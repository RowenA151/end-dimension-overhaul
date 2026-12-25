package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Mind;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.sound.LongTable;
import io.github.rowena151.endoverhaul.sound.Tuned;
import io.github.rowena151.endoverhaul.sound.SmallTable;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The long sound that lies under a creature's calls and small sounds, for those that have one ({@link LongTable}). It goes
 * with the creature, swells as it gets going, gives way while it calls, and fades in and out as it comes among the few
 * nearest. Client only.
 */
public final class LongSounds {
    private LongSounds() {}

    /** One that sounds already counts as this much nearer, so two at about the same distance don't take turns. */
    private static final double KEEP = 0.5;

    /** Ticks to the next try for one the game had no channel for. */
    private static final int RETRY = 60;

    private static final Map<Entity, Loop> LOOPS = new IdentityHashMap<>();
    private static ClientLevel in;
    private static int ticks;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != in) {
            LOOPS.values().forEach(Loop::end);
            LOOPS.clear();
            in = level;
        }
        if (level == null || mc.isPaused() || ++ticks % 10 != 0) return; // its own count: the world's stands still in a /tick freeze
        choose(mc, level, mc.gameRenderer.getMainCamera().getPosition());
    }

    private static void choose(Minecraft mc, ClientLevel level, Vec3 ear) {
        List<SmallTable.Near<Entity>> near = new ArrayList<>();
        if (LookConfig.LONG_VOLUME.get() > 0 && level.tickRateManager().runsNormally())
            for (Entity e : level.entitiesForRendering()) {
                String name = SmallSounds.name(e);
                LongTable.Bed bed = name == null ? null : LongTable.of(name);
                if (bed == null || SmallSounds.silent(e) || muted(mc, e) || bed.asleep() == 0 && e.getPose() == Mind.DOZING) continue;
                double d = Math.sqrt(e.getBoundingBox().distanceToSqr(ear));
                if (d < bed.reach()) near.add(new SmallTable.Near<>(e, name, LOOPS.containsKey(e) ? d * KEEP : d));
            }
        Map<Entity, Float> now = SmallTable.heard(near, LookConfig.LONG_VOICES.i(), LookConfig.LONG_PER_KIND.i(), LookConfig.LONG_HERD.f());
        LOOPS.entrySet().removeIf(l -> {
            Loop loop = l.getValue();
            loop.share = now.getOrDefault(l.getKey(), 0F);
            if (!loop.isStopped() && !muted(mc, l.getKey()) && (loop.age <= RETRY || mc.getSoundManager().isActive(loop))) return false;
            loop.end();
            return true;
        });
        now.forEach((e, share) -> {
            if (share <= 0 || LOOPS.containsKey(e)) return;
            Loop loop = new Loop(e, SmallSounds.name(e));
            loop.share = share;
            LOOPS.put(e, loop);
            mc.getSoundManager().play(loop);
        });
        LOOPS.values().forEach(loop -> loop.age += 10);
    }

    /**
     * Whether its slider is at 0. The engine then takes a sound's channel away but goes on calling it active, so a loop would
     * stay silent after the slider comes up again: none is kept or started until then.
     */
    private static boolean muted(Minecraft mc, Entity e) {
        return mc.options.getSoundSourceVolume(e.getSoundSource()) <= 0;
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final Entity of;
        private final LongTable.Bed bed;
        private final float own;
        private final boolean tuned;
        /** Of the volume, while it is among those heard; 0 once it no longer is. */
        float share;
        int age;
        private float loud, speed;

        Loop(Entity e, String name) {
            // by its id, so a creature keeps the same take and pitch for life and two beside each other are not in step
            super(SoundEvent.createVariableRangeEvent(EndOverhaul.id("entity." + name + ".bed")), e.getSoundSource(), RandomSource.create(e.getUUID().getLeastSignificantBits()));
            of = e;
            bed = LongTable.of(name);
            tuned = Tuned.is(name);
            own = 0.95F + 0.1F * (float) Math.floorMod(e.getUUID().getMostSignificantBits(), 1000) / 1000;
            looping = true;
            delay = 0;
            volume = 0;
            follow();
        }

        void end() {
            stop();
        }

        private void follow() {
            Vec3 at = of.getBoundingBox().getCenter();
            x = at.x;
            y = at.y;
            z = at.z;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            boolean gone = of.isRemoved() || SmallSounds.silent(of) || LookConfig.LONG_VOLUME.get() <= 0;
            float want = 0;
            if (!gone) {
                follow();
                double way = Math.sqrt(Mth.square(of.getX() - of.xo) + Mth.square(of.getY() - of.yo) + Mth.square(of.getZ() - of.zo)) * 20;
                speed += ((float) Math.min(way, 60) - speed) * 0.08F;
                want = share * bed.loud(speed, of.getPose() == Mind.DOZING);
                if (of.getPose() == Mind.ALERT && !(of instanceof Mob m && m.isAggressive())) want *= 0.5F; // it holds its breath
                if (SmallSounds.calling(of)) want *= LookConfig.LONG_UNDER_CALLS.f();
            }
            float step = 1 / (20 * LookConfig.LONG_FADE.f());
            loud = Mth.approach(loud, want, step);
            if (loud <= 0 && (gone || share <= 0)) {
                stop();
                return;
            }
            volume = loud * LookConfig.LONG_VOLUME.f();
            pitch = tuned ? of instanceof LivingEntity l && l.isBaby() ? Tuned.YOUNG : 1 : own * bed.pitch(speed) * (of instanceof LivingEntity l && l.isBaby() ? 1.25F : 1);
        }
    }
}
