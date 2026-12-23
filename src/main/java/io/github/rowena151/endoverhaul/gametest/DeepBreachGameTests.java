package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.BreachBreath;
import io.github.rowena151.endoverhaul.under.BreathingSlateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Deep Breach (plan Dec 21): Breathing Slate's drafts. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DeepBreachGameTests {
    private DeepBreachGameTests() {}

    private static ItemEntity item(GameTestHelper h, double x, double y, double z) {
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.STICK));
        e.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    @GameTest(template = "empty5")
    public static void aNaturalVentLiftsWhatIsOverIt(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), ModUnder.BREATHING_SLATE.get().defaultBlockState().setValue(BreathingSlateBlock.NATURAL, true));
        ItemEntity e = item(h, 2.5, 4.0, 2.5);
        h.assertTrue(BreathingSlateBlock.draftUnder(e) != null, "no draft over a natural vent");
        BreathingSlateBlock.lift(e, false);
        h.assertTrue(e.getDeltaMovement().y > 0, "the draft did not lift: " + e.getDeltaMovement());
        e.setPos(e.getX(), h.absolutePos(new BlockPos(2, 2, 2)).getY() + UnderConfig.ventReach() + 1.5, e.getZ());
        h.assertTrue(BreathingSlateBlock.draftUnder(e) == null, "the draft reaches past ventReach");
        e.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aPlacedVentBreathesWhateverTheBiome(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), ModUnder.BREATHING_SLATE.get().defaultBlockState());
        ItemEntity e = item(h, 2.5, 3.0, 2.5);
        h.assertFalse(h.getLevel().getBiome(h.absolutePos(new BlockPos(2, 1, 2))).is(io.github.rowena151.endoverhaul.under.UnderBiomes.DEEP_SHELF_KEY), "the test floor is deep_shelf");
        h.assertTrue(BreathingSlateBlock.draftUnder(e) != null, "a placed vent gives no draft outside the Deep Breach");
        h.assertTrue(BreathingSlateBlock.works(h.getLevel().getServer().getLevel(net.minecraft.world.level.Level.END)) && !BreathingSlateBlock.works(h.getLevel()), "it breathes in the End and nowhere else");
        e.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void stackedSlateAddsNothing(GameTestHelper h) {
        var vent = ModUnder.BREATHING_SLATE.get().defaultBlockState().setValue(BreathingSlateBlock.NATURAL, true);
        h.setBlock(new BlockPos(2, 1, 2), vent);
        h.setBlock(new BlockPos(2, 2, 2), vent);
        h.setBlock(new BlockPos(2, 3, 2), vent);
        int foot = h.absolutePos(new BlockPos(2, 1, 2)).getY();
        ItemEntity e = item(h, 2.5, 5.0, 2.5);
        e.setPos(e.getX(), foot + 1 + UnderConfig.ventReach() + 1.0, e.getZ());
        h.assertTrue(BreathingSlateBlock.draftUnder(e) == null, "a stack of slate reached further than one vent");
        e.discard();
        h.succeed();
    }

    private static final BlockPos[] VENTS = {new BlockPos(0, 1, 0), new BlockPos(4, 1, 0), new BlockPos(0, 1, 4)};

    /** A small shaft in the middle of the pen with three natural vents round it. */
    private static BreachBreath.Breach breach(GameTestHelper h) {
        BlockPos foot = h.absolutePos(new BlockPos(2, 1, 2));
        float[] rows = new float[12];
        for (int i = 0; i < 4; i++) {
            rows[i * 3] = foot.getX() + 0.5F;
            rows[i * 3 + 1] = foot.getZ() + 0.5F;
            rows[i * 3 + 2] = 1.2F;
        }
        java.util.List<BlockPos> vents = new java.util.ArrayList<>();
        for (BlockPos v : VENTS) {
            h.setBlock(v, ModUnder.BREATHING_SLATE.get().defaultBlockState().setValue(BreathingSlateBlock.NATURAL, true));
            vents.add(h.absolutePos(v));
        }
        return BreachBreath.open(h.getLevel(), new BreachBreath.Breach(new BreachBreath.Shape(foot.getY(), rows, foot.getY() + 3), vents, h.getLevel().getGameTime()));
    }

    @GameTest(template = "empty5", timeoutTicks = 500, batch = "breach_breath")
    public static void stoppingEveryVentMakesTheBreachBlow(GameTestHelper h) {
        var level = h.getLevel();
        var b = breach(h);
        h.setBlock(VENTS[0].above(), Blocks.GLASS);
        h.setBlock(VENTS[1].above(), Blocks.OBSIDIAN);
        h.setBlock(VENTS[2].above(), Blocks.CHEST); // holds things: it stops nothing and is never blown off
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absoluteVec(new Vec3(2.5, 1, 2.5)));
        h.runAfterDelay(60, () -> {
            h.assertTrue(b.phase() == BreachBreath.Phase.STILL, "two of three vents stopped, and it is at " + b.phase());
            h.setBlock(VENTS[2].above(), Blocks.OBSIDIAN);
        });
        h.succeedWhen(() -> {
            h.assertTrue(BreachBreath.Spent.get(level).is(b, level.getGameTime()), "it has not blown: " + b.phase());
            h.assertTrue(b.phase() == BreachBreath.Phase.STILL, "still blowing");
            for (BlockPos v : VENTS) h.assertBlockPresent(Blocks.AIR, v.above());
            var drops = level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(VENTS[0])).inflate(24, 60, 24));
            h.assertTrue(b.thrownOut().size() >= 4, "it threw out only " + b.thrownOut());
            for (ItemStack t : b.thrownOut()) h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(t.getItem())), "nowhere to be found: " + t);
            h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(Items.GLASS)), "the glass stopper is lost");
            h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "it doesn't let the player down softly");
            var done = level.getServer().getAdvancements().get(io.github.rowena151.endoverhaul.EndOverhaul.id("breach_blown"));
            h.assertTrue(p.getAdvancements().getOrStartProgress(done).isDone(), "no advancement");
            var tag = BreachBreath.Spent.get(level).save(new net.minecraft.nbt.CompoundTag(), level.registryAccess());
            h.assertTrue(BreachBreath.Spent.load(tag, level.registryAccess()).is(b, level.getGameTime()), "a restart gives it its breath back");
            drops.forEach(net.minecraft.world.entity.Entity::discard);
            BreachBreath.close(level, b);
            level.getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 500, batch = "breach_breath")
    public static void clearingAVentInTimeLetsTheBreachSigh(GameTestHelper h) {
        var level = h.getLevel();
        var b = breach(h);
        for (BlockPos v : VENTS) h.setBlock(v.above(), Blocks.OBSIDIAN);
        boolean[] cleared = {false};
        h.succeedWhen(() -> {
            if (!cleared[0]) {
                h.assertTrue(b.phase() == BreachBreath.Phase.STRAIN, "not holding its breath: " + b.phase());
                h.setBlock(VENTS[1].above(), Blocks.AIR);
                cleared[0] = true;
            }
            h.assertTrue(b.phase() == BreachBreath.Phase.OUT, "it does not sigh: " + b.phase());
            h.assertFalse(BreachBreath.Spent.get(level).is(b, level.getGameTime()), "a sigh spent it");
            h.assertBlockPresent(Blocks.OBSIDIAN, VENTS[0].above());
            BreachBreath.close(level, b);
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 900, batch = "breach_ride")
    public static void whoRidesABreathLandsSoftly(GameTestHelper h) {
        var level = h.getLevel();
        var b = breach(h);
        var p = h.makeMockServerPlayerInLevel();
        h.succeedWhen(() -> {
            if (b.phase() != BreachBreath.Phase.OUT) p.moveTo(h.absoluteVec(new Vec3(2.5, 2.5, 2.5)));
            h.assertTrue(b.phase() == BreachBreath.Phase.OUT, "no breath yet");
            h.assertTrue(BreachBreath.speed(b.phase(), 1) > 0, "it lifts nobody");
            // a mock player takes no damage: ask what a fall would count for
            var fall = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.living.LivingFallEvent(p, 40, 1));
            h.assertTrue(fall.getDistance() <= io.github.rowena151.endoverhaul.config.GravityConfig.guardFallCap(), "a fall of 40 blocks out of a breath counts for " + fall.getDistance());
            BreachBreath.close(level, b);
            level.getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = "empty5")
    public static void aBreathLiftsOnlyWhatIsInTheAir(GameTestHelper h) {
        var b = breach(h);
        ItemEntity e = item(h, 2.5, 3.0, 2.5);
        BreachBreath.push(e, b.shape(), BreachBreath.Phase.IN, 0.5, 0);
        h.assertTrue(e.getDeltaMovement().y == 0, "drawing breath lifted it");
        BreachBreath.push(e, b.shape(), BreachBreath.Phase.OUT, 0.5, 0);
        h.assertTrue(e.getDeltaMovement().y > 0, "a breath let go did not lift it");
        e.setDeltaMovement(Vec3.ZERO);
        e.setOnGround(true);
        BreachBreath.push(e, b.shape(), BreachBreath.Phase.OUT, 0.5, 0);
        h.assertTrue(e.getDeltaMovement().y == 0, "a breath plucked it off the ground");
        BreachBreath.push(e, b.shape(), BreachBreath.Phase.BLOW, 1.7, 36);
        h.assertTrue(e.getDeltaMovement().y > 0, "a blow left it on the ground");
        e.setOnGround(false);
        e.setDeltaMovement(Vec3.ZERO);
        e.setShiftKeyDown(true);
        BreachBreath.push(e, b.shape(), BreachBreath.Phase.OUT, 0.5, 0);
        h.assertTrue(e.getDeltaMovement().y == 0, "a breath lifted what crouched");
        e.discard();
        BreachBreath.close(h.getLevel(), b);
        h.succeed();
    }
}
