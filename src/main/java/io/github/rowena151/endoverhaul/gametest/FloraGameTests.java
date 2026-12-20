package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.bloom.BreathbloomBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.structure.RiftShrine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T8: the Breathbloom's XP orb and the Rift Gate shrine. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FloraGameTests {
    private static int orbsNear(GameTestHelper h, Vec3 at) {
        int xp = 0;
        for (ExperienceOrb o : h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(at, at).inflate(0.6))) xp += o.getValue();
        return xp;
    }

    @GameTest(template = "empty5", batch = "flora_xp")
    public static void anOpenBloomDropsXpBelowItsSoil(GameTestHelper h) {
        BlockPos soil = new BlockPos(2, 2, 2), bloom = soil.above();
        h.setBlock(soil, ModBloom.BREATH_MOSS.get());
        h.setBlock(soil.below(), Blocks.AIR);
        h.setBlock(bloom, ModBloom.BREATHBLOOM.get().defaultBlockState().setValue(BreathbloomBlock.OPEN, true));
        Vec3 under = BreathbloomBlock.condense(h.getLevel(), h.absolutePos(bloom));
        h.assertTrue(under.y < h.absolutePos(soil).getY(), "the orb did not drop under the soil: " + under);
        h.assertTrue(orbsNear(h, under) == EndOverhaulConfig.bloomXpAmount(), "no orb of the configured size under the bed");
        // With the space under the soil closed, it drops at the bloom's foot instead.
        h.setBlock(soil.below(), Blocks.STONE);
        Vec3 foot = BreathbloomBlock.condense(h.getLevel(), h.absolutePos(bloom));
        h.assertTrue(foot.y >= h.absolutePos(bloom).getY(), "the orb went into solid ground: " + foot);
        h.assertTrue(orbsNear(h, foot) > 0, "no orb at the bloom's foot");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "flora_xp_store")
    public static void aBloomHoldsItsXpUntilRedstoneLetsItGo(GameTestHelper h) {
        BlockPos soil = new BlockPos(2, 2, 2), bloom = soil.above();
        h.setBlock(soil.below(), Blocks.STONE);
        h.setBlock(soil, ModBloom.BREATH_MOSS.get());
        h.setBlock(bloom, ModBloom.BREATHBLOOM.get().defaultBlockState().setValue(BreathbloomBlock.OPEN, true));
        BlockPos abs = h.absolutePos(bloom);
        Vec3 foot = Vec3.atBottomCenterOf(abs);
        for (int i = 0; i < 3; i++) BreathbloomBlock.store(h.getLevel(), abs);
        h.assertTrue(h.getBlockState(bloom).getValue(BreathbloomBlock.STORED) == 3, "the bloom did not hold three orbs' worth");
        h.assertTrue(orbsNear(h, foot) == 0, "the bloom dropped XP while holding it");
        // It never holds more than its cap.
        for (int i = 0; i < 40; i++) BreathbloomBlock.store(h.getLevel(), abs);
        h.assertTrue(h.getBlockState(bloom).getValue(BreathbloomBlock.STORED) == Math.min(BreathbloomBlock.MAX_STORED, EndOverhaulConfig.bloomXpStoreMax()), "the bloom held past its cap");
        // A redstone block beside it lets it all go as one orb at its foot.
        h.setBlock(bloom.east(), Blocks.REDSTONE_BLOCK);
        h.assertTrue(h.getBlockState(bloom).getValue(BreathbloomBlock.STORED) == 0, "redstone did not empty the bloom");
        int want = Math.min(BreathbloomBlock.MAX_STORED, EndOverhaulConfig.bloomXpStoreMax()) * EndOverhaulConfig.bloomXpAmount();
        h.assertTrue(orbsNear(h, foot) == want, "redstone let go " + orbsNear(h, foot) + " XP, wanted " + want);
        h.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(template = "empty5", batch = "flora_xp_player")
    public static void aPlayerCloseByMakesABloomLetGo(GameTestHelper h) {
        BlockPos soil = new BlockPos(2, 2, 2), bloom = soil.above();
        h.setBlock(soil, ModBloom.BREATH_MOSS.get());
        h.setBlock(bloom, ModBloom.BREATHBLOOM.get().defaultBlockState().setValue(BreathbloomBlock.OPEN, true));
        BlockPos abs = h.absolutePos(bloom);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(abs.getX() + 40.5, abs.getY(), abs.getZ() + 0.5);
        h.assertFalse(BreathbloomBlock.shouldRelease(h.getLevel(), abs), "a far player made the bloom let go");
        p.moveTo(abs.getX() + 2.5, abs.getY(), abs.getZ() + 0.5);
        h.assertTrue(BreathbloomBlock.shouldRelease(h.getLevel(), abs), "a player two blocks off did not make the bloom let go");
        // (Mock players always report isSpectator() false, so the spectator rule isn't testable here.)
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "flora_shrine")
    public static void theRiftShrineLeavesTheGateFloating(GameTestHelper h) {
        RiftShrine.build((x, y, z, s) -> h.setBlock(new BlockPos(x, y, z), s), 2, 0, 2, 8L); // the ring form, which fits empty5
        BlockPos gate = new BlockPos(2, RiftShrine.GATE_DY, 2);
        h.assertTrue(h.getBlockState(gate.below()).isAir(), "no air under the floating gate");
        h.assertTrue(h.getBlockState(gate).isAir(), "the shrine filled the gate's own spot");
        h.assertTrue(h.getBlockState(new BlockPos(2, 0, 2)).is(ModGround.VOID_SLATE_TILES.get()), "no Void Slate under the centre");
        h.assertTrue(h.getBlockState(new BlockPos(0, 3, 0)).is(Blocks.END_ROD), "no End Rod on a corner pillar");
        for (int dy = RiftShrine.GATE_DY + 1; dy <= RiftShrine.GATE_DY + 3; dy++)
            h.assertTrue(h.getBlockState(new BlockPos(2, dy, 2)).isAir(), "the chain column's space is blocked at " + dy);
        h.succeed();
    }

    /**
     * The Eyrie's shrine, in both forms (the grand arch and the light post), keeps the half floating with its chain
     * column open under the keystone, and keeps every block on its footprint (inside the 5x5 plinth) so a full ring of
     * halves fits round the Eyrie and the Spire knows what to leave open.
     */
    @GameTest(template = "empty5", batch = "flora_shrine")
    public static void theEyrieShrineHangsTheGateUnderItsKeystone(GameTestHelper h) {
        for (boolean grand : new boolean[] {true, false})
            for (long salt = 0; salt < 8; salt++) {
                java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> put = new java.util.HashMap<>();
                net.minecraft.core.Direction out = net.minecraft.core.Direction.Plane.HORIZONTAL.stream().toList().get((int) (salt % 4));
                io.github.rowena151.endoverhaul.structure.EyrieShrine.build((x, y, z, st) -> put.put(new BlockPos(x, y, z), st), 0, 0, 0, out, salt, grand);
                String form = (grand ? "grand" : "light") + " salt " + salt;
                int gy = io.github.rowena151.endoverhaul.structure.EyrieShrine.GATE_DY, roof = io.github.rowena151.endoverhaul.structure.EyrieShrine.ROOF;
                for (int dy = gy - 1; dy < roof; dy++) {
                    var st = put.get(new BlockPos(0, dy, 0));
                    h.assertTrue(st == null || st.isAir(), form + ": the gate's column holds " + st + " at " + dy);
                }
                var key = put.get(new BlockPos(0, roof, 0));
                h.assertTrue(key != null && key.isSolid() && !key.is(Blocks.CRYING_OBSIDIAN), form + ": no void slate keystone over the gate: " + key);
                h.assertTrue(put.values().stream().noneMatch(st -> st.is(Blocks.CRYING_OBSIDIAN)), form + ": crying obsidian at a chained half's shrine");
                for (var e : put.entrySet())
                    h.assertTrue(e.getValue().isAir() || io.github.rowena151.endoverhaul.structure.EyrieShrine.footprint(e.getKey().getX(), e.getKey().getZ(), out, grand)
                            && e.getKey().getY() >= 0 && e.getKey().getY() <= io.github.rowena151.endoverhaul.structure.EyrieShrine.CLEAR,
                            form + ": a block off the shrine's footprint at " + e.getKey());
            }
        h.succeed();
    }

    /** Every form keeps inside the 5x5 and the cleared height (what the Eyrie Spire leaves round a half), and keeps the gate's spot, the air under it and its chain column free. */
    @GameTest(template = "empty", batch = "flora_shrine")
    public static void everyRiftShrineFormKeepsItsRoom(GameTestHelper h) {
        java.util.Set<Integer> forms = new java.util.HashSet<>();
        for (long salt = -16; salt < 48; salt++) {
            java.util.Map<BlockPos, BlockState> placed = new java.util.HashMap<>();
            long sl = salt;
            RiftShrine.build((x, y, z, s) -> {
                if (Math.abs(x) > RiftShrine.R || Math.abs(z) > RiftShrine.R || y < 0 || y > RiftShrine.CLEAR)
                    throw new GameTestAssertException("salt " + sl + " set a block outside the shrine's room at " + x + "," + y + "," + z);
                placed.put(new BlockPos(x, y, z), s);
            }, 0, 0, 0, salt);
            forms.add(RiftShrine.form(salt));
            h.assertTrue(placed.get(BlockPos.ZERO).is(ModGround.VOID_SLATE_TILES.get()), "salt " + salt + ": no tiles under the gate");
            for (int dy = 1; dy <= RiftShrine.GATE_DY + io.github.rowena151.endoverhaul.rift.RiftGates.CHAIN_COLUMN; dy++)
                h.assertTrue(placed.get(new BlockPos(0, dy, 0)).isAir(), "salt " + salt + ": the gate's column is blocked at " + dy);
        }
        h.assertTrue(forms.size() == RiftShrine.FORMS, "not every shrine form comes up: " + forms);
        h.succeed();
    }
}
