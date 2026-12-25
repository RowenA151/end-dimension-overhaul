package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.StringReader;
import com.mojang.logging.LogUtils;
import io.github.rowena151.endoverhaul.enhance.WornEffects;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Stands where a player actor stands, on the server, under the same entity id: what it does (a blow, a shot, a gift) is done by the game's
 * own rules, and what the server then tells clients about it (its hands, its swing, a chain it holds) lands on the actor everyone sees.
 */
final class Understudy extends FakePlayer {
    static final Map<String, Understudy> ALL = new ConcurrentHashMap<>();
    private final String name;
    private int sinking;

    private Understudy(ServerLevel level, String name) {
        super(level, new GameProfile(UUID.nameUUIDFromBytes(("endfilm:" + name).getBytes()), name));
        this.name = name;
    }

    /** The one for the player actor {@code name}, made on first call. Server thread. */
    static Understudy of(ServerLevel level, String name, Vec3 at) {
        Understudy old = ALL.get(name);
        if (old != null && old.serverLevel() != level) { // the last shot was in another dimension
            old.serverLevel().removePlayerImmediately(old, Entity.RemovalReason.DISCARDED);
            ALL.remove(name);
        }
        return ALL.computeIfAbsent(name, n -> {
            Understudy u = new Understudy(level, n);
            new EmbeddedChannel(u.connection.getConnection()); // mods look for a channel before they send it anything
            u.moveTo(at.x, at.y, at.z);
            u.getAbilities().instabuild = false;
            try { // a fake player never ticks its first seconds' invulnerability away, and creatures are to reach it
                var f = net.minecraft.server.level.ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
                f.setAccessible(true);
                f.setInt(u, 0);
            } catch (ReflectiveOperationException e) {
                LogUtils.getLogger().warn("FILM understudy stays unhurt", e);
            }
            u.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER).setBaseValue(0);
            level.addNewPlayer(u);
            return u;
        });
    }

    /** Sends away all but these: creatures would go on seeing one that has no actor any more. Server thread. */
    static void keep(java.util.Set<String> names) {
        ALL.values().removeIf(u -> {
            if (names.contains(u.name)) return false;
            u.serverLevel().removePlayerImmediately(u, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            return true;
        });
    }

    static ItemStack item(net.minecraft.core.HolderLookup.Provider lookup, String s) {
        try {
            var i = new ItemParser(lookup).parse(new StringReader(s));
            return new ItemStack(i.item(), 1, i.components());
        } catch (Exception e) {
            throw new IllegalArgumentException("no such item: " + s, e);
        }
    }

    /** Once a server tick, before the world's: where its actor is now, and a player's own tick (a bow drawn, a shield up). */
    static void tickAll() {
        for (Understudy u : ALL.values()) {
            Actor a = Director.cast.get(u.name);
            if (a == null) continue;
            u.follow(a);
            try {
                u.doTick();
            } catch (RuntimeException e) {
                LogUtils.getLogger().error("FILM understudy", e);
            }
            u.follow(a);
            if (u.sinking > 0) {
                u.sinking--;
                io.github.rowena151.endoverhaul.first.WellSink.tick(u);
            }
            u.setHealth(u.getMaxHealth());
        }
    }

    /** Empty hands, no armor: as it was before any scene. */
    void bare() {
        stopUsingItem();
        setShiftKeyDown(false);
        for (EquipmentSlot s : EquipmentSlot.values()) setItemSlot(s, ItemStack.EMPTY);
        getInventory().clearContent();
        removeAllEffects();
    }

    private void follow(Actor a) {
        double t = Director.now();
        Vec3 at = a.pos(t, Director.cast);
        float[] f = a.facing(t);
        moveTo(at.x, at.y, at.z, f[1], f[2]);
        yBodyRot = f[0];
        setYHeadRot(f[1]);
        setDeltaMovement(Vec3.ZERO);
        setOnGround(!serverLevel().noCollision(this, getBoundingBox().move(0, -0.1, 0))); // off it in a jump: what runs over the floor passes under
        resetFallDistance();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return false;
    }

    /** A shot that walks into a portal ends there; the next one says where it goes on. */
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canHarmPlayer(net.minecraft.world.entity.player.Player player) {
        return true;
    }

    /**
     * What a creature does by itself, only not left to chance: {@code meet} begins the meeting {@code name} (alive/Encounters) of the
     * creature tagged {@code by} with the one tagged {@code at}; {@code pollinate}: the flower a moth rests on grows its step;
     * {@code begin}: its own goal of the class {@code goal} finds what it looks for now (a Grazer's swoop, a moth's rest, a Crawler's meal on the
     * plant at {@code pos}), and it does not wander off meanwhile;
     * {@code nest}: a Grazer stays low, where it is, instead of rising to the breath layer; {@code rest}: a moth
     * sits where it is until something frightens it; {@code hunt}: it goes for
     * the one tagged {@code at} (and lets it be again where it would never hunt it); {@code notice}: a Chime Crawler and its pack
     * stop dead for the one tagged {@code at} and turn to them one after another; {@code forget}: the block at {@code pos}
     * no longer waits for what it had planned (a bloom eaten in a shot before stays shut a day, and one set there anew would wait as long).
     */
    private static void creature(ServerLevel level, JsonObject o, String does) {
        if (does.equals("forget")) {
            var p = o.getAsJsonArray("pos");
            level.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt())));
            return;
        }
        Entity by = tagged(level, o.get("by").getAsString());
        if (does.equals("meet")) {
            if (!io.github.rowena151.endoverhaul.alive.Encounters.ask((net.minecraft.world.entity.PathfinderMob) by, o.get("name").getAsString(),
                    (net.minecraft.world.entity.LivingEntity) tagged(level, o.get("at").getAsString()))) throw new IllegalStateException("no such meeting: " + o);
            return;
        }
        if (does.equals("hunt")) {
            ((net.minecraft.world.entity.Mob) by).setTarget((net.minecraft.world.entity.LivingEntity) tagged(level, o.get("at").getAsString()));
            return;
        }
        if (does.equals("notice")) {
            if (!((io.github.rowena151.endoverhaul.under.ChimeCrawler) by).notice((net.minecraft.world.entity.LivingEntity) tagged(level, o.get("at").getAsString()))) LogUtils.getLogger().warn("FILM {} is alone or busy and notices nobody", o.get("by"));
            return;
        }
        if (does.equals("nest")) {
            ((io.github.rowena151.endoverhaul.entity.BreathGrazer) by).holdPhase(false, by.blockPosition());
            return;
        }
        if (does.equals("begin")) {
            begin((net.minecraft.world.entity.PathfinderMob) by, o);
            return;
        }
        var moth = (io.github.rowena151.endoverhaul.prey.ChorusMoth) by;
        if (does.equals("rest")) {
            moth.goalSelector.removeAllGoals(g -> java.util.Set.of("SettleGoal", "FlutterGoal").contains(g.getClass().getSimpleName()));
            moth.setResting(true);
            return;
        }
        var under = net.minecraft.core.BlockPos.containing(moth.getX(), moth.getY() - 0.5, moth.getZ());
        for (int i = 0; i < 100; i++) if (moth.pollinate(under)) return;
        throw new IllegalStateException("no flower under the moth: " + o + ", " + level.getBlockState(under));
    }

    private static void begin(net.minecraft.world.entity.PathfinderMob mob, JsonObject o) {
        String name = o.get("goal").getAsString();
        mob.goalSelector.removeAllGoals(g -> g.getClass().getSimpleName().equals("FlutterGoal") || g instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal);
        if (o.has("pos") && mob instanceof io.github.rowena151.endoverhaul.crawler.ChorusCrawler) try { // the plant it works on already
            var p = o.getAsJsonArray("pos");
            var f = io.github.rowena151.endoverhaul.crawler.ChorusCrawler.class.getDeclaredField("lastRoot");
            f.setAccessible(true);
            f.set(mob, new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()));
        } catch (ReflectiveOperationException e) {
            LogUtils.getLogger().warn("FILM the Crawler picks its own plant", e);
        }
        for (var g : mob.goalSelector.getAvailableGoals()) if (g.getGoal().getClass().getSimpleName().equals(name)) {
            for (int i = 0; i < 3000; i++) {
                if (mob instanceof io.github.rowena151.endoverhaul.entity.BreathGrazer z) {
                    z.holdPhase(true, null);
                    z.readyToSwoop();
                }
                if (mob instanceof io.github.rowena151.endoverhaul.crawler.ChorusCrawler) try { // after a look in vain it waits
                    var f = io.github.rowena151.endoverhaul.crawler.ChorusCrawler.class.getDeclaredField("feedCooldown");
                    f.setAccessible(true);
                    f.setInt(mob, 0);
                } catch (ReflectiveOperationException e) {
                    LogUtils.getLogger().warn("FILM the Crawler waits", e);
                }
                if (g.getGoal() instanceof io.github.rowena151.endoverhaul.first.WellLife.Paced p) p.hurry(); // a First at its well
                if (!g.canUse()) continue;
                mob.goalSelector.getAvailableGoals().stream().filter(q -> q.isRunning() && q != g).forEach(net.minecraft.world.entity.ai.goal.WrappedGoal::stop);
                g.start();
                return;
            }
            LogUtils.getLogger().warn("FILM {} finds nothing for its {}", o.get("by"), name);
            return;
        }
        throw new IllegalStateException("no such goal: " + o);
    }

    private static Entity tagged(ServerLevel level, String tag) {
        for (Entity e : level.getAllEntities()) if (e.getTags().contains(tag)) return e;
        if (ALL.containsKey(tag)) return ALL.get(tag); // an actor: a creature may be sent after the traveler
        throw new IllegalStateException("nobody called " + tag);
    }

    /** {@code {"do": what, "by": actor, ...}} from a scene's events. Server thread. */
    static void act(ServerLevel level, JsonObject o) {
        String does = o.get("do").getAsString();
        if (java.util.Set.of("meet", "pollinate", "begin", "nest", "forget", "hunt", "notice", "rest").contains(does)) {
            creature(level, o, does);
            return;
        }
        if (does.equals("breath")) {
            Deeps.breath(level, o.get("tick").getAsInt());
            return;
        }
        if (does.equals("charge")) {
            var p = o.getAsJsonArray("pos");
            Deeps.charge(level, new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()));
            return;
        }
        Understudy u = ALL.get(o.get("by").getAsString());
        Actor a = Director.cast.get(u.name);
        if (a != null) u.follow(a);
        if (WellActs.ACTS.contains(does)) {
            WellActs.act(level, u, does, o);
            return;
        }
        InteractionHand hand = o.has("off") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        Entity to = null;
        if (o.has("at")) for (Entity e : level.getAllEntities()) if (e.getTags().contains(o.get("at").getAsString())) to = e;
        if (o.has("at") && to == null) throw new IllegalStateException("nobody called " + o.get("at"));
        switch (o.get("do").getAsString()) {
            case "hold" -> u.setItemSlot(EquipmentSlot.byName(o.has("slot") ? o.get("slot").getAsString() : "mainhand"), item(level.registryAccess(), o.get("item").getAsString()));
            case "carry" -> u.getInventory().setItem(20, item(level.registryAccess(), o.get("item").getAsString()).copyWithCount(o.get("n").getAsInt()));
            case "swing" -> u.swing(hand, true);
            case "attack" -> {
                for (int i = 0; i < 40; i++) u.attackStrengthTicker++;
                if (!Blows.here()) u.swing(hand, true); // otherwise its wind has begun already
                u.attack(to);
            }
            case "give" -> u.interactOn(to, hand);
            case "use" -> u.gameMode.useItem(u, level, u.getItemInHand(hand), hand);
            case "ready" -> { // a dungeon's block at pos as this actor's first time there; touch does it too
                var p = o.getAsJsonArray("pos");
                Rooms.ready(level, new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()), u);
            }
            case "touch" -> { // the block at pos, in the world's own coordinates, as a right-click does
                var p = o.getAsJsonArray("pos");
                var pos = new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt());
                Rooms.ready(level, pos, u);
                u.swing(hand, true);
                if (!Rooms.opened(level, pos, u)) u.gameMode.useItemOn(u, level, u.getItemInHand(hand), hand, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
            }
            case "mine" -> { // breaks the block at pos with what it holds, as at the end of a player's digging
                var p = o.getAsJsonArray("pos");
                u.swing(hand, true);
                u.gameMode.destroyBlock(new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()));
            }
            case "gust" -> { // the trial's own pushing beam, along a line the shot chooses instead of a chance one; the core at pos must be fighting a trial that has beams
                var p = o.getAsJsonArray("pos");
                var core = new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt());
                if (!Rooms.gust(level, core, vec(o, "from"), vec(o, "to"), o.has("warn") ? o.get("warn").getAsInt() : 40)) throw new IllegalArgumentException("no Trial Core there: " + o);
            }
            case "hole" -> { // the trial's own blink trap, at a place the shot chooses (the block above the floor, "to") instead of chance ones; the core at pos must be fighting a trial
                var p = o.getAsJsonArray("pos");
                var core = new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt());
                if (!Rooms.hole(level, core, net.minecraft.core.BlockPos.containing(vec(o, "to")))) throw new IllegalArgumentException("no Trial Core there: " + o);
            }
            case "heave" -> { // the pulse of the Trial Core at pos, whose trial must be under way: gathers for 1.5 seconds, then runs out over the floor
                var p = o.getAsJsonArray("pos");
                Rooms.heave(level, new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()));
            }
            case "lift" -> { // a lift of the Trial Core at pos, whose trial must be under way, on the floor at "to": gathers for 1.5 seconds, then throws whoever stands there
                var p = o.getAsJsonArray("pos");
                Rooms.lift(level, new net.minecraft.core.BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()), vec(o, "to"));
            }
            case "sink" -> u.sinking = o.get("ticks").getAsInt(); // stands in a First well, which draws at it for so long; "swallow" takes it
            case "release" -> u.releaseUsingItem();
            case "stop" -> u.stopUsingItem();
            case "crouch" -> u.setShiftKeyDown(o.get("on").getAsBoolean());
            case "airjump" -> {
                u.setOnGround(false);
                WornEffects.airJump(u);
            }
            default -> throw new IllegalArgumentException("no such act: " + o);
        }
    }

    private static Vec3 vec(JsonObject o, String key) {
        var p = o.getAsJsonArray(key);
        return new Vec3(p.get(0).getAsDouble(), p.get(1).getAsDouble(), p.get(2).getAsDouble());
    }
}
