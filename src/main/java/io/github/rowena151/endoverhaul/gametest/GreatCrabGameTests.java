package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.boss.BossBlock;
import io.github.rowena151.endoverhaul.boss.BossCalls;
import io.github.rowena151.endoverhaul.boss.GreatCrab;
import io.github.rowena151.endoverhaul.boss.GreatShellBlock;
import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Great Crab and its Great Shell (Rowen 2026-12-25): called by the house built for it, fought from the front, and gone for good. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class GreatCrabGameTests {
    private static final BlockPos DOOR = new BlockPos(13, 1, 13);

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
    }

    /** The house with its doorway at {@link #DOOR}, all but the head. The head's place. */
    private static BlockPos house(GameTestHelper h, boolean alongZ) {
        for (int side = -1; side <= 1; side++) for (int up = 0; up < 3; up++) if (side != 0 || up == 2) h.setBlock(alongZ ? DOOR.offset(0, up, side) : DOOR.offset(side, up, 0), Blocks.BONE_BLOCK);
        return DOOR.above(3);
    }

    private static GreatCrab crab(GameTestHelper h) {
        floor(h);
        return h.spawn(ModBosses.GREAT_CRAB.get(), DOOR);
    }

    private static Vec3 ahead(GreatCrab c, double far) {
        return c.position().add(Vec3.directionFromRotation(0, c.yBodyRot).scale(far));
    }

    private static List<GreatCrab> crabs(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(GreatCrab.class, h.getBounds().inflate(4));
    }

    @GameTest(template = "empty27", batch = "great_crab", timeoutTicks = 400)
    public static void theHouseCallsIt(GameTestHelper h) {
        floor(h);
        for (boolean alongZ : new boolean[] {false, true}) {
            BlockPos head = house(h, alongZ);
            h.assertTrue(BossCalls.crab(h.getLevel(), h.absolutePos(head), null) == null, "it came before there was a head");
            h.setBlock(head, Blocks.DRAGON_HEAD);
            GreatCrab c = BossCalls.crab(h.getLevel(), h.absolutePos(head), null);
            h.assertTrue(c != null, "nothing moved in, along z: " + alongZ);
            h.assertBlockPresent(Blocks.AIR, head);
            h.assertBlockPresent(Blocks.AIR, DOOR.above(2));
            h.assertTrue(c.act() == GreatCrab.ARRIVE && !c.hurt(h.getLevel().damageSources().generic(), 10), "it can be hurt while it arrives");
            if (!alongZ) c.discard();
        }
        GreatCrab c = crabs(h).getFirst();
        h.succeedWhen(() -> {
            h.assertTrue(c.act() == GreatCrab.NONE, "it never got done arriving");
            h.assertTrue(c.hurt(h.getLevel().damageSources().generic(), 10), "it can't be hurt after it came");
            c.discard();
        });
    }

    /** The player's own hand puts the head down: the event finds the house. */
    @GameTest(template = "empty27", batch = "great_crab", timeoutTicks = 60)
    public static void aPlayersHeadCallsIt(GameTestHelper h) {
        floor(h);
        BlockPos head = house(h, false);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 8.5));
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DRAGON_HEAD));
        var on = new net.minecraft.world.phys.BlockHitResult(h.absoluteVec(Vec3.atBottomCenterOf(head)), net.minecraft.core.Direction.UP, h.absolutePos(head.below()), false);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, on);
        h.succeedWhen(() -> {
            h.assertTrue(crabs(h).size() == 1, "nothing came");
            h.assertTrue(p.getMainHandItem().isEmpty(), "the head is still in hand");
            crabs(h).getFirst().discard();
        });
    }

    @GameTest(template = "empty27", batch = "great_crab")
    public static void itWantsRoom(GameTestHelper h) {
        floor(h);
        BlockPos head = house(h, false);
        h.setBlock(DOOR.offset(0, 1, 2), Blocks.STONE);
        h.setBlock(head, Blocks.DRAGON_HEAD);
        h.assertTrue(BossCalls.crab(h.getLevel(), h.absolutePos(head), null) == null, "it came with a wall in its way");
        h.assertBlockPresent(Blocks.DRAGON_HEAD, head);
        h.setBlock(DOOR.offset(0, 1, 2), Blocks.AIR);
        h.setBlock(DOOR, Blocks.BONE_BLOCK);
        h.assertTrue(BossCalls.crab(h.getLevel(), h.absolutePos(head), null) == null, "it came to a house with no door");
        h.succeed();
    }

    /** Its house takes most of a blow from behind; a blow while its claw is stuck counts for more. */
    @GameTest(template = "empty27", batch = "great_crab")
    public static void itsHouseGuardsItsBack(GameTestHelper h) {
        GreatCrab c = crab(h);
        c.setNoAi(true);
        c.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 20.5));
        float front = blow(h, c, p, 5), back = blow(h, c, p, -5);
        h.assertTrue(Math.abs(front - 20) < 0.01, "from the front a blow of 20 took " + front);
        h.assertTrue(Math.abs(back - 20 * BossConfig.shellDamage()) < 0.01, "from behind it took " + back);
        c.begin(GreatCrab.DIZZY, "dizzy");
        float open = blow(h, c, p, 5);
        h.assertTrue(c.open() && Math.abs(open - 20 * BossConfig.openDamage()) < 0.01, "dizzy, it took " + open);
        c.begin(GreatCrab.SPIN, null);
        float shut = blow(h, c, p, 5);
        h.assertTrue(c.shut() && shut < 20 * BossConfig.shutDamage() + 0.01, "shut in, it took " + shut);
        c.discard();
        h.succeed();
    }

    private static float blow(GameTestHelper h, GreatCrab c, ServerPlayer p, double ahead) {
        Vec3 at = ahead(c, ahead);
        p.moveTo(at.x, at.y, at.z);
        c.invulnerableTime = 0;
        float before = c.getHealth();
        c.hurt(h.getLevel().damageSources().playerAttack(p), 20);
        return before - c.getHealth();
    }

    /** It snaps somebody up, they can't get down, and it throws them back over its house. */
    @GameTest(template = "empty27", batch = "great_crab", timeoutTicks = 200)
    public static void itThrowsWhoItCatches(GameTestHelper h) {
        GreatCrab c = crab(h);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 18.5));
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        p.setHealth(200);
        c.setTarget(p);
        c.begin(GreatCrab.GRAB, "grab");
        boolean[] held = {false}, thrown = {false};
        h.onEachTick(() -> {
            if (p.getVehicle() == c) {
                p.setShiftKeyDown(true);
                p.stopRiding();
                h.assertTrue(p.getVehicle() == c, "they got out of its claw at tick " + c.actTicks());
                held[0] = true;
            } else if (held[0] && !thrown[0] && c.actTicks() >= GreatCrab.TOSS_LETS_GO + 1) { // the throw itself comes a tick after it lets go
                thrown[0] = true;
                Vec3 v = p.getDeltaMovement();
                h.assertTrue(v.y > 0.9, "thrown up at only " + v.y);
                h.assertTrue(v.dot(Vec3.directionFromRotation(0, c.yBodyRot)) < -0.5, "not thrown back over it");
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(held[0], "it caught nobody");
            h.assertTrue(thrown[0], "it never let go");
            c.discard();
        });
    }

    /** Somebody taken away while it holds them is gone, and somebody who leaves the game does not take it along. */
    @GameTest(template = "empty27", batch = "great_crab", timeoutTicks = 200)
    public static void whoLeavesItsClawIsFree(GameTestHelper h) {
        GreatCrab c = crab(h);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 18.5));
        c.setTarget(p);
        c.begin(GreatCrab.GRAB, "grab");
        h.succeedWhen(() -> {
            h.assertTrue(p.getVehicle() == c, "it caught nobody yet");
            p.setShiftKeyDown(true);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(p));
            h.assertTrue(p.getVehicle() == null && c.getPassengers().isEmpty(), "it still holds who left");
            c.discard();
        });
    }

    /** Water at its feet is no way to be left alone. */
    @GameTest(template = "empty27", batch = "great_crab", timeoutTicks = 300)
    public static void waterDoesNotStopIt(GameTestHelper h) {
        GreatCrab c = crab(h);
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 1, z), x == 0 || z == 0 || x == 26 || z == 26 ? Blocks.END_STONE : Blocks.WATER);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 18));
        h.onEachTick(() -> {
            p.setHealth(20);
            c.setTarget(p);
        });
        h.succeedWhen(() -> {
            h.assertTrue(c.isInWater() && c.act() != GreatCrab.NONE && c.act() != GreatCrab.ARRIVE, "it does nothing in the water");
            c.discard();
        });
    }

    /** Left with a player it does all it knows, by itself, and none of it leaves it stuck in one act. */
    @GameTest(template = "empty27", batch = "great_crab_fight", timeoutTicks = 3000)
    public static void itFightsAWholeFight(GameTestHelper h) {
        GreatCrab c = crab(h);
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) if (x == 0 || z == 0 || x == 26 || z == 26) for (int y = 1; y < 5; y++) h.setBlock(new BlockPos(x, y, z), Blocks.END_STONE);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 20.5));
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);
        Set<Integer> seen = new HashSet<>();
        int[] ticks = {0};
        h.onEachTick(() -> {
            if (!c.isAlive()) return;
            ticks[0]++;
            p.setHealth(1024);
            c.setTarget(p);
            seen.add(c.act());
            if (ticks[0] == 700) c.setHealth(c.getMaxHealth() * 0.5F);
            if (p.getVehicle() == null && ticks[0] % 100 == 0) { // about the place, and at times up out of reach
                Vec3 to = h.absoluteVec(new Vec3(6 + ticks[0] / 100 * 5 % 15, ticks[0] % 500 == 400 ? 12 : 1, 6 + ticks[0] / 100 * 7 % 15));
                p.moveTo(to.x, to.y, to.z);
                p.connection.resetPosition();
            }
            h.assertTrue(c.actTicks() < 260 || c.act() == GreatCrab.NONE, "stuck in act " + c.act());
        });
        h.succeedWhen(() -> {
            Set<Integer> left = new HashSet<>(Set.of(GreatCrab.SLAM, GreatCrab.SWEEP, GreatCrab.GRAB, GreatCrab.HURL, GreatCrab.TUCK, GreatCrab.SPIN, GreatCrab.DIZZY, GreatCrab.CALL));
            left.removeAll(seen);
            h.assertTrue(left.isEmpty(), "in " + ticks[0] + " ticks it never did " + left);
            h.assertTrue(h.getBounds().inflate(3).contains(c.position()), "it left the place");
            c.discard();
            for (Knucklebone k : h.getLevel().getEntitiesOfClass(Knucklebone.class, h.getBounds())) k.discard();
        });
    }

    /** Slain it leaves one Great Shell, that nothing burns, and only after it is done dying. */
    @GameTest(template = "empty27", batch = "great_crab", timeoutTicks = 260)
    public static void itLeavesOneShell(GameTestHelper h) {
        GreatCrab c = crab(h);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 20.5));
        c.invulnerableTime = 0;
        c.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        h.assertTrue(c.bar() != null, "no bar");
        c.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        h.assertTrue(c.isDeadOrDying(), "it lives");
        h.succeedWhen(() -> {
            h.assertTrue(c.isRemoved(), "it is still dying");
            List<ItemEntity> shells = h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(3), e -> e.getItem().is(ModBosses.GREAT_SHELL_ITEM.get()));
            h.assertTrue(shells.size() == 1 && shells.getFirst().getItem().getCount() == 1, shells.size() + " shells");
            h.assertTrue(shells.getFirst().isInvulnerable(), "it would burn");
        });
    }

    /** The Great Shell mends what a player wears and carries, by itself; on a full beacon more of it. */
    @GameTest(template = "empty27", batch = "great_crab", timeoutTicks = 300)
    public static void theShellMendsGear(GameTestHelper h) {
        BlockPos at = new BlockPos(13, 6, 13);
        h.setBlock(at, ModBosses.GREAT_SHELL.get());
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 24.5));
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE), boots = new ItemStack(Items.IRON_BOOTS), wings = new ItemStack(Items.ELYTRA);
        for (ItemStack s : List.of(pick, boots, wings)) s.setDamageValue(100);
        p.getInventory().setItem(0, pick);
        p.getInventory().armor.set(0, boots);
        p.getInventory().setItem(20, wings);
        h.assertTrue(GreatShellBlock.mend(h.getLevel(), h.absolutePos(at)) == 3, "it did not mend all three");
        AtomicReference<String> wrong = new AtomicReference<>();
        for (ItemStack s : List.of(pick, boots, wings)) if (s.getDamageValue() != 100 - BossConfig.shellMends()) wrong.set(s + " " + s.getDamageValue());
        h.assertTrue(wrong.get() == null, "mended wrong: " + wrong.get());
        for (int layer = 1; layer <= 4; layer++) for (int x = -layer; x <= layer; x++) for (int z = -layer; z <= layer; z++) h.setBlock(at.offset(x, -1 - layer, z), Blocks.IRON_BLOCK);
        h.setBlock(at.below(), Blocks.BEACON);
        h.succeedWhen(() -> {
            h.assertTrue(BossBlock.crowned(h.getLevel(), h.absolutePos(at)), "the beacon under it does not count");
            h.assertFalse(((BeaconBlockEntity) h.getBlockEntity(at.below())).getBeamSections().isEmpty(), "it shuts the beam in");
            int before = pick.getDamageValue();
            if (before == 0) pick.setDamageValue(before = 100);
            GreatShellBlock.mend(h.getLevel(), h.absolutePos(at));
            h.assertTrue(before - pick.getDamageValue() == BossConfig.shellBeaconMends(), "on the beacon it gave " + (before - pick.getDamageValue()));
        });
    }

    /** Its blows throw nobody off the island, and hold nothing back where there is ground to land on. */
    @GameTest(template = "empty27", batch = "great_crab")
    public static void itThrowsNobodyIntoTheVoid(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 15, z), Blocks.AIR); // the lid of the room
        for (int x = 0; x < 14; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 26, z), Blocks.END_STONE);
        var crab = ModBosses.GREAT_CRAB.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(12.5, 27, 13.5)), out = new Vec3(1.2, 0.55, 0);
        h.assertTrue(crab.heldBack(at, out).x < 0.2, "it throws them over the edge: " + crab.heldBack(at, out));
        h.assertTrue(crab.heldBack(at, out.scale(-1)).x == -1.2, "it holds back where there is room");
        h.succeed();
    }
}
