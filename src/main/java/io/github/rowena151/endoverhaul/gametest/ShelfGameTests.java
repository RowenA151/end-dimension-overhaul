package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class ShelfGameTests {
    @GameTest(template = "empty5", timeoutTicks = 120)
    public static void aDriftCrystalLightensWhatIsNearAndLetsGoWhenItIsBroken(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true));
        var z = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        z.setPersistenceRequired();
        z.setNoAi(true);
        double normal = Attributes.GRAVITY.value().getDefaultValue();
        h.runAfterDelay(25, () -> {
            double g = z.getAttributeValue(Attributes.GRAVITY);
            h.assertTrue(Math.abs(g - normal * EndOverhaulConfig.shelfGravity()) < 1e-6, "gravity in the field is " + g);
            z.fallDistance = 30;
        });
        h.runAfterDelay(27, () -> {
            h.assertTrue(z.fallDistance == 0, "a drifting zombie kept its fall distance");
            h.destroyBlock(new BlockPos(2, 1, 2)); // the field goes with its crystal (an entity far off stops ticking in tests)
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(z.getAttributeValue(Attributes.GRAVITY) == normal, "gravity stayed low after the field went, at " + z.blockPosition()
                    + " (field " + DriftFields.fieldAt(h.getLevel(), z.blockPosition()) + ", crystal " + h.absolutePos(new BlockPos(2, 1, 2)) + ")");
            z.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 60)
    public static void aBrokenDriftCrystalLeavesNoField(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true));
        h.assertTrue(DriftFields.fieldAt(h.getLevel(), h.absolutePos(at.above())).isPresent(), "no field over a fresh Drift Crystal");
        h.destroyBlock(at);
        h.assertTrue(DriftFields.fieldAt(h.getLevel(), h.absolutePos(at.above())).isEmpty(), "a broken crystal still made a field");
        h.setBlock(at, ModShelf.DRIFT_CRYSTAL.get()); // placed by hand: a lamp, no field
        h.assertTrue(DriftFields.fieldAt(h.getLevel(), h.absolutePos(at.above())).isEmpty(), "a placed (not grown) crystal made a field");
        h.succeed();
    }
}
