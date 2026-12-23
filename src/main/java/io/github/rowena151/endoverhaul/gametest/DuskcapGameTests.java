package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import io.github.rowena151.endoverhaul.patchbiome.ElderDuskcap;
import io.github.rowena151.endoverhaul.patchbiome.SporePuffBlock;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Duskcap Forest rework (change plan Dec 20): the Elder Duskcap, caps that bounce, and the Spore Puff. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DuskcapGameTests {
    private DuskcapGameTests() {}

    /** An Elder Duskcap: a 3x3 stem 26-30 tall, a cap about 21 wide, bracket caps below it, an urn with loot and an End Rod on top. */
    @GameTest(template = "empty5", timeoutTicks = 40)
    public static void anElderDuskcapHasBracketsAndAnUrn(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos foot = h.absolutePos(new BlockPos(2, 40, 2));
        level.setBlock(foot.below(), Blocks.END_STONE.defaultBlockState(), 3);
        try {
            BlockPos pot = ElderDuskcap.grow(level, RandomSource.create(11), foot);
            h.assertTrue(pot != null, "no urn on the Elder");
            h.assertTrue(level.getBlockEntity(pot) instanceof DecoratedPotBlockEntity p && p.getLootTable() != null, "the urn holds no loot table");
            int height = 0;
            while (level.getBlockState(foot.above(height)).is(ModPatchBiomes.DUSKCAP_STEM.get())) height++;
            h.assertTrue(level.getBlockState(foot.above(height)).is(ModPatchBiomes.DUSKCAP.get()), "the stem does not reach the cap");
            h.assertTrue(height >= 26 && height <= 34, "the stem is " + height + " high, not 26-30 and up into its cap");
            for (Direction d : Direction.Plane.HORIZONTAL)
                h.assertTrue(level.getBlockState(foot.above(10).relative(d)).is(ModPatchBiomes.DUSKCAP_STEM.get()), "the stem is not 3x3");
            int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, low = 0;
            boolean rod = false;
            for (BlockPos q : BlockPos.betweenClosed(foot.offset(-13, 0, -13), foot.offset(13, height + 8, 13))) {
                var s = level.getBlockState(q);
                if (s.is(Blocks.END_ROD)) rod = true;
                if (!s.is(ModPatchBiomes.DUSKCAP.get())) continue;
                if (q.getY() < foot.getY() + 24) low++; // the stem runs on up into the cap
                else {
                    minX = Math.min(minX, q.getX());
                    maxX = Math.max(maxX, q.getX());
                }
            }
            h.assertTrue(maxX - minX + 1 >= 19, "the cap is only " + (maxX - minX + 1) + " wide");
            h.assertTrue(low >= 12, "only " + low + " bracket cap blocks under the cap");
            h.assertTrue(rod, "no End Rod on the crown");
            // Life catch-up switches the whole cap at once (LifeRules.settleCap): time it on the biggest cap there is.
            java.util.List<BlockPos> caps = new java.util.ArrayList<>();
            for (BlockPos q : BlockPos.betweenClosed(foot.offset(-13, 0, -13), foot.offset(13, height + 8, 13)))
                if (level.getBlockState(q).is(ModPatchBiomes.DUSKCAP.get())) caps.add(q.immutable());
            for (BlockPos q : caps) level.setBlock(q, level.getBlockState(q).setValue(DuskcapBlock.LIT, true), 2);
            long t0 = System.nanoTime();
            var cluster = io.github.rowena151.endoverhaul.patchbiome.DuskcapGlow.settle(level, caps.get(caps.size() - 1));
            int size = cluster.size();
            long flip = System.nanoTime() - t0;
            t0 = System.nanoTime();
            io.github.rowena151.endoverhaul.patchbiome.DuskcapGlow.settle(level, caps.get(caps.size() - 1));
            long flood = System.nanoTime() - t0;
            EndOverhaul.LOGGER.info("Elder cap switch: {} of {} cap blocks in one cap, switched in {} us, looked over (no change) in {} us", size, caps.size(), flip / 1000, flood / 1000);
            for (BlockPos q : cluster) h.assertFalse(level.getBlockState(q).getValue(DuskcapBlock.LIT), "a cap block stayed lit with no life (the cap did not switch whole)");
        } finally {
            for (BlockPos q : BlockPos.betweenClosed(foot.offset(-13, -1, -13), foot.offset(13, 42, 13))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }

    /** A lit cap takes the whole fall and bounces high; a dim cap (a dead forest) takes part of it and bounces lower. */
    @GameTest(template = "empty5")
    public static void litCapsBounceHighAndDimCapsLower(GameTestHelper h) {
        var level = h.getLevel();
        var lit = ModPatchBiomes.DUSKCAP.get().defaultBlockState().setValue(DuskcapBlock.LIT, true);
        var dim = lit.setValue(DuskcapBlock.LIT, false);
        BlockPos rel = new BlockPos(2, 1, 2), at = h.absolutePos(rel);
        float litHurt = hurtBy(h, lit, at), dimHurt = hurtBy(h, dim, at), stoneHurt = hurtBy(h, Blocks.STONE.defaultBlockState(), at);
        h.assertTrue(litHurt == 0, "a lit cap let the fall hurt");
        h.assertTrue(dimHurt > 0 && dimHurt < stoneHurt, "a dim cap let " + dimHurt + " through, stone " + stoneHurt);
        double litUp = thrownBy(h, lit, rel), dimUp = thrownBy(h, dim, rel);
        h.assertTrue(dimUp > 0.2, "a dim cap does not bounce: " + dimUp);
        h.assertTrue(litUp > dimUp + 0.1, "a lit cap (" + litUp + ") bounces no higher than a dim one (" + dimUp + ")");
        h.assertTrue(level.getBlockState(at).is(ModPatchBiomes.DUSKCAP.get()), "the cap is gone");
        h.succeed();
    }

    /** Gliding onto a cap throws you up with your wings still open and your way kept; onto stone, or crouching, you land. Flying into a cap's side does not hurt. */
    @GameTest(template = "empty5")
    public static void aGliderBouncesOffACapStillGliding(GameTestHelper h) {
        var lit = ModPatchBiomes.DUSKCAP.get().defaultBlockState().setValue(DuskcapBlock.LIT, true);
        BlockPos rel = new BlockPos(2, 1, 2);
        var off = glide(h, lit, rel, false);
        h.assertTrue(off.getDeltaMovement().y > 0.3, "a shallow glide was not thrown up: " + off.getDeltaMovement());
        h.assertTrue(off.getDeltaMovement().x > 0.25, "the glider lost its way: " + off.getDeltaMovement());
        h.assertTrue(off.isFallFlying() && !off.onGround(), "the bounce counts as a landing");
        var dim = glide(h, lit.setValue(DuskcapBlock.LIT, false), rel, false);
        h.assertTrue(dim.getDeltaMovement().y > 0.1 && dim.getDeltaMovement().y < off.getDeltaMovement().y, "a dim cap throws a glider by " + dim.getDeltaMovement().y);
        h.assertTrue(glide(h, lit, rel, true).onGround(), "a crouching glider did not land");
        float full = off.getHealth();
        off.setPos(Vec3.atBottomCenterOf(h.absolutePos(rel.west())).subtract(0, -0.2, 0)); // beside the cap, as after flying into it
        off.hurt(h.getLevel().damageSources().flyIntoWall(), 4);
        h.assertTrue(off.getHealth() == full, "flying into a cap hurt");
        // Along a wall of cap at about ten degrees: turned off it, and on the way it was going.
        Vec3 graze = io.github.rowena151.endoverhaul.patchbiome.CapGlide.turned(new Vec3(0.17, -0.1, 0.98), new Vec3(0, -0.1, 0.98), DuskcapBlock.bounce(lit), true);
        h.assertTrue(graze.x < 0 && graze.z > 0.9 && graze.y > 0.3, "a glider grazing a wall of cap left it with " + graze);
        Vec3 step = io.github.rowena151.endoverhaul.patchbiome.CapGlide.turned(new Vec3(0.9, -0.1, 0), new Vec3(0, -0.1, 0), DuskcapBlock.bounce(lit), false);
        h.assertTrue(step.x > 0.8, "a glider did not skip over a cap's low step: " + step);
        var stone = glide(h, Blocks.STONE.defaultBlockState(), rel, false);
        h.assertTrue(stone.onGround() && stone.getDeltaMovement().y <= 0, "stone bounced a glider");
        h.succeed();
    }

    /** A player gliding shallowly along x, just after it comes down on {@code s}. */
    private static net.minecraft.world.entity.player.Player glide(GameTestHelper h, net.minecraft.world.level.block.state.BlockState s, BlockPos rel, boolean crouch) {
        h.setBlock(rel, s);
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(rel.above()));
        p.setPos(at.x - 0.2, at.y + 0.05, at.z);
        p.setShiftKeyDown(crouch);
        p.startFallFlying();
        p.setDeltaMovement(0.3, -0.15, 0);
        p.move(net.minecraft.world.entity.MoverType.SELF, p.getDeltaMovement());
        return p;
    }

    /** The health a cow loses to an eight-block fall onto {@code s}. */
    private static float hurtBy(GameTestHelper h, net.minecraft.world.level.block.state.BlockState s, BlockPos at) {
        var cow = h.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        float full = cow.getHealth();
        s.getBlock().fallOn(h.getLevel(), s, at, cow, 8F);
        float hurt = full - cow.getHealth();
        cow.discard();
        return hurt;
    }

    /** The upward speed a cow has just after it comes down on {@code s} at 0.9 blocks a tick. */
    private static double thrownBy(GameTestHelper h, net.minecraft.world.level.block.state.BlockState s, BlockPos rel) {
        h.setBlock(rel, s);
        var cow = h.spawn(EntityType.COW, rel.above());
        cow.setNoAi(true);
        cow.setPos(cow.getX(), h.absolutePos(rel).getY() + 1.3, cow.getZ());
        cow.setDeltaMovement(0, -0.9, 0);
        cow.move(net.minecraft.world.entity.MoverType.SELF, cow.getDeltaMovement());
        double up = cow.getDeltaMovement().y;
        cow.discard();
        return up;
    }

    /** A Spore Puff bursts to give Levitation then Slow Falling; spent, it regrows only on gel away from life; it drops nothing without Silk Touch. */
    @GameTest(template = "empty5")
    public static void aSporePuffLiftsAndRegrowsOnGel(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos rel = new BlockPos(2, 2, 2);
        h.setBlock(rel.below(), Blocks.MYCELIUM);
        h.setBlock(rel, ModPatchBiomes.SPORE_PUFF.get());
        BlockPos at = h.absolutePos(rel);
        var cow = h.spawn(EntityType.COW, rel);
        SporePuffBlock.burst(level, at, level.getBlockState(at));
        h.assertTrue(cow.hasEffect(MobEffects.LEVITATION), "the burst gave no Levitation");
        h.assertTrue(cow.hasEffect(MobEffects.SLOW_FALLING), "the burst gave no Slow Falling");
        h.assertFalse(level.getBlockState(at).getValue(SporePuffBlock.CHARGED), "a burst puff is still charged");
        h.assertFalse(SporePuffBlock.alive(level, at), "the Overworld counts as alive");
        level.getBlockState(at).tick(level, at, level.random);
        h.assertFalse(level.getBlockState(at).getValue(SporePuffBlock.CHARGED), "a puff regrew with no life and no gel");
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack gel = new ItemStack(ModMaterials.BREATH_GEL.get(), 2);
        level.getBlockState(at).useItemOn(gel, level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        h.assertTrue(gel.getCount() == 1, "the gel was not used");
        h.assertTrue(level.getBlockState(at).getValue(SporePuffBlock.GEL) == 8, "the gel gave " + level.getBlockState(at).getValue(SporePuffBlock.GEL) + " charges");
        level.getBlockState(at).tick(level, at, level.random);
        h.assertTrue(level.getBlockState(at).getValue(SporePuffBlock.CHARGED), "a gelled puff did not regrow");
        h.assertTrue(level.getBlockState(at).getValue(SporePuffBlock.GEL) == 7, "the regrowth took no charge");
        h.assertTrue(Block.getDrops(level.getBlockState(at), level, at, null).isEmpty(), "a puff dropped itself without Silk Touch");
        h.succeed();
    }
}
