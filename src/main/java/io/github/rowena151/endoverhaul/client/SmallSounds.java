package io.github.rowena151.endoverhaul.client;

import com.google.common.collect.MapMaker;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Mind;
import io.github.rowena151.endoverhaul.anim.life.LifeProfile;
import io.github.rowena151.endoverhaul.anim.life.LifeState;
import io.github.rowena151.endoverhaul.anim.life.Lives;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.sound.SmallTable.Kind;
import io.github.rowena151.endoverhaul.sound.ClipTable;
import io.github.rowena151.endoverhaul.sound.SmallTable;
import io.github.rowena151.endoverhaul.sound.Tuned;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.event.GeoRenderEvent;

/**
 * What a creature sounds like between its calls ({@link SmallTable}). A breath goes out as the drawn chest falls and an
 * antenna ticks as it flicks (the life layer says when, {@link #drawn}); one behind you has no picture to go by and keeps
 * its own time. Each sound comes from the part that makes it. Only the few creatures nearest the camera are heard, one
 * that has just called says nothing more for a moment, and one that is alert holds still.
 *
 * <p>Its calls pass through here too: they come from its mouth, not from between its feet, and never with the same take
 * twice running.
 */
public final class SmallSounds {
    private SmallSounds() {}

    /** Calls that come from the mouth. */
    private static final Set<String> VOICE = Set.of("ambient", "hurt", "squeak", "yelp", "flinch", "death", "growl", "roar", "call", "called", "shriek", "scream", "wail", "answer",
            "eat", "drink", "gulp", "nibble", "choke", "inhale", "exhale", "spit", "shoot", "bite", "free", "warn", "refuse", "tongue", "phase", "last_breath");

    /** Seconds under which a breath is too quick to hear each one at rest, or any but the nearest animal's. */
    private static final float QUICK = 2.7F;

    /** Ticks after its last frame that a creature still counts as drawn. */
    private static final int DRAWN = 5;

    private static final class State {
        /** How loud it may be now; 0 if others are nearer. */
        float share;
        int drawn = -1000, quietTill = -1000, murmured = -1000;
        float effort;
        /** The tick each kind's next sound is due. */
        final int[] due = new int[Kind.values().length];
        /** {@code chest}: the model shows its breath. {@code held}: the last quick breath at rest went unheard, or was the one heard. */
        boolean started, moving, turning, chest, held;
        /** Where its bones were when last drawn, blocks from its place, turned as if it faced south. */
        final Map<String, Vec3> bones = new HashMap<>();
    }

