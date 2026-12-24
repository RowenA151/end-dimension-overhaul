package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.EndermanCalm;
import io.github.rowena151.endoverhaul.endfolk.EndFolk;
import io.github.rowena151.endoverhaul.endfolk.EndermanArts;
import io.github.rowena151.endoverhaul.endfolk.EndermanCompany;
import io.github.rowena151.endoverhaul.endfolk.HurledBlock;
import io.github.rowena151.endoverhaul.endfolk.HurlGoal;
import io.github.rowena151.endoverhaul.endfolk.ShulkerKin;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What vanilla's Endermen and Shulkers do more in the End, and their kin with them ({@code endfolk/}). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class EndFolkGameTests {
    private EndFolkGameTests() {}

    /** One that is as if it stood in the End: the tag has to be on it before it joins. */
    private static <T extends Mob> T put(GameTestHelper h, EntityType<T> type, double x, double y, double z) {
        T m = type.create(h.getLevel());
        m.addTag(EndFolk.AS_IN_END);
        m.setPersistenceRequired();
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        m.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(m);
        return m;
    }

    private static void floor(GameTestHelper h, int size) {
        for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
    }

    private static Mob prey(GameTestHelper h, double x, double y, double z) {
        Mob pig = put(h, EntityType.COW, x, y, z);
        pig.setNoAi(true);
        return pig;
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, double x, double y, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.getAbilities().invulnerable = false;
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        p.teleportTo(at.x, at.y, at.z);
        return p;
    }

    private static int endStone(GameTestHelper h) {
        int n = 0;
        for (int x = 0; x < 27; x++) for (int y = 0; y < 8; y++) for (int z = 0; z < 27; z++) if (h.getBlockState(new BlockPos(x, y, z)).is(Blocks.END_STONE)) n++;
        return n;
    }

    /** Its foe is up on a pillar: it tears a block out of the floor, hits with it, and the block lies there again after. */
    @GameTest(template = "empty27", batch = "end_folk_hurl", timeoutTicks = 260)
    public static void anEndermanThrowsTheGroundAtAFoeItCantReach(GameTestHelper h) {
        floor(h, 27);
        for (int y = 1; y < 5; y++) h.setBlock(new BlockPos(18, y, 13), Blocks.OBSIDIAN);
        Mob foe = prey(h, 18.5, 5, 13.5);
        EnderMan man = put(h, EntityType.ENDERMAN, 9.5, 1, 13.5);
        int before = endStone(h);
        float health = foe.getHealth();
        boolean[] lifted = {false}, flew = {false};
        h.onEachTick(() -> {
            if (man.getTarget() == null && foe.getHealth() == health) man.setTarget(foe);
            lifted[0] |= man.getCarriedBlock() != null;
            // vanilla's goal that puts a carried block down would take the throw out of its hands, now and then
            if (man.getCarriedBlock() != null) man.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal().getClass().getSimpleName().equals("EndermanLeaveBlockGoal")).forEach(g -> {
                for (int i = 0; i < 2000; i++) h.assertFalse(g.getGoal().canUse(), "it puts down what it is about to throw");
            });
            flew[0] |= !h.getLevel().getEntitiesOfClass(HurledBlock.class, h.getBounds().inflate(4)).isEmpty();
        });
        h.succeedWhen(() -> {
            h.assertTrue(lifted[0], "it tore nothing out of the ground");
            h.assertTrue(flew[0], "it threw nothing");
            h.assertTrue(foe.getHealth() < health, "it missed one that stood still");
            h.assertTrue(foe.getLastHurtByMob() == man, "the blow isn't its");
            man.setNoAi(true); // or it throws the next one while this one is still falling
            h.assertTrue(man.getCarriedBlock() != null || h.getLevel().getEntitiesOfClass(FallingBlockEntity.class, h.getBounds().inflate(4)).isEmpty() && endStone(h) == before,
                    "the block it threw is gone: " + endStone(h) + " of " + before);
        });
    }

    /** One that can walk to its foe goes and hits it, as in vanilla; and outside the End it has no such goal at all. */
    @GameTest(template = "empty27", batch = "end_folk_hurl2", timeoutTicks = 200)
    public static void anEndermanThatCanReachItsFoeDoesNotThrow(GameTestHelper h) {
        floor(h, 27);
        Mob foe = prey(h, 18.5, 1, 13.5);
        EnderMan man = put(h, EntityType.ENDERMAN, 9.5, 1, 13.5), away = h.spawn(EntityType.ENDERMAN, new BlockPos(3, 1, 3));
        h.assertTrue(away.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof HurlGoal), "an Enderman outside the End got the End's goals");
        away.discard();
        man.setTarget(foe);
        h.onEachTick(() -> h.assertTrue(man.getCarriedBlock() == null, "it tore up the ground though it could walk there"));
        h.succeedWhen(() -> h.assertTrue(foe.getLastHurtByMob() == man, "it never got to its foe"));
    }

    /** A Scutter goes up to an Enderman's chest and comes down again where it was, unhurt; {@code cut}: a foe comes in the middle of it. */
    private static void lifts(GameTestHelper h, boolean cut) {
        floor(h, 27);
        EnderMan man = put(h, EntityType.ENDERMAN, 11.5, 1, 13.5);
        var ball = put(h, io.github.rowena151.endoverhaul.registry.ModPrey.SCUTTER.get(), 15.5, 1, 13.5);
        EndermanCompany.keepsToItself(man);
        double floor = ball.getY();
        double[] top = {floor, 0, 0};
        h.onEachTick(() -> {
            if (ball.getY() > top[0] + 1e-4) top[0] = ball.getY();
            if (top[1] == 0 && ball.curled()) {
                top[1] = ball.getX();
                top[2] = ball.getZ();
            }
            if (cut && top[0] > floor + 1.2 && man.getTarget() == null) man.setTarget(put(h, EntityType.ZOMBIE, 3.5, 1, 3.5));
        });
        MobLifeWaterGameTests.meet(h, "lift", man, ball, () -> top[0] > floor + 1.2 && top[0] < floor + 1.7 && ball.onGround() && ball.getY() < floor + 0.01 && !ball.curled()
                && ball.getHealth() == ball.getMaxHealth() && (cut || Math.hypot(ball.getX() - top[1], ball.getZ() - top[2]) < 1.5));
    }

    @GameTest(template = "empty27", batch = "end_folk_lift", timeoutTicks = 900)
    public static void anEndermanPicksUpAScutter(GameTestHelper h) {
        lifts(h, false);
    }

    @GameTest(template = "empty27", batch = "end_folk_lift_cut", timeoutTicks = 900)
    public static void aScutterFallsUnhurtFromAnEndermansHands(GameTestHelper h) {
        lifts(h, true);
    }

    /** Where it would hold it over a brink, or in a wall, it lets it be. */
    @GameTest(template = "empty27", batch = "end_folk_lift_brink", timeoutTicks = 500)
    public static void anEndermanLiftsNothingOverABrink(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        EnderMan man = put(h, EntityType.ENDERMAN, 10.5, 1, 13.5);
        var ball = put(h, io.github.rowena151.endoverhaul.registry.ModPrey.SCUTTER.get(), 15.6, 1, 13.5);
        ball.setNoAi(true);
        ball.setOnGround(true);
        EndermanCompany.keepsToItself(man);
        double y = ball.getY();
        h.onEachTick(() -> h.assertTrue(ball.getY() < y + 0.1 && !ball.curled(), "it picked it up"));
        h.runAfterDelay(5, () -> h.assertTrue(io.github.rowena151.endoverhaul.alive.Encounters.ask(man, "lift", ball), "it has no such meeting"));
        h.runAfterDelay(300, h::succeed);
    }

    @GameTest(template = "empty27", batch = "end_folk_stroke", timeoutTicks = 900)
    public static void anEndermanStrokesAGrazer(GameTestHelper h) {
        floor(h, 27);
        EnderMan man = put(h, EntityType.ENDERMAN, 10.5, 1, 13.5);
        var grazer = put(h, io.github.rowena151.endoverhaul.registry.ModGrazers.BREATH_GRAZER.get(), 15.5, 1, 13.5);
        EndermanCompany.keepsToItself(man);
        int[] near = {0};
        h.onEachTick(() -> {
            if (io.github.rowena151.endoverhaul.alive.Encounters.at(man, "stroke") && man.distanceTo(grazer) < 2.2) near[0]++;
        });
        MobLifeWaterGameTests.meet(h, "stroke", man, grazer, () -> near[0] > 100);
    }

    /** Two that meet bow in turn, a block goes from hand to hand, and a gaze takes in all that are near; a foe ends it. */
    @GameTest(template = "empty27", batch = "end_folk_company", timeoutTicks = 500)
    public static void endermenKeepEachOtherCompany(GameTestHelper h) {
        floor(h, 27);
        EnderMan a = put(h, EntityType.ENDERMAN, 9.5, 1, 13.5), b = put(h, EntityType.ENDERMAN, 15.5, 1, 13.5);
        a.setCarriedBlock(Blocks.GRASS_BLOCK.defaultBlockState());
        // nothing but company on their minds: vanilla's goals would put the block down
        for (EnderMan m : List.of(a, b)) {
            m.goalSelector.removeAllGoals(g -> !g.getClass().getName().contains("endfolk"));
            EndermanCompany.keepsToItself(m);
        }
        h.runAfterDelay(10, () -> h.assertTrue(EndermanCompany.gather(a, EndermanCompany.Act.PASS) == EndermanCompany.Act.PASS, "nobody to pass it to"));
        h.runAfterDelay(12, () -> h.assertTrue(EndermanCompany.gather(b, null) == null, "one that is asked already asks another"));
        h.succeedWhen(() -> {
            h.assertTrue(a.getCarriedBlock() == null && b.getCarriedBlock() != null && b.getCarriedBlock().is(Blocks.GRASS_BLOCK), "the block was not passed on: " + a.getCarriedBlock() + ", " + b.getCarriedBlock());
            h.assertTrue(a.distanceTo(b) < 3.5, "they did not walk up to each other");
        });
    }

    @GameTest(template = "empty27", batch = "end_folk_gaze", timeoutTicks = 200)
    public static void endermenGazeTogetherUntilAFoeComes(GameTestHelper h) {
        floor(h, 27);
        List<EnderMan> men = List.of(put(h, EntityType.ENDERMAN, 9.5, 1, 13.5), put(h, EntityType.ENDERMAN, 13.5, 1, 11.5), put(h, EntityType.ENDERMAN, 13.5, 1, 16.5));
        men.forEach(EndermanCompany::keepsToItself);
        h.runAfterDelay(10, () -> h.assertTrue(EndermanCompany.gather(men.get(0), EndermanCompany.Act.GAZE) == EndermanCompany.Act.GAZE, "nobody to gaze with"));
        h.runAfterDelay(90, () -> {
            for (EnderMan m : men) h.assertTrue(m.getXRot() < -10, "one looks " + m.getXRot() + " down, not up");
            for (EnderMan m : men) h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(m.getYHeadRot() - men.get(0).getYHeadRot())) < 25, "they look different ways");
            men.get(0).setTarget(prey(h, 5.5, 1, 13.5));
        });
        h.runAfterDelay(94, () -> {
            for (EnderMan m : men) h.assertTrue(EndermanCompany.doing(m) == null, "one gazes on with a foe about");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "end_folk_bow")
    public static void loweredEyesMakePeaceWithAnEnderman(GameTestHelper h) {
        EnderMan man = put(h, EntityType.ENDERMAN, 2.5, 1, 4.5);
        man.setNoAi(true);
        ServerPlayer p = player(h, 2.5, 1, 0.5);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, man.getEyePosition());
        p.setYHeadRot(p.getYRot());
        long t = h.getLevel().getGameTime() + 1000; // our own clock, so ticking players cannot interfere
        int notice = EndOverhaulConfig.stareNoticeTicks() + 2, down = EndFolkConfig.bowTicks();
        for (int i = 0; i < notice; i++, t++) {
            EndermanCalm.track(p, t);
            EndermanArts.eyes(p, t);
        }
        h.assertFalse(EndermanArts.atPeace(man, p), "at peace before any bow");
        p.setXRot(60);
        for (int i = 0; i < down - 1; i++, t++) {
            EndermanCalm.track(p, t);
            EndermanArts.eyes(p, t);
        }
        h.assertFalse(EndermanArts.atPeace(man, p), "a nod was enough");
        for (int i = 0; i < 8; i++, t++) {
            EndermanCalm.track(p, t);
            EndermanArts.eyes(p, t);
        }
        h.assertTrue(EndermanArts.atPeace(man, p), "it took no bow");
        p.lookAt(EntityAnchorArgument.Anchor.EYES, man.getEyePosition());
        p.setYHeadRot(p.getYRot());
        for (int i = 0; i < EndOverhaulConfig.stareTicks() + 5; i++, t++) EndermanCalm.track(p, t);
        h.assertFalse(EndermanCalm.allowAnger(man, p, t - 1) || man.isAngryAt(p), "a stare offended one at peace");
        man.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        h.assertFalse(EndermanArts.atPeace(man, p), "a blow left the peace whole");
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "end_folk_swap")
    public static void anEndermanSwapsItsBlockForYours(GameTestHelper h) {
        EnderMan man = put(h, EntityType.ENDERMAN, 2.5, 1, 3.5);
        man.setNoAi(true);
        ServerPlayer p = player(h, 2.5, 1, 1.5);
        man.setCarriedBlock(Blocks.GRASS_BLOCK.defaultBlockState());
        ItemStack mine = new ItemStack(Items.END_STONE, 3);
        h.assertFalse(EndermanArts.offer(man, p, new ItemStack(Items.OBSIDIAN)), "it took a block Endermen don't carry");
        h.assertTrue(EndermanArts.offer(man, p, mine), "it wouldn't swap");
        h.assertTrue(mine.getCount() == 2 && man.getCarriedBlock().is(Blocks.END_STONE), "it has " + man.getCarriedBlock() + ", I have " + mine);
        h.assertTrue(count(h, Items.GRASS_BLOCK) == 1, "it kept its own");
        man.setCarriedBlock(null);
        h.assertTrue(EndermanArts.offer(man, p, mine) && things(h) == 2, "an empty-handed one had nothing");
        man.setCarriedBlock(null);
        h.assertTrue(EndermanArts.offer(man, p, mine) && things(h) == 2, "it had something twice in a day");
        man.setCarriedBlock(null);
        man.setTarget(p);
        h.assertFalse(EndermanArts.offer(man, p, new ItemStack(Items.END_STONE)), "an angry one swapped");
        p.discard();
        h.succeed();
    }

    private static int count(GameTestHelper h, net.minecraft.world.item.Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(1), i -> i.getItem().is(item)).stream().mapToInt(i -> i.getItem().getCount()).sum();
    }

    private static int things(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(1)).size();
    }

    /** Who stands against a fighting Shulker is hit when the lid comes down; who has stepped off isn't. */
    @GameTest(template = "empty27", batch = "end_folk_snap", timeoutTicks = 160)
    public static void aShulkerSnapsAtWhoStandsAgainstIt(GameTestHelper h) {
        floor(h, 27);
        Mob near = prey(h, 5.5, 1, 6.7), gone = prey(h, 20.5, 1, 6.7);
        Shulker a = put(h, EntityType.SHULKER, 5.5, 1, 5.5), b = put(h, EntityType.SHULKER, 20.5, 1, 5.5);
        a.setTarget(near);
        b.setTarget(gone);
        float health = near.getHealth();
        h.runAfterDelay(EndFolkConfig.snapWindup() / 2, () -> gone.teleportTo(gone.getX(), gone.getY(), gone.getZ() + 4));
        h.runAfterDelay(EndFolkConfig.snapWindup() + 6, () -> {
            h.assertTrue(near.getHealth() < health, "the snap didn't hurt who stood against it");
            h.assertTrue(gone.getHealth() == health, "it hurt one that had stepped away");
            h.succeed();
        });
    }

    /** A badly hurt Shellless gets into a Shulker, mends in there, and is the same one when it comes out. */
    @GameTest(template = "empty27", batch = "end_folk_shelter", timeoutTicks = 500)
    public static void aHurtShelllessMendsInAShulker(GameTestHelper h) {
        floor(h, 27);
        Shulker host = put(h, EntityType.SHULKER, 13.5, 1, 13.5);
        ShelllessShulker hurt = put(h, ModShellless.SHELLLESS.get(), 8.5, 1, 13.5);
        hurt.setHealth(3);
        var id = hurt.getUUID();
        boolean[] in = {false};
        h.onEachTick(() -> in[0] |= ShulkerKin.hosts(host));
        h.succeedWhen(() -> {
            h.assertTrue(in[0], "it never got in");
            h.assertFalse(ShulkerKin.hosts(host), "it is still in there");
            Entity out = h.getLevel().getEntity(id);
            h.assertTrue(out instanceof ShelllessShulker s && s.getHealth() >= 11, "what came out: " + out);
        });
    }

    /** Break the shell and whoever was mending in it is out, no better than it was; so with one that is shed. */
    @GameTest(template = "empty5", batch = "end_folk_spill")
    public static void aKilledOrShedShulkerLetsItsGuestOut(GameTestHelper h) {
        floor(h, 5);
        for (boolean shed : new boolean[] {false, true}) {
            Shulker host = put(h, EntityType.SHULKER, 2.5, 1, 2.5);
            ShelllessShulker guest = put(h, ModShellless.SHELLLESS.get(), 1.5, 1, 1.5);
            guest.setHealth(3);
            var id = guest.getUUID();
            ShulkerKin.takeIn(host, guest);
            h.assertTrue(guest.isRemoved() && ShulkerKin.hosts(host), "it isn't in");
            if (shed) io.github.rowena151.endoverhaul.shellless.Shedding.shed(h.getLevel(), host);
            else host.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
            var out = h.getLevel().getEntitiesOfClass(ShelllessShulker.class, h.getBounds().inflate(2), s -> s.getUUID().equals(id) && !s.isRemoved());
            h.assertTrue(out.size() == 1 && out.getFirst().getHealth() == 3, (shed ? "shed" : "killed") + ": out came " + out);
            h.assertTrue(h.getLevel().noCollision(out.getFirst()) || !shed, "it came out in a wall");
            h.getLevel().getEntitiesOfClass(Entity.class, h.getBounds().inflate(2), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
        }
        h.succeed();
    }

    /** A Shulker Shell thrown down by a player draws a Shellless off its prey; one that just lies there doesn't. */
    @GameTest(template = "empty27", batch = "end_folk_shell", timeoutTicks = 300)
    public static void aThrownShellDrawsAShelllessOff(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 13.5, 1, 20.5);
        ShelllessShulker s = put(h, ModShellless.SHELLLESS.get(), 13.5, 1, 13.5);
        Vec3 at = h.absoluteVec(new Vec3(9.5, 1, 13.5));
        ItemEntity dropped = new ItemEntity(h.getLevel(), at.x, at.y, at.z + 3, new ItemStack(Items.SHULKER_SHELL), 0, 0, 0);
        h.getLevel().addFreshEntity(dropped);
        ItemEntity thrown = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.SHULKER_SHELL), 0, 0, 0);
        thrown.setThrower(p);
        h.getLevel().addFreshEntity(thrown);
        s.setTarget(p);
        h.succeedWhen(() -> {
            h.assertTrue(thrown.isRemoved(), "it left the shell lying (owner " + thrown.getOwner() + ", " + s.distanceTo(thrown) + " off, after " + s.getTarget() + ", goals " + s.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList() + ")");
            h.assertTrue(!dropped.isRemoved(), "it took a shell nobody had thrown it");
            h.assertTrue(!h.getLevel().getEntitiesOfClass(Shulker.class, h.getBounds()).isEmpty(), "it isn't a Shulker again");
            p.discard();
        });
    }

    @GameTest(template = "empty27", batch = "end_folk_knock", timeoutTicks = 700)
    public static void aShelllessKnocksAtAShellwardsBox(GameTestHelper h) {
        floor(h, 27);
        Shellward box = put(h, ModKeeperCompanions.SHELLWARD.get(), 13.5, 1, 13.5);
        // it takes its time to begin, and would stroll out of sight of the box
        put(h, ModShellless.SHELLLESS.get(), 10.5, 1, 13.5).restrictTo(box.blockPosition(), 5);
        h.succeedWhen(() -> h.assertTrue(box.isOpen() && !box.isAwake(), "the box never opened to a knock"));
    }

    /** One of the kind is hurt by a player: the Shellward by it wakes and the Shulker takes the player on. */
    @GameTest(template = "empty27", batch = "end_folk_alarm")
    public static void theShulkerKindStandUpForEachOther(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 13.5, 1, 24.5);
        Shellward box = put(h, ModKeeperCompanions.SHELLWARD.get(), 9.5, 1, 13.5), far = put(h, ModKeeperCompanions.SHELLWARD.get(), 25.5, 1, 1.5);
        Shulker shulker = put(h, EntityType.SHULKER, 13.5, 1, 10.5);
        ShelllessShulker hurt = put(h, ModShellless.SHELLLESS.get(), 12.5, 1, 14.5);
        h.assertFalse(box.isAwake(), "it woke by itself");
        hurt.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        h.assertTrue(box.isAwake() && !far.isAwake(), "woken: the near one " + box.isAwake() + ", the far one " + far.isAwake());
        h.assertTrue(shulker.getTarget() == p, "the Shulker looked on");
        p.discard();
        h.succeed();
    }

    /** As a structure places it: shut, facing out, kept, and awake once the chest by it is opened. */
    @GameTest(template = "empty27", batch = "end_folk_ward")
    public static void aPlacedShellwardMindsTheChestByIt(GameTestHelper h) {
        floor(h, 27);
        BlockPos at = h.absolutePos(new BlockPos(13, 1, 13));
        h.assertTrue(Shellward.place(h.getLevel(), at, Direction.EAST), "it wasn't placed");
        Shellward w = h.getLevel().getEntitiesOfClass(Shellward.class, new AABB(at).inflate(0.5)).getFirst();
        w.addTag(EndFolk.AS_IN_END);
        h.assertTrue(w.isPersistenceRequired() && w.hasRestriction() && !w.isAwake() && Math.abs(w.getYRot() - Direction.EAST.toYRot()) < 1, "it stands wrong");
        ServerPlayer p = player(h, 13.5, 1, 22.5);
        ShulkerKin.touched(h.getLevel(), Vec3.atCenterOf(at.south(14)), p);
        h.assertFalse(w.isAwake(), "it woke at a chest far off");
        ShulkerKin.touched(h.getLevel(), Vec3.atCenterOf(at.south(2)), p);
        h.assertTrue(w.isAwake(), "it slept through its chest being opened"); // (a mock player always counts as creative: no target)
        p.discard();
        h.succeed();
    }

    /** With mobGriefing off the ground stays whole, a block it brought is left as an item, and rubble is nothing to anyone. */
    @GameTest(template = "empty27", batch = "end_folk_grief", timeoutTicks = 260)
    public static void withoutGriefingAThrownBlockIsLeftAsAnItem(GameTestHelper h) {
        floor(h, 27);
        var rule = h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
        rule.set(false, h.getLevel().getServer());
        for (int y = 1; y < 5; y++) {
            h.setBlock(new BlockPos(18, y, 6), Blocks.OBSIDIAN);
            h.setBlock(new BlockPos(18, y, 20), Blocks.OBSIDIAN);
        }
        Mob one = prey(h, 18.5, 5, 6.5), two = prey(h, 18.5, 5, 20.5);
        EnderMan brings = put(h, EntityType.ENDERMAN, 9.5, 1, 6.5), tears = put(h, EntityType.ENDERMAN, 9.5, 1, 20.5);
        brings.setCarriedBlock(Blocks.MELON.defaultBlockState());
        brings.setTarget(one);
        tears.setTarget(two);
        int before = endStone(h);
        boolean[] killed = {false};
        h.onEachTick(() -> {
            if (killed[0] || tears.getCarriedBlock() == null) return;
            killed[0] = true; // with the rubble over its head
            tears.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        });
        h.succeedWhen(() -> {
            h.assertTrue(killed[0], "the second tore nothing out");
            h.assertTrue(count(h, Items.MELON) == 1, "melons left lying: " + count(h, Items.MELON));
            rule.set(true, h.getLevel().getServer());
            h.assertTrue(count(h, Items.END_STONE) == 0 && endStone(h) == before, "rubble became a block: " + endStone(h) + " of " + before + ", items " + count(h, Items.END_STONE));
            for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 26, 7, 26)) h.assertFalse(h.getBlockState(p).is(Blocks.MELON), "it set a melon down");
        });
    }

    @GameTest(template = "empty27", batch = "end_folk_wall", timeoutTicks = 160)
    public static void aShulkerDoesNotSnapThroughAWall(GameTestHelper h) {
        floor(h, 27);
        for (int x = 3; x < 9; x++) for (int y = 1; y < 5; y++) h.setBlock(new BlockPos(x, y, 6), Blocks.OBSIDIAN);
        Mob behind = prey(h, 5.5, 1, 7.46);
        behind.moveTo(behind.getX(), behind.getY(), h.absoluteVec(new Vec3(0, 0, 7.46)).z);
        Shulker s = put(h, EntityType.SHULKER, 5.5, 1, 5.5);
        float health = behind.getHealth();
        h.onEachTick(() -> s.setTarget(behind));
        h.runAfterDelay(EndFolkConfig.snapWindup() + 30, () -> {
            h.assertTrue(behind.getHealth() == health && s.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.isRunning() && g.getGoal() instanceof ShulkerKin.SnapGoal), "it snapped at one behind a wall");
            h.succeed();
        });
    }

    /** A shell up on a pillar doesn't hold it: it stays after whoever it was after. */
    @GameTest(template = "empty27", batch = "end_folk_ledge", timeoutTicks = 200)
    public static void aShellItCantGetToIsNoBait(GameTestHelper h) {
        floor(h, 27);
        for (int y = 1; y < 4; y++) h.setBlock(new BlockPos(9, y, 13), Blocks.OBSIDIAN);
        ServerPlayer p = player(h, 13.5, 1, 24.5);
        ShelllessShulker s = put(h, ModShellless.SHELLLESS.get(), 13.5, 1, 13.5);
        Vec3 at = h.absoluteVec(new Vec3(9.5, 4, 13.5));
        ItemEntity thrown = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.SHULKER_SHELL), 0, 0, 0);
        thrown.setThrower(p);
        h.getLevel().addFreshEntity(thrown);
        h.onEachTick(() -> h.assertTrue(s.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.isRunning() && g.getGoal().getClass().getSimpleName().equals("ThrownShellGoal")), "it stands staring at a shell it can't get to"));
        h.runAfterDelay(80, () -> {
            p.discard();
            h.succeed();
        });
    }

    /** What is kept with the chunk: the guest, and its health. */
    @GameTest(template = "empty5", batch = "end_folk_saved")
    public static void aGuestIsSavedWithItsShulker(GameTestHelper h) {
        floor(h, 5);
        Shulker host = put(h, EntityType.SHULKER, 2.5, 1, 2.5);
        ShelllessShulker guest = put(h, ModShellless.SHELLLESS.get(), 1.5, 1, 1.5);
        guest.setHealth(3);
        var id = guest.getUUID();
        ShulkerKin.takeIn(host, guest);
        var tag = new net.minecraft.nbt.CompoundTag();
        host.saveWithoutId(tag);
        host.discard();
        Shulker back = EntityType.SHULKER.create(h.getLevel());
        back.load(tag);
        h.assertTrue(ShulkerKin.hosts(back), "its guest was forgotten");
        h.getLevel().addFreshEntity(back);
        ShelllessShulker out = ShulkerKin.letOut(back);
        h.assertTrue(out != null && out.getUUID().equals(id) && out.getHealth() == 3, "out came " + out);
        back.discard();
        out.discard();
        h.succeed();
    }

    /** Every block an Enderman may tear out can fly and lie down again: none holds anything. */
    @GameTest(template = "empty5")
    public static void everyBlockEndermenTearIsPlain(GameTestHelper h) {
        for (var b : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getTagOrEmpty(EndermanArts.TEARS))
            h.assertFalse(b.value().defaultBlockState().hasBlockEntity(), b.value() + " holds something");
        h.succeed();
    }
}
