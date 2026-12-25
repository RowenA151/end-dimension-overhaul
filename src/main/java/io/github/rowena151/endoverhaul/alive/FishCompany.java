package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.anim.SafeGeoEntity;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.sound.SmallTable;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * What the fish of the sky and of the Hanging Waters do about each other and about you while they swim: one that sees you
 * come starts, one looks up at what passes over it, two that are close greet each other, and one that starts to play sets
 * off those beside it. Only shown (its clips are on {@link Anims#shoalMoods}); it never steers. Server only, never saved.
 */
public final class FishCompany {
    /** A fish that keeps company. */
    public interface Shoaler {
        FishCompany company();

        /** Whether it has nothing better to do: not fleeing, hunting, lying down or up for air. */
        boolean calm();
    }

    /** How often it looks round, ticks. */
    private static final int LOOK = 10;
    /** Something over it: at least this far up, at most this far to the side, and as wide as this (a player always counts). */
    private static final double OVER_LOW = 3, OVER_SIDE = 5, OVER_WIDE = 1.8;
    /** Ticks a mood takes, so that no other begins in it. */
    private static final int BUSY = 70;

    private final Mob fish;
    private int busyUntil, perkAt, lookAt, greetAt, playAt;
    /** The tick it joins a game somebody beside it began (0: none). */
    private int joinAt;
    private boolean near;
    @Nullable
    private String shown;

    public <T extends Mob & Shoaler & SafeGeoEntity> FishCompany(T fish) {
        this.fish = fish;
        greetAt = fish.getRandom().nextInt(400);
        playAt = fish.getRandom().nextInt(400);
    }

    /** The mood it showed last, or null. For tests. */
    @Nullable
    public String shown() {
        return shown;
    }

    /** In a game now. For tests. */
    public boolean playing() {
        return "play".equals(shown) && fish.tickCount < busyUntil;
    }

    private int alongUntil;

    /** For {@code ticks} it is after another of its kind, or has one after it ({@link WaterMeetings}). */
    void goAlong(int ticks) {
        alongUntil = fish.tickCount + ticks;
    }

    public boolean along() {
        return fish.tickCount < alongUntil;
    }

    /** It is at something of its own ({@code antic/}) for {@code ticks}: no mood of its begins meanwhile, and whoever is here has been noticed. */
    public void occupy(int ticks) {
        busyUntil = Math.max(busyUntil, fish.tickCount + ticks);
        near = true;
    }

    /** When the shoal last passed something on through it (-1: never). */
    private int signalledAt = -1;

    /** Whether the shoal did something together less than {@code ticks} ago. */
    public boolean signalled(int ticks) {
        return signalledAt >= 0 && fish.tickCount - signalledAt < ticks;
    }

    /** What one of a shoal does goes through all of it: those within {@code far} blocks that have not done it yet do it now. */
    public void signal(ServerLevel level, String clip, int ticks, double far) {
        signalledAt = fish.tickCount;
        for (Mob m : level.getEntitiesOfClass(Mob.class, fish.getBoundingBox().inflate(far), m -> m != fish && m.getType() == fish.getType() && m.distanceToSqr(fish) < far * far)) {
            FishCompany c = ((Shoaler) m).company();
            if (c.signalled(ticks) || !m.isAlive() || m.isNoAi() || !((Shoaler) m).calm()) continue;
            c.signalledAt = m.tickCount;
            io.github.rowena151.endoverhaul.alive.antic.Antics.play(m, clip, ticks);
        }
    }

    private boolean free() {
        return fish.isAlive() && !fish.isNoAi() && fish.tickCount >= busyUntil && ((Shoaler) fish).calm();
    }

    /** Once a tick, on the server. */
    public void tick(ServerLevel level) {
        if (joinAt > 0 && fish.tickCount >= joinAt) {
            joinAt = 0;
            if (free()) play();
        }
        if ((fish.tickCount + fish.getId()) % LOOK != 0 || !MobLifeConfig.enabled() || !free()) return;
        Player p = level.getNearestPlayer(fish.getX(), fish.getY(), fish.getZ(), Math.max(MobLifeConfig.fishSeenRange(), MobLifeConfig.fishNoticeRange() + 4), q -> !q.isSpectator());
        if (p == null) {
            near = false;
            return;
        }
        if (notice(p) || lookUp(level)) return;
        if (fish.tickCount >= greetAt && chance(MobLifeConfig.greetInterval())) greet(level);
        else if (fish.tickCount >= playAt && chance(MobLifeConfig.fishPlayInterval())) game(level);
    }

    private boolean chance(int every) {
        return every > 0 && fish.getRandom().nextInt(Math.max(1, every / LOOK)) == 0;
    }

    private void show(String mood) {
        shown = mood;
        busyUntil = fish.tickCount + BUSY;
        ((SafeGeoEntity) fish).triggerAnim(Anims.MOOD, mood);
    }

    /** Somebody has come close, not sneaking. It starts once, not over and over while they stay. */
    private boolean notice(Player p) {
        double r = MobLifeConfig.fishNoticeRange();
        double far = p.distanceToSqr(fish);
        boolean came = far < r * r && !p.isShiftKeyDown();
        boolean starts = came && !near && fish.tickCount >= perkAt;
        near = came || near && far < (r + 4) * (r + 4);
        if (!starts) return false;
        perkAt = fish.tickCount + MobLifeConfig.fishStartCooldown();
        show("perk");
        return true;
    }

    private boolean lookUp(ServerLevel level) {
        int high = MobLifeConfig.fishLookHeight();
        if (high <= OVER_LOW || fish.tickCount < lookAt || fish.getRandom().nextInt(4) != 0) return false;
        AABB b = fish.getBoundingBox();
        AABB over = new AABB(b.minX - OVER_SIDE, b.maxY + OVER_LOW, b.minZ - OVER_SIDE, b.maxX + OVER_SIDE, b.maxY + high, b.maxZ + OVER_SIDE);
        // what only reaches down into it (a jelly's threads) is beside it, not over it
        if (level.getEntitiesOfClass(LivingEntity.class, over, e -> e.isAlive() && !e.isSpectator() && e.getY() > b.maxY + OVER_LOW
                && (e instanceof Player || e.getBbWidth() >= OVER_WIDE)).isEmpty()) return false;
        lookAt = fish.tickCount + MobLifeConfig.fishLookCooldown();
        show("look_up");
        return true;
    }

    /** Those of its kind within {@code far} that have nothing better to do. */
    private List<Mob> mates(ServerLevel level, double far) {
        return level.getEntitiesOfClass(Mob.class, fish.getBoundingBox().inflate(far),
                m -> m != fish && m.getType() == fish.getType() && ((Shoaler) m).company().free());
    }

    /** It and the nearest of its kind greet each other. Returns whether there was one. Public for tests and films. */
    public boolean greet(ServerLevel level) {
        List<Mob> mates = mates(level, MobLifeConfig.fishGreetRange());
        if (mates.isEmpty() || !free()) return false;
        Mob mate = mates.get(0);
        for (Mob m : mates) if (m.distanceToSqr(fish) < mate.distanceToSqr(fish)) mate = m;
        // the newest have a greeting that sounds with the clip (client/ClipSounds)
        if (!SmallTable.greets(net.minecraft.world.entity.EntityType.getKey(fish.getType()).getPath())) fish.playAmbientSound();
        for (FishCompany c : List.of(this, ((Shoaler) mate).company())) {
            c.show("greet");
            c.greetAt = c.fish.tickCount + MobLifeConfig.greetCooldown();
        }
        return true;
    }

    private void play() {
        show("play");
        playAt = fish.tickCount + MobLifeConfig.fishPlayInterval() / 2;
    }

    /** It starts a game, and those beside it join in one after the other. Returns how many will. Public for tests and films. */
    public int game(ServerLevel level) {
        if (!free()) return 0;
        play();
        int n = 0;
        for (Mob m : mates(level, MobLifeConfig.fishPlayRange())) {
            if (n >= MobLifeConfig.fishPlaySpread()) break;
            n++;
            ((Shoaler) m).company().joinAt = m.tickCount + 5 * n + fish.getRandom().nextInt(4);
        }
        return n;
    }
}
