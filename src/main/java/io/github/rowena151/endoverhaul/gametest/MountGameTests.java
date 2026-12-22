package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.BrewerCageBlock;
import io.github.rowena151.endoverhaul.brewer.BrewerCageItem;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.RidingConfig;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.mount.ChorusSaddleable;
import io.github.rowena151.endoverhaul.mount.Mounts;
import io.github.rowena151.endoverhaul.mount.RidingLessons;
import io.github.rowena151.endoverhaul.mount.Tether;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModMounts;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

/** Mounts and handling (T17): the Chorus Saddle, riders' falls, the Tether Lead and the Brewer's Cage. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class MountGameTests {
    private MountGameTests() {}

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static ServerPlayer survivor(GameTestHelper h, Vec3 rel) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(rel);
        p.teleportTo(at.x, at.y, at.z);
        return p;
    }

    private static List<ItemEntity> dropped(GameTestHelper h, Vec3 around, double r, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(around, around).inflate(r), e -> e.getItem().is(item));
    }

    private static void done(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    // ---- riding lessons (Rowen 2026-12-22) ----

    @GameTest(template = "empty5", batch = "mount_lessons", timeoutTicks = 60)
    public static void aRiderIsToldEachControlUntilTheyHaveUsedIt(GameTestHelper h) {
        floor(h);
        Vaulter v = ModVaulters.VAULTER.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        v.moveTo(at.x, at.y, at.z, 0, 0);
        v.setNoAi(true);
        h.getLevel().addFreshEntity(v);
        ServerPlayer p = survivor(h, new Vec3(2.5, 2, 2.5));
        v.tame(p);
        h.assertTrue(p.startRiding(v, true), "could not get on");
        var lessons = v.lessons();
        int delay = RidingConfig.lessonDelay();
        for (int i = 0; i < delay - 1; i++) lessons.tick();
        h.assertTrue(lessons.showing() == null, "a line shows before vanilla's dismount line is done: " + lessons.showing());
        lessons.tick();
        h.assertTrue("go".equals(lessons.showing()), "the first line is " + lessons.showing() + ", not how to go");
        // Forward held a while: that one is learnt, for good, and the leap comes next.
        p.setPlayerInput(0, 1, false, false);
        for (int i = 0; i < 60; i++) lessons.tick();
        h.assertTrue(RidingLessons.learnt(p, "go"), "riding forward did not teach it");
        h.assertTrue("vaulter.leap".equals(lessons.showing()), "after going, the line is " + lessons.showing() + ", not the leap's");
        // Off and on again, and through a death: still learnt.
        p.stopRiding();
        lessons.tick();
        h.assertTrue(lessons.showing() == null, "a line shows with nobody aboard");
        p.startRiding(v, true);
        for (int i = 0; i < delay + 1; i++) lessons.tick();
        h.assertTrue("vaulter.leap".equals(lessons.showing()), "back on, the line is " + lessons.showing());
        h.assertTrue(p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).contains("endoverhaul_riding"), "lessons are not kept through death");
        p.stopRiding();
        v.discard();
        // An Elder Wyrm that won't take off says why.
        var w = io.github.rowena151.endoverhaul.registry.ModElderWyrms.ELDER_WYRM.get().create(h.getLevel());
        w.moveTo(at.x, at.y, at.z, 0, 0);
        w.setNoAi(true);
        h.getLevel().addFreshEntity(w);
        w.tame(p);
        w.refreshAirworthy();
        p.startRiding(w, true);
        p.setPlayerInput(0, 0, true, false);
        for (int i = 0; i < delay + 1; i++) w.lessons().tick();
        h.assertTrue("elder_wyrm.grounded".equals(w.lessons().showing()), "asked to climb out of the breath, the line is " + w.lessons().showing());
        // Tapping jump does not send it again each time.
        int first = w.lessons().lastSent("elder_wyrm.grounded");
        for (int i = 0; i < 10; i++) {
            p.setPlayerInput(0, 0, i % 2 == 1, false);
            w.lessons().tick();
        }
        h.assertTrue(first > 0 && w.lessons().lastSent("elder_wyrm.grounded") == first, "each tap of jump sends the line again");
        p.stopRiding();
        w.discard();
        done(h, p);
        h.succeed();
    }

    /** What a server hears of a ridden leap: jump let go, and the mount already off the ground. */
    @GameTest(template = "empty5", batch = "mount_lessons", timeoutTicks = 80)
    public static void aRiddenLeapIsSeenByTheServer(GameTestHelper h) {
        floor(h);
        Vaulter v = ModVaulters.VAULTER.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        v.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(v);
        ServerPlayer p = survivor(h, new Vec3(2.5, 2, 2.5));
        v.tame(p);
        p.startRiding(v, true);
        p.setPlayerInput(0, 0, true, false);
        h.runAfterDelay(v.fullCharge() + 10, () -> {
            h.assertTrue(v.chargeFraction() >= 1.0, "held that long, its charge is " + v.chargeFraction());
            p.setPlayerInput(0, 0, false, false);
            v.setPos(at.x, at.y + 1.03, at.z);
            v.setOnGround(false);
        });
        h.runAfterDelay(v.fullCharge() + 12, () -> {
            h.assertTrue(v.isLeaping() && v.phase() != Vaulter.GROUND, "the server missed its leap (phase " + v.phase() + ")");
            p.stopRiding();
            v.discard();
            done(h, p);
            h.succeed();
        });
    }

    /** Knocked off a ledge with a charge held: letting go while it falls is no leap (its rider's client does not leap). */
    @GameTest(template = "empty5", batch = "mount_riding", timeoutTicks = 100)
    public static void aFallingVaulterLetGoOfIsNoLeap(GameTestHelper h) {
        floor(h);
        Vaulter v = ModVaulters.VAULTER.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, 3.5, 2.5));
        v.moveTo(at.x, h.absoluteVec(new Vec3(0, 1, 0)).y, at.z, 0, 0);
        h.getLevel().addFreshEntity(v);
        ServerPlayer p = survivor(h, new Vec3(2.5, 2, 2.5));
        v.tame(p);
        p.startRiding(v, true);
        p.setPlayerInput(0, 0, true, false);
        h.runAfterDelay(v.fullCharge() + 10, () -> {
            v.setPos(at.x, at.y, at.z);
            v.setOnGround(false);
        });
        h.runAfterDelay(v.fullCharge() + 11, () -> {
            p.setPlayerInput(0, 0, false, false);
            v.setPos(at.x, at.y - 0.6, at.z);
        });
        h.runAfterDelay(v.fullCharge() + 13, () -> {
            h.assertTrue(!v.isLeaping() && v.phase() == Vaulter.GROUND, "falling off a ledge counted as a leap");
            p.stopRiding();
            v.discard();
            done(h, p);
            h.succeed();
        });
    }

    // ---- the Chorus Saddle ----

    @GameTest(template = "empty5", batch = "mount_saddle", timeoutTicks = 60)
    public static void aChorusSaddleFitsATamedVaulterAndShearsTakeItOff(GameTestHelper h) {
        floor(h);
        Vaulter v = h.spawn(ModVaulters.VAULTER.get(), new BlockPos(2, 1, 2));
        v.setNoAi(true);
        h.assertTrue(v.getType().is(Mounts.CHORUS_SADDLEABLE), "the Vaulter is not in endoverhaul:chorus_saddleable");
        ServerPlayer p = survivor(h, new Vec3(0.5, 1, 0.5));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMounts.CHORUS_SADDLE.get()));
        p.interactOn(v, InteractionHand.MAIN_HAND);
        h.assertFalse(v.isChorusSaddled(), "a wild Vaulter took a saddle");
        h.assertTrue(p.getMainHandItem().getCount() == 1, "a saddle was spent on a wild Vaulter");
        v.tame(p);
        p.interactOn(v, InteractionHand.MAIN_HAND);
        h.assertTrue(v.isChorusSaddled() && p.getMainHandItem().isEmpty(), "a tamed Vaulter did not take the saddle");
        // Saved and loaded, it still wears it.
        var tag = new net.minecraft.nbt.CompoundTag();
        v.saveWithoutId(tag);
        Vaulter loaded = ModVaulters.VAULTER.get().create(h.getLevel());
        loaded.load(tag);
        h.assertTrue(loaded.isChorusSaddled(), "the saddle was not saved");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        p.interactOn(v, InteractionHand.MAIN_HAND);
        h.assertFalse(v.isChorusSaddled(), "shears did not take the saddle off");
        h.assertTrue(dropped(h, v.position(), 3, ModMounts.CHORUS_SADDLE.get()).size() == 1, "the shorn saddle did not drop");
        h.assertTrue(p.getMainHandItem().getDamageValue() == 1, "the shears were not used");
        done(h, p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mount_saddle_drifter", timeoutTicks = 60)
    public static void aSaddledDrifterIsQuickerAndDropsItsSaddleWhenItDies(GameTestHelper h) {
        floor(h);
        VoidDrifter small = h.spawn(ModDrifters.VOID_DRIFTER.get(), new BlockPos(1, 1, 1));
        small.setNoAi(true);
        VoidDrifter d = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        d.setLarge(true);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        d.moveTo(at.x, at.y, at.z, 0, 0);
        d.setNoAi(true);
        h.getLevel().addFreshEntity(d);
        h.assertTrue(d.getType().is(Mounts.CHORUS_SADDLEABLE), "the Void Drifter is not in endoverhaul:chorus_saddleable");
        ServerPlayer p = survivor(h, new Vec3(0.5, 1, 4.5));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMounts.CHORUS_SADDLE.get()));
        p.interactOn(small, InteractionHand.MAIN_HAND);
        h.assertFalse(small.isChorusSaddled(), "a small Drifter took a saddle");
        h.assertTrue(Mounts.speed(d) == 1.0F, "an unsaddled Drifter has a saddle's speed");
        p.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(d.isChorusSaddled(), "a large Drifter did not take the saddle");
        h.assertTrue(Math.abs(Mounts.speed(d) - EndOverhaulConfig.saddleSpeedMultiplier()) < 1.0E-4, "a saddled Drifter is no quicker");
        // The saddle needn't be on to steer, unless the server says so.
        h.assertTrue(Mounts.steers(d), "a saddled Drifter can't be steered");
        h.assertTrue(p.startRiding(d, true) && d.getControllingPassenger() == p, "its rider does not steer it");
        p.stopRiding();
        h.assertTrue(EndOverhaulConfig.saddleRequired() || Mounts.steers(small), "with saddles optional an unsaddled Drifter can't be steered");
        h.assertFalse(Mounts.steers(stub(false, true)), "with saddles required an unsaddled mount can be steered");
        h.assertTrue(Mounts.steers(stub(true, true)), "with saddles required a saddled mount can't be steered");
        d.kill();
        h.runAfterDelay(2, () -> {
            h.assertTrue(dropped(h, at, 4, ModMounts.CHORUS_SADDLE.get()).size() == 1, "a dead Drifter's saddle did not drop");
            done(h, p);
            h.succeed();
        });
    }

    private static ChorusSaddleable stub(boolean saddled, boolean required) {
        return new ChorusSaddleable() {
            @Override
            public boolean isChorusSaddled() {
                return saddled;
            }

            @Override
            public void setChorusSaddled(boolean s) {
            }

            @Override
            public boolean canWearChorusSaddle() {
                return true;
            }

            @Override
            public Vector3f mountHandling() {
                return new Vector3f(1.15F, 1.5F, required ? 1.0F : 0.0F);
            }

            @Override
            public Vector3f mountTurning() {
                return new Vector3f(12.0F, 0.35F, 0.5F);
            }
        };
    }

    /** Getting on a mount mid-fall and off again on the ground: the fall before is forgotten, so the landing doesn't hurt. */
    @GameTest(template = "empty5", batch = "mount_fall", timeoutTicks = 60)
    public static void aRiderBringsNoFallOntoAMount(GameTestHelper h) {
        floor(h);
        Vaulter v = h.spawn(ModVaulters.VAULTER.get(), new BlockPos(2, 1, 2));
        v.setNoAi(true);
        ServerPlayer p = survivor(h, new Vec3(2.5, 2, 2.5));
        v.tame(p);
        p.fallDistance = 30.0F;
        h.assertTrue(p.startRiding(v, true), "could not get on");
        h.runAfterDelay(3, () -> {
            h.assertTrue(p.fallDistance == 0.0F, "the rider still carries a fall of " + p.fallDistance);
            p.stopRiding();
            float health = p.getHealth();
            p.fallDistance = 0.0F;
            h.runAfterDelay(10, () -> {
                h.assertTrue(p.getHealth() >= health, "getting off hurt");
                done(h, p);
                h.succeed();
            });
        });
    }

    // ---- the Tether Lead ----

    /** A creature tied on a Tether Lead, its holder blinked {@code up} blocks straight up onto a little platform. */
    private static void platform(GameTestHelper h, int up, boolean on) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.getLevel().setBlock(h.absolutePos(new BlockPos(x, up, z)), (on ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
    }

    @GameTest(template = "empty5", batch = "mount_tether", timeoutTicks = 200)
    public static void aTetherLeadHoldsWhereALeadSnapsAndTheCreatureBlinksAfterItsHolder(GameTestHelper h) {
        floor(h);
        int up = 24;
        platform(h, up, true);
        Pig tied = h.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
        Pig plain = h.spawn(EntityType.PIG, new BlockPos(3, 1, 3));
        BreathGrazer grazer = h.spawn(ModGrazers.BREATH_GRAZER.get(), new BlockPos(1, 2, 3));
        ServerPlayer p = survivor(h, new Vec3(2.5, 1, 2.5));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMounts.TETHER_LEAD.get(), 2));
        p.interactOn(tied, InteractionHand.MAIN_HAND);
        p.interactOn(grazer, InteractionHand.MAIN_HAND);
        h.assertTrue(tied.getLeashHolder() == p && Tether.tethered(tied), "a Tether Lead did not tie the pig");
        h.assertTrue(grazer.getLeashHolder() == p && Tether.tethered(grazer), "a Tether Lead did not tie the Breath Grazer");
        h.assertTrue(p.getMainHandItem().isEmpty(), "the Tether Leads were not used up");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
        p.interactOn(plain, InteractionHand.MAIN_HAND);
        h.assertTrue(plain.getLeashHolder() == p && !Tether.tethered(plain), "a lead did not tie the other pig plainly");
        // The holder blinks far up: a lead snaps, a Tether Lead holds and its creatures follow.
        Vec3 top = h.absoluteVec(new Vec3(2.5, up + 1, 2.5));
        p.teleportTo(top.x, top.y, top.z);
        h.succeedWhen(() -> {
            h.assertFalse(plain.isLeashed(), "a plain lead held past 10 blocks");
            double follow = EndOverhaulConfig.tetherFollowDistance();
            for (Mob m : new Mob[] {tied, grazer}) {
                h.assertTrue(m.isLeashed() && m.getLeashHolder() == p, "a tethered " + m.getName().getString() + " came loose");
                h.assertTrue(m.distanceTo(p) <= follow, "a tethered " + m.getName().getString() + " did not blink after its holder: " + m.distanceTo(p));
            }
            h.assertTrue(tied.getY() >= top.y - 1.5, "the pig did not land on the holder's platform");
            platform(h, up, false);
            for (Mob m : new Mob[] {tied, plain, grazer}) m.discard();
            for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(40))) e.discard();
            done(h, p);
        });
    }

    @GameTest(template = "empty5", batch = "mount_tether_snap", timeoutTicks = 100)
    public static void aTetherLeadSnapsOnlyFarOutAndUntiedIsATetherLeadAgain(GameTestHelper h) {
        floor(h);
        Pig a = h.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
        Pig b = h.spawn(EntityType.PIG, new BlockPos(3, 1, 3));
        ServerPlayer p = survivor(h, new Vec3(2.5, 1, 2.5));
        Tether.tie(a, p);
        Tether.tie(b, p);
        // Untied by its holder: a Tether Lead drops, not a lead.
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.interactOn(a, InteractionHand.MAIN_HAND);
        h.assertFalse(a.isLeashed(), "its holder could not untie it");
        h.assertTrue(dropped(h, a.position(), 1, ModMounts.TETHER_LEAD.get()).size() == 1, "untying it did not drop a Tether Lead");
        h.assertTrue(dropped(h, a.position(), 1, Items.LEAD).isEmpty(), "untying it dropped a plain lead");
        h.assertFalse(Tether.tethered(a), "an untied pig is still marked tethered");
        // Its holder gone further than the break distance: it snaps, and drops a Tether Lead.
        Vec3 far = h.absoluteVec(new Vec3(2.5, 1 + EndOverhaulConfig.tetherBreakDistance() + 8, 2.5));
        p.teleportTo(far.x, far.y, far.z);
        p.setNoGravity(true);
        h.succeedWhen(() -> {
            h.assertFalse(b.isLeashed(), "a Tether Lead held past its break distance");
            h.assertTrue(dropped(h, b.position(), 1.5, ModMounts.TETHER_LEAD.get()).size() == 1, "a snapped Tether Lead did not drop as one");
            for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8))) e.discard();
            done(h, p);
        });
    }

    /** Its holder far off over open air (no ground to land on): it is neither blinked into the air nor dragged after them. */
    @GameTest(template = "empty5", batch = "mount_tether_wait", timeoutTicks = 60)
    public static void aTetheredCreatureWithNowhereToLandWaitsAndIsNotDragged(GameTestHelper h) {
        floor(h);
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(2, 1, 2));
        double y0 = pig.getY();
        ServerPlayer p = survivor(h, new Vec3(2.5, 1, 2.5));
        Tether.tie(pig, p);
        Vec3 up = h.absoluteVec(new Vec3(2.5, 1 + EndOverhaulConfig.tetherFollowDistance() + 8, 2.5));
        p.teleportTo(up.x, up.y, up.z);
        p.setNoGravity(true);
        h.runAfterDelay(30, () -> {
            h.assertTrue(pig.isLeashed() && pig.getLeashHolder() == p, "the Tether Lead let go well inside its break distance");
            h.assertTrue(pig.getY() < y0 + 1.5, "the pig was dragged up toward its holder: " + (pig.getY() - y0));
            pig.discard();
            done(h, p);
            h.succeed();
        });
    }

    /**
     * T22c: a Void Drifter on a Tether Lead whose holder walks off onto land is held in its tears, never blinked onto
     * the land (or into plain water, where it is stranded too) to dry out; once there are tears by its holder it blinks
     * into them.
     */
    @GameTest(template = "empty5", batch = "mount_tether_drifter", timeoutTicks = 60)
    public static void aTetheredDrifterBlinksOnlyIntoWaterAndIsHeldWhereThereIsNone(GameTestHelper h) {
        floor(h);
        var level = h.getLevel();
        var tears = io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState();
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), tears);
        int up = 20;
        platform(h, up, true);
        VoidDrifter d = h.spawn(ModDrifters.VOID_DRIFTER.get(), new BlockPos(2, 1, 2));
        d.setPersistenceRequired();
        d.setNoAi(true);
        h.assertTrue(Tether.aquatic(d), "a Void Drifter is not counted a creature of the water");
        ServerPlayer p = survivor(h, new Vec3(2.5, 1, 2.5));
        Tether.tie(d, p);
        Vec3 top = h.absoluteVec(new Vec3(2.5, up + 1, 2.5));
        p.teleportTo(top.x, top.y, top.z);
        double y0 = d.getY();
        // Dry land round the holder: held where it is, not blinked onto the platform.
        d.tickCount = 0;
        h.assertTrue(Tether.holdFar(d), "the Tether Lead let a Drifter go inside its break distance");
        h.assertTrue(Math.abs(d.getY() - y0) < 0.5 && VoidDrifter.isTears(level.getFluidState(d.blockPosition())), "the Drifter was blinked out of its tears onto land: y " + d.getY());
        // Plain water by the holder: still held (a Drifter is stranded in water).
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) level.setBlock(h.absolutePos(new BlockPos(x, up + 1, z)), Blocks.WATER.defaultBlockState(), 2);
        d.tickCount = 0;
        Tether.holdFar(d);
        h.assertTrue(Math.abs(d.getY() - y0) < 0.5, "the Drifter was blinked into plain water: y " + (d.getY() - y0));
        // Tears by the holder: it blinks into them.
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) level.setBlock(h.absolutePos(new BlockPos(x, up + 1, z)), tears, 2);
        d.tickCount = 0;
        Tether.holdFar(d);
        h.assertTrue(d.getY() > y0 + up - 2, "the Drifter did not blink into the tears by its holder: y " + (d.getY() - y0));
        h.assertTrue(VoidDrifter.isTears(level.getFluidState(d.blockPosition())), "the Drifter landed out of the tears");
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                level.setBlock(h.absolutePos(new BlockPos(x, up + 1, z)), Blocks.AIR.defaultBlockState(), 2);
                level.setBlock(h.absolutePos(new BlockPos(x, 1, z)), Blocks.AIR.defaultBlockState(), 2);
            }
        platform(h, up, false);
        d.discard();
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(30))) e.discard();
        done(h, p);
        h.succeed();
    }

    // ---- the Brewer's Cage ----

    @GameTest(template = "empty5", batch = "mount_cage", timeoutTicks = 60)
    public static void aCageCatchesACalmBrewerAndSetsItDownInside(GameTestHelper h) {
        floor(h);
        EndBrewer b = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(1, 1, 1));
        b.setNoAi(true);
        EndBrewer wild = h.spawn(ModBrewer.END_BREWER.get(), new BlockPos(3, 1, 1));
        wild.setNoAi(true);
        wild.setFeral(true);
        ServerPlayer p = survivor(h, new Vec3(2.5, 1, 4.5));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR));
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(b.state() == EndBrewer.BREWING, "sugar did not start a brew");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBrewer.BREWER_CAGE_ITEM.get()));
        p.interactOn(wild, InteractionHand.MAIN_HAND);
        h.assertTrue(wild.isAlive() && !BrewerCageItem.filled(p.getMainHandItem()), "a feral Brewer went into a cage");
        p.interactOn(b, InteractionHand.MAIN_HAND);
        h.assertTrue(b.isRemoved(), "the Brewer was not caught");
        ItemStack caged = p.getMainHandItem();
        h.assertTrue(caged.getCount() == 1 && BrewerCageItem.filled(caged), "the cage in hand does not hold the Brewer");
        // Set down: the cage, with the Brewer inside, still brewing.
        BlockPos floor = h.absolutePos(new BlockPos(2, 0, 2));
        p.gameMode.useItemOn(p, h.getLevel(), caged, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
        BlockPos cage = floor.above();
        h.assertTrue(h.getLevel().getBlockState(cage).is(ModBrewer.BREWER_CAGE.get()), "the cage was not set down");
        EndBrewer back = BrewerCageBlock.inside(h.getLevel(), cage);
        h.assertTrue(back != null && back.state() == EndBrewer.BREWING, "the Brewer did not come back, brewing, inside the cage");
        h.assertTrue(p.getMainHandItem().isEmpty(), "the cage was not used up");
        // Broken, a whole cage gives itself back and frees its Brewer.
        h.getLevel().destroyBlock(cage, true);
        h.assertTrue(back.isAlive(), "breaking the cage hurt its Brewer");
        h.assertTrue(dropped(h, Vec3.atCenterOf(cage), 2, ModBrewer.BREWER_CAGE_ITEM.get()).size() == 1, "a whole cage did not drop itself");
        back.discard();
        wild.discard();
        done(h, p);
        h.succeed();
    }
}
