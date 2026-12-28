package io.github.rowena151.endoverhaul;

import com.mojang.logging.LogUtils;
import io.github.rowena151.endoverhaul.command.EndOverhaulCommands;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

@Mod(EndOverhaul.MODID)
public final class EndOverhaul {
    public static final String MODID = "endoverhaul";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EndOverhaul(IEventBus modBus, ModContainer container) {
        // Before the STARTUP config is read: config another build wrote moves aside, so new defaults are really used.
        io.github.rowena151.endoverhaul.config.ConfigFreshener.run(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get(),
                io.github.rowena151.endoverhaul.config.ConfigFreshener.buildId(container.getModInfo().getOwningFile().getFile()
                        .findResource("META-INF", "endoverhaul-build.txt")), java.time.LocalDateTime.now(), LOGGER::info, LOGGER::warn);
        container.registerConfig(ModConfig.Type.STARTUP, EndOverhaulConfig.STARTUP_SPEC);
        io.github.rowena151.endoverhaul.registry.ModWorldgen.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModBlocks.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModFluids.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModRift.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModItems.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModStarfall.register(modBus);
        io.github.rowena151.endoverhaul.anim.Parting.register(modBus);
        io.github.rowena151.endoverhaul.fx.Ray.register(modBus); // 2026-12-28: attacks that are beams, breath or waves
        io.github.rowena151.endoverhaul.registry.ModCreativeTab.register(modBus);
        io.github.rowena151.endoverhaul.guide.GuideGift.register(); // the guide book, once per player
        io.github.rowena151.endoverhaul.guide.RecipeUnlocks.register(); // the End's recipes in the recipe book, as their ingredients are found
        io.github.rowena151.endoverhaul.compat.maps.PortalMarks.register(modBus); // portal icons in Map Atlases and Antique Atlas
        io.github.rowena151.endoverhaul.registry.ModPotions.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModEntities.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModDragon.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModDomain.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModChains.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModCities.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModLife.register(modBus); // Dec 21: life catch-up
        io.github.rowena151.endoverhaul.command.LocateJobs.register(); // /endoverhaul locate's sliced searches
        io.github.rowena151.endoverhaul.registry.ModEnchanting.register(modBus);
        io.github.rowena151.endoverhaul.firstsight.FirstSight.register(modBus);
        io.github.rowena151.endoverhaul.firstsight.FirstSightTrip.register(modBus);
        io.github.rowena151.endoverhaul.first.WaymastLamps.register(modBus); // Dec 21: the Waymast lamps
        io.github.rowena151.endoverhaul.registry.ModOvercharge.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModRelay.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModQuarry.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModWayposts.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModLattice.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModFirst.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModDeadLattice.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModStray.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModDrifters.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModLith.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModGrazers.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModPuffwisps.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModPrey.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModWyrms.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModVaulters.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModElderWyrms.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModMounts.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModCoral.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModShelf.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModPatchBiomes.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModFen.register(modBus); // docs/20: the Breath Fen
        io.github.rowena151.endoverhaul.registry.ModSounds.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModMotes.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModHollow.register(modBus);
        io.github.rowena151.endoverhaul.advancement.ModTriggers.register(modBus); // the advancement tree's triggers
        io.github.rowena151.endoverhaul.registry.ModPeeled.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModCustodian.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModBosses.register(modBus); // 2026-12-25: the bosses you call yourself
        io.github.rowena151.endoverhaul.registry.ModCityFolk.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModOnlookers.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModSkyfish.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModYoungDragons.register(modBus); // docs/20: young dragons, dragon ages
        io.github.rowena151.endoverhaul.registry.ModSkyLife.register(modBus); // docs/22: the dragons' sky
        io.github.rowena151.endoverhaul.registry.ModAberrant.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModShellless.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModEndFolk.register(modBus); // 2026-12-23: vanilla Endermen and Shulkers in the End
        io.github.rowena151.endoverhaul.registry.ModTearPond.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModCaves.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModDragonwing.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModEnhance.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModSwingline.register(modBus); // change plan 2026-12-21: the Swingline grapple
        io.github.rowena151.endoverhaul.registry.ModGear.register(modBus); // 2026-12-22: chained arrows, gear chains, Rebound
        io.github.rowena151.endoverhaul.registry.ModShells.register(modBus); // 2026-12-28: Shell Lift, Shulker Bullets
        io.github.rowena151.endoverhaul.registry.ModSling.register(modBus); // 2026-12-22: slingshots and thrown motes
        io.github.rowena151.endoverhaul.registry.ModWeather.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModGrowth.register(modBus);
        io.github.rowena151.endoverhaul.compat.ModdedCityLoot.register(modBus);
        io.github.rowena151.endoverhaul.mite.EndermitePearlLoot.register(modBus);
        io.github.rowena151.endoverhaul.compat.Trinkets.construct();
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(io.github.rowena151.endoverhaul.compat.Trinkets::register));
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(io.github.rowena151.endoverhaul.nest.Nests::setup));
        io.github.rowena151.endoverhaul.compat.EtfPack.register(modBus);
        io.github.rowena151.endoverhaul.compat.BetterStrongholds.register(modBus);
        io.github.rowena151.endoverhaul.compat.workstations.ChorusWoodType.register();
        io.github.rowena151.endoverhaul.registry.ModBiomeLife.register(modBus); // docs/11 (w3-biomes): urns and biome spawns
        io.github.rowena151.endoverhaul.preset.PresetGuards.register();
        io.github.rowena151.endoverhaul.registry.ModChorus.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModMaterials.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModFoods.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModChorusWood.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModGrove.register(modBus); // change plan Dec 20: the Chorus Grove rework
        io.github.rowena151.endoverhaul.registry.ModBloom.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModGround.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModEndStone.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModHoard.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModWaterKin.register(modBus); // docs/21: the water kin of the Hanging Waters
        io.github.rowena151.endoverhaul.registry.ModHomes.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModUnder.register(modBus); // plan Dec 21: the deep layer and cave biomes
        io.github.rowena151.endoverhaul.registry.ModSky.register(modBus); // docs/22: the sky layer
        io.github.rowena151.endoverhaul.registry.ModBoneShoals.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModVariants.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModMoult.register(modBus); // docs/22: the Moult
        io.github.rowena151.endoverhaul.registry.ModPinstone.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModHome.register(modBus); // docs/08: the Void Anchor, the Ward Lantern and Living Loam
        io.github.rowena151.endoverhaul.registry.ModCrawlers.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModBrewer.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModStructures.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModLift.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModGravity.register(modBus); // change plan 2026-12-20 (E2): the gravity set
        io.github.rowena151.endoverhaul.registry.ModLoot.register(modBus);
        io.github.rowena151.endoverhaul.registry.ModDungeons.register(modBus); // change plan Dec 21: repeatable dungeons
        io.github.rowena151.endoverhaul.fluid.VoidTearsEvents.register();
        io.github.rowena151.endoverhaul.mite.Endermites.register();
        io.github.rowena151.endoverhaul.alive.Minds.register(modBus);
        io.github.rowena151.endoverhaul.fray.Frays.register(modBus); // docs/12: creatures turned on each other
        io.github.rowena151.endoverhaul.structure.StrongholdCampPiece.register();
        io.github.rowena151.endoverhaul.shellless.ShulkerAim.register();
        io.github.rowena151.endoverhaul.sound.VoidEcho.register();
        io.github.rowena151.endoverhaul.sound.EyrieAmbience.register();
        io.github.rowena151.endoverhaul.dragon.BreathZoneLife.register();
        io.github.rowena151.endoverhaul.domain.DomainSpawnLight.register();
        io.github.rowena151.endoverhaul.endfolk.EndermanCrowd.register(); // fewer Endermen, fewest where the End lives
        io.github.rowena151.endoverhaul.entity.IdleSpawns.register(); // no tries for what the End can't spawn
        io.github.rowena151.endoverhaul.entity.StrandedEntities.register(); // wild creatures leave memory with their land
        io.github.rowena151.endoverhaul.pathing.DeadEnds.register(); // no way up is remembered for a while
        io.github.rowena151.endoverhaul.first.VillageSculk.register();
        io.github.rowena151.endoverhaul.first.WellListening.register(); // ticket A: horns, music, an Aberrant laid to rest
        io.github.rowena151.endoverhaul.fen.FenLife.register(); // docs/20: no spawns in a dead Breath Fen
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> EndOverhaulCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.dragonwing.DragonwingRepair::onAnvil);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity::onConvert);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.first.Gatherer::onJoin);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.first.Gatherer::onDeath);
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> {
            EndLattice.setActiveSeed(e.getServer().getWorldData().worldGenOptions().seed());
            // Where this world's structure sets put cities and relays, before the biomes and terrain ask (Sparse Structures moves them).
            io.github.rowena151.endoverhaul.worldgen.StructureSpots.read(e.getServer().registryAccess());
            io.github.rowena151.endoverhaul.structure.MainStronghold.checkPlacement(e.getServer().registryAccess());
            // The patch biomes' terrain (rough ground, spires) only where this world's End biome source has them.
            var end = e.getServer().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.LEVEL_STEM)
                    .get(net.minecraft.world.level.dimension.LevelStem.END);
            io.github.rowena151.endoverhaul.worldgen.EndBiomes.setPatchBiomes(end != null
                    && end.generator().getBiomeSource() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource c && c.hasPatchBiomes());
            io.github.rowena151.endoverhaul.worldgen.EndBiomes.setInvertedShelf(end != null
                    && end.generator().getBiomeSource() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource c && c.hasInvertedShelf());
            io.github.rowena151.endoverhaul.worldgen.EndBiomes.setFen(end != null
                    && end.generator().getBiomeSource() instanceof io.github.rowena151.endoverhaul.worldgen.ClusterBiomeSource c && c.hasFen());
            // Again at start, with this world's flags set: a C2ME worker still finishing the last world's chunk after its
            // stop could have cached a cell under the reset flags.
            io.github.rowena151.endoverhaul.worldgen.WorldGenCaches.clear();
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            EndLattice.clearActiveSeed();
            io.github.rowena151.endoverhaul.worldgen.StructureSpots.reset();
            io.github.rowena151.endoverhaul.worldgen.EndBiomes.setPatchBiomes(true);
            io.github.rowena151.endoverhaul.worldgen.EndBiomes.setInvertedShelf(true);
            io.github.rowena151.endoverhaul.worldgen.EndBiomes.setFen(true);
            io.github.rowena151.endoverhaul.worldgen.WorldGenCaches.clear();
        });
        io.github.rowena151.endoverhaul.gametest.SmokeTest.registerIfEnabled();
        io.github.rowena151.endoverhaul.gametest.GameTestFilter.registerIfEnabled();
        io.github.rowena151.endoverhaul.gametest.PartyTest.registerIfEnabled();
    }

    public static net.minecraft.resources.ResourceLocation id(String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
