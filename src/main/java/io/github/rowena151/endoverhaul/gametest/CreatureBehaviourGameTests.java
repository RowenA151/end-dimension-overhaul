package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.GrazerOrbs;
import io.github.rowena151.endoverhaul.entity.GrazerVariants;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T10: Breath Grazer and Wyrm behaviour rules (breeding item, colours, orb hitboxes, the Wyrm's warning and rest). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class CreatureBehaviourGameTests {
    private static BreathGrazer grazer(GameTestHelper h) {
        BreathGrazer g = h.spawn(ModGrazers.BREATH_GRAZER.get(), new BlockPos(2, 2, 2));
        g.setNoAi(true);
        return g;
    }

    private static Wyrm wyrm(GameTestHelper h, double y) {
        Wyrm w = ModWyrms.WYRM.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, y, 2.5));
        w.moveTo(at.x, at.y, at.z, 0, 0);
        w.setPersistenceRequired();
        h.getLevel().addFreshEntity(w);
        return w;
    }

    @GameTest(template = "empty5", batch = "t10_grazer_breed")
    public static void aBreathbloomBreedsAGrazerOpenOrNot(GameTestHelper h) {
        BreathGrazer g = grazer(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBloom.BREATHBLOOM_ITEM.get(), 2));
        p.interactOn(g, InteractionHand.MAIN_HAND);
        h.assertTrue(g.isInLove(), "a Breathbloom did not put the Grazer in love");
        h.assertTrue(p.getMainHandItem().getCount() == 1, "the Breathbloom was not eaten");
        g.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "t10_grazer_variant")
    public static void aGrazersColourIsSavedAndPassedToItsCalf(GameTestHelper h) {
        BreathGrazer a = grazer(h), b = grazer(h);
        a.setVariant(GrazerVariants.ROSE_GOLD);
        b.setVariant(GrazerVariants.LAVENDER);
        CompoundTag tag = new CompoundTag();
        a.saveWithoutId(tag);
        BreathGrazer copy = ModGrazers.BREATH_GRAZER.get().create(h.getLevel());
        copy.load(tag);
        h.assertTrue(copy.variant() == GrazerVariants.ROSE_GOLD, "the colour was not saved: " + copy.variant());
        for (int i = 0; i < 8; i++) {
            BreathGrazer calf = (BreathGrazer) a.getBreedOffspring(h.getLevel(), b);
            h.assertTrue(calf != null && (calf.variant() == GrazerVariants.ROSE_GOLD || calf.variant() == GrazerVariants.LAVENDER),
                    "a calf took neither parent's colour");
        }
        // The roll follows the config shares: the superflat test world is neither the Roost nor the First Margin.
        h.assertTrue(BreathGrazer.placeAt(h.getLevel(), h.absolutePos(BlockPos.ZERO)) == GrazerVariants.Place.GROVE, "the test world rolled as a special place");
        h.assertTrue(BreathGrazer.rollVariant(GrazerVariants.Place.GROVE, 0.99) == GrazerVariants.VIOLET
                && BreathGrazer.rollVariant(GrazerVariants.Place.GROVE, 0.0) == GrazerVariants.ROSE_GOLD
                && BreathGrazer.rollVariant(GrazerVariants.Place.MARGIN, 0.5) == GrazerVariants.LAVENDER, "the roll ignores the shares");
        a.discard();
        b.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "t10_grazer_orb_part")
    public static void eachOrbHasItsOwnHitbox(GameTestHelper h) {
        BreathGrazer g = grazer(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        h.assertTrue(g.isMultipartEntity() && g.getParts().length == GrazerOrbs.COUNT, "the Grazer has no orb parts");
        g.tick();
        for (int i = 0; i < GrazerOrbs.COUNT; i++) {
            Vec3 at = g.orbPosition(i), part = g.getParts()[i].getBoundingBox().getCenter();
            h.assertTrue(at.distanceTo(part) < 0.05, "orb " + i + "'s hitbox is " + at.distanceTo(part) + " from the orb");
            h.assertTrue(g.getParts()[i].isPickable(), "a whole orb can't be hit");
        }
        float health = g.getHealth();
        h.assertTrue(g.getParts()[GrazerOrbs.TOP].hurt(h.getLevel().damageSources().playerAttack(p), 5.0F), "the hit on the top orb did not land");
        h.assertTrue(g.orbStage(GrazerOrbs.TOP) == 0 && g.orbStage(GrazerOrbs.LEFT) == GrazerOrbs.FULL && g.orbStage(GrazerOrbs.RIGHT) == GrazerOrbs.FULL,
                "hitting the top orb popped another");
        h.assertTrue(g.getHealth() == health, "popping an orb hurt the Grazer");
        h.assertFalse(g.getParts()[GrazerOrbs.TOP].isPickable(), "a popped orb's stump can still be hit");
        g.discard();
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8)).forEach(ItemEntity::discard);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "t10_wyrm_anger", timeoutTicks = 120)
    public static void aStruckWyrmWarnsForASecondBeforeItFightsBack(GameTestHelper h) {
        Wyrm w = wyrm(h, 2.0);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(w.getX() + 1.5, w.getY(), w.getZ(), 90, 0);
        h.assertTrue(w.state() == Wyrm.STATE_CALM, "a fresh Wyrm is not calm");
        w.hurt(h.getLevel().damageSources().playerAttack(p), 1.0F);
        h.assertTrue(w.state() == Wyrm.STATE_WARNING && w.getTarget() == null, "a struck Wyrm went straight for the player");
        float health = p.getHealth();
        int warn = EndOverhaulConfig.wyrmAngerTicks();
        h.runAfterDelay(Math.max(1, warn - 3), () -> {
            h.assertTrue(w.state() == Wyrm.STATE_WARNING, "the warning ended early");
            h.assertTrue(p.getHealth() == health, "the Wyrm bit during its warning");
        });
        h.runAfterDelay(warn + 3, () -> {
            h.assertTrue(w.state() == Wyrm.STATE_ANGRY && w.getTarget() == p, "after its warning the Wyrm did not turn on the player");
            w.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "t10_wyrm_rest")
    public static void aWyrmCurlsUpInAHollowAndWakesWhenStruck(GameTestHelper h) {
        // A floor with a one-block hollow walled on three sides at (2, 1, 2).
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) if (!(x == 2 && z <= 2)) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        h.setBlock(new BlockPos(2, 1, 0), Blocks.STONE);
        h.setBlock(new BlockPos(2, 1, 1), Blocks.STONE);
        // The test's barrier ceiling would read as the ground.
        for (int x = -1; x < 6; x++) for (int z = -1; z < 6; z++) for (int y = 4; y < 7; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        Wyrm w = wyrm(h, 3.0);
        BlockPos nook = w.findNook(h.getLevel());
        h.assertTrue(h.absolutePos(new BlockPos(2, 1, 2)).equals(nook), "the hollow was not found: " + nook);
        w.curlUp(nook, 200);
        h.assertTrue(w.isCurled() && w.getBbWidth() < 1.0F, "a curled Wyrm does not fit its nook");
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        w.hurt(h.getLevel().damageSources().playerAttack(p), 1.0F);
        h.assertFalse(w.isCurled(), "a struck Wyrm stayed curled up");
        h.assertTrue(w.state() == Wyrm.STATE_WARNING, "a Wyrm struck in its nook gave no warning");
        w.discard();
        h.succeed();
    }
}
