package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.AlexsMobsCompat;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Smoke check: Alex's Mobs' End content in the real End (passes at once without the mod; {@code -PwithAlexsMobs}). */
final class AlexsMobsSmoke {
    private AlexsMobsSmoke() {}

    private static final int TICKS = 400;

    /** A Mysterious Worm dropped into the tear sea calls the Void Worm; the worm and the End's creatures live a while over it. */
    static void check(ServerLevel end, int x, int z) {
        if (!AlexsMobsCompat.loaded()) return;
        for (int cx = -3; cx <= 3; cx++)
            for (int cz = -3; cz <= 3; cz++) end.getChunk((x >> 4) + cx, (z >> 4) + cz, ChunkStatus.FULL, true);
        var item = BuiltInRegistries.ITEM.get(AlexsMobsCompat.id("mysterious_worm"));
        var wormType = BuiltInRegistries.ENTITY_TYPE.get(AlexsMobsCompat.id("void_worm"));
        Entity worm = null;
        int thrown = 0;
        // the sea floor differs by a block or two from spot to spot, and one in three let the item deep enough by itself
        for (int i = -3; i <= 3; i++)
            for (int j = -3; j <= 3; j++) {
                BlockPos sea = new BlockPos(x + i * 14, VoidTearsBlock.SEA_LEVEL - 1, z + j * 14);
                if (!(end.getBlockState(sea).getBlock() instanceof VoidTearsBlock) || !end.getBlockState(sea.above(4)).isAir()) continue;
                ItemEntity bait = new ItemEntity(end, sea.getX() + 0.5, sea.getY() + 4, sea.getZ() + 0.5, new ItemStack(item), 0, 0, 0);
                for (int t = 0; t < TICKS && !bait.isRemoved(); t++) end.tickNonPassenger(bait);
                thrown++;
                List<Entity> called = end.getEntities((Entity) null, new AABB(sea).inflate(3, 120, 3), e -> e.getType() == wormType);
                if (called.isEmpty()) throw new AssertionError("a Mysterious Worm in the tears at " + sea + " called no Void Worm; it lies at y " + bait.getY());
                for (Entity e : called) {
                    if (worm == null) worm = e;
                    else if (e != worm) e.discard();
                }
            }
        if (worm == null) throw new AssertionError("no open tear sea within 42 blocks of " + x + "," + z);
        EndOverhaul.LOGGER.info("SMOKE {} Mysterious Worms thrown into the tears, each called a Void Worm", thrown);

        List<Entity> all = new ArrayList<>(List.of(worm));
        for (var type : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(AlexsMobsCompat.END_CREATURES)) {
            Entity e = type.value().create(end);
            e.moveTo(x + 0.5, SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z) + 3, z + 0.5);
            end.addFreshEntity(e);
            all.add(e);
        }
        for (int i = 0; i < TICKS; i++)
            for (Entity e : all) if (!e.isRemoved()) end.tickNonPassenger(e);
        EndOverhaul.LOGGER.info("SMOKE Alex's End creatures after {} ticks: {}", TICKS, all);
        for (Entity e : end.getEntities((Entity) null, new AABB(new BlockPos(x, 60, z)).inflate(400), e -> AlexsMobsCompat.isTheirs(e.getType()))) e.discard();
        for (Entity e : all) e.discard();
    }
}
