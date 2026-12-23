package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.PartBoxes;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** {@code entity/PartBoxes}: a search of a box finds just the body parts that touch it, wherever they have moved, and none that are gone. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class PartBoxesGameTests {
    @GameTest(template = "empty5")
    public static void bodyPartsAreFoundWhereTheyAre(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Entity[] bodies = new Entity[4];
        String[] kinds = {"lith", "breath_grazer", "young_dragon", "lith"};
        for (int i = 0; i < bodies.length; i++) {
            bodies[i] = BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(kinds[i])).create(level);
            bodies[i].setPos(h.absoluteVec(new Vec3(1 + i, 2, 2)));
            level.addFreshEntity(bodies[i]);
        }
        long before = PartBoxes.searches;
        level.getEntities((Entity) null, bodies[0].getBoundingBox());
        level.getEntities(EntityTypeTest.forClass(Entity.class), bodies[0].getBoundingBox(), e -> true);
        h.assertTrue(PartBoxes.searches == before + 2, "the level's searches do not go through PartBoxes");
        h.assertTrue(PartBoxes.near(level.getPartEntities(), new AABB(0, 5000, 0, 1, 5001, 1)).isEmpty(), "a part was found where none is");
        RandomSource r = RandomSource.create(7);
        int found = 0;
        for (int round = 0; round < 6; round++) {
            for (Entity e : bodies) {
                e.setPos(h.absoluteVec(new Vec3(r.nextDouble() * 5, 1 + r.nextDouble() * 3, r.nextDouble() * 5)));
                if (e.isMultipartEntity()) for (PartEntity<?> p : e.getParts()) p.setPos(e.position().add(r.nextDouble() * 6 - 3, r.nextDouble(), r.nextDouble() * 6 - 3));
            }
            for (int i = 0; i < 60; i++) found += compare(h, level, r);
        }
        h.assertTrue(found > 100, "only " + found + " parts were ever found");
        // one goes, and its parts with it; the others stay findable
        PartEntity<?>[] gone = bodies[0].getParts();
        bodies[0].discard();
        for (PartEntity<?> p : gone) h.assertFalse(level.getPartEntities().contains(p), "a part outlived its body");
        for (int i = 0; i < 60; i++) compare(h, level, r);
        for (Entity e : bodies) e.discard();
        h.succeed();
    }

    /** Both of the level's searches of a box against going through every part; how many parts there were. */
    private static int compare(GameTestHelper h, ServerLevel level, RandomSource r) {
        Vec3 at = h.absoluteVec(new Vec3(r.nextDouble() * 9 - 2, r.nextDouble() * 5, r.nextDouble() * 9 - 2));
        AABB box = new AABB(at, at.add(r.nextDouble() * 3, r.nextDouble() * 3, r.nextDouble() * 3));
        Set<Entity> want = new HashSet<>();
        for (PartEntity<?> p : level.getPartEntities()) if (p.getBoundingBox().intersects(box)) want.add(p);
        List<Entity> any = level.getEntities((Entity) null, box, e -> e instanceof PartEntity);
        List<PartEntity> typed = level.getEntities(EntityTypeTest.forClass(PartEntity.class), box, e -> true);
        h.assertTrue(any.size() == want.size() && want.containsAll(any), "in " + box + ": " + any + ", not " + want);
        h.assertTrue(typed.size() == want.size() && want.containsAll(typed), "by kind in " + box + ": " + typed + ", not " + want);
        return want.size();
    }
}
