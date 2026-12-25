package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.alive.antic.Pastime;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** alive/antic/Pastimes: what creatures do with themselves. One test a kind, made from the table, on the {@link PastimeYard}. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class PastimeGameTests {
    private static final BlockPos MIDDLE = new BlockPos(2, PastimeYard.DROP + 2, 2);

    /** Every kind finds its place for each thing it has, gets there, does it, and is still on the shelf. */
    @GameTestGenerator
    public static Collection<TestFunction> everyKindKeepsItselfBusy() {
        List<TestFunction> out = new ArrayList<>();
        for (EntityType<?> type : Antics.potterers()) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            int ticks = Pastimes.of(type).stream().mapToInt(p -> p.ticks() + 260).sum() + 200;
            out.add(new TestFunction("past_" + id, "past_" + id, EndOverhaul.MODID + ":empty5", Rotation.NONE, ticks, 0, true, h -> busy(h, type)));
        }
        return out;
    }

    private static void busy(GameTestHelper h, EntityType<?> type) {
        MobLifeWaterGameTests.force(h, true);
        PastimeYard.lay((p, s) -> h.setBlock(p.offset(MIDDLE), s));
        List<Pastime> left = new ArrayList<>(Pastimes.of(type));
        Mob[] it = {null};
        String[] seen = {"nothing"};
        h.onEachTick(() -> {
            if (left.isEmpty()) return;
            String clip = left.getFirst().clip();
            if (it[0] == null) { // a new one for each, from the middle
                it[0] = (Mob) type.create(h.getLevel());
                it[0].moveTo(h.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
                it[0].setPersistenceRequired();
                h.getLevel().addFreshEntity(it[0]);
            }
            if (Pastimes.at(it[0]) != null) seen[0] = Pastimes.at(it[0]);
            if (clip.equals(Pastimes.doing(it[0]))) {
                left.removeFirst();
                it[0].discard();
                it[0] = null;
            } else if (Pastimes.at(it[0]) == null && it[0].tickCount % 10 == 5) Pastimes.ask(it[0], clip);
        });
        h.succeedWhen(() -> h.assertTrue(left.isEmpty(), EntityType.getKey(type).getPath() + " never did " + (left.isEmpty() ? "" : left.getFirst().clip()) + "; last seen at " + seen[0]
                + (it[0] == null ? "" : ", at " + h.relativeVec(it[0].position()) + ", on ground " + it[0].onGround())));
    }
}
