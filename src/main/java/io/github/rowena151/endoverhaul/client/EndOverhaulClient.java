package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = EndOverhaul.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EndOverhaulClient {
    private EndOverhaulClient() {}

    @SubscribeEvent
    static void onRegisterModels(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional e) {
        DragonHeartRenderer.models(e);
        DriftCrystalRenderer.models(e);
    }

    /** Amethyst's soft glow in the End. */
    @SubscribeEvent
    static void onModifyBaking(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult e) {
        AmethystGlow.onModifyBaking(e);
    }

    /** A worn-out Dragonwing Elytra shows torn, as an elytra does. */
    @SubscribeEvent
    static void itemProperties(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(io.github.rowena151.endoverhaul.registry.ModEnhance.BREATH_HORN.get(),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("tooting"), (stack, level, holder, seed) -> holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1 : 0));
        // a Hoard Crystal glows in the hand as it does in the world (scripts/hoard-crystal-textures.py)
        e.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(io.github.rowena151.endoverhaul.registry.ModHoard.HOARD_CRYSTAL_ITEM.get(),
                EndOverhaul.id("charges"), (stack, level, holder, seed) -> io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock.charges(stack) / (float) io.github.rowena151.endoverhaul.hoard.HoardCharges.MAX));
        e.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(io.github.rowena151.endoverhaul.registry.ModItems.DRAGONWING_ELYTRA.get(),
                ResourceLocation.withDefaultNamespace("broken"), (stack, level, entity, seed) -> net.minecraft.world.item.ElytraItem.isFlyEnabled(stack) ? 0.0F : 1.0F));
    }

    @SubscribeEvent
    static void clientExtensions(RegisterClientExtensionsEvent e) {
        e.registerFluidType(new IClientFluidTypeExtensions() {
            private static final ResourceLocation STILL = ResourceLocation.withDefaultNamespace("block/water_still");
            private static final ResourceLocation FLOW = ResourceLocation.withDefaultNamespace("block/water_flow");
            private static final ResourceLocation FALL = EndOverhaul.id("block/void_tears_fall");

            private static boolean falls(net.minecraft.world.level.material.FluidState state) {
                return state.hasProperty(net.minecraft.world.level.material.FlowingFluid.FALLING) && state.getValue(net.minecraft.world.level.material.FlowingFluid.FALLING);
            }

            /** Falling tears catch the light: bright strands, in their own colour (scripts/tear-fall-texture.py). */
            @Override
            public ResourceLocation getFlowingTexture(net.minecraft.world.level.material.FluidState state, net.minecraft.world.level.BlockAndTintGetter getter, net.minecraft.core.BlockPos pos) {
                return falls(state) ? FALL : FLOW;
            }

            @Override
            public ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOW;
            }

            @Override
            public ResourceLocation getRenderOverlayTexture(net.minecraft.client.Minecraft mc) {
                return ResourceLocation.withDefaultNamespace("textures/misc/underwater.png");
            }

            @Override
            public int getTintColor() {
                return 0xE02A0E4A;
            }

            /**
             * Tears in a pool take their biome's water colour (the abyss cyan palette: Fen and Shelf pools glow
             * #3FE6D2, the Wastes' read navy), but one lit from its floor by a Teal Void Froglight glows wherever it is; the sea, below its level, and tears outside the End keep the void's own near-black violet.
             */
            @Override
            public int getTintColor(net.minecraft.world.level.material.FluidState state, net.minecraft.world.level.BlockAndTintGetter getter,
                    net.minecraft.core.BlockPos pos) {
                var level = net.minecraft.client.Minecraft.getInstance().level;
                if (level == null || level.dimension() != net.minecraft.world.level.Level.END
                        || pos.getY() < io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.SEA_LEVEL) return getTintColor();
                if (falls(state)) return 0xFFFFFFFF;
                int lit = io.github.rowena151.endoverhaul.config.LookConfig.TEARS_LIT.i();
                if (lit != 0 && litFromBelow(getter, pos)) return 0xE0000000 | lit;
                return 0xE0000000 | net.minecraft.client.renderer.BiomeColors.getAverageWaterColor(getter, pos) & 0xFFFFFF;
            }

            private static boolean litFromBelow(net.minecraft.world.level.BlockAndTintGetter getter, net.minecraft.core.BlockPos pos) {
                var at = new net.minecraft.core.BlockPos.MutableBlockPos();
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                    if (getter.getBlockState(at.setWithOffset(pos, x, -1, z)).is(io.github.rowena151.endoverhaul.registry.ModTearPond.TEAL_FROGLIGHT.get())) return true;
                return false;
            }
        }, ModFluids.VOID_TEARS_TYPE.get());
    }

    @SubscribeEvent
    static void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModEntities.THRESHOLD_KEEPER.get(), ThresholdKeeperRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModWeather.DRAGON_LIGHTNING.get(), DragonLightningRenderer::new);
        e.registerBlockEntityRenderer(io.github.rowena151.endoverhaul.registry.ModBlocks.THRESHOLD_FRAME_BE.get(), ThresholdFrameRenderer::new);
        e.registerBlockEntityRenderer(io.github.rowena151.endoverhaul.registry.ModRift.RIFT_GATE_BE.get(), RiftGateRenderer::new);
        e.registerBlockEntityRenderer(io.github.rowena151.endoverhaul.registry.ModLift.LIFT_PAD_BE.get(), LiftBeamRenderer::new);
        e.registerBlockEntityRenderer(io.github.rowena151.endoverhaul.registry.ModDomain.DRAGON_HEART_BE.get(), DragonHeartRenderer::new);
        e.registerBlockEntityRenderer(io.github.rowena151.endoverhaul.registry.ModDomain.CHAIN_POST_BE.get(), ChainPostRenderer::new);
        e.registerBlockEntityRenderer(io.github.rowena151.endoverhaul.registry.ModShelf.DRIFT_CRYSTAL_BE.get(), DriftCrystalRenderer::new);
        e.registerBlockEntityRenderer(io.github.rowena151.endoverhaul.registry.ModRelay.ENDER_RELAY_BE.get(), EnderRelayRenderer::new);
        e.registerBlockEntityRenderer(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_CORE_ENTITY.get(), TrialCoreRenderer::new);
        e.registerBlockEntityRenderer(io.github.rowena151.endoverhaul.registry.ModDungeons.TRIAL_VAULT_ENTITY.get(), TrialVaultRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModChains.CHAIN_SHOT.get(), ChainShotRenderer::new);
    }

    @SubscribeEvent
    static void firstRenderer(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModFirst.THE_FIRST.get(), TheFirstRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModDrifters.VOID_DRIFTER.get(), VoidDrifterRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModLith.LITH.get(), LithRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModGrazers.BREATH_GRAZER.get(), BreathGrazerRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModPuffwisps.PUFFWISP.get(), PuffwispRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModOnlookers.ONLOOKER.get(), OnlookerRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModYoungDragons.YOUNG_DRAGON.get(), YoungDragonRenderer::new); // docs/20
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYRAY.get(), SkyfishRenderer::skyray);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get(), SkyfishRenderer::moonfish);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYLANCE.get(), SkyfishRenderer::skylance);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModSkyfish.GLOAMFISH.get(), SkyfishRenderer::gloamfish);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModWaterKin.TIDERAY.get(), WaterKinRenderer.of("tideray", false));
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModWaterKin.BELLFISH.get(), WaterKinRenderer.of("bellfish", true));
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModWaterKin.DEEPWISP.get(), WaterKinRenderer.of("deepwisp", true));
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModWaterKin.REEDLANCE.get(), WaterKinRenderer.of("reedlance", false));
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModSkyLife.SKY_DRAGON.get(), SkyDragonRenderer::new); // docs/22
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModPrey.SCUTTER.get(), PreyRenderer::scutter);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModPrey.CHORUS_MOTH.get(), PreyRenderer::moth);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModPrey.SHARDMOLE.get(), PreyRenderer::shardmole);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModVariants.GALE_SCUTTER.get(), PreyRenderer::galeScutter);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModVariants.HUSHED_SCUTTER.get(), PreyRenderer::hushedScutter);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModVariants.STORM_SHARDMOLE.get(), PreyRenderer::stormShardmole);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModVariants.EGGSHELL_KNUCKLEBONE.get(), KnuckleboneRenderer::eggshell);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModVariants.HUSHED_PEELED.get(), PeeledRenderer::hushed);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM.get(), WyrmRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModVaulters.VAULTER.get(), VaulterRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModElderWyrms.ELDER_WYRM.get(), ElderWyrmRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_SHADOW.get(), WyrmShadowRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModBrewer.END_BREWER.get(), EndBrewerRenderer::brewer);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModBrewer.INGESTOR.get(), EndBrewerRenderer::ingestor);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModMotes.VOID_MOTE.get(), VoidMoteRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModHollow.HOLLOW.get(), HollowRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), PeeledRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModCustodian.CUSTODIAN.get(), CustodianRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModBosses.GREAT_CRAB.get(), GreatCrabRenderer::new); // 2026-12-25: bosses you call
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModBosses.CRAB_BOULDER.get(), CrabBoulderRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModBosses.THE_GATHERED.get(), GatheredRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModBosses.GATHERED_HAND.get(), GatheredRenderer.Hand::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModBosses.TRUE_WYRM.get(), TrueWyrmRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModCityFolk.STILLED.get(), StilledRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModCityFolk.CAST_OFF.get(), CastOffRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModCustodian.FALLEN_PLATE.get(), FallenPlateRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModMoult.RASP.get(), RaspRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModCityFolk.WICK.get(), WickRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModBoneShoals.KNUCKLEBONE.get(), KnuckleboneRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModCityFolk.YOKED.get(), YokedRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModAberrant.ABERRANT.get(), AberrantRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModShellless.SHELLLESS.get(), ShelllessRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModTearPond.TEAR_FROG.get(), TearFrogRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModTearPond.TEAR_CUBE.get(), TearCubeRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModCrawlers.CHORUS_CRAWLER.get(), ChorusCrawlerRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModCaves.SEAM_CRAWLER.get(), SeamCrawlerRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), SeamCrawlerRenderer::chainbound);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModUnder.CHIME_CRAWLER.get(), SeamCrawlerRenderer::chime);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.SHELLWARD.get(), ShellwardRenderer::new);
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void dragonRenderer(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) {
        // The Cluster Dragon's final model (GeckoLib).
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModMoult.EMPTY_SKIN.get(), EmptySkinRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModStarfall.FALLING_STAR.get(), FallingStarRenderer::new);
        e.registerEntityRenderer(io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get(), ClusterDragonRenderer::new);
    }

    /** The Dragonwing Elytra on players (both skins) and armour stands. */
    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void addLayers(net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers e) {
        for (var skin : e.getSkins()) {
            var r = e.getSkin(skin);
            if (r instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer lr) lr.addLayer(new DragonwingLayer(lr, e.getEntityModels()));
        }
        // A Decaying City shulker's cracked shell.
        var shulker = e.getRenderer(net.minecraft.world.entity.EntityType.SHULKER);
        if (shulker instanceof net.minecraft.client.renderer.entity.ShulkerRenderer sr) sr.addLayer(new CrackedShellLayer(sr));
        var stand = e.getRenderer(net.minecraft.world.entity.EntityType.ARMOR_STAND);
        if (stand instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer lr) lr.addLayer(new DragonwingLayer(lr, e.getEntityModels()));
        // With Entity Texture Features: its emissive layers on our GeckoLib mobs (it draws them on vanilla models only).
        io.github.rowena151.endoverhaul.compat.OptionalMod.run(io.github.rowena151.endoverhaul.compat.EtfPack.MODID, "glow on its variants",
                () -> io.github.rowena151.endoverhaul.compat.EtfGlowLayer.addTo(e));
    }

    @SubscribeEvent
    static void itemColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item e) {
        // A potion clump takes its potion's colour on its overlay layer.
        e.register((stack, layer) -> layer != 1 ? -1 : 0xFF000000 | stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
                net.minecraft.world.item.alchemy.PotionContents.EMPTY).getColor(), io.github.rowena151.endoverhaul.registry.ModBrewer.POTION_CLUMP.get());
        // A bottled culture's liquid takes its ingredient's colour.
        e.register((stack, layer) -> {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            return layer != 0 || level == null ? -1 : 0xFF000000 | io.github.rowena151.endoverhaul.brewer.Cultures.color(level, io.github.rowena151.endoverhaul.brewer.Cultures.real(stack));
        }, io.github.rowena151.endoverhaul.registry.ModBrewer.BOTTLED_CULTURE.get());
        // A Void Altar in hand has no rune yet: its crystal is a worn one's.
        e.register((stack, layer) -> layer == 0 ? 0xFF000000 | io.github.rowena151.endoverhaul.enchant.AltarColours.WORN : -1,
                io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ALTAR_ITEM.get());
    }

    @SubscribeEvent
    static void blockColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block e) {
        // A Void Altar's crystal shows the colour of the enchantment its rune names.
        e.register((state, level, pos, tint) -> {
            if (tint != 0) return -1;
            if (level != null && pos != null && level.getBlockEntity(pos) instanceof io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity altar)
                return 0xFF000000 | altar.crystalColour();
            return 0xFF000000 | (state.getValue(io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT)
                    ? io.github.rowena151.endoverhaul.enchant.AltarColours.SPENT : io.github.rowena151.endoverhaul.enchant.AltarColours.WORN);
        }, io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ALTAR.get());
        // A cauldron or a Breathbloom of an Ingestor's culture: the culture's colour.
        e.register((state, level, pos, tint) -> {
            var world = net.minecraft.client.Minecraft.getInstance().level;
            return tint == 0 && world != null && level != null && pos != null && level.getBlockEntity(pos) instanceof io.github.rowena151.endoverhaul.brewer.CultureCauldronBlockEntity be
                    ? 0xFF000000 | io.github.rowena151.endoverhaul.brewer.Cultures.color(world, be.culture()) : -1;
        }, io.github.rowena151.endoverhaul.registry.ModBrewer.CULTURE_CAULDRON.get(), io.github.rowena151.endoverhaul.registry.ModBrewer.CULTURE_BLOOM.get());
        // Seeped Sculk: vanilla sculk with the First's violet through it.
        e.register((state, level, pos, tint) -> tint == 0 ? 0xFFC9A6F2 : -1, io.github.rowena151.endoverhaul.registry.ModRift.SEEPED_SCULK.get());
    }

    @SubscribeEvent
    static void dimensionEffects(net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent e) {
        LatticeClient.effects(e);
        // The End's own sky and fog colour (client/AbyssSky) and the weather's light in the dark (T14).
        e.register(net.minecraft.world.level.dimension.BuiltinDimensionTypes.END_EFFECTS, new WeatherClient.EndEffects());
    }

    @SubscribeEvent
    static void particles(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.EMBER_MOTE.get(), sprites -> new WeatherParticle.Provider(sprites, false));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.STAR_MOTE.get(), sprites -> new WeatherParticle.Provider(sprites, false));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.SLOUGH_FLAKE.get(), SloughFlake.Provider::new);
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.WIND_DUST.get(), sprites -> new WindDust.Provider(sprites, 0.98F, 0.98F, 0.86F));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.WIND_ASH.get(), sprites -> new WindDust.Provider(sprites, 0.62F, 0.5F, 0.8F));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.STORM_DUST.get(), sprites -> new StormParticle.Provider(sprites, false));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.RAY_WAKE.get(), sprites -> new CarryView.Mote.Provider(sprites, false));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.MOON_BUBBLE.get(), sprites -> new CarryView.Mote.Provider(sprites, true));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.STORM_SPARK.get(), sprites -> new StormParticle.Provider(sprites, true));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModGrowth.PETAL.get(), PetalParticle.Provider::new);
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModGrowth.DRIFT_MOTE.get(), DriftMoteParticle.Provider::new);
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.LIFE_ASH.get(), sprites -> new LifeParticle.Provider(sprites, false));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.LIFE_MOTE.get(), sprites -> new LifeParticle.Provider(sprites, true));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.THERMAL_SMOKE.get(), ThermalSmokeParticle.Provider::new);
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.TEAR_DRIP.get(), TearDripParticle.Provider::new);
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.SKY_BUBBLE.get(), SkyBubbleParticle.Provider::new);
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.SWARM_MOTE.get(), sprites -> new WeatherParticle.Provider(sprites, true));
        // All dragon's breath is abyss cyan (one colour rule, Dec 21): the dragon's attacks, and vanilla's own breath
        // particle wherever it shows (lingering clouds, fireball pools, the breath in the air). Only its colour changes
        // here, on the client: a cloud still holds vanilla's particle, so a bottle fills from it as before.
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.ABYSS_BREATH.get(), EndOverhaulClient::breath);
        e.registerSpriteSet(net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, EndOverhaulClient::breath);
        e.registerSpecial(io.github.rowena151.endoverhaul.registry.ModWeather.DRAWN_GRIT.get(), (o, level, x, y, z, vx, vy, vz) -> DrawnGrit.at(level, x, y, z, vx, vy, vz));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.DRAWN_AIR.get(),
                sprites -> (o, level, x, y, z, vx, vy, vz) -> DrawnAir.breath(level, x, y, z, vx, vy, vz, sprites));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.DRAWN_SPARK.get(),
                sprites -> (o, level, x, y, z, vx, vy, vz) -> DrawnAir.spark(level, x, y, z, vx, vy, vz, sprites));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(),
                sprites -> (o, level, x, y, z, vx, vy, vz) -> new VoidSpark(level, x, y, z, vx, vy, vz, sprites));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.PINNED_SPARK.get(),
                sprites -> (o, level, x, y, z, vx, vy, vz) -> new VoidSpark(level, x, y, z, 0, io.github.rowena151.endoverhaul.config.LookConfig.SPARK_PINNED_RISE.get(), 0, sprites));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.TEAR_SPRAY.get(),
                sprites -> (o, level, x, y, z, vx, vy, vz) -> new TearSpray(level, x, y, z, vx, vy, vz, sprites));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.WELL_LIGHT.get(),
                sprites -> (o, level, x, y, z, vx, vy, vz) -> new WellLight(level, x, y, z, sprites));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.BILLOW.get(),
                sprites -> {
                    Billow.shapes = sprites;
                    return (o, level, x, y, z, vx, vy, vz) -> Billow.breath(level, x, y, z, vx, vy, vz);
                });
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.WELL_HAZE.get(),
                sprites -> {
                    Haze.shapes = sprites;
                    return (o, level, x, y, z, vx, vy, vz) -> Haze.well(level, x, y, z, vx, vy, vz);
                });
        e.registerSpriteSet(net.minecraft.core.particles.ParticleTypes.END_ROD, sprites -> (o, level, x, y, z, vx, vy, vz) -> new ClearSparkle(level, x, y, z, vx, vy, vz, sprites));
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.STIR.get(), sprites -> (o, level, x, y, z, vx, vy, vz) -> {
            StirFx.spawn(level, x, y, z, o, sprites);
            return null; // it is only the bits it breaks into
        });
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.CHAIN_REAR.get(),
                sprites -> (o, level, x, y, z, vx, vy, vz) -> ChainRear.of(level, x, y, z, o));
        // A mote in a palette colour (a chain's gold): dust, but full-bright so it shows in the End's dark.
        e.registerSpriteSet(io.github.rowena151.endoverhaul.registry.ModWeather.MARK.get(), sprites -> (o, level, x, y, z, vx, vy, vz) ->
                new net.minecraft.client.particle.DustParticle(level, x, y, z, vx, vy, vz, new net.minecraft.core.particles.DustParticleOptions(o.color(), o.scale()), sprites) {
                    @Override
                    protected int getLightColor(float partial) {
                        return 0xF000F0;
                    }
                });
    }

    /** Vanilla's dragon breath particle in the palette's cyan ({@code look.breath}). */
    private static net.minecraft.client.particle.ParticleProvider<net.minecraft.core.particles.SimpleParticleType> breath(net.minecraft.client.particle.SpriteSet sprites) {
        var breath = new net.minecraft.client.particle.DragonBreathParticle.Provider(sprites);
        return (o, level, x, y, z, vx, vy, vz) -> {
            // right in front of the camera; these are small, so only close by, and a pool at your feet stays whole
            if (!Billow.leaves(x, y, z, vx, vy, vz) && level.random.nextFloat() >= Billow.clear(x, y, z, 0.4F)) return null;
            var p = breath.createParticle(net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, level, x, y, z, vx, vy, vz);
            if (p == null) return null;
            int a = io.github.rowena151.endoverhaul.config.LookConfig.BREATH_FROM.i(), b = io.github.rowena151.endoverhaul.config.LookConfig.BREATH_TO.i();
            float t = level.random.nextFloat();
            p.setColor(net.minecraft.util.Mth.lerp(t, (a >> 16 & 255), (b >> 16 & 255)) / 255F, net.minecraft.util.Mth.lerp(t, (a >> 8 & 255), (b >> 8 & 255)) / 255F,
                    net.minecraft.util.Mth.lerp(t, (a & 255), (b & 255)) / 255F);
            return p;
        };
    }

    @SubscribeEvent
    static void musicBook(net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) EndMusic::load);
        e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> QuickCubes.forget());
    }

    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        ClientTour.registerIfEnabled();
        PartyBot.registerIfEnabled();
        LatticeClient.register();
        BlockAir.register(); // before everything that asks it which blocks are near
        GroveFog.register();
        StormFog.register();
        StormMist.register();
        WeatherClient.register();
        WeatherSounds.register();
        DeepSounds.register();
        GroveAmbience.register();
        AmbientBeds.register(); // the biomes' beds make room for the music
        PatchBiomeAmbience.register();
        OpenAir.register(); // the open biomes: gusts, dust, glints
        KelpAmbience.register();
        FenAmbience.register(); // docs/20: the Breath Fen's air
        CaveAir.register(); // docs/21: the cave biomes' air
        BreachAir.register(); // docs/21: a Deep Breach breathing
        ChainRear.register();
        CrystalSong.register(); // docs/21: a Crystal Hollow's giant crystals ringing
        HeartPulse.register(); // docs/21: a cradled Heart's beat running through its Heartvein
        EndMusic.register();
        SkyRenderer.register();
        FirstSightClient.register();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post tick) -> {
            var mc = net.minecraft.client.Minecraft.getInstance(); // footsteps and wingbeats of the big creatures not on screen
            if (mc.level != null && !mc.isPaused()) mc.level.entitiesForRendering().forEach(io.github.rowena151.endoverhaul.sound.MotionSounds::tick);
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post tick) -> {
            var mc = net.minecraft.client.Minecraft.getInstance(); // last of all: everything has moved, and now whoever stands on it does
            if (mc.level != null && mc.player != null && !mc.isPaused()) io.github.rowena151.endoverhaul.boss.WyrmBack.client(mc.player);
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut out) -> io.github.rowena151.endoverhaul.boss.WyrmBack.leave());
        // the world that is left tells its creatures nothing
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.LevelEvent.Unload gone) -> {
            if (gone.getLevel().isClientSide()) io.github.rowena151.endoverhaul.boss.WyrmBack.leave();
        });
        TripClient.register(); // the First-sight trip (2026-12-21): End horizon figures, the charge pings, the price on the XP bar
        UpfallClient.register(); // change plan 2026-12-20 (E2): flipped gravity
        WaymastLampsClient.register(); // Dec 21: the Waymast lamps
        // The sea's wash and stars first: they share BreathSky's and DomeEdge's stage and none writes depth, so the clouds
        // and the dome wall must draw over them.
        FarLand.register(); // docs/14: Distant Horizons' far land hides and is hidden by what follows
        PackPass.register();
        TearsView.register(); // eyes under Void Tears; before CloseFog, which keeps its fog under packs
        CloseFog.register(); // docs/14: our own fogs, kept under Distant Horizons and shader packs
        PackGlow.register();
        SharedLamps.register(); // the End's many glowing blocks, under packs that trace each one
        ShaftBeams.register(); // the beams in an End City's towers
        DragonShade.register(); // Dec 23: a dragon's shadow, on the land: every sheet, veil and cloud below draws over it
        VoidSurface.register();
        TallCull.register();
        LightShafts.register();
        WaterShafts.register();
        WaterSheen.register(); // after VoidSurface: the water hangs over it
        DeepVeil.register(); // plan Dec 21: the veil over the deep layer
        Starveil.register(); // docs/22: the Starveil over the sky layer
        EndLight.register(); // Dec 22: the light on the land
        CreatureAir.register(); // Dec 22: grit, wakes and wing dust
        SmallSounds.register(); // Dec 22: breath, stirs and murmurs between a creature's calls
        LongSounds.register(); // Dec 23: the long sound under them, for a creature that has one
        ClipFalls.register(); // Dec 23: the thud and dust of a dragon's tail and feet
        AbyssSky.register(); // polish Dec 21: the End's abyss-cyan sky and fog
        BreathSky.register();
        Starveil.registerOver(); // from over the veil the storm lies under it: the sheet goes on top
        SkyStorms.register(); // docs/22: the storm banks that drift through the sky layer, over the veil
        ThermalView.register(); // docs/22: the Breath Thermals
        CarryView.register(); // docs/22: what it looks like to be carried by skyfish
        MigrationView.register(); // docs/22: the migration routes' currents
        StarfallView.register(); // docs/11: Starfall
        RayView.register(); // 2026-12-28: beams, breath and waves
        WaitingLight.register(); // a Wyrm's lit jaws and an Onlooker's beam, under a shader pack: after the clouds, which then hide what is behind them
        CrystalHalo.register(); // Dec 23: the light round End Crystals
        PartingView.register(); // Dec 23: creatures seen to go
        DrifterTrail.register(); // a gliding Void Drifter's trails
        DomeEdge.register();
        io.github.rowena151.endoverhaul.compat.SpyglassImprovementsCompat.register();
        e.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModFluids.VOID_TEARS.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(io.github.rowena151.endoverhaul.registry.ModDeadLattice.DEAD_PORTAL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(io.github.rowena151.endoverhaul.registry.ModStray.STRAY_DOOR.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_VOID_TEARS.get(), RenderType.translucent());
            EndInstrumentsClient.register();
            // The Draconic Compass turns like a lodestone compass towards the target the server keeps on it.
            net.minecraft.client.renderer.item.ItemProperties.register(io.github.rowena151.endoverhaul.registry.ModItems.DRACONIC_COMPASS.get(),
                    ResourceLocation.withDefaultNamespace("angle"), new net.minecraft.client.renderer.item.CompassItemPropertyFunction((level, stack, entity) -> {
                        var t = stack.get(net.minecraft.core.component.DataComponents.LODESTONE_TRACKER);
                        return t == null ? null : t.target().orElse(null);
                    }));
        });
    }
}
