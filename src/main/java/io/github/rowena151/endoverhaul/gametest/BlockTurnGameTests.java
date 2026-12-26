package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What has a side turns with the build it stands in: a structure block, a building mod's clipboard, a contraption. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class BlockTurnGameTests {
    @GameTest(template = "empty")
    public static void everyBlockTurnsWithItsBuild(GameTestHelper h) {
        Set<String> stuck = new TreeSet<>();
        for (Block b : BuiltInRegistries.BLOCK) {
            if (!BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals(EndOverhaul.MODID)
                    || b instanceof ChorusPlantBlock) continue; // as vanilla's: its arms are set again by what it stands beside
            for (BlockState s : b.getStateDefinition().getPossibleStates())
                for (Property<?> p : s.getProperties()) {
                    String name = BuiltInRegistries.BLOCK.getKey(b).getPath() + " " + p.getName();
                    BlockState turned = s.rotate(Rotation.CLOCKWISE_90), mirrored = s.mirror(Mirror.FRONT_BACK);
                    if (s.getValue(p) instanceof Direction d) {
                        if (turned.getValue(p) != Rotation.CLOCKWISE_90.rotate(d)) stuck.add(name + " (turned)");
                        if (mirrored.getValue(p) != Mirror.FRONT_BACK.mirror(d)) stuck.add(name + " (mirrored)");
                    } else if (s.getValue(p) instanceof Direction.Axis a && a.isHorizontal() && turned.getValue(p) == a) stuck.add(name + " (turned)");
                    else if (p.getName().equals("north") && b.getStateDefinition().getProperty("east") != null
                            && !s.getValue(p).equals(turned.getValue(b.getStateDefinition().getProperty("east")))) stuck.add(name + " (turned)");
                }
        }
        h.assertTrue(stuck.isEmpty(), "blocks that keep their side when their build is turned: " + stuck);
        h.succeed();
    }
}
