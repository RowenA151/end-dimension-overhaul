package io.github.rowena151.endoverhaul.registry;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.weather.DomainWeather;
import io.github.rowena151.endoverhaul.weather.DragonLightning;
import io.github.rowena151.endoverhaul.weather.MoteLightBlock;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Domain weather (T14): the storm's purple lightning, the weather's particles, and a caught mote set down as a light. */
public final class ModWeather {
    private ModWeather() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, EndOverhaul.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EndOverhaul.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<DragonLightning>> DRAGON_LIGHTNING = ENTITIES.register("dragon_lightning",
            () -> EntityType.Builder.<DragonLightning>of(DragonLightning::new, MobCategory.MISC).noSave().sized(0.0F, 0.0F).clientTrackingRange(16)
                    .updateInterval(Integer.MAX_VALUE).build("dragon_lightning"));

    /** A puff of a Breath Thermal's smoke. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> THERMAL_SMOKE = PARTICLES.register("thermal_smoke", () -> new SimpleParticleType(true));
    /** A dry flake of shed dragon skin turning over as it falls (the Moult's air, docs/22). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SLOUGH_FLAKE = PARTICLES.register("slough_flake", () -> new SimpleParticleType(false));
    /** An Ember Fall's warm drifting mote. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EMBER_MOTE = PARTICLES.register("ember_mote", () -> new SimpleParticleType(false));
    /** A still, soft point of starlight in the air of the Starward Shoals. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STAR_MOTE = PARTICLES.register("star_mote", () -> new SimpleParticleType(false));
    /** A Mote Swarm's glowing river light (also the glint of a mote set down as a light). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SWARM_MOTE = PARTICLES.register("swarm_mote", () -> new SimpleParticleType(false));
    /** Dust on the open land's wind (Dec 22): it streams the way it is pushed and fades. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WIND_DUST = PARTICLES.register("wind_dust", () -> new SimpleParticleType(false));
    /** The same over dark ground: ash off the Obsidian Wastes. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WIND_ASH = PARTICLES.register("wind_ash", () -> new SimpleParticleType(false));
    /** Dust a Dragon Storm's wind carries off the ground, and the sparks of its lightning (client/StormGround). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STORM_DUST = PARTICLES.register("storm_dust", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STORM_SPARK = PARTICLES.register("storm_spark", () -> new SimpleParticleType(true));
    /** A Skyray's wingtip drawing a thread of light, and a Moonfish's bubble, while they carry a glider (client/CarryView). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RAY_WAKE = PARTICLES.register("ray_wake", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MOON_BUBBLE = PARTICLES.register("moon_bubble", () -> new SimpleParticleType(true));
    /** Ash off a block whose life goes, and a mote off one that wakes (life/LifeCatchup). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LIFE_ASH = PARTICLES.register("life_ash", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LIFE_MOTE = PARTICLES.register("life_mote", () -> new SimpleParticleType(false));
    /** A Void Tear dripping from Weeping Stone (gallery finding 18, Dec 21: they dripped water blue). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TEAR_DRIP = PARTICLES.register("tear_drip", () -> new SimpleParticleType(false));
    /** One of the little bubbles a Moonfish bursts into: it wobbles upward and pops by itself (Rowen 2026-12-22). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SKY_BUBBLE = PARTICLES.register("sky_bubble", () -> new SimpleParticleType(false));
    /** The dragon's attack breath in the palette (abyss cyan to pale), drawn like vanilla's magenta dragon breath (polish Dec 21). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ABYSS_BREATH = PARTICLES.register("abyss_breath", () -> new SimpleParticleType(false));
    /** A full-bright mote in any colour: the gold off a chain (dragon/MarkParticle). */
    public static final DeferredHolder<ParticleType<?>, ParticleType<io.github.rowena151.endoverhaul.dragon.MarkParticle>> MARK = PARTICLES.register("mark",
            io.github.rowena151.endoverhaul.dragon.MarkParticle::type);
    /** The void at work: vanilla's reversed portal mote, but bright enough for the End's dark (client/VoidSpark). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VOID_SPARK = PARTICLES.register("void_spark", () -> new SimpleParticleType(false));
    /** The same off someone Pinned: a game effect hands its particle no real speed, so this one only drifts up (client). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PINNED_SPARK = PARTICLES.register("pinned_spark", () -> new SimpleParticleType(false));
    /** A drop of the tear sea thrown up by a Void Drifter (client/CreatureAir). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TEAR_SPRAY = PARTICLES.register("tear_spray", () -> new SimpleParticleType(false));
    /** The shaft of light over a well that answers (client/WellLight). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WELL_LIGHT = PARTICLES.register("well_light", () -> new SimpleParticleType(true));

    /** A billow of the dragon's burning breath (client/Billow). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BILLOW = PARTICLES.register("billow", () -> new SimpleParticleType(true));

    /** What a creature's power does to the ground and air round it (fx/Stir, client/StirFx). */
    public static final DeferredHolder<ParticleType<?>, ParticleType<io.github.rowena151.endoverhaul.fx.StirParticle>> STIR = PARTICLES.register("stir",
            io.github.rowena151.endoverhaul.fx.StirParticle::type);

    /** A tower crystal's chain uncoiling before it is thrown (chain/ChainWard, client/ChainRear). */
    public static final DeferredHolder<ParticleType<?>, ParticleType<io.github.rowena151.endoverhaul.fx.ChainRearParticle>> CHAIN_REAR = PARTICLES.register("chain_rear",
            io.github.rowena151.endoverhaul.fx.ChainRearParticle::type);

    /** The haze that hangs over a First's well and pours from the First who sank or turned: soft and dark (client/Billow). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WELL_HAZE = PARTICLES.register("well_haze", () -> new SimpleParticleType(false));

    /** Air a Breath Grazer sucks in: flies to its mouth (client/DrawnAir). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DRAWN_AIR = PARTICLES.register("drawn_air", () -> new SimpleParticleType(true));

    /** The same in a void spark's violet: what gathers in an arm drawn back, or pours across ahead of a blink. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DRAWN_SPARK = PARTICLES.register("drawn_spark", () -> new SimpleParticleType(true));

    /** A bit of the block it starts on, sucked in the same way (client/DrawnGrit). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DRAWN_GRIT = PARTICLES.register("drawn_grit", () -> new SimpleParticleType(true));

    public static final DeferredBlock<MoteLightBlock> MOTE_LIGHT = BLOCKS.register("mote_light",
            () -> new MoteLightBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).instabreak().noOcclusion().sound(ModSounds.MOTE_LIGHT)
                    .lightLevel(s -> io.github.rowena151.endoverhaul.config.EndOverhaulConfig.moteLightLevel()).pushReaction(PushReaction.DESTROY)));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        BLOCKS.register(bus);
        DomainWeather.register(bus);
    }
}
