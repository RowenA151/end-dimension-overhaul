package io.github.rowena151.endoverhaul.skylife;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.FishCompany;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.config.SkyFlyersConfig;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.family.Family;
import io.github.rowena151.endoverhaul.family.Member;
import io.github.rowena151.endoverhaul.registry.ModSkyfish;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A skyfish (docs/22): the Skyray, a small manta, the Moonfish, a living bubble, the Skylance, a silver blade of the high
 * air, or the Gloamfish, a pale lamp of the deep void. They live in the
 * open air and need no land: a {@link School} of them swims round its own patch of sky, scatters from dragons and Wyrms
 * ({@link #FLEE}) and closes up again. A player gliding among them is carried ({@link Slipstream}). Wild ones are not
 * saved; a named or egg-spawned one is, with its patch.
 */
public class Skyfish extends PathfinderMob implements io.github.rowena151.endoverhaul.anim.SafeGeoEntity, FishCompany.Shoaler, WindUp, Member {
    /** What skyfish scatter from: dragons and Wyrms. */
    public static final TagKey<EntityType<?>> FLEE = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("skyfish_flee"));
    private static final EntityDataAccessor<Boolean> DARTING = SynchedEntityData.defineId(Skyfish.class, EntityDataSerializers.BOOLEAN);
    /** An egg-spawned fish joins a school whose patch holds it, up to this many fish. */
    private static final int SCHOOL_MAX = 40;
    /** Ticks from one coast of a fish's to the next; its longest idle (a Gloamfish's `glide_angle`, 5.1 s) fits in the part it coasts. */
    private static final int COAST = 200;

    public enum Species {
        SKYRAY("bank", 14, 0.55), MOONFISH("puff", 5, 0.45), SKYLANCE("roll", 9, 0.45), GLOAMFISH("flare", 4, 0.44);

        /** Its idle clip, and how much of its time it swims rather than glides. */
        final String idle;
        final double swims;
        /** Blocks a migrating school keeps its point ahead of a glider, to be all round them. */
        final double lead;

        Species(String idle, double lead, double swims) {
            this.idle = idle;
            this.lead = lead;
            this.swims = swims;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public double speed() {
            return switch (this) {
                case SKYRAY -> SkyFlyersConfig.skyraySpeed();
                case MOONFISH -> SkyFlyersConfig.moonfishSpeed();
                case SKYLANCE -> SkyFlyersConfig.skylanceSpeed();
                case GLOAMFISH -> SkyFlyersConfig.gloamfishSpeed();
            };
        }

        public SkyFlyersConfig.Spawns spawns() {
            return switch (this) {
                case SKYRAY -> SkyFlyersConfig.SKYRAYS;
                case SKYLANCE -> SkyFlyersConfig.SKYLANCES;
                // no wild Gloamfish but those on their undertows; one from an egg keeps to a patch like a Moonfish's
                case MOONFISH, GLOAMFISH -> SkyFlyersConfig.MOONFISH;
            };
        }
    }

    /** What it is at while its school charges somebody ({@link Lances}). */
    private static final EntityDataAccessor<Byte> LANCE = SynchedEntityData.defineId(Skyfish.class, EntityDataSerializers.BYTE);

    private final Species species;
    private final RawAnimation swim, dart, death;
    private static final RawAnimation POISE = Anims.loop("skylance", "poise"), STUCK = Anims.loop("skylance", "stuck");
    private final Anims.Idles glide;
    @Nullable
    private School school;
    @Nullable
    private SkyHome home;
    private Vec3 slot = Vec3.ZERO;
    private final FishCompany company = new FishCompany(this);
    private float bob;

    public Skyfish(EntityType<? extends Skyfish> type, Level level, Species species) {
        super(type, level);
        this.species = species;
        String m = species.id();
        swim = Anims.loop(m, "swim");
        dart = Anims.loop(m, "dart");
        death = Anims.hold(m, "death");
        glide = switch (species) {
            case SKYRAY -> Anims.idles(m, "glide", species.idle, "glide_skim", "glide_shiver", "glide_stretch", "glide_twitch");
            case MOONFISH -> Anims.idles(m, "glide", species.idle, "blow", "tumble", "lap", "dizzy", "glide_yawn", "glide_shake");
            case SKYLANCE -> Anims.idles(m, "glide", species.idle, "glide_fan", "glide_slash", "glide_stretch", "glide_flick");
            case GLOAMFISH -> Anims.idles(m, "glide", species.idle, "glide_angle", "glide_flicker", "glide_yawn", "glide_shake", "glide_polish");
        };
        // it points its own nose: the usual look control would level it off again every tick
        lookControl = new net.minecraft.world.entity.ai.control.LookControl(this) {
            @Override
            protected boolean resetXRotOnTick() {
                return false;
            }
        };
        setNoGravity(true);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null && hp.getBaseValue() != SkyFlyersConfig.fishHealth()) {
            hp.setBaseValue(SkyFlyersConfig.fishHealth());
            setHealth(getMaxHealth());
        }
        xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    /** Whether it bobs along rather than cuts through the air. */
    private boolean soft() {
        return species == Species.MOONFISH || species == Species.GLOAMFISH;
    }

    public Species species() {
        return species;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DARTING, false);
        b.define(LANCE, Lances.NONE);
        b.define(BABY, false);
    }

    @Override
    public FishCompany company() {
        return company;
    }

    @Override
    public boolean calm() {
        return !darting() && lance() == Lances.NONE && !isPassenger();
    }

    /** Whether it is fleeing something. */
    public boolean darting() {
        return entityData.get(DARTING);
    }

    // ---- young ones ----

    private static final EntityDataAccessor<Boolean> BABY = SynchedEntityData.defineId(Skyfish.class, EntityDataSerializers.BOOLEAN);
    /** What two of a kind are fed to have a young one: skyfish and water kin alike. */
    public static final TagKey<Item> BREEDS_ON = TagKey.create(Registries.ITEM, EndOverhaul.id("fish_breeding_food"));
    private final Family family = new Family(this, BABY, BREEDS_ON);

    @Override
    public Family family() {
        return family;
    }

    @Override
    public boolean isBaby() {
        return entityData.get(BABY);
    }

    @Override
    public void setBaby(boolean young) {
        family.setBaby(young);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BABY.equals(key)) refreshDimensions();
    }

    /** Its school is its family. */
    @Override
    public boolean follows() {
        return false;
    }

    @Override
    public boolean courts() {
        return !darting() && lance() == Lances.NONE && !isPassenger();
    }

    /** Somebody's from now on, it keeps to the air it was fed in: its wild school would be off without it. */
    @Override
    public void fed(boolean first) {
        if (!first) return;
        if (school != null) school.leave(this);
        school = null;
        double high = MobUsesConfig.keptPatch() * 0.4;
        home = SkyHome.at(position().add(0, high * 0.5, 0), MobUsesConfig.keptPatch(), high);
    }

    @Override
    public void born(Mob one, Mob other) {
        grow();
        home = ((Skyfish) one).home;
    }

    // ---- its part when Skylances charge (Lances) ----

    /** Server: ticks it has been at that, and where it aims (on its way: which way it goes, one long). */
    private int lanceTicks;
    Vec3 aim = Vec3.ZERO;

    byte lance() {
        return entityData.get(LANCE);
    }

    void setLance(byte to) {
        entityData.set(LANCE, to);
        lanceTicks = 0;
    }

    int lanceTicks() {
        return lanceTicks;
    }

    void lanceAt(int ticks) {
        lanceTicks = ticks;
    }

    /** Is it poised at somebody, or on its way to them? */
    @Override
    public boolean windingUp() {
        return lance() == Lances.POISED || lance() == Lances.THRUSTS;
    }

    /** Hanging still, its bill on somebody. */
    public boolean poised() {
        return lance() == Lances.POISED;
    }

    /** Stuck in a wall by its bill. */
    public boolean stuck() {
        return lance() == Lances.STUCK;
    }

    /** Nose along {@code way}, turning at most {@code turn} degrees. */
    void point(Vec3 way, float turn) {
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90F, turn));
        yBodyRot = yHeadRot = getYRot();
        setXRot(Mth.approach(getXRot(), (float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG), turn));
    }

    // ---- its school ----

    /** Places a whole school in the clear air round {@code at}: SkySpawner's placer. Public for tests. */
    public static java.util.List<Skyfish> place(ServerLevel level, EntityType<Skyfish> type, Species species, Vec3 at, int count) {
        SkyFlyersConfig.Spawns s = species.spawns();
        School school = new School(SkyHome.at(at, s.radius(), s.height()), species, at, level.random.nextDouble() * Math.PI * 2);
        java.util.List<Skyfish> out = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            Skyfish f = SkySpawner.add(level, type, SkySpawner.jitter(level.random, at, 3.5, 2));
            if (f == null) continue;
            f.grow();
            f.join(school);
            out.add(f);
        }
        return out;
    }

    /**
     * Places a school on its migration: at {@code at} on {@code track} (whole legs, then how far along that one),
     * {@code pace} blocks a tick, flying in a skein. It is let go where the ticking world ends. See migration/Migrations.
     */
    public static java.util.List<Skyfish> migrate(ServerLevel level, Species species, io.github.rowena151.endoverhaul.migration.Migrations.Track track, double at, double pace, int count) {
        School school = School.migrating(species, track, at, pace);
        java.util.List<Skyfish> out = new java.util.ArrayList<>();
        if (school == null) return out;
        for (int i = 0; i < count; i++) {
            Skyfish f = SkySpawner.add(level, type(species), school.place(skein(i, species)));
            if (f == null) continue;
            f.grow();
            f.join(school);
            f.face(school.heading());
            out.add(f);
        }
        return out;
    }

    /** Whether it is passing through on a migration route, with no patch of its own. */
    public boolean migrating() {
        return school != null && school.migrates();
    }

    /** Its school's journey ends here (the edge of the ticking world): a wild fish goes with it, a kept one stays. */
    void letGo() {
        school = null;
        if (!isPersistenceRequired() && !hasCustomName() && !Charging.busy(this)) discard();
    }

    /** A wild Skyray is a size of its own. */
    private void grow() {
        var size = getAttribute(Attributes.SCALE);
        if (species != Species.SKYRAY || size == null) return;
        double lo = SkyFlyersConfig.skyrayScaleMin(), hi = Math.max(lo, SkyFlyersConfig.skyrayScaleMax());
        size.setBaseValue(lo + random.nextDouble() * (hi - lo));
        refreshDimensions();
    }

    /** Client: how far a Skyray leans into its turn, degrees (more than none: to its right), eased. */
    private float lean, leanO;

    public float lean(float partial) {
        return Mth.lerp(partial, leanO, lean);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide || species != Species.SKYRAY) return;
        leanO = lean;
        lean = Mth.lerp(0.15F, lean, Mth.clamp(Mth.wrapDegrees(getYRot() - yRotO) * 22, -55, 55));
    }

    void join(School s) {
        if (school != null) school.leave(this);
        school = s;
        home = s.migrates() ? null : s.home();
        takePlace(s.join(this));
        bob = random.nextFloat() * Mth.TWO_PI;
    }

    /** Its place in its school from now on. */
    void takePlace(int i) {
        slot = school.migrates() ? skein(i, species) : station(i, species);
    }

    /** Blocks it is from its place in its school; 0 if it has none. Public for tests. */
    public double astray() {
        return school == null ? 0 : school.place(slot).distanceTo(position());
    }

    /**
     * The {@code i}th place in a school, off its point: x back, y up, z to the side. Skyrays fly in one wedge, the first at its point,
     * Skylances side by side in ranks like thrown spears, Moonfish and Gloamfish hang in a round cloud.
     */
    static Vec3 station(int i, Species species) {
        double gap = SkyFlyersConfig.spacing(), a = i * 2.399963;
        if (species == Species.SKYLANCE) {
            int file = (i % 5 + 1) / 2 * ((i % 5 & 1) == 0 ? 1 : -1);
            return new Vec3(Math.abs(file) * gap * 0.7 + i / 5 * gap * 1.2 + Math.sin(i * 4.1) * gap * 0.4, (i / 5 % 2) * gap * 0.8 + Math.sin(i * 1.7) * 0.4, file * gap * 0.75);
        }
        if (species == Species.SKYRAY) {
            // a little uneven, as living things fly
            double apart = SkyFlyersConfig.skyraySpacing();
            int rank = (i + 1) / 2, side = (i & 1) == 0 ? 1 : -1;
            return new Vec3((rank + (i == 0 ? 0 : 0.25 * Math.sin(i * 4.1))) * apart, Math.sin(i * 1.7) * apart * 0.45, side * rank * apart);
        }
        double up = Math.sin(i * 2.1), out = Math.cbrt(i) * gap * 0.95;
        return new Vec3(Math.cos(a) * out * Math.sqrt(1 - up * up * 0.8), up * out * 0.8, Math.sin(a) * out * Math.sqrt(1 - up * up * 0.8));
    }

    /** The {@code i}th place in a migrating school: Skyrays in arrowheads one behind the other, Skylances in their ranks, the others in a long cloud. */
    static Vec3 skein(int i, Species species) {
        double gap = SkyFlyersConfig.spacing();
        if (species == Species.SKYLANCE) return station(i, species);
        if (species != Species.SKYRAY) {
            Vec3 s = station(i, species);
            return new Vec3(s.x * 1.7, s.y * 0.8, s.z * 0.8);
        }
        int row = i % 3, rank = (i / 3 + 1) / 2, side = (i / 3 & 1) == 0 ? 1 : -1;
        return new Vec3(rank * gap * 0.95 + row * gap * 1.5, Math.sin(i * 1.7) * 0.5 - row * 0.7, side * rank * gap);
    }

    @Nullable
    public SkyHome home() {
        return home;
    }

    public int schoolSize() {
        return school == null ? 0 : school.size();
    }

    /** A fish with no school (from an egg, a lead, /summon or a save) joins one of its kind near it, or starts one where it is. A kept one joins only kept ones: a wild school would take it off to its own patch, and then be gone. */
    private School findSchool(ServerLevel level) {
        for (Skyfish f : level.getEntitiesOfClass(Skyfish.class, getBoundingBox().inflate(16), f -> f != this && f.species == species && (!isPersistenceRequired() || f.isPersistenceRequired()) && f.school != null && !f.school.migrates()))
            if (f.school.size() < SCHOOL_MAX && (home == null || home.holds(f.school.home().center()))) return f.school;
        SkyFlyersConfig.Spawns s = species.spawns();
        SkyHome h = home != null ? home : SkyHome.at(position(), s.radius(), s.height());
        return new School(h, species, position(), random.nextDouble() * Math.PI * 2);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl)) return;
        if (lance() != Lances.NONE && (isPassenger() || isLeashed() || school == null || school.lances() == null)) setLance(Lances.NONE);
        if (isPassenger()) { // caught: no school of its own any more
            if (school != null) school.leave(this);
            school = null;
            if (!darting()) entityData.set(DARTING, true);
            return;
        }
        if (isLeashed()) {
            family.tick();
            led(sl);
            return;
        }
        family.tick();
        if (school == null) join(findSchool(sl));
        school.tick(sl);
        if (school == null) return; // let go
        if (school.lances() != null) {
            lanceTicks++;
            boolean fast = lance() == Lances.NONE || lance() == Lances.THRUSTS;
            if (darting() != fast) entityData.set(DARTING, fast);
            school.lances().drive(sl, this);
            return;
        }
        if (Charging.busy(this)) return; // it keeps its place meanwhile
        Player asks = species == Species.MOONFISH ? sl.getNearestPlayer(getX(), getY(), getZ(), 14, p -> Charging.trusts(this, (Player) p)) : null;
        if (asks != null) { // down to the crystal held out to it
            Vec3 to = asks.getEyePosition().add(asks.getLookAngle().multiply(1, 0, 1).scale(2.2)).subtract(position());
            setDeltaMovement(getDeltaMovement().lerp(to.scale(0.1).length() > 0.25 ? to.normalize().scale(0.25) : to.scale(0.1), 0.2));
            face(getDeltaMovement());
            return;
        }
        long now = sl.getGameTime();
        Vec3 pulled = school.scared(now) ? null : family.pull(species.speed() * 2.2);
        if (pulled != null) { // to its mate, or to food in a hand
            if (darting()) entityData.set(DARTING, false);
            if (horizontalCollision) pulled = pulled.add(0, 0.2, 0);
            setDeltaMovement(getDeltaMovement().lerp(pulled, 0.2));
            face(getDeltaMovement());
            return;
        }
        if (school.shelter() != null) {
            hide(sl, school.shelter(), now);
            return;
        }
        boolean scared = school.scared(now);
        if (darting() != scared) entityData.set(DARTING, scared);
        company.tick(sl);
        Vec3 v = getDeltaMovement(), want;
        if (!scared && tickCount < calledUntil) {
            Vec3 to = calledTo.subtract(position()).scale(0.12);
            setDeltaMovement(v.lerp(to.length() > calledFast ? to.normalize().scale(calledFast) : to, 0.2));
            face(regards.subtract(position()));
            return;
        }
        if (scared && school.threat() != null) {
            // Every fish its own way out, all of them away from what came.
            Vec3 off = position().subtract(school.threat());
            Vec3 own = new Vec3(Math.cos(bob * 3), Math.sin(bob * 5) * 0.6, Math.sin(bob * 3));
            want = off.lengthSqr() < 1e-4 ? own : off.normalize().add(own.scale(0.8));
            // Not past the edge of its patch for good: the farther out, the more it curls back.
            double out = school.home().out(position());
            if (out > 1.3) want = want.add(school.home().center().subtract(position()).normalize().scale(out));
            // A burst, easing off once it is well clear, so the school doesn't lose itself.
            double left = Mth.clamp((SkyFlyersConfig.fleeRange() + 8 - off.length()) / 12, 0.12, 1);
            want = want.normalize().scale(SkyFlyersConfig.dartSpeed() * left);
        } else {
            // The way the school went where it is: a turn reaches it a beat after those ahead.
            Vec3 h = school.way(slot.x);
            boolean ray = species == Species.SKYRAY;
            double sway = Math.sin(now * 0.045 + bob), rise = Math.sin(now * (soft() ? 0.07 : 0.04) + bob * 2);
            Vec3 at = school.place(slot.add(sway * (ray ? 0.2 : 0.4), rise * (soft() ? 0.6 : 0.3), sway * (ray ? 0.25 : 0.6)));
            Vec3 to = at.subtract(position());
            double most = Math.max(school.speed() * 1.6, species.speed() * 2.5);
            want = h.scale(school.speed()).add(to.scale(ray ? 0.12 : 0.07));
            if (want.length() > most) want = want.normalize().scale(most);
        }
        // Against an island it slides up and over.
        if (horizontalCollision) want = want.add(0, 0.2, 0);
        else if (verticalCollision) want = want.add(random.nextGaussian() * 0.1, onGround() ? 0.15 : -0.15, random.nextGaussian() * 0.1);
        setDeltaMovement(v.lerp(want, scared ? 0.3 : 0.16));
        face(getDeltaMovement());
    }

    private static final double CALLED_SPEED = 0.14;
    private int calledUntil;
    private double calledFast = CALLED_SPEED;
    private Vec3 calledTo = Vec3.ZERO, regards = Vec3.ZERO;

    /** For {@code ticks} it leaves its school for {@code at}, or keeps there, with its nose to {@code look} (alive/antic). */
    public void call(Vec3 at, Vec3 look, int ticks) {
        call(at, look, ticks, CALLED_SPEED);
    }

    /** The same, at {@code fast} blocks a tick. */
    public void call(Vec3 at, Vec3 look, int ticks, double fast) {
        calledFast = fast;
        calledTo = at;
        regards = look;
        calledUntil = tickCount + ticks;
    }

    /** The giant Puffwisp among whose tendrils its school hides; null if it does not. */
    @Nullable
    public io.github.rowena151.endoverhaul.puffwisp.Puffwisp shelter() {
        return school == null ? null : school.shelter();
    }

    /** Whether it swims in one school with {@code o}, and one of more than {@code few}. */
    public boolean schoolsWith(Skyfish o, int few) {
        return school != null && school == o.school && school.size() > few;
    }

    /** Whether two of its school are at a game now. */
    public boolean schoolPlays() {
        return school != null && school.plays();
    }

    /** Its place in its school (x back, y up, z to the side of the way it swims). */
    public Vec3 slot() {
        return slot;
    }

    /** Swims at {@code off} in its school, as {@link #slot} is counted, for the next few ticks: for games on the way. */
    public void swimAt(Vec3 off) {
        if (school == null) return;
        // it trails what it swims after by its speed over 0.12, so it aims that much ahead
        Vec3 way = school.way(off.x), at = school.place(off).add(way.scale(school.speed() / 0.12));
        double most = Math.max(school.speed() * 1.6, species.speed() * 2.5);
        call(at, position().add(getDeltaMovement().lengthSqr() < 1e-4 ? way : getDeltaMovement().normalize().scale(4)), 4, most);
    }

    /** Whether its school plays before a Lith's bow. */
    public boolean atBow() {
        return school != null && school.atBow();
    }

    /** Tests: how its school's hiding stands. */
    public String hideForTests() {
        return school == null ? "no school" : school.hideForTests(level().getGameTime());
    }

    /** Whether it is in among them by now. */
    public boolean sheltered() {
        var giant = shelter();
        return giant != null && distanceToSqr(giant) < Mth.square(giant.getScale() * 0.6 + 2);
    }

    /** In under {@code giant}'s sac as fast as it can, then round among its tendrils, close and small. */
    private void hide(ServerLevel level, io.github.rowena151.endoverhaul.puffwisp.Puffwisp giant, long now) {
        double size = giant.getScale(), a = bob + now * 0.02, out = size * (0.1 + 0.16 * (0.5 + 0.5 * Math.sin(bob * 7)));
        Vec3 at = giant.position().add(Math.cos(a) * out, size * (0.02 + 0.16 * Math.sin(bob * 3 + now * 0.03)), Math.sin(a) * out), to = at.subtract(position());
        boolean far = to.lengthSqr() > 16;
        if (darting() != far) entityData.set(DARTING, far);
        company.tick(level);
        double fast = far ? SkyFlyersConfig.dartSpeed() : 0.2;
        Vec3 want = to.scale(0.2);
        if (want.length() > fast) want = want.normalize().scale(fast);
        if (horizontalCollision) want = want.add(0, 0.2, 0);
        setDeltaMovement(getDeltaMovement().lerp(want, 0.25));
        face(getDeltaMovement());
    }

    /** On a lead it leaves its school and swims by whoever holds it, faster the farther behind it is. Its next patch is wherever it is let go. */
    private void led(ServerLevel level) {
        var holder = getLeashHolder();
        if (school != null) school.leave(this);
        school = null;
        if (holder == null || holder.level() != level) { // gone through a portal without it: it waits
            setDeltaMovement(getDeltaMovement().scale(0.8));
            return;
        }
        // several on leads spread out round their holder; its patch hangs over the place, clear of the ground
        double high = MobUsesConfig.keptPatch() * 0.4;
        home = SkyHome.at(holder.position().add(0, high + 2, 0), MobUsesConfig.keptPatch(), high);
        if (darting()) entityData.set(DARTING, false);
        company.tick(level);
        double a = level.getGameTime() * 0.03 + getId() * 2.399963, out = 1.6 + holder.getBbWidth() / 2;
        Vec3 at = holder.position().add(Math.cos(a) * out, holder.getBbHeight() + 1 + Math.sin(a * 1.7) * 0.4, Math.sin(a) * out), to = at.subtract(position());
        Vec3 want = to.scale(0.15);
        if (want.length() > MobUsesConfig.ledSpeed()) want = want.normalize().scale(MobUsesConfig.ledSpeed());
        if (horizontalCollision) want = want.add(0, 0.2, 0);
        setDeltaMovement(getDeltaMovement().lerp(want, 0.3));
        face(getDeltaMovement());
    }

    /** Its place by its holder is its own business ({@link #led}). */
    @Override
    protected boolean shouldStayCloseToLeashHolder() {
        return false;
    }

    /** Nose along its flight, turning no faster than a fish can. */
    void face(Vec3 v) {
        double flat = Math.sqrt(v.x * v.x + v.z * v.z);
        if (flat < 0.01) return;
        float yaw = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90F, pitch = (float) -(Mth.atan2(v.y, flat) * Mth.RAD_TO_DEG);
        setYRot(Mth.approachDegrees(getYRot(), yaw, 14));
        yBodyRot = yHeadRot = getYRot();
        setXRot(Mth.approach(getXRot(), Mth.clamp(pitch, -50, 50), 6));
    }

    // ---- body: it swims in air ----

    /** A blow is carrying it off: it does not steer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || io.github.rowena151.endoverhaul.anim.Floored.carried(this);
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** Nor does it shove anybody: a school close about a giant Puffwisp would push it along for miles. */
    @Override
    protected void doPush(Entity other) {}

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        return true; // it swims in the open sky: no light or ground rule
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        var ate = family.interact(player, hand, voice("ambient"));
        return ate != null ? ate : super.mobInteract(player, hand);
    }

    /** Three led to the same place are a school there, which carries a glider as any school does. */
    @Override
    public boolean canBeLeashed() {
        return MobUsesConfig.leadFish() && isAlive() && !isPassenger();
    }

    /** A school is close company: another fish is no obstruction. */
    @Override
    public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader level) {
        return !level.containsAnyLiquid(getBoundingBox());
    }

    /** Hit, the whole school scatters, unless they are Skylances enough to turn on whoever did it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && level() instanceof ServerLevel sl) {
            if (isAlive()) triggerAnim(Anims.ACTION, "hurt"); // one poised is put off by it: nothing to hide
            Entity by = source.getEntity();
            if (school != null && FightBack.culprit(this, source) instanceof net.minecraft.world.entity.LivingEntity who && school.turnOn(this, who, sl.getGameTime())) return true;
            if (school != null) school.scare(by != null ? by.position() : position(), sl.getGameTime());
        }
        return hit;
    }

    /**
     * A Moonfish's death in ticks (scripts/models/skyfish_moods.py, `death`): its bubble pops, and the small fish that was in
     * it swims up until it is a star.
     */
    private static final int DEATH_BLEND = 2, POP = DEATH_BLEND + 12, STAR = DEATH_BLEND + 36, STAR_UP = 27;

    /** A Moonfish pops like the bubble it is, and the fish in it goes free; a Skyray tumbles. */
    @Override
    protected void tickDeath() {
        ++deathTime;
        if (species == Species.MOONFISH) {
            setDeltaMovement(getDeltaMovement().scale(0.7));
            setXRot(Mth.approach(getXRot(), 0, 6)); // level by the pop, so the fish goes straight up
            if (level().isClientSide) burst();
            else if (deathTime == POP) playSound(ModSounds.MOONFISH_DEATH.get(), getSoundVolume(), getVoicePitch());
        }
        if (deathTime >= (species == Species.MOONFISH ? STAR + 2 : 20) && !level().isClientSide() && !isRemoved()) {
            if (species != Species.MOONFISH) level().broadcastEntityEvent(this, (byte) 60); // no smoke: it left as a star
            remove(RemovalReason.KILLED);
        }
    }

    /** Client: a ring of little bubbles thrown out where it popped, then a wake behind the fish, then the star's glint. */
    private void burst() {
        double x = getX(), y = getY(0.5), z = getZ();
        if (deathTime == POP) {
            for (int i = 0; i < 20; i++) {
                double a = i * 2.399963, up = 1 - 2 * (i + 0.5) / 20, out = Math.sqrt(1 - up * up);
                Vec3 d = new Vec3(Math.cos(a) * out, up, Math.sin(a) * out);
                double v = 0.08 + random.nextDouble() * 0.11;
                level().addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.SKY_BUBBLE.get(), x + d.x * 0.45, y + d.y * 0.45, z + d.z * 0.45, d.x * v, d.y * v, d.z * v);
            }
        } else if (deathTime > POP + 10 && deathTime < STAR && deathTime % 2 == 0) {
            double u = (deathTime - POP - 10.0) / (STAR - POP - 10);
            level().addParticle(io.github.rowena151.endoverhaul.registry.ModWeather.SKY_BUBBLE.get(), x + random.nextGaussian() * 0.12, y + Math.pow(u, 1.6) * STAR_UP / 16.0, z + random.nextGaussian() * 0.12, 0, 0, 0);
        } else if (deathTime == STAR) {
            for (int i = 0; i < 7; i++)
                level().addParticle(ParticleTypes.END_ROD, x, y + STAR_UP / 16.0, z, random.nextGaussian() * 0.035, random.nextGaussian() * 0.035, random.nextGaussian() * 0.035);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (school != null) school.leave(this);
        super.remove(reason);
    }

    // ---- wild ones come and go ----

    @Nullable
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty,
            MobSpawnType type, @Nullable net.minecraft.world.entity.SpawnGroupData data) {
        if (type == MobSpawnType.SPAWN_EGG || type == MobSpawnType.DISPENSER || type == MobSpawnType.BUCKET) setPersistenceRequired();
        return super.finalizeSpawn(level, difficulty, type, data);
    }

    /** Seconds a fish may be out of the ticking world before {@link #sweep} takes it: chunks just loaded take a moment to tick. */
    private static final int STRANDED = 10;
    private int stranded;

    /** Every skyfish in a server's world, those in unloaded chunks too (onRemovedFromLevel comes for them as well, so {@link #sweep} clears it). */
    private static final java.util.Set<Skyfish> ALL = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) ALL.add(this);
    }

    /**
     * Takes the wild schools with nobody left near them out of the world. They are never saved, and the game leaves such
     * entities in memory when their chunks unload; with none of a school ticking, it can't go by itself. Called once a second.
     */
    public static void sweep() {
        java.util.Set<School> on = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        java.util.List<Skyfish> still = new java.util.ArrayList<>();
        ALL.removeIf(Skyfish::isRemoved);
        for (Skyfish f : ALL) {
            if (((ServerLevel) f.level()).isPositionEntityTicking(f.blockPosition())) {
                on.add(f.school);
                f.stranded = 0;
            } else if (!f.shouldBeSaved() && ++f.stranded >= STRANDED) still.add(f);
        }
        for (Skyfish f : still) if (f.school == null || !on.contains(f.school)) f.discard();
    }

    /** The server has stopped. */
    public static void forget() {
        ALL.clear();
    }

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && (isPersistenceRequired() || hasCustomName() || Charging.busy(this)); // it has somebody's crystal
    }

    /** No chance despawn in sight: a school goes as one, past 144 blocks. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return !isPersistenceRequired() && !hasCustomName() && !Charging.busy(this) && distance > 144 * 144;
    }

    /** A small body, but a school is worth seeing from afar. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double far = SkyFlyersConfig.seenFrom() * getViewScale();
        return distance < far * far;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        family.save(tag);
        if (home != null) {
            tag.put("SkyHome", home.save());
            tag.putString("SkyHomeIn", level().dimension().location().toString());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        family.load(tag);
        // through a portal it is this same tag in another world, where its old patch means nothing
        if (tag.contains("SkyHome") && (!tag.contains("SkyHomeIn") || tag.getString("SkyHomeIn").equals(level().dimension().location().toString()))) home = SkyHome.load(tag.getCompound("SkyHome"));
    }

    // ---- sounds ----

    /** Its own sound (registry/ModSounds) for {@code call}. */
    private SoundEvent voice(String call) {
        return net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(EndOverhaul.id("entity." + species.id() + "." + call));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return voice("ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return voice("hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return species == Species.MOONFISH ? ModSounds.MOONFISH_HURT.get() : voice("death"); // a Moonfish's own is heard when it pops
    }

    /** A school is a dozen voices: each speaks seldom. */
    @Override
    public int getAmbientSoundInterval() {
        return 900;
    }

    // ---- model (GeckoLib) ----

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(Anims.gaitController(this, "base", 8, state -> {
            RawAnimation pose = basePose();
            state.getController().transitionLength(state.getController().getCurrentRawAnimation() == null ? 0 : pose == death && species == Species.MOONFISH ? DEATH_BLEND : lance() != Lances.NONE ? 3 : 8);
            state.setControllerSpeed(pose == swim || pose == dart ? Anims.gait(this, pose == dart ? 13 : species.speed() * 22, 0.7F, 1.7F) : 1.0F);
            return state.setAndContinue(pose);
        }));
        controllers.add(Anims.shoalMoods(this, species.id(), f -> !f.calm()));
        controllers.add(Anims.actions(this, species.id(), "hurt"));
    }

    private RawAnimation basePose() {
        if (isDeadOrDying()) return death;
        String tour = Anims.tourPose(this);
        if (tour != null) return Anims.loopOrHold(species.id(), tour);
        switch (lance()) {
            case Lances.POISED -> { return POISE; }
            case Lances.STUCK -> { return STUCK; }
            default -> {}
        }
        if (darting()) return dart;
        // Swim a few strokes, then glide a while: each fish at its own time.
        // A Moonfish then mostly gets up to something.
        return Anims.strokes(this, COAST, species.swims) ? swim : glide.pick(this, COAST, species == Species.MOONFISH ? 0.2 : 0.4);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** The registered type of {@code s}. */
    public static EntityType<Skyfish> type(Species s) {
        return switch (s) {
            case SKYRAY -> ModSkyfish.SKYRAY.get();
            case MOONFISH -> ModSkyfish.MOONFISH.get();
            case SKYLANCE -> ModSkyfish.SKYLANCE.get();
            case GLOAMFISH -> ModSkyfish.GLOAMFISH.get();
        };
    }
}
