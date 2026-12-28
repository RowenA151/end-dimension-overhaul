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
            if (GreatPastimeGameTests.KINDS.contains(type)) continue; // on ground of their own
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            int ticks = Pastimes.of(type).stream().mapToInt(p -> p.ticks() + 260).sum() + 1000; // a drifter looks for a floe only now and then, and swims there first
            out.add(new TestFunction("past_" + id, "past_" + id, EndOverhaul.MODID + ":empty5", Rotation.NONE, ticks, 0, true, h -> busy(h, type)));
        }
        return out;
    }

    private static void busy(GameTestHelper h, EntityType<?> type) {
        MobLifeWaterGameTests.force(h, true);
        if (type == io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get()) PastimeYard.sea((p, s) -> h.setBlock(p.offset(MIDDLE), s));
        else if (PastimeYard.swims(type.create(h.getLevel()))) {
            boolean wet = type.create(h.getLevel()) instanceof io.github.rowena151.endoverhaul.waterkin.WaterKin;
            PastimeYard.tank(wet, (p, s) -> h.setBlock(p.offset(MIDDLE), s));
        } else PastimeYard.lay((p, s) -> h.setBlock(p.offset(MIDDLE), s));
        List<Pastime> left = new ArrayList<>(Pastimes.of(type));
        Mob[] it = {null};
        String[] seen = {"nothing"};
        h.onEachTick(() -> {
            if (left.isEmpty()) return;
            String clip = left.getFirst().clip();
            if (it[0] == null) { // a new one for each, from the middle
                it[0] = PastimeYard.actor(h.getLevel(), type, clip, h.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
            }
            if (Pastimes.at(it[0]) != null) seen[0] = Pastimes.at(it[0]);
            if (clip.equals(Pastimes.doing(it[0]))) {
                left.removeFirst();
                PastimeYard.remove(h.getLevel(), it[0]);
                it[0] = null;
            } else if (Pastimes.at(it[0]) == null && it[0].tickCount > (clip.equals("floe_sniff") ? 600 : 160)) { // wandered off, and won't find the place any more
                PastimeYard.remove(h.getLevel(), it[0]);
                it[0] = null;
            } else if (Pastimes.at(it[0]) == null && it[0].tickCount % 10 == 5) Pastimes.ask(it[0], clip);
        });
        h.succeedWhen(() -> h.assertTrue(left.isEmpty(), EntityType.getKey(type).getPath() + " never did " + (left.isEmpty() ? "" : left.getFirst().clip()) + "; last seen at " + seen[0]
                + (it[0] == null ? "" : (it[0].isRemoved() ? ", gone " + it[0].getRemovalReason() : "") + ", now " + Pastimes.at(it[0]) + ", " + it[0].tickCount + " ticks old, at " + h.relativeVec(it[0].position()) + ", on ground " + it[0].onGround())));
    }
}
