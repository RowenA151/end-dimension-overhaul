package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lift.LiftPadBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModLift;
import io.github.rowena151.endoverhaul.registry.ModSky;
import io.github.rowena151.endoverhaul.skylayer.SkyBiomes;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.skylayer.SkyLayerFeature;
import io.github.rowena151.endoverhaul.skylayer.SkyLayout;
import io.github.rowena151.endoverhaul.skylayer.SkyRuntime;
import io.github.rowena151.endoverhaul.skylayer.SkyShapes;
import io.github.rowena151.endoverhaul.skylayer.StormglassBlock;
import io.github.rowena151.endoverhaul.sky.StarLock;
import io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sky layer (docs/22): its biomes by height, Stormglass, the Sky Lift, the Fixed Star, the Elder Perch's offering. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class SkyLayerGameTests {
    private SkyLayerGameTests() {}

    /** The biome source gives the four sky biomes by height: the Roost over an Eyrie, the surface biome under the layer. */
    @GameTest(template = "empty5")
    public static void skyBiomesGoByHeight(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var end = biomes.getHolderOrThrow(Biomes.THE_END);
        List<ClusterBiomeSource.Vertical> v = new ArrayList<>();
        for (SkyLayout.Biome b : SkyLayout.Biome.values())
            v.add(new ClusterBiomeSource.Vertical(b.id, biomes.getHolderOrThrow(ResourceKey.create(Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(b.id)))));
        var src = new ClusterBiomeSource(end, end, end, end, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), v);
        var lattice = EndLattice.activeOrNull();
        h.assertTrue(lattice != null, "no active lattice");
        var c = lattice.cluster(0, 0);
        int e = lattice.settings().endScale(), x = c.centerX() * e, z = c.centerZ() * e;
        var s = net.minecraft.world.level.biome.Climate.empty();
        int bottom = SkyConfig.biomeBottom();
        h.assertTrue(src.getNoiseBiome(x >> 2, (bottom + 8) >> 2, z >> 2, s).is(ResourceKey.create(Registries.BIOME, EndOverhaul.id("high_roost"))), "no High Roost over the Eyrie");
        h.assertTrue(src.getNoiseBiome(x >> 2, (bottom - 40) >> 2, z >> 2, s).is(Biomes.THE_END), "the sky biome reached under the layer");
        h.assertTrue(SkyBiomes.rule(SkyLayout.Biome.HALO).minY() == bottom, "the Halo's band");
        h.succeed();
    }

    /** Stormglass: light 9 alive, 2 quiet; spawn-proof; it drops itself. */
    @GameTest(template = "empty5")
    public static void stormglassGlowsAndDims(GameTestHelper h) {
        var s = ModSky.STORMGLASS.get().defaultBlockState();
        h.assertTrue(s.getLightEmission() == 9, "alive light " + s.getLightEmission());
        h.assertTrue(s.setValue(StormglassBlock.QUIET, true).getLightEmission() == 2, "quiet light");
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, s);
        var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(at), h.getLevel(), h.absolutePos(at), null);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModSky.STORMGLASS_ITEM.get()), "drops " + drops);
        h.succeed();
    }

    /** Stormglass ends in a point; with more glass or a Lift Pad on it, it is a shaft, and a point again once that is gone. */
    @GameTest(template = "empty5")
    public static void stormglassStandsAsACrystal(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, ModSky.STORMGLASS.get());
        h.assertTrue(h.getBlockState(at).getValue(StormglassBlock.TIP), "a lone block has no point");
        h.setBlock(at.above(), ModSky.STORMGLASS.get());
        h.assertFalse(h.getBlockState(at).getValue(StormglassBlock.TIP), "a point under more glass");
        h.setBlock(at.above(), Blocks.AIR);
        h.assertTrue(h.getBlockState(at).getValue(StormglassBlock.TIP), "no point once the glass above is gone");
        h.setBlock(at.above(), ModLift.LIFT_PAD.get());
        h.assertFalse(h.getBlockState(at).getValue(StormglassBlock.TIP), "a Lift Pad rests on a point");
        // grown into the last gap under a block, it carries that block
        BlockPos foot = at.east(2);
        h.setBlock(foot.above(2), Blocks.END_STONE);
        h.setBlock(foot, ModSky.STORMGLASS.get());
        StormglassBlock.grow(h.getLevel(), h.absolutePos(foot.above()), h.getBlockState(foot));
        h.assertFalse(h.getBlockState(foot.above()).getValue(StormglassBlock.TIP), "it grew a point under a block");
        h.assertFalse(h.getBlockState(foot).getValue(StormglassBlock.TIP), "a point under grown glass");
        h.succeed();
    }

    /** A world-gen Wyrm Egg's first tick, which comes at once, only starts its clock: it doesn't crack it. */
    @GameTest(template = "empty5")
    public static void aFreshEggWaitsItsFullTime(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        var egg = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_EGG.get();
        h.setBlock(at, egg.defaultBlockState().setValue(io.github.rowena151.endoverhaul.entity.WyrmEggBlock.FRESH, true));
        h.getBlockState(at).tick(h.getLevel(), h.absolutePos(at), h.getLevel().random);
        h.assertFalse(h.getBlockState(at).getValue(io.github.rowena151.endoverhaul.entity.WyrmEggBlock.FRESH), "its clock never started");
        h.assertTrue(h.getBlockState(at).getValue(io.github.rowena151.endoverhaul.entity.WyrmEggBlock.HATCH) == 0, "it cracked at once");
        h.assertTrue(h.getLevel().getBlockTicks().hasScheduledTick(h.absolutePos(at), egg), "no first crack to come");
        h.succeed();
    }

    /** What a player near a Roost is told of its Breath Thermals: four numbers each, from the deck to over a crag, and it survives the wire. */
    @GameTest(template = "empty5")
    public static void thermalsAreToldToTheClient(GameTestHelper h) {
        var v = new io.github.rowena151.endoverhaul.skylayer.ThermalSync.View(new int[] {5, -7, SkyConfig.thermalBottom(), 370}, true);
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        io.github.rowena151.endoverhaul.skylayer.ThermalSync.View.STREAM_CODEC.encode(buf, v);
        var back = io.github.rowena151.endoverhaul.skylayer.ThermalSync.View.STREAM_CODEC.decode(buf);
        h.assertTrue(back.down() && java.util.Arrays.equals(back.columns(), v.columns()), "the thermals came back changed");
        h.succeed();
    }

    /** A thermal lifts by Levitation, lets go into Slow Falling that ends on the ground, and leaves the rider's own effects alone. */
    @GameTest(template = "empty5")
    public static void aThermalLiftsThenLetsDownGently(GameTestHelper h) {
        var lev = net.minecraft.world.effect.MobEffects.LEVITATION;
        var slow = net.minecraft.world.effect.MobEffects.SLOW_FALLING;
        var p = h.makeMockServerPlayerInLevel();
        p.setOnGround(false);
        SkyRuntime.thermalForTests(p, true, true);
        h.assertTrue(p.hasEffect(lev) && p.hasEffect(slow), "the thermal gave no Levitation or no Slow Falling");
        SkyRuntime.thermalForTests(p, true, false);
        h.assertTrue(!p.hasEffect(lev) && p.hasEffect(slow), "a fight's thermal still lifts, or lets them drop");
        SkyRuntime.thermalForTests(p, true, true);
        SkyRuntime.thermalForTests(p, false, false);
        h.assertTrue(!p.hasEffect(lev) && p.hasEffect(slow), "out of the thermal they still rise, or drop");
        p.setOnGround(true);
        SkyRuntime.thermalForTests(p, false, false);
        h.assertFalse(p.hasEffect(slow), "still floating after landing");
        // nearly spent in mid-air, it is renewed: it lasts to the ground from any height
        p.setOnGround(false);
        SkyRuntime.thermalForTests(p, true, true);
        p.removeEffect(slow);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(slow, 40, 0, true, false, true));
        SkyRuntime.thermalForTests(p, false, false);
        h.assertTrue(p.getEffect(slow).getDuration() > 100, "Slow Falling runs out in mid-air");
        p.setOnGround(true);
        SkyRuntime.thermalForTests(p, false, false);
        // a potion of their own outlasts the ride
        p.setOnGround(false);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(slow, 2000));
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(lev, 300, 1));
        SkyRuntime.thermalForTests(p, true, true);
        SkyRuntime.thermalForTests(p, false, false);
        p.setOnGround(true);
        SkyRuntime.thermalForTests(p, false, false);
        h.assertTrue(p.hasEffect(slow) && p.hasEffect(lev), "the thermal took the rider's own effects");
        p.server.getPlayerList().remove(p);
        h.succeed();
    }

    /** The Sky Lift: a Lift Pad on Stormglass reaches skyLiftReach, past the End Rod cap. */
    @GameTest(template = "empty5")
    public static void aLiftPadOnStormglassReachesTheSky(GameTestHelper h) {
        BlockPos pad = new BlockPos(1, 2, 1), pad2 = new BlockPos(3, 2, 3);
        h.setBlock(pad.below(), ModSky.STORMGLASS.get());
        h.setBlock(pad, ModLift.LIFT_PAD.get());
        h.setBlock(pad2.below(), Blocks.STONE);
        h.setBlock(pad2, ModLift.LIFT_PAD.get());
        int sky = LiftPadBlockEntity.reach(h.getLevel(), h.absolutePos(pad)), plain = LiftPadBlockEntity.reach(h.getLevel(), h.absolutePos(pad2));
        h.assertTrue(sky == SkyConfig.skyLiftReach() && sky > plain, "sky lift reach " + sky + " vs " + plain);
        h.succeed();
    }

    /** Touching a Fixed Star only makes it known: it sets no travel target, so nothing carries the player to it (Rowen, 2026-12-22). */
    @SuppressWarnings("removal")
    @GameTest(template = "empty5")
    public static void aFixedStarIsKnownNotForced(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        BlockPos at = new BlockPos(61000, 200, -61000);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            StarLock.clear(p);
            end.setBlock(at, ModSky.FIXED_STAR.get().defaultBlockState(), 3);
            for (int i = 0; i < 2; i++)
                end.getBlockState(at).useWithoutItem(end, p, new BlockHitResult(at.getCenter(), Direction.UP, at, false));
            h.assertTrue(StarLock.of(p).isEmpty(), "the Fixed Star took over the player's travel: " + StarLock.of(p));
            var known = io.github.rowena151.endoverhaul.skylayer.KnownStars.of(p);
            h.assertTrue(known.stars().size() == 1 && known.knows(at.getX(), at.getZ()), "the star is not known once: " + known.places().size());
            int[] back = known.places().get(0);
            h.assertTrue(back[0] == at.getX() && back[1] == at.getZ(), "known at the wrong place: " + back[0] + " " + back[1]);
            h.assertTrue(end.getBlockState(at).getDestroySpeed(end, at) >= 50, "the Fixed Star is not slow to break");
        } finally {
            end.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** The Elder Perch's offering calls an Elder Wyrm that is the offerer's, lent for a while, then goes its own way. */
    @GameTest(template = "empty5")
    public static void theNestLendsAnElderWyrm(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        BlockPos nest = h.absolutePos(new BlockPos(2, 1, 2));
        var homes = io.github.rowena151.endoverhaul.home.Homes.get(h.getLevel());
        var home = io.github.rowena151.endoverhaul.home.SkyHomes.elderAbove(h.getLevel(), nest.getX(), nest.getZ());
        home.state().lose(0, h.getLevel().getGameTime());
        h.assertTrue(SkyRuntime.offer(h.getLevel(), p, nest) == null, "an Elder Wyrm came though none lives there");
        homes.forget(home.key);
        home = io.github.rowena151.endoverhaul.home.SkyHomes.elderAbove(h.getLevel(), nest.getX(), nest.getZ());
        var ridden = io.github.rowena151.endoverhaul.registry.ModElderWyrms.ELDER_WYRM.get().create(h.getLevel());
        var rider = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(h.getLevel());
        ridden.moveTo(nest.getCenter());
        rider.moveTo(nest.getCenter());
        h.getLevel().addFreshEntity(ridden);
        h.getLevel().addFreshEntity(rider);
        h.assertTrue(rider.startRiding(ridden, true), "nobody rides it");
        var w = SkyRuntime.offer(h.getLevel(), p, nest);
        h.assertTrue(!ridden.isTame() && w != ridden, "the offering took a wyrm from under its rider");
        rider.discard();
        ridden.discard();
        h.assertTrue(w != null && w.isTame() && w.isOwnedBy(p), "the wyrm is not the offerer's");
        h.assertTrue(w.getPersistentData().getLong(SkyRuntime.LENT_TAG) > h.getLevel().getGameTime(), "no lending time");
        w.getPersistentData().putLong(SkyRuntime.LENT_TAG, 0);
        SkyRuntime.returnLentForTests(h.getLevel());
        h.assertFalse(w.isTame(), "still tame once the lending ended");
        h.assertTrue(io.github.rowena151.endoverhaul.home.HomeTie.keep(w) && home.state().lived() && !w.shouldBeSaved(), "back from its lending, its nest lost it");
        w.discard();
        homes.forget(home.key);
        h.succeed();
    }

    /** Every sky material is a real block, and the ground lookup leaves other dimensions' heightmaps alone. */
    @GameTest(template = "empty5")
    public static void skyMaterialsAndGround(GameTestHelper h) {
        for (SkyShapes.Mat m : SkyShapes.Mat.values())
            if (!m.living()) h.assertFalse(SkyLayerFeature.state(m).isAir(), m + " is air"); // a creature is not a block
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        h.assertTrue(SkyGround.height(h.getLevel(), Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ())
                == h.getLevel().getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()), "the overworld's heightmap was changed");
        h.succeed();
    }

    /** Under a block high in the sky, the ground is found block by block: the top one the heightmap counts, or none. */
    @GameTest(template = "empty5")
    public static void theGroundUnderASkyBlock(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        BlockPos high = at.atY(SkyConfig.groundCeiling() + 20), torch = at.above(20);
        var chunk = h.getLevel().getChunk(at);
        int lx = at.getX() & 15, lz = at.getZ() & 15;
        h.getLevel().setBlockAndUpdate(high, Blocks.END_STONE.defaultBlockState());
        try {
            for (var type : new Heightmap.Types[] {Heightmap.Types.WORLD_SURFACE, Heightmap.Types.MOTION_BLOCKING}) {
                for (int stone : new int[] {0, 15, 16, 17, 40}) {
                    if (stone > 0) h.getLevel().setBlock(at.above(stone), Blocks.END_STONE.defaultBlockState(), 2);
                    int plain = SkyConfig.groundCeiling();
                    while (plain >= chunk.getMinBuildHeight() && !type.isOpaque().test(chunk.getBlockState(at.atY(plain)))) plain--;
                    int found = SkyGround.chunkHeight(chunk, type, lx, lz);
                    h.assertTrue(found == plain && (stone == 0 || found == at.getY() + stone), type + ": ground at " + found + ", not " + plain);
                    if (stone > 0) h.getLevel().setBlock(at.above(stone), Blocks.AIR.defaultBlockState(), 2);
                }
            }
            h.getLevel().setBlock(torch, Blocks.TORCH.defaultBlockState(), 2 | 16);
            h.assertTrue(SkyGround.chunkHeight(chunk, Heightmap.Types.WORLD_SURFACE, lx, lz) == torch.getY(), "a torch is a surface");
            h.assertTrue(SkyGround.chunkHeight(chunk, Heightmap.Types.MOTION_BLOCKING, lx, lz) < torch.getY(), "a torch blocks no motion");
        } finally {
            h.getLevel().setBlock(torch, Blocks.AIR.defaultBlockState(), 2);
            h.getLevel().setBlock(high, Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }

    /**
     * A guest's sky in a shared world (Rowen 2026-12-22): someone else slew the dragon, so a plain elytra is chained down
     * over {@code chainFloor}, but a Dragonwing is not, until it is worn out.
     */
    @GameTest(template = "empty5")
    public static void theSkyChainNeverHoldsADragonwing(GameTestHelper h) {
        var end = h.getLevel().getServer().getLevel(net.minecraft.world.level.Level.END);
        var host = h.makeMockServerPlayerInLevel();
        var guest = h.makeMockServerPlayerInLevel();
        try {
            io.github.rowena151.endoverhaul.dragon.ClusterDragon.awardVanillaKill(host);
            h.assertTrue(SkyRuntime.skyOpen(host) && !SkyRuntime.skyOpen(guest), "the host's kill is not the host's alone");
            var plain = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA);
            var wing = new net.minecraft.world.item.ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.DRAGONWING_ELYTRA.get());
            var worn = wing.copy();
            worn.setDamageValue(worn.getMaxDamage() - 1);
            h.assertTrue(glides(end, host, plain), "the slayer was chained down");
            h.assertTrue(glides(end, guest, wing), "a guest's Dragonwing was chained down");
            h.assertFalse(glides(end, guest, worn), "a worn-out Dragonwing slipped the chain");
            h.assertFalse(glides(end, guest, plain), "a guest on a plain elytra was not chained down");
        } finally {
            for (var p : List.of(host, guest)) {
                p.setServerLevel(h.getLevel());
                h.getLevel().getServer().getPlayerList().remove(p);
            }
        }
        h.succeed();
    }

    /** Whether {@code p}, gliding over the sky chain's floor in the End on {@code wings}, still glides after a tick of the sky's rules. */
    private static boolean glides(net.minecraft.server.level.ServerLevel end, net.minecraft.server.level.ServerPlayer p, net.minecraft.world.item.ItemStack wings) {
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setServerLevel(end);
        p.setPos(100.5, SkyConfig.chainFloor() + 20, 100.5);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, wings);
        p.startFallFlying();
        SkyRuntime.tickForTests(p);
        return p.isFallFlying();
    }
}
