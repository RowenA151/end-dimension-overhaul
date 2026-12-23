package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.AlexsMobsCompat;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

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
                // caught as they join: in a chunk only just made, the level doesn't list them yet
                List<Entity> called = new ArrayList<>();
                Consumer<EntityJoinLevelEvent> seen = e -> {
                    if (e.getEntity().getType() == wormType) called.add(e.getEntity());
                };
                NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, seen);
                try {
                    for (int t = 0; t < TICKS && !bait.isRemoved(); t++) end.tickNonPassenger(bait);
                } finally {
                    NeoForge.EVENT_BUS.unregister(seen);
                }
                thrown++;
                if (called.isEmpty()) throw new AssertionError("a Mysterious Worm in the tears at " + sea + " called no Void Worm; it lies at y " + bait.getY());
                for (Entity e : called) {
                    if (worm == null) worm = e;
                    else if (e != worm) e.discard();
                }
            }
        if (worm == null) throw new AssertionError("no open tear sea within 42 blocks of " + x + "," + z);
        grounds(end, (net.minecraft.world.entity.Mob) worm);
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
        if (!worm.isRemoved() && worm.getY() < 0) throw new AssertionError("the Void Worm still keeps under the islands, at " + worm.position());
        EndOverhaul.LOGGER.info("SMOKE Alex's End creatures after {} ticks: {}", TICKS, all);
        for (Entity e : end.getEntities((Entity) null, new AABB(new BlockPos(x, 60, z)).inflate(400), e -> AlexsMobsCompat.isTheirs(e.getType()))) e.discard();
        for (Entity e : all) e.discard();
    }

    /** The worm flies over the islands and not under them, unless whom it hunts is down there. */
    private static void grounds(ServerLevel end, net.minecraft.world.entity.Mob worm) {
        BlockPos floor = worm.blockPosition().atY(-62), over = AlexsMobsCompat.wormGround(worm, floor), high = floor.atY(90);
        if (over.getY() < 0) throw new AssertionError("the Void Worm still takes the sea floor for its ground: " + over);
        if (!AlexsMobsCompat.wormGround(worm, high).equals(high)) throw new AssertionError("the Void Worm lost its own ground at " + high);
        var prey = EntityType.PIG.create(end);
        prey.moveTo(worm.getX(), -40, worm.getZ());
        worm.setTarget(prey);
        if (worm.getTarget() != prey || !AlexsMobsCompat.wormGround(worm, floor).equals(floor)) throw new AssertionError("the Void Worm won't follow its prey down: " + worm.getTarget());
        worm.setTarget(null);
    }

    /** A Cosmaw takes its owner for lost over open tears, not over a ledge of the deep layer. */
    private static void cosmaw(ServerLevel end, BlockPos sea) {
        BlockPos at = new BlockPos(sea.getX(), -48, sea.getZ()), ledge = at.below(2);
        var owner = EntityType.ARMOR_STAND.create(end);
        owner.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        if (AlexsMobsCompat.fallHeight(owner, -48) != -50) throw new AssertionError("a Cosmaw waits too long over the tears at " + sea);
        if (AlexsMobsCompat.fallHeight(owner, 60) != 60) throw new AssertionError("a Cosmaw catches an owner high over the sea");
        var was = end.getBlockState(ledge);
        end.setBlock(ledge, Blocks.END_STONE.defaultBlockState(), 2);
        if (AlexsMobsCompat.fallHeight(owner, -48) != -48) throw new AssertionError("a Cosmaw takes an owner over a ledge for lost");
        end.setBlock(ledge, was, 2);
    }
}
