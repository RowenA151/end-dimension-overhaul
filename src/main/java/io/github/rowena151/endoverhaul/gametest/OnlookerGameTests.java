package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OnlookerConfig;
import io.github.rowena151.endoverhaul.onlooker.LedgerMath;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.onlooker.OnlookerLedger;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Onlooker (docs/19): its shared ledger takes and gives back exactly what moves (sneak-gaze to pay in, gaze to draw
 * out, one level per transferTicks however many eyes are held), a death in its sight banks the whole bar and the
 * ledger survives the respawn with nothing kept twice, and a hostile creature near its player draws its eye.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class OnlookerGameTests {
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 abs = h.absoluteVec(at);
        p.moveTo(abs.x, abs.y, abs.z);
        OnlookerLedger.setBalance(p, 0);
        return p;
    }

    private static Onlooker eye(GameTestHelper h, Vec3 at) {
        Onlooker o = h.spawn(ModOnlookers.ONLOOKER.get(), at);
        o.setNoAi(true);
        o.setPersistenceRequired();
        return o;
    }

    private static void lookAt(ServerPlayer p, Onlooker o) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, o.getEyePosition());
    }

    private static void done(GameTestHelper h, ServerPlayer... ps) {
        for (ServerPlayer p : ps) h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 700)
    public static void aHeldGazePaysLevelsInSneakingAndDrawsThemOutStanding(GameTestHelper h) {
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 4.5));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        long start = LedgerMath.total(10, 3);
        OnlookerLedger.setPoints(p, start);
        lookAt(p, o);
        h.assertTrue(o.gazedBy(p), "the player is not looking the Onlooker in the eye");
        p.setShiftKeyDown(true);
        int gaze = OnlookerConfig.gazeTicks(), step = OnlookerConfig.transferTicks();
        // A glance does nothing: short of the gaze time, not a point has moved.
        h.runAfterDelay(gaze - 10, () -> {
            h.assertTrue(OnlookerLedger.balance(p) == 0 && OnlookerLedger.points(p) == start, "XP moved before the gaze was held long enough");
        });
        h.runAfterDelay(gaze + 3 * step + 2, () -> {
            long bal = OnlookerLedger.balance(p), have = OnlookerLedger.points(p);
            h.assertTrue(bal > 0, "a sneaking gaze paid nothing in (gaze held " + o.gazeTicks(p, h.getLevel().getGameTime()) + " ticks)");
            h.assertTrue(bal + have == start, "points were made or lost paying in: " + bal + " + " + have + " != " + start);
            // The first step takes the bar's progress (3), then one whole level a step: 3 + need(9) + need(8) + need(7) at most.
            h.assertTrue(bal <= 3 + LedgerMath.need(9) + LedgerMath.need(8) + LedgerMath.need(7), "it paid in faster than a level a step: " + bal);
            h.assertTrue(o.lingerAt() != null, "a payment did not keep the Onlooker near");
            p.setShiftKeyDown(false);
        });
        h.runAfterDelay(2 * gaze + 3 * step + 2 + 12 * step, () -> {
            h.assertTrue(OnlookerLedger.balance(p) == 0, "drawing out left " + OnlookerLedger.balance(p) + " in the ledger");
            h.assertTrue(OnlookerLedger.points(p) == start, "drawing out did not give back exactly what went in: " + OnlookerLedger.points(p));
            o.discard();
            done(h, p);
        });
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 400)
    public static void twoOnlookersMoveNoMoreThanOneAndNothingIsMade(GameTestHelper h) {
        // Two eyes one behind the other: the player's gaze meets both every tick.
        Onlooker a = eye(h, new Vec3(2.5, 2.0, 3.0));
        Onlooker b = eye(h, new Vec3(2.5, 2.0, 4.6));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        long start = LedgerMath.pointsAtLevel(30);
        OnlookerLedger.setPoints(p, start);
        // Near the cap: only the room left goes in.
        long room = 40;
        OnlookerLedger.setBalance(p, OnlookerLedger.cap() - room);
        lookAt(p, a);
        p.setShiftKeyDown(true);
        h.assertTrue(a.gazedBy(p), "the near eye is not held");
        int gaze = OnlookerConfig.gazeTicks(), step = OnlookerConfig.transferTicks();
        h.runAfterDelay(gaze + 4 * step, () -> {
            long bal = OnlookerLedger.balance(p);
            h.assertTrue(bal == OnlookerLedger.cap(), "the ledger did not fill to its cap: " + bal);
            h.assertTrue(OnlookerLedger.points(p) == start - room, "more went in than the room left: " + (start - OnlookerLedger.points(p)));
            // A player who is gone pays nothing in, whatever is still looking at them.
            h.getLevel().getServer().getPlayerList().remove(p);
            OnlookerLedger.setBalance(p, 0);
            h.assertTrue(OnlookerLedger.deposit(p, h.getLevel().getGameTime() + 1000) == OnlookerLedger.Step.NOTHING, "a removed player paid in");
            h.assertTrue(b.isAlive(), "the far eye is gone");
            a.discard();
            b.discard();
            done(h);
        });
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 100)
    public static void oneLevelAStepAcrossTwoEyes(GameTestHelper h) {
        Onlooker a = eye(h, new Vec3(2.5, 2.0, 3.0));
        Onlooker b = eye(h, new Vec3(2.5, 2.0, 4.6));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        OnlookerLedger.setPoints(p, LedgerMath.pointsAtLevel(20));
        long now = h.getLevel().getGameTime() + 5000;
        // Both eyes try in the same tick: only the first moves anything.
        h.assertTrue(OnlookerLedger.deposit(p, now) == OnlookerLedger.Step.MOVED, "the first eye moved nothing");
        long bal = OnlookerLedger.balance(p);
        h.assertTrue(OnlookerLedger.deposit(p, now) == OnlookerLedger.Step.WAIT, "a second eye moved a level in the same tick");
        h.assertTrue(OnlookerLedger.withdraw(p, now + 1) == OnlookerLedger.Step.WAIT, "a withdrawal skipped the step's wait");
        h.assertTrue(bal == LedgerMath.need(19) && OnlookerLedger.balance(p) == bal, "a step moved " + bal + " points, not one level");
        h.assertTrue(OnlookerLedger.withdraw(p, now + OnlookerConfig.transferTicks()) == OnlookerLedger.Step.MOVED, "no withdrawal after the wait");
        h.assertTrue(OnlookerLedger.balance(p) == 0 && OnlookerLedger.points(p) == LedgerMath.pointsAtLevel(20), "a round trip was not exact");
        h.assertTrue(a.isAlive() && b.isAlive(), "an eye died");
        a.discard();
        b.discard();
        done(h, p);
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 100)
    public static void aDeathInSightBanksTheWholeBarAndTheLedgerOutlivesTheBody(GameTestHelper h) {
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 4.5));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        long whole = LedgerMath.total(30, 50);
        OnlookerLedger.setPoints(p, whole);
        OnlookerLedger.setBalance(p, 100);
        h.assertTrue(OnlookerLedger.witness(h.getLevel(), p) != null, "no Onlooker sees the player");
        p.die(h.getLevel().damageSources().generic());
        h.assertTrue(OnlookerLedger.balance(p) == 100 + whole, "the whole bar was not banked: " + OnlookerLedger.balance(p));
        h.assertTrue(OnlookerLedger.points(p) == 0, "the dead body still holds XP");
        h.runAfterDelay(2, () -> {
            int orbs = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(p.blockPosition()).inflate(4)).stream()
                    .mapToInt(x -> x.getValue() * ((io.github.rowena151.endoverhaul.mixin.ExperienceOrbAccessor) x).endoverhaul$count()).sum();
            h.assertTrue(orbs == 0, "the death dropped " + orbs + " XP as well as banking it");
            // The respawned body (a new player object) inherits the ledger and none of the bar.
            @SuppressWarnings("removal")
            ServerPlayer reborn = h.makeMockServerPlayerInLevel();
            reborn.restoreFrom(p, false);
            h.assertTrue(OnlookerLedger.balance(reborn) == 100 + whole, "the ledger was lost on respawn: " + OnlookerLedger.balance(reborn));
            h.assertTrue(OnlookerLedger.points(reborn) == 0, "the respawned player kept their XP as well");
            // Death again with an empty bar banks nothing more.
            reborn.moveTo(p.getX(), p.getY(), p.getZ());
            reborn.die(h.getLevel().damageSources().generic());
            h.assertTrue(OnlookerLedger.balance(reborn) == 100 + whole, "a second death changed the ledger");
            h.assertTrue(o.isAlive(), "the Onlooker died");
            o.discard();
            done(h, p, reborn);
        });
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 100)
    public static void aDeathOutOfSightDropsAsUsual(GameTestHelper h) {
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 4.5));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        // A wall between them: the eye cannot see the player.
        for (int x = 0; x < 5; x++) for (int y = 0; y < 5; y++) h.setBlock(new BlockPos(x, y, 2), Blocks.STONE);
        h.assertTrue(!o.sees(p), "the eye sees through stone");
        h.assertTrue(OnlookerLedger.witness(h.getLevel(), p) != o, "the walled-off eye counts as a witness");
        o.discard();
        done(h, p);
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 100)
    public static void aThreatNearItsPlayerDrawsItsEye(GameTestHelper h) {
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 4.5));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        o.chooseFocus(h.getLevel());
        h.assertTrue(o.lookTarget() != null, "it watches nobody");
        // An Enderman minding its own business is no threat.
        var man = h.spawn(EntityType.ENDERMAN, new Vec3(0.5, 1, 0.5));
        man.setNoAi(true);
        man.setPersistenceRequired();
        o.chooseFocus(h.getLevel());
        h.assertTrue(!(o.lookTarget() instanceof net.minecraft.world.entity.monster.EnderMan), "it warned of a calm Enderman");
        man.discard();
        Zombie z = h.spawn(EntityType.ZOMBIE, new Vec3(4.5, 1, 0.5));
        z.setNoAi(true);
        z.setPersistenceRequired();
        o.chooseFocus(h.getLevel());
        h.assertTrue(o.lookTarget() instanceof Zombie, "a zombie beside its player did not draw its eye: " + o.lookTarget());
        h.assertTrue(Onlooker.threatNear(h.getLevel(), p) != null, "no threat near the player");
        z.discard();
        o.chooseFocus(h.getLevel());
        h.assertTrue(!(o.lookTarget() instanceof Zombie), "it kept looking at a zombie that is gone");
        o.discard();
        h.runAfterDelay(2, () -> done(h, p));
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 100)
    public static void hitItSpillsAQuarterAndBlinksKilledItPoursOut(GameTestHelper h) {
        TestChunks.force(h, OnlookerConfig.blinkRange() + 8); // XP that pours out in a chunk not yet ticking can't be found there
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 2.5));
        o.setStray(400);
        Vec3 before = o.position();
        o.hurt(h.getLevel().damageSources().generic(), 1.0F);
        h.assertTrue(o.stray() == 400 && o.position().distanceTo(before) < 0.5, "a sourceless graze spilled or blinked it");
        o.invulnerableTime = 0;
        Zombie striker = h.spawn(EntityType.ZOMBIE, new Vec3(0.5, 1.0, 0.5));
        o.hurt(h.getLevel().damageSources().mobAttack(striker), 1.0F);
        striker.discard();
        h.assertTrue(o.stray() == 300, "a hit did not spill a quarter: " + o.stray());
        h.assertTrue(o.position().distanceTo(before) > OnlookerConfig.blinkRange() - 3, "a hit did not blink it away");
        o.kill();
        // Counted in the same tick: death drops its orbs at once, and left lying they are fair game for the other
        // Onlookers of this batch (strayRange reaches the neighbouring tests), which pulled one in and failed this test.
        int orbs = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(o.blockPosition()).inflate(3)).stream()
                .mapToInt(x -> x.getValue() * ((io.github.rowena151.endoverhaul.mixin.ExperienceOrbAccessor) x).endoverhaul$count()).sum();
        h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(o.blockPosition()).inflate(6)).forEach(x -> x.discard());
        h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(before, before).inflate(6)).forEach(x -> x.discard());
        h.assertTrue(orbs == 300, "killed, it poured out " + orbs + " XP, not its 300");
        done(h);
    }
}
