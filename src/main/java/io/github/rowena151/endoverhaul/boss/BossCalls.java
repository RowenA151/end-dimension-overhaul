package io.github.rowena151.endoverhaul.boss;

import net.neoforged.neoforge.event.level.ExplosionEvent;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import io.github.rowena151.endoverhaul.under.SunkRing;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** How the bosses are called (Rowen 2026-12-25): on purpose, by something you build or do, never by accident. */
public final class BossCalls {
    private BossCalls() {}

    /** On the Echo Shards that stand over a sunk ring's places. */
    private static final String STANDS = "endoverhaul.ring_echo";

    public static void register() {
        NeoForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent e) -> {
            if (!e.getPlacedBlock().is(Blocks.DRAGON_HEAD) || !(e.getLevel() instanceof ServerLevel level)) return;
            BlockPos head = e.getPos().immutable();
            Entity by = e.getEntity();
            // once the block is truly down: the event comes in the middle of it, and may yet be cancelled
            level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> crab(level, head, by instanceof Player p ? p : null)));
        });
        NeoForge.EVENT_BUS.addListener((EntityMountEvent e) -> {
            // on the server alone: a client that refused would hold on to somebody long let go. Only sneaking off is refused, never a teleport
            if (e.isDismounting() && !e.getLevel().isClientSide() && e.getEntityMounting().isShiftKeyDown() && e.getEntityBeingMounted() instanceof GreatCrab c && c.grips(e.getEntityMounting())) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (!(e.getLevel().getBlockState(e.getPos()).is(Blocks.SCULK_CATALYST)) || e.getEntity().isSpectator()) return;
            boolean echo = e.getItemStack().is(Items.ECHO_SHARD), liquid = e.getItemStack().is(ModFirst.FIRST_LIQUID.get());
            boolean back = e.getItemStack().isEmpty() && e.getHand() == InteractionHand.MAIN_HAND && e.getEntity().isShiftKeyDown();
            if (!echo && !liquid && !back || e.getLevel().dimension() != Level.END) return;
            if (!(e.getLevel() instanceof ServerLevel level)) { // the server knows whether this is a ring; here only the other hand is kept from acting too
                if (!back || !e.getLevel().getEntitiesOfClass(Display.ItemDisplay.class, new AABB(e.getPos()).inflate(7, 6, 7)).isEmpty()) {
                    e.setCanceled(true);
                    e.setCancellationResult(InteractionResult.SUCCESS);
                }
                return;
            }
            SunkRing.Site ring = SunkRing.nearest(EndLattice.get(level.getServer()), e.getPos().getX(), e.getPos().getZ(), 4);
            if (ring == null || !ring.heart().equals(e.getPos())) return;
            if (!(echo ? stand(level, ring.heart(), ring.places(), e.getEntity(), e.getItemStack()) : liquid ? pour(level, ring.heart(), e.getEntity(), e.getItemStack()) : take(level, ring.heart(), e.getEntity()))) return;
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (BlockEvent.BreakEvent e) -> {
            if (e.getState().is(Blocks.SCULK_CATALYST) && e.getLevel() instanceof ServerLevel level) fall(level, e.getPos());
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ExplosionEvent.Detonate e) -> {
            if (e.getLevel() instanceof ServerLevel level && e.getExplosion().interactsWithBlocks() && e.getExplosion().getBlockInteraction() != net.minecraft.world.level.Explosion.BlockInteraction.TRIGGER_BLOCK)
                for (BlockPos p : e.getAffectedBlocks()) if (level.getBlockState(p).is(Blocks.SCULK_CATALYST)) fall(level, p);
        });
        NeoForge.EVENT_BUS.addListener(TheGathered::onGameEvent);
        HeartKeep.register();
        WyrmStarBlock.register();
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level) WyrmBack.server(level);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> WyrmBack.forget(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> WyrmBack.clear());
        // whoever leaves the game in its claw would take it with them into their own save
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity().getVehicle() instanceof SummonedBoss b) b.letGo();
        });
    }

    /**
     * The Great Crab's house, seen from its Dragon Head: a doorway of seven Bone Blocks, three across the top and two under
     * each end, along either axis. Null if it is not one.
     */
    @Nullable
    private static List<BlockPos> house(ServerLevel level, BlockPos head) {
        for (Direction d : new Direction[] {Direction.EAST, Direction.SOUTH}) {
            List<BlockPos> bones = new ArrayList<>(List.of(head.below(), head.below().relative(d), head.below().relative(d, -1)));
            for (int side = -1; side <= 1; side += 2) for (int down = 2; down <= 3; down++) bones.add(head.below(down).relative(d, side));
            if (bones.stream().allMatch(p -> level.getBlockState(p).is(Blocks.BONE_BLOCK)) && !level.getBlockState(head.below(2)).is(Blocks.BONE_BLOCK)
                    && !level.getBlockState(head.below(3)).is(Blocks.BONE_BLOCK)) return bones;
        }
        return null;
    }

    /** Something moves in, if {@code head} was the last block of such a house and there is room. Public for tests. */
    @Nullable
    public static GreatCrab crab(ServerLevel level, BlockPos head, @Nullable Player by) {
        if (!level.getBlockState(head).is(Blocks.DRAGON_HEAD)) return null;
        List<BlockPos> bones = house(level, head);
        if (bones == null) return null;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return refuse(by, "peaceful");
        GreatCrab c = ModBosses.GREAT_CRAB.get().create(level);
        if (c == null) return null;
        BlockPos door = head.below(3);
        c.moveTo(door.getX() + 0.5, door.getY(), door.getZ() + 0.5, 0, 0);
        AABB room = c.getBoundingBox().deflate(0.05);
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(room.minX, room.minY, room.minZ), BlockPos.containing(room.maxX, room.maxY, room.maxZ)))
            if (!p.equals(head) && !bones.contains(p) && !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return refuse(by, "cramped");
        if (level.getBlockState(door.below()).getCollisionShape(level, door.below()).isEmpty()) return refuse(by, "cramped");
        if (by != null) c.setYRot((float) Math.toDegrees(Math.atan2(by.getZ() - c.getZ(), by.getX() - c.getX())) - 90);
        c.setYBodyRot(c.getYRot());
        c.setYHeadRot(c.getYRot());
        if (!level.addFreshEntity(c)) return null; // another mod would not have it: the house stands
        c.arrive(); // only now: a clip goes to those who see it already
        bones.add(head);
        for (BlockPos p : bones) {
            BlockState s = level.getBlockState(p);
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, p, Block.getId(s));
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.playSound(null, door, ModSounds.GREAT_CRAB_CRACK.get(), SoundSource.HOSTILE, 1.4F, 1.2F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), door.getX() + 0.5, door.getY() + 1.5, door.getZ() + 0.5, 40, 1, 1, 1, 0.1);
        return c;
    }

    @Nullable
    private static GreatCrab refuse(@Nullable Player by, String why) {
        if (by != null) by.displayClientMessage(Component.translatable("message.endoverhaul.great_crab." + why), true);
        return null;
    }

    // ---------------------------------------------------------------- a sunk ring, filled again

    /** The Echo Shards standing round the well at {@code heart}. */
    private static List<Display.ItemDisplay> standing(ServerLevel level, BlockPos heart) {
        return level.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(heart).inflate(7, 6, 7), d -> d.getTags().contains(STANDS));
    }

    /** One of the seven stands again, for one Echo Shard: over the next of {@code places} that nobody is at. Public for tests. */
    public static boolean stand(ServerLevel level, BlockPos heart, List<BlockPos> places, Player by, ItemStack echo) {
        List<Display.ItemDisplay> there = standing(level, heart);
        BlockPos free = places.stream().filter(p -> there.stream().noneMatch(d -> d.blockPosition().equals(p))).findFirst().orElse(null);
        if (free == null) {
            by.displayClientMessage(Component.translatable("message.endoverhaul.the_gathered.full"), true);
            return true;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:item_display");
        tag.put("item", new ItemStack(Items.ECHO_SHARD).save(level.registryAccess()));
        tag.putString("billboard", "vertical");
        CompoundTag bright = new CompoundTag();
        bright.putInt("sky", 15);
        bright.putInt("block", 15);
        tag.put("brightness", bright);
        if (!(EntityType.loadEntityRecursive(tag, level, e -> e) instanceof Display.ItemDisplay d)) return false;
        d.setPos(Vec3.atCenterOf(free));
        d.addTag(STANDS);
        if (!level.addFreshEntity(d)) return false;
        echo.consume(1, by);
        level.sendParticles(ParticleTypes.SCULK_SOUL, d.getX(), d.getY() - 0.6, d.getZ(), 6, 0.15, 0.4, 0.15, 0.02);
        level.playSound(null, free, ModSounds.THE_GATHERED_SEEK.get(), SoundSource.HOSTILE, 1, 0.8F + there.size() * 0.07F);
        by.displayClientMessage(Component.translatable("message.endoverhaul.the_gathered.stand", there.size() + 1, places.size()), true);
        return true;
    }

    /** Sneaking, with nothing in hand: one of the shards back. */
    public static boolean take(ServerLevel level, BlockPos heart, Player by) {
        List<Display.ItemDisplay> there = standing(level, heart);
        if (there.isEmpty()) return false;
        there.getLast().discard();
        by.getInventory().placeItemBackInInventory(new ItemStack(Items.ECHO_SHARD));
        return true;
    }

    /** The catalyst is gone: what stood there falls. Public for tests. */
    public static void fall(ServerLevel level, BlockPos heart) {
        for (Display.ItemDisplay d : standing(level, heart)) {
            level.addFreshEntity(new ItemEntity(level, d.getX(), d.getY(), d.getZ(), new ItemStack(Items.ECHO_SHARD)));
            d.discard();
        }
    }

    /** First Liquid into the dry well: with all seven there, they get up. Public for tests. */
    public static boolean pour(ServerLevel level, BlockPos heart, Player by, ItemStack liquid) {
        List<Display.ItemDisplay> there = standing(level, heart);
        String why = level.getDifficulty() == Difficulty.PEACEFUL ? "peaceful" : there.size() < GatheredRules.FACES ? "missing" : null;
        if (why != null) {
            by.displayClientMessage(Component.translatable("message.endoverhaul.the_gathered." + why, there.size(), GatheredRules.FACES), true);
            return true;
        }
        TheGathered g = ModBosses.THE_GATHERED.get().create(level);
        if (g == null) return false;
        g.moveTo(heart.getX() + 0.5, heart.getY() + 1, heart.getZ() + 0.5, 0, 0);
        g.setYRot((float) Math.toDegrees(Math.atan2(by.getZ() - g.getZ(), by.getX() - g.getX())) - 90);
        g.setYBodyRot(g.getYRot());
        g.setYHeadRot(g.getYRot());
        if (!level.addFreshEntity(g)) return true; // another mod would not have it: nothing is used up
        g.arrive(); // only now: a clip goes to those who see it already
        for (Display.ItemDisplay d : there) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, d.getX(), d.getY(), d.getZ(), 8, 0.2, 0.3, 0.2, 0.05);
            d.discard();
        }
        level.playSound(null, heart, ModSounds.FIRST_LIQUID_SPILL.get(), SoundSource.BLOCKS, 1, 0.8F);
        if (!by.hasInfiniteMaterials()) by.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE));
        liquid.consume(1, by);
        return true;
    }

    // ---------------------------------------------------------------- the horn in the empty skin

    /** Ticks a Breath Horn has to sound in the jaws of a Great Skin, and how near them one stands and the light is. */
    public static final int SOUNDS = 50;
    private static final double IN_JAWS = 7, LIT = 9;

    /** A Breath Horn has been blown for {@link #SOUNDS} ticks: in the jaws of a Great Skin the whole skin sounds. */
    public static void horn(ServerLevel level, Player by) {
        if (level.dimension() != Level.END) return;
        SkyMoult.Moult m = SkyMoult.at(EndLattice.get(level.getServer()), SkyConfig.layout(), by.getX(), by.getZ(), 0);
        if (m == null) return;
        int[] j = m.jaws();
        if (j != null) horn(level, new Vec3(j[0] + 0.5, j[1] + 1, j[2] + 0.5), by);
    }

    /** The same for jaws at {@code jaws}. Public for tests. */
    @Nullable
    public static TrueWyrm horn(ServerLevel level, Vec3 jaws, Player by) {
        if (by.position().distanceTo(jaws) > IN_JAWS) return null;
        EndCrystal light = level.getEntitiesOfClass(EndCrystal.class, new AABB(jaws, jaws).inflate(LIT)).stream().min(java.util.Comparator.comparingDouble(c -> c.position().distanceTo(jaws))).orElse(null);
        String why = level.getDifficulty() == Difficulty.PEACEFUL ? "peaceful" : light == null ? "dark" : WyrmBack.in(level).stream().anyMatch(w -> w.stage().distanceTo(jaws) < 200) ? "here" : null;
        level.playSound(null, jaws.x, jaws.y, jaws.z, ModSounds.TRUE_WYRM_COIL.get(), SoundSource.HOSTILE, 4, 0.7F); // the skin, all of it
        if (why != null) {
            by.displayClientMessage(Component.translatable("message.endoverhaul.true_wyrm." + why), true);
            return null;
        }
        return TrueWyrm.call(level, by.position(), light, by);
    }
}
