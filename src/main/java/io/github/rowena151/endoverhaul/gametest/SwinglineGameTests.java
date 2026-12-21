package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.Driftvine;
import io.github.rowena151.endoverhaul.config.SwinglineConfig;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModSwingline;
import io.github.rowena151.endoverhaul.swing.SwingHook;
import io.github.rowena151.endoverhaul.swing.SwingMath;
import io.github.rowena151.endoverhaul.swing.SwingPhysics;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Swingline (change plan 2026-12-21): the rope holds its length and never pulls; hooks bite, hold and let go. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class SwinglineGameTests {
    /** A survival mock player at a relative spot, looking along +x (yaw -90) and level, a Swingline in hand. */
    private static ServerPlayer holder(GameTestHelper h, double x, double y, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false; // mock players count as creative: wear must show
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        p.moveTo(at.x, at.y, at.z, -90.0F, 0.0F);
        p.setYHeadRot(-90.0F);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModSwingline.SWINGLINE.get()));
        return p;
    }

    @GameTest(template = "empty27")
    public static void theRopeHoldsItsLengthAndNeverPulls(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Vec3 anchor = h.absoluteVec(new Vec3(13.5, 12.5, 13.5));
        double off = p.getBbHeight() * 0.6;
        // Past the rope: put back onto it, and the outward (downward) speed is gone.
        p.moveTo(anchor.x, anchor.y - 9 - off, anchor.z);
        p.setOnGround(false);
        p.setDeltaMovement(0.2, -0.6, 0.0);
        SwingPhysics.hang(p, anchor, 5.0, -0.6);
        double d = SwingHook.ropePoint(p).distanceTo(anchor);
        h.assertTrue(Math.abs(d - 5.0) < 0.02, "the rope let the player hang " + d + " from the anchor, not 5");
        Vec3 n = SwingHook.ropePoint(p).subtract(anchor).normalize();
        h.assertTrue(p.getDeltaMovement().dot(n) < 1.0E-6, "speed away from the anchor was kept: " + p.getDeltaMovement());
        // Inside the rope (slack): nothing moves the player toward the anchor, nothing changes.
        p.moveTo(anchor.x + 2, anchor.y - 3 - off, anchor.z);
        p.setOnGround(true);
        p.setDeltaMovement(0.1, 0.0, 0.05);
        Vec3 before = p.position();
        SwingPhysics.hang(p, anchor, 10.0, 0.0);
        h.assertTrue(p.position().distanceTo(before) < 1.0E-9, "a slack rope moved the player: it pulled");
        h.assertTrue(p.getDeltaMovement().distanceTo(new Vec3(0.1, 0.0, 0.05)) < 1.0E-9, "a slack rope changed the player's speed");
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aHookBitesHoldsAndLetsGo(GameTestHelper h) {
        h.setBlock(new BlockPos(22, 5, 13), Blocks.STONE);
        ServerPlayer p = holder(h, 10.5, 4.0, 13.5);
        p.fallDistance = 3.0F;
        ItemStack line = p.getMainHandItem();
        line.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        int wear = SwinglineConfig.wearPerBite() + SwingMath.catchWear(3.0, p.getGravity(), SwinglineConfig.catchWearPerHalfBt());
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(SwingHook.latchedOf(p) != null, "the hook never bit the stone"))
                .thenExecute(() -> {
                    SwingHook hook = SwingHook.latchedOf(p);
                    double d = SwingHook.ropePoint(p).distanceTo(hook.position());
                    h.assertTrue(Math.abs(hook.length() - d) < 0.3, "the rope latched at " + hook.length() + ", not the " + d + " it flew");
                    h.assertTrue(p.fallDistance == 0.0F, "latching kept the fall distance " + p.fallDistance);
                    h.assertTrue(line.getDamageValue() == wear, "the bite and catch wore " + line.getDamageValue() + ", not " + wear);
                    // Looking straight up at the barrier ceiling (it slips) is aiming at nothing: use lets go.
                    p.setXRot(-90.0F);
                    line.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
                    h.assertTrue(SwingHook.latchedOf(p) == null, "use aimed at nothing did not let go");
                })
                .thenIdle(2)
                .thenExecute(() -> h.assertTrue(SwingHook.hooksOf(p).isEmpty(), "a hook is still out after letting go"))
                .thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aHookNeverBitesACreature(GameTestHelper h) {
        h.setBlock(new BlockPos(22, 6, 13), Blocks.STONE);
        Pig pig = h.spawn(EntityType.PIG, new Vec3(15.5, 5.6, 13.5));
        pig.setNoAi(true);
        pig.setNoGravity(true);
        Vec3 pigAt = pig.position();
        ServerPlayer p = holder(h, 10.5, 4.6, 13.5);
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.runAfterDelay(15, () -> {
            h.assertTrue(SwingHook.latchedOf(p) == null, "the hook went through the pig and bit");
            h.assertTrue(SwingHook.hooksOf(p).isEmpty(), "the hook stuck in the pig");
            h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "the hook hurt the pig");
            h.assertTrue(pig.position().distanceTo(pigAt) < 1.0E-6, "the hook moved the pig");
            h.assertTrue(p.getMainHandItem().getDamageValue() == 0, "a glance cost wear");
            h.succeed();
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void handOverHandKeepsTheOldRopeOnAMiss(GameTestHelper h) {
        h.setBlock(new BlockPos(22, 5, 13), Blocks.STONE);
        h.setBlock(new BlockPos(22, 5, 18), Blocks.STONE);
        ServerPlayer p = holder(h, 10.5, 4.0, 13.5);
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(SwingHook.latchedOf(p) != null, "the first hook never bit"))
                .thenExecute(() -> {
                    // Aim at the second stone with a pig in the way: the new hook glances off, the old rope stays.
                    Vec3 eye = p.getEyePosition();
                    Vec3 target = h.absoluteVec(new Vec3(22.0, 5.5, 18.5));
                    Vec3 dir = target.subtract(eye).normalize();
                    p.setYRot((float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
                    p.setXRot((float) Math.toDegrees(-Math.asin(dir.y)));
                    Pig blocker = EntityType.PIG.create(h.getLevel());
                    Vec3 mid = eye.add(dir.scale(4.0)).subtract(0, 0.45, 0);
                    blocker.moveTo(mid.x, mid.y, mid.z);
                    blocker.setNoAi(true);
                    blocker.setNoGravity(true);
                    h.getLevel().addFreshEntity(blocker);
                    p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
                })
                .thenIdle(15)
                .thenExecute(() -> {
                    SwingHook hook = SwingHook.latchedOf(p);
                    h.assertTrue(hook != null, "a missed recast let the old rope go");
                    h.assertTrue(hook.blockPosition().getZ() == h.absolutePos(new BlockPos(22, 5, 13)).getZ(), "the rope moved to the second stone through the pig");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void noCastingWhileRiding(GameTestHelper h) {
        h.setBlock(new BlockPos(22, 5, 13), Blocks.STONE);
        Pig pig = h.spawn(EntityType.PIG, new Vec3(10.5, 3.0, 13.5));
        pig.setNoAi(true);
        ServerPlayer p = holder(h, 10.5, 4.0, 13.5);
        p.startRiding(pig, true);
        h.assertTrue(p.isPassenger(), "the player didn't get on the pig");
        var r = p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(!r.getResult().consumesAction(), "the Swingline was used while riding");
        h.runAfterDelay(3, () -> {
            h.assertTrue(SwingHook.hooksOf(p).isEmpty(), "a hook was thrown while riding");
            h.succeed();
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void driftvineBitesFreeAndKnocksOffBerries(GameTestHelper h) {
        h.setBlock(new BlockPos(20, 9, 13), Blocks.STONE);
        h.setBlock(new BlockPos(20, 8, 13), ModChorus.DRIFTVINE.get().defaultBlockState().setValue(Driftvine.BERRIES, true));
        ServerPlayer p = holder(h, 10.5, 6.8, 13.5);
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(SwingHook.latchedOf(p) != null, "the hook never bit the Driftvine"))
                .thenExecute(() -> {
                    h.assertTrue(p.getMainHandItem().getDamageValue() == 0, "a Driftvine bite cost wear");
                    h.assertTrue(!h.getBlockState(new BlockPos(20, 8, 13)).getValue(Driftvine.BERRIES), "the berries stayed on the vine");
                    List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(20, 8, 13))).inflate(2),
                            e -> e.getItem().is(ModChorus.DRIFTBERRIES.get()));
                    h.assertTrue(!drops.isEmpty(), "no Driftberries were knocked off");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty5")
    public static void theSwinglineIsCraftedMendedAndFoundInVaults(GameTestHelper h) {
        var r = h.getLevel().getRecipeManager().byKey(EndOverhaul.id("swingline"));
        h.assertTrue(r.isPresent() && r.get().value().getResultItem(h.getLevel().registryAccess()).is(ModSwingline.SWINGLINE.get()), "no Swingline recipe");
        ItemStack line = new ItemStack(ModSwingline.SWINGLINE.get());
        h.assertTrue(line.getMaxDamage() == SwinglineConfig.durability(), "durability " + line.getMaxDamage());
        h.assertTrue(line.getItem().isValidRepairItem(line, new ItemStack(Items.STRING)), "String doesn't mend it");
        // The old vaults, and the Trial Vault's common table every dungeon theme rolls (dungeons.commonLoot).
        for (String table : List.of("vault/end_city", "vault/end_city_top", "vault/decaying_city", "vault/rift_crypt", "vault/eyrie", "vault/keeper_dungeon",
                "dungeon/common")) {
            String path = "/data/endoverhaul/loot_table/" + table + ".json";
            try (var in = EndOverhaul.class.getResourceAsStream(path)) {
                h.assertTrue(in != null, "no " + path);
                String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                h.assertTrue(json.contains("endoverhaul:swingline_chance") && json.contains("\"endoverhaul:swingline\""), table + " vaults never give a Swingline");
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
        }
        h.assertTrue(io.github.rowena151.endoverhaul.config.DungeonConfig.commonLoot().equals("endoverhaul:dungeon/common"),
                "the Trial Vault's common loot is " + io.github.rowena151.endoverhaul.config.DungeonConfig.commonLoot());
        h.succeed();
    }
}
