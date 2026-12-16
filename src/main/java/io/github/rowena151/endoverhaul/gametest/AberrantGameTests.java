package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.aberrant.Aberrant;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModAberrant;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class AberrantGameTests {
    private static final BlockPos HEART = new BlockPos(2, 1, 2);

    @GameTest(template = "empty5", batch = "aberrant")
    public static void aConvertedFirstIsAnAberrantAndItsVillageIsLess(GameTestHelper h) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) h.setBlock(HEART.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(HEART, ModFirst.WELL_HEART.get());
        WellHeartBlockEntity heart = (WellHeartBlockEntity) h.getBlockEntity(HEART);
        heart.settle(h.getLevel());
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        heart.count(h.getLevel());
        var firsts = heart.first(h.getLevel());
        h.assertFalse(firsts.isEmpty(), "the test village has no First");
        int before = heart.population();
        TheFirst f = firsts.get(0);
        Aberrant a = Aberrant.convert(h.getLevel(), f);
        h.assertTrue(a != null && a.isAlive() && f.isRemoved(), "the First did not become an Aberrant");
        h.assertTrue(heart.population() == before - 1, "the village did not lose a member: " + before + " -> " + heart.population());
        h.assertFalse(heart.members().contains(f.getUUID()), "the converted First is still a member");
        h.assertTrue(a.isPersistenceRequired(), "an Aberrant would despawn");
        // The next census doesn't replace it: the village is less.
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        heart.count(h.getLevel());
        h.assertTrue(heart.population() == before - 1 && heart.members().size() == before - 1, "the census replaced the converted First");
        for (var id : heart.members()) if (h.getLevel().getEntity(id) != null) h.getLevel().getEntity(id).discard();
        h.getLevel().getEntitiesOfClass(io.github.rowena151.endoverhaul.brewer.EndBrewer.class, new net.minecraft.world.phys.AABB(h.absolutePos(HEART)).inflate(24)).forEach(b -> b.discard());
        a.discard();
        h.succeed();
    }

    // Its own batch: a First here would also see the other tests' Aberrants.
    @GameTest(template = "empty5", batch = "aberrant_hunt", timeoutTicks = 900)
    public static void theFirstMournThenHuntAnAberrant(GameTestHelper h) {
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 1));
        f.setPersistenceRequired();
        Aberrant a = h.spawn(ModAberrant.ABERRANT.get(), new BlockPos(3, 1, 3));
        a.setPersistenceRequired();
        TheFirst kin = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 3));
        kin.setPersistenceRequired();
        boolean[] mourned = {false};
        h.onEachTick(() -> {
            if (f.mourning()) mourned[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue(mourned[0], "the First never stood in silence");
            h.assertTrue(a.isDeadOrDying() || a.isRemoved(), "two First did not bring down a fighting Aberrant");
            f.discard();
            kin.discard();
        });
    }

    @GameTest(template = "empty5", batch = "aberrant")
    public static void theFirstLeaveOrdinaryEndermenAlone(GameTestHelper h) {
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 1));
        f.setPersistenceRequired();
        EnderMan e = h.spawn(EntityType.ENDERMAN, new BlockPos(3, 1, 3));
        e.setPersistenceRequired();
        e.setNoAi(true);
        h.runAfterDelay(60, () -> {
            h.assertTrue(f.getTarget() == null && e.getHealth() == e.getMaxHealth(), "the First attacked an ordinary Enderman");
            f.discard();
            e.discard();
            h.succeed();
        });
    }
}
