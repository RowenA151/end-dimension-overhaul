package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.StrandedEntities;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.mixin.ServerLevelEntitiesAccessor;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** {@code entity/StrandedEntities}: a wild creature whose land has unloaded leaves memory, but no sooner than the second look; what is saved or in loaded land is left alone. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class StrandedGameTests {
    @GameTest(template = "empty5")
    public static void wildCreaturesLeaveMemoryWithTheirLand(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var all = ((ServerLevelEntitiesAccessor) level).endoverhaul$entityManager();
        BlockPos here = h.absolutePos(new BlockPos(2, 2, 2)), far = here.offset(40_000, 5, 40_000);
        Wyrm wild = ModWyrms.WYRM.get().create(level), named = ModWyrms.WYRM.get().create(level), near = ModWyrms.WYRM.get().create(level);
        for (Wyrm w : List.of(wild, named, near)) {
            w.setNoAi(true);
            w.moveTo(w == near ? here : far, 0, 0);
        }
        named.setCustomName(Component.literal("Kept"));
        for (Wyrm w : List.of(wild, named, near)) all.addNewEntity(w); // far off nobody is there: the state a chunk's creatures are in once it unloads
        h.assertTrue(!wild.shouldBeSaved() && named.shouldBeSaved(), "a wild Wyrm is saved now, or a named one isn't: this test needs another creature");
        var first = StrandedEntities.sweep(level, Set.of());
        h.assertTrue(all.isLoaded(wild.getUUID()), "it went at the first look: its land may only have been on its way in");
        Wyrm late = ModWyrms.WYRM.get().create(level), mount = ModWyrms.WYRM.get().create(level);
        for (Wyrm w : List.of(late, mount)) {
            w.setNoAi(true);
            w.moveTo(far, 0, 0);
            all.addNewEntity(w);
        }
        var rider = h.makeMockPlayer(GameType.SURVIVAL);
        rider.moveTo(far, 0, 0);
        mount.setPersistenceRequired();
        h.assertTrue(rider.startRiding(mount, true) && !mount.shouldBeSaved(), "a ridden Wyrm is saved with its chunk now: this test needs another mount");
        var second = StrandedEntities.sweep(level, first);
        h.assertTrue(all.isLoaded(late.getUUID()), "one that came between two looks went at its first, for being where another was");
        h.assertFalse(all.isLoaded(wild.getUUID()), "a wild Wyrm is still in memory though its land is gone");
        h.assertTrue(all.isLoaded(named.getUUID()), "a named Wyrm was let go without being saved");
        h.assertTrue(all.isLoaded(near.getUUID()) && !near.isRemoved(), "a wild Wyrm in loaded land was let go");
        StrandedEntities.sweep(level, second);
        h.assertFalse(all.isLoaded(late.getUUID()), "the late one is still in memory");
        h.assertTrue(all.isLoaded(mount.getUUID()) && rider.getVehicle() == mount, "a mount was let go under its rider");
        rider.stopRiding();
        mount.discard();
        named.discard();
        near.discard();
        h.succeed();
    }
}