    /** By the very object, as in MotionSounds. */
    private static final Map<Entity, State> STATES = new MapMaker().weakKeys().makeMap();
    private static final Map<ResourceLocation, Sound> LAST = new HashMap<>();
    /** The game time from which another of each kind of creature may call. */
    private static final Map<String, Long> CALLED = new HashMap<>();
    private static List<Entity> heard = List.of();
    private static ClientLevel in;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener(SmallSounds::call);
        NeoForge.EVENT_BUS.addListener((GeoRenderEvent.Entity.Post e) -> place(e));
    }

    /** The creature's name in {@link SmallTable}, or null for one that isn't the mod's. */
    @Nullable
    static String name(Entity e) {
        ResourceLocation id = EntityType.getKey(e.getType());
        return id.getNamespace().equals(EndOverhaul.MODID) ? SmallTable.creature(id.getPath(), e instanceof ClusterDragon d && d.isWild()) : null;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != in) {
            hush();
            CALLED.clear();
            in = level;
        }
        if (level == null || mc.isPaused() || !level.tickRateManager().runsNormally()) return;
        if (LookConfig.SMALL_VOLUME.get() <= 0) {
            hush();
            return;
        }
        if (level.getGameTime() % 10 == 0) choose(level, mc.gameRenderer.getMainCamera().getPosition());
        for (Entity e : heard) if (!e.isRemoved()) live(e);
    }

    private static void hush() {
        heard.forEach(SmallSounds::hush);
        heard = List.of();
    }

    /** It is heard no more; when it is again, its sounds start afresh, not all those that came due meanwhile at once. */
    private static void hush(Entity e) {
        State s = state(e);
        s.share = 0;
        s.started = false;
    }

    /** Whether {@code e} makes no sound of its own accord now. */
    static boolean silent(Entity e) {
        return PartingView.is(e) || e.isSilent() || e.isInvisible() || e instanceof Knucklebone k && k.shut() /* a bone like any other */ || e instanceof LivingEntity l && l.isDeadOrDying();
    }

    /** Whether {@code e} has just called. */
    static boolean calling(Entity e) {
        State s = STATES.get(e);
        return s != null && e.tickCount < s.quietTill;
    }

    /** Who is near enough to hear, nearest first. */
    private static void choose(ClientLevel level, Vec3 ear) {
        List<SmallTable.Near<Entity>> near = new ArrayList<>();
        for (Entity e : level.entitiesForRendering()) {
            String name = name(e);
            SmallTable.Row row = name == null ? null : SmallTable.of(name);
            if (row == null || silent(e)) continue;
            double d = Math.sqrt(e.getBoundingBox().distanceToSqr(ear));
            if (d < row.reach()) near.add(new SmallTable.Near<>(e, name, d));
        }
        Map<Entity, Float> now = SmallTable.heard(near, LookConfig.SMALL_VOICES.i(), LookConfig.SMALL_PER_KIND.i(), LookConfig.SMALL_HERD.f());
        for (Entity e : heard) if (!now.containsKey(e)) hush(e);
        now.forEach((e, share) -> state(e).share = share);
        heard = List.copyOf(now.keySet());
    }

    private static State state(Entity e) {
        return STATES.computeIfAbsent(e, k -> new State());
    }

    /** A tick of one that is heard: what goes by the clock, and by how it moves. */
    private static void live(Entity e) {
        String name = name(e);
        SmallTable.Row row = SmallTable.of(name);
        State s = state(e);
        RandomSource r = e.level().random;
        int now = e.tickCount;
        if (!s.started) { // the first of each comes at a moment of its own, so a herd that walks into earshot is not in step
            for (Kind k : Kind.values()) s.due[k.ordinal()] = now + (int) (r.nextFloat() * row.every(k) * 20);
            s.started = true;
        }
        boolean drawn = now - s.drawn <= DRAWN;
        if (!drawn) {
            s.effort = Math.max(0, s.effort - 0.01F);
            s.chest = false;
        }
        if (!s.chest && row.breath() > 0 && now >= s.due[Kind.BREATH.ordinal()]) {
            boolean asleep = e.getPose() == Mind.DOZING;
            s.due[Kind.BREATH.ordinal()] = now + (int) (row.breath() * (asleep ? 40 : 20 / (1 + s.effort)) * (0.92F + 0.16F * r.nextFloat()));
            breathe(e, name, row, s);
        }
        // one with nothing that twitches (or no picture of it) stirs by the clock
        if (now >= s.due[Kind.FIDGET.ordinal()] + row.fidget() * (drawn ? 20 : 6)) stir(e, name, row, s, null);

        double way = Math.hypot(e.getX() - e.xo, e.getZ() - e.zo);
        boolean moving = way > (s.moving ? 0.01 : 0.06);
        boolean turning = e instanceof LivingEntity l && Math.abs(Mth.wrapDegrees(l.yBodyRot - l.yBodyRotO)) > (s.turning ? 1 : 5);
        boolean settles = s.moving && !moving || !s.turning && turning && !moving;
        s.moving = moving;
        s.turning = turning;
        int shift = Kind.SHIFT.ordinal();
        if (row.shift() > 0 && (now >= s.due[shift] || settles && now >= s.due[shift] - row.shift() * 10)) {
            s.due[shift] = next(now, row.shift(), r);
            if (e.getPose() != Mind.DOZING || r.nextInt(3) == 0) play(e, name, Kind.SHIFT, s, null, settles ? 1 : 0.75F, 1);
        }
        int murmur = Kind.MURMUR.ordinal();
        if (row.murmur() > 0 && now >= s.due[murmur]) {
            s.due[murmur] = next(now, row.murmur(), r);
            if (now >= s.quietTill && e.getPose() != Mind.DOZING && e.getPose() != Mind.ALERT && !(e instanceof Mob m && m.isAggressive()))
                play(e, name, Kind.MURMUR, s, row.mouth(), 1, 1);
        }
    }

    private static int next(int now, float seconds, RandomSource r) {
        return now + (int) (seconds * 20 * (0.55F + 0.9F * r.nextFloat()));
    }

    private static void breathe(Entity e, String name, SmallTable.Row row, State s) {
        if (e.tickCount < s.quietTill) return;
        s.held = !s.held && s.effort < 0.3F && row.breath() < QUICK && e.getPose() != Mind.DOZING; // small quick lungs: at rest, every other one
        if (s.held || s.share < 1 && row.breath() < QUICK && e.getPose() != Mind.DOZING) return;
        if (e.getPose() == Mind.DOZING && row.sleep()) play(e, name, Kind.SLEEP, s, row.mouth(), 1, 1);
        else play(e, name, Kind.BREATH, s, row.mouth(), 0.7F + 0.7F * Math.min(1, s.effort), 1 + 0.12F * s.effort); // out of breath, it pants
    }

    private static void stir(Entity e, String name, SmallTable.Row row, State s, @Nullable String bone) {
        int now = e.tickCount, i = Kind.FIDGET.ordinal();
        if (row.fidget() <= 0 || now < s.due[i]) return;
        s.due[i] = now + (int) (row.fidget() * 20 * (0.7F + 0.8F * e.level().random.nextFloat()));
        if (e.getPose() != Mind.ALERT && e.getPose() != Mind.DOZING) play(e, name, Kind.FIDGET, s, bone == null ? row.mouth() : bone, 1, 1);
    }

    /** The life layer has just moved {@code e}'s model for this frame. */
    static void drawn(Entity e, LifeState life) {
        State s = STATES.get(e);
        if (s == null || s.share <= 0) return;
        String name = name(e);
        SmallTable.Row row = SmallTable.of(name);
        if (row == null) return;
        s.drawn = e.tickCount;
        s.effort = life.effort();
        s.chest = !life.profile().breathes.isEmpty();
        if (row.breath() > 0 && life.breathedOut()) {
            s.due[Kind.BREATH.ordinal()] = e.tickCount + (int) (row.breath() * 20);
            breathe(e, name, row, s);
        }
        if (life.twitched() != null) stir(e, name, row, s, life.twitched());
    }

    /** Whether {@code e} is among those that make small sounds now. */
    static boolean heard(Entity e) {
        State s = STATES.get(e);
        return s != null && s.share > 0;
    }

    /** A clip of {@code e}'s has come to a moment that sounds. It stands in for the next small sound of its kind. */
    static void cue(Entity e, ClipTable.Cue cue) {
        State s = STATES.get(e);
        String name = name(e);
        SmallTable.Row row = SmallTable.of(name);
        if (s == null || s.share <= 0 || row == null) return;
        Kind kind = cue.kind();
        if ((kind == Kind.GREET || kind == Kind.BREATH) && !row.has(kind)) kind = Kind.MURMUR; // a fish yawns with its voice
        if (!row.has(kind)) kind = Kind.FIDGET;
        if (!row.has(kind)) return;
        if ((kind == Kind.MURMUR || kind == Kind.BREATH) && e.tickCount < s.quietTill) return; // a greeting is seen, so it is heard
        if (kind == Kind.MURMUR && e.tickCount - s.murmured < 10) return; // it has just done so by the clock
        if (kind == Kind.GREET) {
            s.quietTill = e.tickCount + LookConfig.SMALL_QUIET.i();
            s.due[Kind.MURMUR.ordinal()] = next(e.tickCount, row.murmur(), e.level().random);
        } else {
            s.due[kind.ordinal()] = next(e.tickCount, row.every(kind), e.level().random);
        }
        play(e, name, kind, s, kind == Kind.SHIFT ? null : row.mouth(), cue.volume(), cue.pitch());
    }

    /** The model as just drawn says where the bones that make sounds are, whatever size, height and pose it was drawn in. */
    private static void place(GeoRenderEvent.Entity.Post event) {
        Entity e = event.getEntity();
        String name = e == null ? null : name(e);
        SmallTable.Row row = name == null ? null : SmallTable.of(name);
        if (row == null || e.level().getEntity(e.getId()) != e) return; // a picture of one (the guide, a spawner)
        State s = state(e);
        if (row.mouth() != null) place(event, e, s, row.mouth());
        LifeProfile life = s.share > 0 ? Lives.get(name) : null;
        if (life != null) for (LifeProfile.Twitch t : life.twitches) place(event, e, s, t.bone());
    }

    private static void place(GeoRenderEvent.Entity.Post event, Entity e, State s, String bone) {
        GeoBone b = event.getModel().getBone(bone).orElse(null);
        if (b == null) return;
        if (!b.isTrackingMatrices()) { // from the next frame on
            b.setTrackingMatrices(true);
            return;
        }
        Vector3f at = b.getLocalSpaceMatrix().getTranslation(new Vector3f());
        s.bones.put(bone, new Vec3(at).yRot(yaw(e))); // kept as on one that faces south, for when it has turned away unseen
    }

    /** Which way it faces, radians; a dragon's yaw is its back's. */
    private static float yaw(Entity e) {
        return (e instanceof EnderDragon d ? d.getYRot() + 180 : e instanceof LivingEntity l ? l.yBodyRot : e.getYRot()) * Mth.DEG_TO_RAD;
    }

    /** Where {@code bone} of {@code e} is, as last drawn; its eyes, out at its front, if it hasn't been. */
    private static Vec3 place(Entity e, @Nullable String bone) {
        if (bone == null) return e.getBoundingBox().getCenter();
        State s = STATES.get(e);
        Vec3 at = s == null ? null : s.bones.get(bone);
        return at == null ? e.getEyePosition().add(new Vec3(0, 0, e.getBbWidth() * 0.5).yRot(-yaw(e))) : e.position().add(at.yRot(-yaw(e)));
    }

    private static void play(Entity e, String name, Kind kind, State s, @Nullable String bone, float volume, float pitch) {
        if (kind == Kind.MURMUR) s.murmured = e.tickCount;
        Vec3 at = place(e, bone);
        RandomSource r = e.level().random;
        boolean baby = e instanceof LivingEntity l && l.isBaby();
        float high = Tuned.is(name) ? 1 : pitch * (baby ? 1.3F : 1) * (0.93F + 0.14F * r.nextFloat());
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(EndOverhaul.id("entity." + name + "." + kind.id), e.getSoundSource(),
                volume * s.share * LookConfig.SMALL_VOLUME.f() * (0.85F + 0.15F * r.nextFloat()), high,
                SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.LINEAR, at.x, at.y, at.z, false));
    }

    /** A sound of one of the mod's creatures is about to play. */
    private static void call(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null || sound.isRelative() || sound instanceof TickableSoundInstance || sound instanceof Placed) return;
        ResourceLocation id = sound.getLocation();
        if (!id.getNamespace().equals(EndOverhaul.MODID) || !id.getPath().startsWith("entity.")) return;
        Vec3 at = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        String[] part = id.getPath().split("\\.");
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && part.length == 3 && VOICE.contains(part[2])) {
            Entity who = null;
            double best = 2.25; // the server's word for where it stands is a little ahead of the picture
            for (Entity e : level.getEntities((Entity) null, AABB.ofSize(at, 4, 4, 4), e -> !(e instanceof PartEntity) && part[1].equals(name(e)))) {
                double d = e.position().distanceToSqr(at);
                if (d >= best) continue;
                best = d;
                who = e;
            }
            if (who != null) {
                SmallTable.Row row = SmallTable.of(part[1]);
                if (row != null) at = place(who, row.mouth());
                State s = state(who);
                s.quietTill = who.tickCount + LookConfig.SMALL_QUIET.i();
            }
        }
        Placed placed = new Placed(sound, at);
        int wait = level != null && part.length == 3 && part[2].equals("ambient") ? turn(part[1], level.getGameTime()) : 0;
        if (wait > 0) Minecraft.getInstance().getSoundManager().playDelayed(placed, wait);
        event.setSound(wait > 0 ? null : placed);
    }

    /** Creatures of a kind call one after the other: ticks till {@code creature} may, no call is lost. */
    private static int turn(String creature, long now) {
        int gap = LookConfig.CALL_GAP.i();
        long free = CALLED.getOrDefault(creature, 0L);
        long at = free > now && free <= now + 5L * gap ? free : now; // the line is too long: it calls out of turn
        CALLED.put(creature, Math.max(at + gap, Math.min(free, now + 6L * gap)));
        return (int) (at - now);
    }

    /** {@code of}, from {@code at}, with another take than the last time its event played. */
    private record Placed(SoundInstance of, Vec3 at) implements SoundInstance {
        @Override
        public WeighedSoundEvents resolve(SoundManager manager) {
            WeighedSoundEvents takes = of.resolve(manager);
            for (int i = 0; i < 6 && takes != null && of.getSound() == LAST.get(of.getLocation()); i++) takes = of.resolve(manager);
            LAST.put(of.getLocation(), of.getSound());
            return takes;
        }

        // two instances of one sound are two sounds: the engine keeps them as keys
        @Override
        public boolean equals(Object o) {
            return this == o;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(this);
        }

        @Override
        public ResourceLocation getLocation() {
            return of.getLocation();
        }

        @Override
        public Sound getSound() {
            return of.getSound();
        }

        @Override
        public SoundSource getSource() {
            return of.getSource();
        }

        @Override
        public boolean isLooping() {
            return of.isLooping();
        }

        @Override
        public boolean isRelative() {
            return of.isRelative();
        }

        @Override
        public int getDelay() {
            return of.getDelay();
        }

        @Override
        public float getVolume() {
            return of.getVolume();
        }

        @Override
        public float getPitch() {
            return of.getPitch();
        }

        @Override
        public double getX() {
            return at.x;
        }

        @Override
        public double getY() {
            return at.y;
        }

        @Override
        public double getZ() {
            return at.z;
        }

        @Override
        public Attenuation getAttenuation() {
            return of.getAttenuation();
        }

        @Override
        public boolean canStartSilent() {
            return of.canStartSilent();
        }

        @Override
        public boolean canPlaySound() {
            return of.canPlaySound();
        }

        @Override
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
            return of.getStream(buffers, sound, looping);
        }
    }
}
