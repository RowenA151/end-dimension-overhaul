package io.github.rowena151.endoverhaul.alive;

import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.mixin.EnderManTeleportInvoker;
import io.github.rowena151.endoverhaul.mixin.ShulkerPeekInvoker;
import io.github.rowena151.endoverhaul.pinstone.Dodge;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.endfolk.EndermanArts;
import io.github.rowena151.endoverhaul.endfolk.Gestures;
import io.github.rowena151.endoverhaul.endfolk.ShulkerKin;
import io.github.rowena151.endoverhaul.fray.Feuds;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModCustodian;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModPeeled;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.wick.Wick;
import io.github.rowena151.endoverhaul.yoked.Yoked;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/**
 * What creatures of different kinds do when they meet (Rowen 2026-12-22: more between creatures, the most unique of it
 * between those that seldom meet). One row a pair; the rarer the meeting, the likelier something comes of it, so
 * somebody who comes on such a pair sees it. Nobody is hurt, and nothing is gained by it.
 */
public final class Encounters {
    private Encounters() {}

    /** One act: ticked every tick until it says it is over. {@code t} counts from the start. */
    private interface Act {
        boolean tick(Meet g, PathfinderMob me, LivingEntity o, int t);
    }

    /**
     * @param range blocks within which {@code who} notices {@code whom}
     * @param every about how many ticks near one before it begins: long for pairs that share a biome, short for a rare meeting
     */
    public record Row(String name, EntityType<?> who, EntityType<?> whom, int range, int every, BiPredicate<PathfinderMob, LivingEntity> when, Act act) {}

    @Nullable private static List<Row> rows;

    public static List<Row> rows() {
        if (rows == null) rows = List.of(
                // neighbours
                new Row("wake", ModPrey.SCUTTER.get(), ModGrazers.BREATH_GRAZER.get(), 14, 700, (a, b) -> true, Encounters::wake),
                new Row("orbs", ModPrey.CHORUS_MOTH.get(), ModGrazers.BREATH_GRAZER.get(), 14, 500, (a, b) -> !((ChorusMoth) a).resting(), Encounters::circle),
                new Row("brew", ModPrey.CHORUS_MOTH.get(), ModBrewer.END_BREWER.get(), 12, 200, (a, b) -> !((ChorusMoth) a).resting() && ((EndBrewer) b).state() == EndBrewer.BREWING, Encounters::circle),
                new Row("bowls", ModBrewer.END_BREWER.get(), ModBrewer.END_BREWER.get(), 9, 1400, BrewMeetings::pair, BrewMeetings::bowls),
                new Row("bend", ModBrewer.END_BREWER.get(), ModBrewer.INGESTOR.get(), 10, 1600, BrewMeetings::under, BrewMeetings::bend),
                new Row("lift", EntityType.ENDERMAN, ModPrey.SCUTTER.get(), 12, 2400, (a, b) -> !b.isBaby() && awake(b) && !((Scutter) b).curled() && FarMeetings.gentle(a) && FarMeetings.inReach(a, b), FarMeetings::lift),
                new Row("stroke", EntityType.ENDERMAN, ModGrazers.BREATH_GRAZER.get(), 12, 2400, (a, b) -> !b.isBaby() && awake(b) && FarMeetings.gentle(a) && FarMeetings.inReach(a, b), FarMeetings::stroke),
                new Row("comb", ModCrawlers.CHORUS_CRAWLER.get(), ModCrawlers.CHORUS_CRAWLER.get(), 8, 700, (a, b) -> a != b && !a.isBaby() && b.isBaby() && awake(b) && a.onGround() && b.onGround() && Math.abs(b.getY() - a.getY()) < 1.5, Encounters::comb),
                new Row("teach", ModCaves.SEAM_CRAWLER.get(), ModCaves.SEAM_CRAWLER.get(), 9, 500, (a, b) -> a != b && !((SeamCrawler) a).isHatchling() && ((SeamCrawler) b).isHatchling() && awake(b) && ((SeamCrawler) b).getTarget() == null
                        && Math.abs(b.getY() - a.getY()) < 1.5, Encounters::teach),
                new Row("wrestle", ModVaulters.VAULTER.get(), ModVaulters.VAULTER.get(), 9, 900, MountMeetings::match, MountMeetings::wrestle),
                new Row("hoops", ModVaulters.VAULTER.get(), ModVaulters.VAULTER.get(), 10, 500, MountMeetings::lesson, MountMeetings::hoops),
                new Row("brows", ModGrazers.BREATH_GRAZER.get(), ModGrazers.BREATH_GRAZER.get(), 10, 900, MountMeetings::brows, MountMeetings::brows),
                new Row("creep", ModCrawlers.CHORUS_CRAWLER.get(), ModPrey.CHORUS_MOTH.get(), 9, 300, (a, b) -> ((ChorusMoth) b).resting() && Math.abs(b.getY() - a.getY()) < 3, Encounters::creep),
                new Row("spar", ModCaves.SEAM_CRAWLER.get(), ModCaves.SEAM_CRAWLER.get(), 9, 1200, CrawlerMeetings::pair, CrawlerMeetings::spar),
                new Row("tend", io.github.rowena151.endoverhaul.registry.ModUnder.CHIME_CRAWLER.get(), io.github.rowena151.endoverhaul.registry.ModUnder.CHIME_CRAWLER.get(), 8, 1400, CrawlerMeetings::pair, CrawlerMeetings::tend),
                new Row("tread", io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), 9, 900, CrawlerMeetings::pair, CrawlerMeetings::tread),
                new Row("antennae", ModCrawlers.CHORUS_CRAWLER.get(), ModCrawlers.CHORUS_CRAWLER.get(), 8, 1100, CrawlerMeetings::pair, CrawlerMeetings::antennae),
                new Row("tug", ModBoneShoals.KNUCKLEBONE.get(), ModBoneShoals.KNUCKLEBONE.get(), 8, 1300, CrawlerMeetings::pair, CrawlerMeetings::tug),
                new Row("fence", ModPrey.SCUTTER.get(), ModPrey.SCUTTER.get(), 7, 1200, SmallMeetings::pair, SmallMeetings::fence),
                new Row("clamber", ModPrey.SCUTTER.get(), ModPrey.SCUTTER.get(), 7, 1600, SmallMeetings::pair, SmallMeetings::clamber),
                new Row("tussle", ModPrey.SHARDMOLE.get(), ModPrey.SHARDMOLE.get(), 8, 1000, SmallMeetings::pair, SmallMeetings::tussle),
                new Row("spiral", ModPrey.CHORUS_MOTH.get(), ModPrey.CHORUS_MOTH.get(), 8, 900, (a, b) -> a != b && !a.isBaby() && !b.isBaby() && !((ChorusMoth) a).resting() && !((ChorusMoth) b).resting(), SmallMeetings::spiral),
                new Row("under", ModShellless.SHELLLESS.get(), ModShellless.SHELLLESS.get(), 7, 1200, CityMeetings::level, CityMeetings::under),
                new Row("lodger", ModShellless.SHELLLESS.get(), io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.SHELLWARD.get(), 10, 500, (a, b) -> CityMeetings.level(a, b) && !ShulkerKin.knocking(a) && ((io.github.rowena151.endoverhaul.entity.Shellward) b).calm(), CityMeetings::lodger),
                new Row("porter", ModCityFolk.WICK.get(), ModCityFolk.YOKED.get(), 10, 700, CityMeetings::free, CityMeetings::porter),
                new Row("palms", ModCityFolk.STILLED.get(), ModCityFolk.STILLED.get(), 9, 900, CityMeetings::free, CityMeetings::palms),
                new Row("inspect", ModCustodian.CUSTODIAN.get(), ModCityFolk.STILLED.get(), 12, 700, CityMeetings::inspects, CityMeetings::inspect),
                // in the Overworld, where somebody has brought one
                new Row("nose", EntityType.FOX, ModPrey.SCUTTER.get(), 12, 200, (a, b) -> !b.isBaby() && !a.isSleeping(), Encounters::nose),
                new Row("stalk", EntityType.CAT, ModPrey.CHORUS_MOTH.get(), 10, 120, (a, b) -> !((net.minecraft.world.entity.animal.Cat) a).isInSittingPose() && ((ChorusMoth) b).resting() && Math.abs(b.getY() - a.getY()) < 3, Encounters::creep),
                new Row("slime", ModVaulters.VAULTER.get(), EntityType.SLIME, 10, 80, (a, b) -> a.isBaby() && ((net.minecraft.world.entity.monster.Slime) b).getSize() == 1, Encounters::pounce),
                new Row("fetch", EntityType.WOLF, ModBoneShoals.KNUCKLEBONE.get(), 12, 80, (a, b) -> !a.isBaby() && !((Knucklebone) b).moving() && ((Knucklebone) b).getTarget() == null, FarMeetings::fetch),
                new Row("brood", EntityType.CHICKEN, ModPrey.SCUTTER.get(), 10, 120, (a, b) -> !a.isBaby() && !b.isBaby() && awake(b), FarMeetings::brood),
                new Row("mirror", EntityType.ARMADILLO, ModPrey.SCUTTER.get(), 10, 80, (a, b) -> !a.isBaby() && awake(b), FarMeetings::mirror),
                new Row("waltz", EntityType.BEE, ModPrey.CHORUS_MOTH.get(), 10, 120, (a, b) -> !((net.minecraft.world.entity.animal.Bee) a).isAngry() && !((ChorusMoth) b).resting(), FarMeetings::waltz),
                new Row("hearth", EntityType.CAT, ModCityFolk.WICK.get(), 10, 160, (a, b) -> ((Wick) b).isOpen() && ((Wick) b).calm(), FarMeetings::hearth),
                new Row("flower", EntityType.IRON_GOLEM, ModCityFolk.STILLED.get(), 12, 100, (a, b) -> ((Stilled) b).isFree() && ((Stilled) b).calm(), FarMeetings::flower),
                new Row("duet", ModTearPond.TEAR_FROG.get(), EntityType.FROG, 12, 100, (a, b) -> !a.isBaby() && !b.isBaby() && !a.isInWater() && !b.isInWater() && !((TearFrog) a).chorus().hushed(), FarMeetings::duet),
                new Row("race", EntityType.DOLPHIN, io.github.rowena151.endoverhaul.registry.ModWaterKin.TIDERAY.get(), 14, 200, (a, b) -> a.isInWater() && b.isInWater() && !((io.github.rowena151.endoverhaul.waterkin.Tideray) b).resting(), Encounters::race),
                // seldom met
                new Row("vault", ModVaulters.VAULTER.get(), ModGrazers.BREATH_GRAZER.get(), 14, 160, (a, b) -> !a.isBaby() && !((Vaulter) a).isTame() && b.getY() - a.getY() < 3, Encounters::vault),
                new Row("pounce", ModVaulters.VAULTER.get(), ModTearPond.TEAR_CUBE.get(), 10, 80, (a, b) -> a.isBaby() && ((TearCube) b).getSize() == 1, Encounters::pounce),
                new Row("snap", ModPrey.CHORUS_MOTH.get(), ModTearPond.TEAR_FROG.get(), 10, 120, (a, b) -> !b.isBaby() && !b.isInWater() && !((TearFrog) b).inTears(), FarMeetings::snap),
                new Row("bob", ModPrey.SCUTTER.get(), ModPuffwisps.PUFFWISP.get(), 10, 120, (a, b) -> !((Puffwisp) b).giant() && ((Puffwisp) b).skyHome() == null && awake(b) && b.getY() > a.getY() && b.getY() - a.getY() < 5, FarMeetings::bob),
                new Row("whack", ModVaulters.VAULTER.get(), ModPrey.SHARDMOLE.get(), 10, 80, (a, b) -> a.isBaby() && awake(b), FarMeetings::whack),
                // the deep's own
                new Row("wrestle", ModTearPond.TEAR_FROG.get(), ModTearPond.TEAR_FROG.get(), 7, 1200, WaterMeetings::bothSit, WaterMeetings::wrestle),
                new Row("bench", ModTearPond.TEAR_FROG.get(), ModTearPond.TEAR_FROG.get(), 9, 900, WaterMeetings::bothSit, WaterMeetings::bench),
                new Row("round", ModPuffwisps.PUFFWISP.get(), ModPuffwisps.PUFFWISP.get(), 10, 900, WaterMeetings::bothSmall, WaterMeetings::round),
                new Row("trail", io.github.rowena151.endoverhaul.registry.ModWaterKin.TIDERAY.get(), io.github.rowena151.endoverhaul.registry.ModWaterKin.TIDERAY.get(), 10, 900, WaterMeetings::bothLoose, WaterMeetings::trail),
                new Row("trail", io.github.rowena151.endoverhaul.registry.ModWaterKin.BELLFISH.get(), io.github.rowena151.endoverhaul.registry.ModWaterKin.BELLFISH.get(), 10, 900, WaterMeetings::bothLoose, WaterMeetings::trail),
                new Row("trail", io.github.rowena151.endoverhaul.registry.ModWaterKin.REEDLANCE.get(), io.github.rowena151.endoverhaul.registry.ModWaterKin.REEDLANCE.get(), 10, 900, WaterMeetings::bothLoose, WaterMeetings::trail),
                new Row("beats", io.github.rowena151.endoverhaul.registry.ModWaterKin.DEEPWISP.get(), io.github.rowena151.endoverhaul.registry.ModWaterKin.DEEPWISP.get(), 10, 900, WaterMeetings::bothLoose, WaterMeetings::beats),
                new Row("trail", io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get(), io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get(), 10, 1500, WaterMeetings::bothLoose, WaterMeetings::trail),
                new Row("trail", io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYLANCE.get(), io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYLANCE.get(), 10, 1500, WaterMeetings::bothLoose, WaterMeetings::trail),
                new Row("trail", io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYRAY.get(), io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYRAY.get(), 10, 1500, WaterMeetings::bothLoose, WaterMeetings::trail),
                new Row("trail", io.github.rowena151.endoverhaul.registry.ModSkyfish.GLOAMFISH.get(), io.github.rowena151.endoverhaul.registry.ModSkyfish.GLOAMFISH.get(), 10, 1500, WaterMeetings::bothLoose, WaterMeetings::trail),
                new Row("ferry", ModTearPond.TEAR_FROG.get(), ModBoneShoals.KNUCKLEBONE.get(), 12, 200, (a, b) -> !a.isBaby() && !a.isInWater() && !((TearFrog) a).inTears() && !((Knucklebone) b).moving() && !((Knucklebone) b).shut()
                        && ((Knucklebone) b).getTarget() == null && Math.abs(b.getY() - a.getY()) < 3, FarMeetings::ferry),
                new Row("lead", io.github.rowena151.endoverhaul.registry.ModVariants.HUSHED_PEELED.get(), ModPeeled.PEELED.get(), 14, 300, (a, b) -> ((io.github.rowena151.endoverhaul.variant.HushedPeeled) a).calm() && ((EnderMan) b).getTarget() == null
                        && Math.abs(b.getY() - a.getY()) < 3, FarMeetings::lead),
                new Row("reach", ModPeeled.PEELED.get(), io.github.rowena151.endoverhaul.registry.ModMotes.VOID_MOTE.get(), 12, 200, (a, b) -> ((io.github.rowena151.endoverhaul.mote.VoidMote) b).perch() == null && b.getY() > a.getY() - 0.5 && b.getY() < a.getY() + 4.5, FarMeetings::reach),
                // hardly ever, or once somebody has led one of them here
                new Row("lamp", ModPrey.CHORUS_MOTH.get(), ModCityFolk.WICK.get(), 12, 80, (a, b) -> !((ChorusMoth) a).resting() && !((Wick) b).isCowering(), Encounters::circle),
                new Row("settle", ModPrey.CHORUS_MOTH.get(), ModCityFolk.STILLED.get(), 12, 80, (a, b) -> ((Stilled) b).isFree() && ((Stilled) b).calm() && !((Stilled) b).isCarrying(), FarMeetings::settle),
                new Row("lean", ModPrey.SCUTTER.get(), ModCityFolk.YOKED.get(), 12, 100, (a, b) -> ((Yoked) b).isKneeling(), FarMeetings::lean),
                new Row("kin", ModFirst.THE_FIRST.get(), ModCityFolk.STILLED.get(), 14, 60, (a, b) -> ((TheFirst) a).idle() && ((Stilled) b).isFree() && ((Stilled) b).calm(), FarMeetings::kin),
                new Row("kin_lamp", ModFirst.THE_FIRST.get(), ModCityFolk.WICK.get(), 14, 60, (a, b) -> ((TheFirst) a).idle() && ((Wick) b).isOpen() && ((Wick) b).calm(), FarMeetings::kin),
                // the First at their wells, and what came of them
                new Row("robe", ModFirst.THE_FIRST.get(), ModFirst.THE_FIRST.get(), 9, 2400, FirstMeetings::idle, FirstMeetings::robe),
                new Row("hand_over", ModFirst.THE_FIRST.get(), ModFirst.THE_FIRST.get(), 9, 2000, FirstMeetings::idle, FirstMeetings::handOver),
                new Row("mark", ModFirst.THE_FIRST.get(), ModFirst.THE_FIRST.get(), 9, 2000, FirstMeetings::idle, FirstMeetings::mark),
                new Row("echo", ModPeeled.PEELED.get(), ModPeeled.PEELED.get(), 12, 700, FirstMeetings::calm, FirstMeetings::echo),
                new Row("crew", io.github.rowena151.endoverhaul.registry.ModEntities.THRESHOLD_KEEPER.get(), ModShellless.SHELLLESS.get(), 10, 200, FirstMeetings::bare, FirstMeetings::crew),
                new Row("ask", io.github.rowena151.endoverhaul.registry.ModHollow.HOLLOW.get(), io.github.rowena151.endoverhaul.registry.ModOnlookers.ONLOOKER.get(), 26, 300,
                        (a, b) -> ((io.github.rowena151.endoverhaul.hollow.Hollow) a).calm() && ((io.github.rowena151.endoverhaul.onlooker.Onlooker) b).atLeisure(), FirstMeetings::ask),
                new Row("match", io.github.rowena151.endoverhaul.registry.ModOnlookers.ONLOOKER.get(), io.github.rowena151.endoverhaul.registry.ModOnlookers.ONLOOKER.get(), 16, 900, FirstMeetings::leisure, FirstMeetings::match),
                new Row("regard", ModPeeled.PEELED.get(), EntityType.ENDERMAN, 16, 60, (a, b) -> ((EnderMan) b).getTarget() == null, Encounters::miss),
                new Row("remember", ModCustodian.CUSTODIAN.get(), ModPeeled.PEELED.get(), 16, 40, (a, b) -> ((EnderMan) b).getTarget() == null, Encounters::remember),
                new Row("shell", ModShellless.SHELLLESS.get(), EntityType.SHULKER, 14, 60, (a, b) -> !a.isPassenger(), Encounters::shell),
                new Row("house", ModShellless.SHELLLESS.get(), ModBoneShoals.KNUCKLEBONE.get(), 14, 60, (a, b) -> !a.isPassenger() && !((Knucklebone) b).moving(), Encounters::shell),
                new Row("prod", ModCaves.SEAM_CRAWLER.get(), ModBoneShoals.KNUCKLEBONE.get(), 12, 120, (a, b) -> Math.abs(b.getY() - a.getY()) < 3 && !((Knucklebone) b).moving() && ((Knucklebone) b).getTarget() == null, Encounters::prod));
        return rows;
    }

    static void give(PathfinderMob mob) {
        boolean met = false;
        for (Row r : rows()) {
            if (r.who == mob.getType()) mob.goalSelector.addGoal(4, new Meet(mob, r));
            met |= r.whom == mob.getType();
        }
        if (met) mob.goalSelector.addGoal(3, new Held(mob)); // before the strolls, which it breaks off
    }

    /**
     * Those of each kind that can be met, by level (server thread), so that every hen and bee of a world with none of the
     * End's creatures in it has nothing to look for.
     */
    private static final Map<Level, Map<EntityType<?>, Set<Entity>>> ABOUT = new WeakHashMap<>();

    /** One came into {@code level}. */
    static void came(Level level, Entity e) {
        for (Row r : rows()) if (r.whom == e.getType()) {
            ABOUT.computeIfAbsent(level, l -> new HashMap<>()).computeIfAbsent(e.getType(), t -> Collections.newSetFromMap(new WeakHashMap<>())).add(e);
            return;
        }
    }

    private static boolean about(Level level, EntityType<?> type) {
        if (!(ABOUT.get(level) instanceof Map<EntityType<?>, Set<Entity>> m) || !(m.get(type) instanceof Set<Entity> all)) return false;
        all.removeIf(e -> e.isRemoved() || e.level() != level);
        return !all.isEmpty();
    }

    /** Whether somebody else than {@code me} is with {@code o} already. */
    static boolean taken(LivingEntity o, PathfinderMob me) {
        return o instanceof PathfinderMob m && m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof Held h && h.by != null && h.by != me && m.tickCount < h.until);
    }

    /** Whether {@code mob} is at a meeting, as either of the two. */
    public static boolean busy(PathfinderMob mob) {
        return mob.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && (g.getGoal() instanceof Meet || g.getGoal() instanceof Held));
    }

    /** A dungeon's wave has its own business. */
    private static boolean waved(Entity e) {
        return e.getTags().contains(TrialCoreBlockEntity.MOB_TAG);
    }

    private static boolean awake(LivingEntity e) {
        return e.getPose() != Mind.DOZING;
    }

    /** {@code o} shows {@code mood} toward {@code to}, by whatever way it has of showing one, if it has one and is free to; whether it did. */
    static boolean answer(LivingEntity o, String mood, LivingEntity to) {
        if (o instanceof FolkCompany.Folk f) return f.company().show(mood, to);
        if (o instanceof Manners.Mannered m) return m.manners().show(mood, to.getEyePosition());
        if (o instanceof TearFrog f) f.triggerAnim(Anims.MOOD, mood);
        else if (Minds.of(o) instanceof Mind m && !m.dozing()) m.show(mood);
        else return false;
        return true;
    }

    /** The other of the two: it stops for the one that has come to it, and looks at it, as long as it has nothing better to do. */
    private static final class Held extends Goal {
        private final PathfinderMob mob;
        @Nullable private LivingEntity by;
        private int until;

        Held(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (by == null) return false;
            if (mob.tickCount < until && by.isAlive() && mob.getTarget() == null && mob.hurtTime == 0 && !mob.isPassenger() && !mob.isLeashed() && !Mind.tempted(mob) && !Feuds.squaring(mob) // a stare comes before a visitor
                    && !(mob instanceof FolkCompany.Folk f && !f.calm()) && !(Minds.of(mob) instanceof Mind m && (m.danger != null || m.dread != null))) return true;
            by = null;
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
        }

        @Override
        public void stop() {
            if (mob instanceof Frog f) unpose(f); // the other may be gone in the middle of it
        }

        @Override
        public void tick() {
            if (by == null) return;
            // a frog's or an armadillo's brain walks it about besides its goals
            if (mob.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET)) mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            mob.getNavigation().stop();
            if (Mth.square(by.getX() - mob.getX()) + Mth.square(by.getZ() - mob.getZ()) < 0.3) return; // on its head: it holds that still
            mob.getLookControl().setLookAt(by, 20, 40);
            if (!mob.onGround() || mob instanceof Shulker) return;
            float yaw = (float) (Mth.atan2(by.getZ() - mob.getZ(), by.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
            if (Math.abs(Mth.wrapDegrees(yaw - mob.getYRot())) > 40) mob.setYRot(Mth.approachDegrees(mob.getYRot(), yaw, 6));
        }
    }

    /** The meeting {@code name} between {@code a} and {@code b} begins at the next chance {@code a} gets; any other it is at, or is visited for, is over. For tests and films. */
    public static boolean ask(PathfinderMob a, String name, LivingEntity b) {
        boolean has = false;
        for (var g : a.goalSelector.getAvailableGoals()) if (g.getGoal() instanceof Meet m) {
            if (m.row.name.equals(name)) {
                m.asked = b;
                has = true;
            } else if (g.isRunning()) m.t = -1;
        } else if (g.isRunning() && g.getGoal() instanceof Held h && h.by instanceof PathfinderMob v) {
            for (var w : v.goalSelector.getAvailableGoals()) if (w.isRunning() && w.getGoal() instanceof Meet m && m.other == a) m.t = -1;
        }
        return has;
    }

    /** What a running meeting is and how far it has come, null for any other goal. For a failed test's message. */
    @Nullable
    public static String told(Goal g) {
        return g instanceof Meet m ? m.row.name + " with " + m.other + " t " + m.t + " there " + m.there : null;
    }

    /** Whether {@code a} is at the meeting {@code name}. */
    public static boolean at(PathfinderMob a, String name) {
        return a.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof Meet m && m.row.name.equals(name));
    }

    private static void unpose(Frog f) {
        if (f.getPose() == Pose.USING_TONGUE || f.getPose() == Pose.CROAKING) f.setPose(Pose.STANDING);
    }

    static final class Meet extends Goal {
        private final PathfinderMob mob;
        private final Row row;
        @Nullable private LivingEntity other, asked;
        private int t, ready;
        /** An act's own count: when it got there, how often it has done its thing. */
        int there, times;
        /** A place the act goes by. */
        Vec3 at = Vec3.ZERO;

        Meet(PathfinderMob mob, Row row) {
            this.mob = mob;
            this.row = row;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        /** {@code o} stays where it is and looks at this one for the next {@code ticks}, if it has nothing better to do. */
        void hold(LivingEntity o, int ticks) {
            if (!(o instanceof PathfinderMob m)) return;
            for (var w : m.goalSelector.getAvailableGoals()) if (w.getGoal() instanceof Held h) {
                h.by = mob;
                h.until = m.tickCount + ticks;
            }
        }

        private boolean idle() {
            // told to stay, or its owner is leaving: vanilla's follow goal comes after this one
            if (mob instanceof TamableAnimal t && t.isTame() && (t.isOrderedToSit() || t.getOwner() instanceof LivingEntity w && w.level() == mob.level() && w.distanceToSqr(mob) > 10 * 10)) return false;
            if (waved(mob) || mob instanceof Animal a && a.isInLove()) return false;
            Mind m = Minds.of(mob);
            return m != null ? m.free() && !m.dozing() && m.friend == null && m.chase == null
                    : mob.isAlive() && mob.getTarget() == null && mob.hurtTime == 0 && !mob.isPassenger() && !mob.isVehicle() && !mob.isLeashed() && !Mind.tempted(mob);
        }

        private boolean fits(LivingEntity o) {
            return o.isAlive() && o.hurtTime == 0 && o.level() == mob.level() && !o.isInvisible() && !waved(o) && !(o instanceof PathfinderMob m && Feuds.squaring(m)) && row.when.test(mob, o);
        }

        @Override
        public boolean canUse() {
            if (asked != null) {
                if (!idle() || !fits(asked)) return false; // at the next chance
                other = asked;
                asked = null;
                return true;
            }
            double often = MobLifeConfig.encounterRate();
            if (often <= 0 || mob.tickCount < ready || mob.getRandom().nextInt(Math.max(1, reducedTickDelay((int) (row.every / often)))) != 0 || !about(mob.level(), row.whom) || !idle()) return false;
            other = null;
            double best = row.range * row.range;
            for (LivingEntity o : mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(row.range), e -> e.getType() == row.whom)) {
                double d = o.distanceToSqr(mob);
                if (d < best && fits(o) && mob.hasLineOfSight(o)) {
                    other = o;
                    best = d;
                }
            }
            return other != null;
        }

        @Override
        public boolean canContinueToUse() {
            // nobody goes on with it while the other is being hurt
            return other != null && other.isAlive() && other.hurtTime == 0 && idle() && t >= 0 && other.distanceToSqr(mob) < 32 * 32;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            t = there = times = 0;
        }

        @Override
        public void tick() {
            if (t >= 0 && other != null) t = row.act.tick(this, mob, other, t) ? t + 1 : -1;
        }

        @Override
        public void stop() {
            if (other instanceof Frog f) unpose(f);
            if (mob instanceof EnderMan m && there > 0 && times == 0 && !EndermanArts.courteous(m)) Gestures.play(mob, Gestures.Gesture.NONE, 0); // cut short
            if (other instanceof Shulker s && times > 0 && s.getTarget() == null) ((ShulkerPeekInvoker) s).endoverhaul$peek(0);
            other = null;
            mob.getNavigation().stop();
            if (mob instanceof net.minecraft.world.entity.animal.Fox f) {
                f.setIsCrouching(false);
                f.setIsInterested(false);
            }
            if (mob instanceof Wolf w) w.setIsInterested(false);
            if (mob instanceof Cat c) c.setLying(false);
            if (mob instanceof IronGolem i) i.offerFlower(false);
            if (mob instanceof ChorusMoth m && m.resting()) m.setResting(false);
            if (mob.getPose() == Pose.LONG_JUMPING) mob.setPose(Pose.STANDING); // stopped in the middle of its hop
            ready = mob.tickCount + MobLifeConfig.encounterCooldown() / 2 + mob.getRandom().nextInt(MobLifeConfig.encounterCooldown() + 1);
        }
    }

    /** Walks to within {@code near} blocks (from edge to edge) of {@code o}, looking at it; true once there. */
    static boolean reach(PathfinderMob me, Entity o, double near, double speed, int t) {
        me.getLookControl().setLookAt(o, 30, 40);
        double wide = (me.getBbWidth() + o.getBbWidth()) / 2, want = near + wide, dx = o.getX() - me.getX(), dz = o.getZ() - me.getZ();
        // from a corner the big ones push it off before it is that near: touching is near enough
        if (dx * dx + dz * dz <= want * want || near >= 0 && Math.max(Math.abs(dx), Math.abs(dz)) < wide + 0.05) {
            me.getNavigation().stop();
            return true;
        }
        if (t % 10 == 0) me.getNavigation().moveTo(o, speed);
        else if (me.getNavigation().isDone() && dx * dx + dz * dz < 9 && Math.abs(o.getY() - me.getY()) < 0.6 && me.onGround())
            me.getMoveControl().setWantedPosition(o.getX(), o.getY(), o.getZ(), speed); // a path ends a block short
        return false;
    }

    /** Small life keeps under a Grazer as it goes, picking over what it drops. */
    private static boolean wake(Meet g, PathfinderMob me, LivingEntity o, int t) {
        double dx = o.getX() - me.getX(), dz = o.getZ() - me.getZ();
        if (t % 15 == 0 && dx * dx + dz * dz > 4) {
            var floor = me.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, o.blockPosition());
            if (Math.abs(floor.getY() - me.getY()) < 6) me.getNavigation().moveTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, 1.1);
        }
        // what it shakes off itself is food
        if (t % 110 == 60 && dx * dx + dz * dz < 9 && me.onGround() && me instanceof Scutter s && me.level() instanceof ServerLevel level) {
            me.getNavigation().stop();
            if (t % 220 == 60) Antics.play(me, "crumb_pick", 48); // out of the air
            else s.triggerAnim(Anims.ACTION, "forage");
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), me.getX(), me.getY() + 0.1, me.getZ(), 6, 0.2, 0.05, 0.2, 0.05);
        }
        if (t % 220 == 32 && dx * dx + dz * dz < 25) Antics.play(o, "crumb_shake", 60);
        if (t % 220 > 48 && t % 220 < 68 && t % 2 == 0 && dx * dx + dz * dz < 25 && me.level() instanceof ServerLevel level)
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHORUS_FLOWER.defaultBlockState()), o.getX(), o.getY() + 0.2, o.getZ(), 5, 0.6, 0.1, 0.8, 0.02);
        return t < 500;
    }

    /** A moth goes round and round it; over a brew it breathes too much of it, and goes off anything but straight. */
    private static boolean circle(Meet g, PathfinderMob me, LivingEntity o, int t) {
        double a = me.getId() * 1.7 + t * 0.08, r = o.getBbWidth() / 2 + 0.9 + 0.4 * Mth.sin(t * 0.05F);
        boolean lamp = o instanceof Wick;
        if (t < 340) {
            if (lamp && t % 80 == 30) Antics.play(me, "air_shiver", 44); // against the glass
            if (!lamp && (t == 20 || t == 190)) Antics.play(me, "air_sip", 56);
            if (!lamp && (t == 110 || t == 270)) Antics.play(me, "air_waltz", 64);
        }
        // the other's head goes after it: from where it comes round on the left
        float left = Mth.wrapDegrees((float) (Mth.atan2(me.getZ() - o.getZ(), me.getX() - o.getX()) * Mth.RAD_TO_DEG) - 90 - o.yBodyRot);
        if (t > 60 && t < 330 && g.times < 2 && t > g.there && left > -115 && left < -85) {
            g.times++;
            g.there = t + 130;
            Antics.play(o, !lamp ? "moth_wonder" : ((Wick) o).isOpen() ? "free_moth_tend" : "moth_tend", 68);
        }
        if (t > 360) {
            if (t % 42 == 1) Antics.play(me, "air_stagger", 40);
            if (t % 12 == 1) g.at = me.position().add(me.getRandom().nextGaussian() * 1.6, me.getRandom().nextGaussian() * 0.7, me.getRandom().nextGaussian() * 1.6);
            me.getMoveControl().setWantedPosition(g.at.x, Math.max(g.at.y, o.getY() + 0.8), g.at.z, 1.3);
            if (t % 4 == 0 && me.level() instanceof ServerLevel level)
                level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | ((EndBrewer) o).liquidColor()), me.getX(), me.getY() + 0.2, me.getZ(), 1, 0.1, 0.1, 0.1, 0);
            return t < 520;
        }
        me.getMoveControl().setWantedPosition(o.getX() + Math.cos(a) * r, o.getY(0.8) + 0.4 * Mth.sin(t * 0.09F + me.getId()), o.getZ() + Math.sin(a) * r, 1.2);
        return t < 360 || o instanceof EndBrewer;
    }

    /**
     * A Crawler steals up on a moth at rest, a step at a time, feeling ahead of it with its antennae whenever it stops; near enough, it
     * rears and drops on the place, and the moth is always gone in time. (A Cat does it its own way.)
     */
    private static boolean creep(Meet g, PathfinderMob me, LivingEntity o, int t) {
        ChorusMoth moth = (ChorusMoth) o;
        boolean cat = me instanceof Cat;
        me.getLookControl().setLookAt(o, 30, 60);
        if (g.times == 2) { // it is over it
            me.getNavigation().stop();
            int n = g.there++;
            if (n == 5) {
                Vec3 to = o.position().subtract(me.position()).multiply(1, 0, 1).normalize().scale(0.22);
                me.setDeltaMovement(to.x, me.getDeltaMovement().y, to.z);
            }
            if (n == 7 && moth.resting()) moth.takeFright(me.position());
            if (n == 10) me.playSound(ModSounds.CHORUS_CRAWLER_STEP.get(), 0.8F, 0.7F);
            return n < 62;
        }
        if (!moth.resting()) {
            if (++g.there == 14) {
                if (cat) me.playSound(net.minecraft.sounds.SoundEvents.CAT_PURREOW, 0.8F, 1.3F); // chatters at it
                else answer(me, "look_up", o);
            }
            return g.there < 70; // stares after it
        }
        double want = (cat ? 1.3 : 0.85) + me.getBbWidth() / 2, dx = o.getX() - me.getX(), dz = o.getZ() - me.getZ(), far = dx * dx + dz * dz;
        if (!cat && g.times == 0 && far < 2.6 * 2.6) {
            g.times = 1;
            Antics.play(o, "creep_wary", 28); // it has felt something, and stays
        }
        if (far < want * want) {
            me.getNavigation().stop();
            if (cat) moth.takeFright(me.position());
            else {
                g.times = 2;
                g.there = 0;
                Antics.play(me, "creep_grab", 58);
            }
        } else if (cat) {
            if (t % 40 == 0) me.getNavigation().moveTo(o, 0.5);
            else if (t % 40 == 22) me.getNavigation().stop();
        } else if (t % 46 < 18) {
            if (t % 46 == 0) me.getNavigation().moveTo(o, 0.6);
            else if (me.getNavigation().isDone() && far < 9 && me.onGround()) me.getMoveControl().setWantedPosition(o.getX(), me.getY(), o.getZ(), 0.6); // a path ends a block short
        } else {
            me.getNavigation().stop();
            if (t % 46 == 22) Antics.play(me, "creep_feel", 22);
        }
        return t < 460;
    }

    /** A grown Crawler bends over a nymph and draws its antennae along its back, twice, and the small one's back goes up under them. */
    private static boolean comb(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 10);
        if (g.there == 0 && !reach(me, o, 0.32, 0.7, t)) return t < 300;
        me.getNavigation().stop();
        me.getLookControl().setLookAt(o, 30, 40);
        int n = g.there++;
        if (n == 12) {
            Antics.play(me, "comb", 64);
            Antics.play(o, "combed", 70);
        }
        if (n == 24 || n == 47) me.playSound(ModSounds.CHORUS_CRAWLER_NIBBLE.get(), 0.5F, 0.9F);
        if (n == 70) o.playSound(ModSounds.CHORUS_CRAWLER_AMBIENT.get(), 0.4F, 1.6F);
        return n < 86;
    }

    /**
     * A Seam Crawler shows a hatchling the crouch before the pounce; the hatchling tries it and comes down on its face; it is
     * pushed back into shape, one side and the other, and tries again.
     */
    private static boolean teach(Meet g, PathfinderMob me, LivingEntity o, int t) {
        g.hold(o, 10);
        if (g.there == 0 && !reach(me, o, 0.75, 0.7, t)) return t < 300;
        me.getNavigation().stop();
        me.getLookControl().setLookAt(o, 30, 40);
        int n = g.there++;
        if (n == 8) Antics.play(me, "teach_show", 55);
        if (n == 38) me.playSound(ModSounds.SEAM_CRAWLER_BITE.get(), 0.4F, 1.2F);
        if (n == 66 || n == 182) Antics.play(o, "teach_try", 60);
        if ((n == 94 || n == 210) && o.onGround()) { // it springs
            Vec3 to = me.position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(0.16);
            o.setDeltaMovement(to.x, o.getDeltaMovement().y, to.z);
            o.playSound(ModSounds.SEAM_CRAWLER_POUNCE.get(), 0.4F, 1.7F);
        }
        if ((n == 102 || n == 218) && me.level() instanceof ServerLevel level) {
            o.playSound(ModSounds.SEAM_CRAWLER_STEP.get(), 0.7F, 1.5F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, o.getBlockStateOn()), o.getX(), o.getY() + 0.1, o.getZ(), 6, 0.2, 0.05, 0.2, 0.05);
        }
        if (n == 132) Antics.play(me, "teach_nudge", 44);
        return n < 246;
    }

    /** A Vaulter takes the measure of a Grazer, draws itself up and goes clean over it; the Grazer has something to say about that. */
    private static boolean vault(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Vaulter v = (Vaulter) me;
        double gap = Math.sqrt(Mth.square(o.getX() - me.getX()) + Mth.square(o.getZ() - me.getZ())), want = 2.2 + o.getBbWidth() / 2;
        if (g.times > 0) return vaulted(g, v, o, t);
        if (o.getY() - me.getY() > 3.5) return false; // gone up, out of reach
        if (gap < 7) g.hold(o, 20);
        me.getLookControl().setLookAt(o, 30, 40);
        if (gap < want - 0.5) g.there = 0; // the Grazer has drifted up to it
        if (g.there == 0) {
            if (gap < want - 0.5) { // too close: it would go up its flank and come down on its back
                // well beyond where it needs to be: a walk of two blocks is over before so wide a creature takes a step
                Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(want + 4);
                if (t % 10 == 0) me.getNavigation().moveTo(o.getX() + off.x, me.getY(), o.getZ() + off.z, 1);
            } else if (gap > want + 2) {
                if (t % 10 == 0) me.getNavigation().moveTo(o, 1);
            } else if (me.onGround()) g.there = t;
            return t < 200;
        }
        me.getNavigation().stop();
        g.hold(o, 20);
        turnTo(me, o);
        int n = t - g.there;
        if (n == 12) Antics.play(me, "gauge_up", 60); // once it stands
        if (n >= 44) v.showNubs((n - 42) / 2);
        if (n >= 58 && v.vaultOver(o) && v.spring()) { // the hoop is at its highest
            g.times = t;
            g.at = Vec3.ZERO;
            Antics.play(o, "duck_notice", 60);
        }
        return n < 88;
    }

    /** It is on its way over, and then down: proud of itself, while the Grazer blows and shakes itself out. */
    private static boolean vaulted(Meet g, Vaulter v, LivingEntity o, int t) {
        g.hold(o, 20);
        if (g.at == Vec3.ZERO) {
            if (!v.isLeaping() && v.onGround()) g.at = new Vec3(t, 0, 0);
            return t - g.times < 200;
        }
        int n = t - (int) g.at.x, huff = Math.max(30, g.times + 58 - (int) g.at.x);
        if (n > 8) {
            v.getLookControl().setLookAt(o, 30, 40);
            turnTo(v, o);
        }
        if (n == 22) Antics.play(v, "proud_shake", 50);
        if (n == huff) Antics.play(o, "huff_ruffle", 50);
        if (n == huff + 13 && o instanceof io.github.rowena151.endoverhaul.entity.BreathGrazer b) b.breathe(8);
        return n < huff + 50;
    }

    private static void turnTo(PathfinderMob me, LivingEntity o) {
        float yaw = (float) (Mth.atan2(o.getZ() - me.getZ(), o.getX() - me.getX()) * Mth.RAD_TO_DEG) - 90;
        me.setYRot(Mth.approachDegrees(me.getYRot(), yaw, 12));
        me.yBodyRot = me.getYRot();
    }

    /** A young Vaulter and a small Tear Cube: it crouches, springs, and the cube hops out from under it. */
    private static boolean pounce(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (g.times == 3) return turned(g, me, o);
        if (g.there == 0) {
            if (!reach(me, o, 1.6, 1.2, t)) return t < 300;
            g.there = -10; // it comes to a stand first
        }
        if (++g.there == 0) g.there = 1;
        if (g.there < 22) turnTo(me, o);
        if (g.there < 0) return true;
        if (g.there == 1) Antics.play(me, "pounce_play", 54);
        Vec3 to = o.position().subtract(me.position()).multiply(1, 0, 1).normalize();
        if (g.there == 22 && me.onGround()) me.setDeltaMovement(to.x * 0.32, 0.36, to.z * 0.32);
        if (g.there == 21) Antics.play(o, "dodge_perk", 34); // flat first, then gone
        if (g.there == 26 && o.onGround() && ground(o, to)) {
            o.setDeltaMovement(to.x * 0.26 + to.z * 0.24, 0.42, to.z * 0.26 - to.x * 0.24); // off to one side: they go round each other
            o.hasImpulse = true;
        }
        if (g.there == 54) {
            g.there = 0;
            g.times++;
        }
        return t < 500;
    }

    /** The last time it is the cube that has had enough: it swells up and springs, and the Vaulter hops back and stands up. */
    private static boolean turned(Meet g, PathfinderMob me, LivingEntity o) {
        int n = g.there++;
        Vec3 to = me.position().subtract(o.position()).multiply(1, 0, 1).normalize();
        turnTo(me, o);
        if (n == 0) Antics.play(o, "loom_display", 42);
        if (n == 24 && o.onGround() && ground(o, to)) {
            o.setDeltaMovement(to.x * 0.2, 0.4, to.z * 0.2);
            o.hasImpulse = true;
        }
        if (n == 26) Antics.play(me, "startle_up", 40);
        if (n == 29 && me.onGround() && ground(me, to)) me.setDeltaMovement(to.x * 0.34, 0.3, to.z * 0.34);
        return n < 70;
    }

    /** Whether there is a floor for {@code o} to come down on, two blocks off along {@code to}, and on the way. */
    static boolean ground(LivingEntity o, Vec3 to) {
        for (int i = 1; i <= 3; i++) {
            var p = net.minecraft.core.BlockPos.containing(o.getX() + to.x * i, o.getY() - 0.5, o.getZ() + to.z * i);
            if (!o.level().getBlockState(p).isFaceSturdy(o.level(), p, net.minecraft.core.Direction.UP)) return false;
        }
        return true;
    }

    /** Whether there is a floor under {@code at}, where somebody is about to step. */
    static boolean floor(LivingEntity o, Vec3 at) {
        var p = net.minecraft.core.BlockPos.containing(at.x, at.y - 0.5, at.z);
        return !o.level().getBlockState(p).getCollisionShape(o.level(), p).isEmpty();
    }

    /** One that has come apart stands before one that has not, and neither says anything. */
    private static boolean regard(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (o instanceof Mob m && m.getTarget() != null) return false;
        if (g.there == 0 && !reach(me, o, 2.6, 0.7, t)) return t < 240;
        g.there++;
        g.hold(o, 20);
        me.getLookControl().setLookAt(o, 20, 40);
        if (g.there == 90) answer(o, "perk", me);
        // the Custodian still has its old salute for what was one of them
        if (g.there == 50 && me instanceof Manners.Mannered m) m.manners().show("greet", o.getEyePosition());
        if (g.there < 160) return true;
        if (o.getType() != EntityType.ENDERMAN || o.getRandom().nextInt(3) == 0) return false;
        // one that carried something leaves it there; and it is gone, as that one can't be any more
        EnderMan man = (EnderMan) o;
        BlockPos at = BlockPos.containing(me.position().add(o.position()).scale(0.5));
        BlockState has = man.getCarriedBlock();
        if (has != null && !io.github.rowena151.endoverhaul.enhance.Charging.busy(man) && EventHooks.canEntityGrief(me.level(), man) && me.level().isEmptyBlock(at) && me.level().getBlockState(at.below()).isFaceSturdy(me.level(), at.below(), Direction.UP)
                && !me.level().getBlockState(at.below()).is(Blocks.BEDROCK) && !me.level().getBlockState(at.below()).is(Tags.Blocks.ENDERMAN_PLACE_ON_BLACKLIST)
                && has.canSurvive(me.level(), at) && me.level().isUnobstructed(has, at, CollisionContext.empty())
                && !EventHooks.onBlockPlace(man, BlockSnapshot.create(me.level().dimension(), me.level(), at.below()), Direction.UP)) {
            has = Block.updateFromNeighbourShapes(has, me.level(), at);
            me.level().setBlockAndUpdate(at, has);
            me.level().gameEvent(GameEvent.BLOCK_PLACE, at, GameEvent.Context.of(man, has));
            man.playSound(has.getSoundType(me.level(), at, man).getPlaceSound(), 0.8F, 0.9F);
            man.setCarriedBlock(null);
        }
        blink(man);
        return false;
    }

    /** {@link #regard}, for a Peeled: it leans in to see what it was; and when that is gone, it feels after it where it stood. */
    private static boolean miss(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (g.times == 0) {
            boolean on = regard(g, me, o, t);
            if (g.there == 1) g.at = o.position();
            if (g.there == 40) Antics.play(me, "regard_lean", 84);
            if (on || g.there < 160 || o.position().distanceToSqr(g.at) < 4) return on;
        }
        me.getNavigation().stop();
        me.getLookControl().setLookAt(g.at.x, g.at.y + o.getEyeHeight(), g.at.z, 20, 40);
        if (++g.times == 12) Antics.play(me, "regard_gone", 62);
        return g.times < 80;
    }

    /** Off to somewhere near, on ground of the same height. */
    private static void blink(EnderMan man) {
        if (man.isLeashed() || man.isPassenger() || man.isNoAi() || !Dodge.can(man, null)) return;
        for (int i = 0; i < 12; i++) {
            BlockPos p = man.blockPosition().offset(man.getRandom().nextInt(21) - 10, 1, man.getRandom().nextInt(21) - 10);
            for (int down = 1; down <= 3; down++)
                if (man.level().getBlockState(p.below(down)).blocksMotion()) {
                    if (((EnderManTeleportInvoker) man).endoverhaul$teleport(p.getX() + 0.5, p.getY(), p.getZ() + 0.5)) return;
                    break;
                }
        }
    }

    /** One without a shell comes to one that has one, and stays pressed up against it for a while. */
    private static boolean shell(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (o instanceof Knucklebone k && o.distanceToSqr(me) < 7 * 7) {
            g.hold(o, 10);
            if (!busy(k) && k.getTarget() == null) k.getNavigation().stop(); // a stroll it is on already would go on to its end
        }
        if (g.there == 0 && !reach(me, o, o instanceof Knucklebone ? 1.1 : 0.7, 0.7, t)) return t < 300; // that one's face is out in front of it
        int n = g.there++;
        if (o instanceof PathfinderMob) g.hold(o, 10);
        // the last of the way it feels along, past where a path would end
        if (n < 36 && o instanceof Shulker) me.getMoveControl().setWantedPosition(o.getX(), o.getY(), o.getZ(), 0.45);
        else me.getNavigation().stop();
        if (n < 150 || o instanceof Shulker) me.getLookControl().setLookAt(o, 10, 40);
        if (n == 44) Antics.play(me, "knock", 60);
        if (n == 55 || n == 60 || n == 66) o.playSound(o instanceof Knucklebone ? io.github.rowena151.endoverhaul.registry.ModSounds.KNUCKLEBONE_CLACK.get() : net.minecraft.sounds.SoundEvents.SHULKER_HURT_CLOSED, 0.35F, 1.3F);
        return o instanceof Knucklebone k ? shooed(g, me, k, n) : letIn(me, o, g, n);
    }

    /** The lid goes up a little: who is it? And stays down over the two of them. */
    private static boolean letIn(PathfinderMob me, LivingEntity o, Meet g, int n) {
        if (o instanceof Shulker s && s.getTarget() == null) {
            if (n == 92 || n == 232) {
                ((ShulkerPeekInvoker) s).endoverhaul$peek(30);
                g.times = 1;
            }
            if (n == 134 || n == 262) ((ShulkerPeekInvoker) s).endoverhaul$peek(0);
        }
        if (n == 104) me.playAmbientSound();
        if (n == 112 || n == 216) Antics.play(me, "press_close", 100);
        return n < 320;
    }

    /** It is full, thank you: a clack, and the other is off its feet, looks at it a while from there, and goes off slowly. */
    private static boolean shooed(Meet g, PathfinderMob me, Knucklebone k, int n) {
        if (n == 86 && !k.shut()) k.triggerAnim(Anims.ACTION, "drum");
        if (n == 90) {
            k.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.8F, 0.9F);
            Antics.play(me, "shooed", 62);
            me.playSound(ModSounds.SHELLLESS_SHULKER_WINDUP.get(), 0.7F, 1.4F);
        }
        if (n == 95) {
            Vec3 off = me.position().subtract(k.position()).multiply(1, 0, 1).normalize().scale(0.42);
            me.setDeltaMovement(off.x, me.getDeltaMovement().y, off.z);
        }
        if (n == 104) me.playSound(ModSounds.SHELLLESS_SHULKER_SPLAT.get(), 0.5F, 1.1F);
        if (n == 158) {
            Vec3 to = me.position().add(me.position().subtract(k.position()).multiply(1, 0, 1).normalize().scale(5));
            me.getNavigation().moveTo(to.x, to.y, to.z, 0.6);
        }
        return n < 158 || n < 240 && !me.getNavigation().isDone();
    }

    /** The Custodian still has its salute for what was one of its own. The Peeled's arm knows the answer, and it does not; and a hand held out to it is a hand. */
    private static boolean remember(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (o instanceof Mob m && m.getTarget() != null) return false;
        if (o.distanceToSqr(me) < 7 * 7) g.hold(o, 10); // it has seen who comes, and waits
        if (g.there == 0 && !reach(me, o, 2.2, 0.7, t)) return t < 240;
        int n = g.there++;
        g.hold(o, 20);
        me.getNavigation().stop();
        me.getLookControl().setLookAt(o, 20, 40);
        if (n == 14) Antics.play(me, "reach_kin", 106);
        if (n == 40) Antics.play(o, "half_salute", 92);
        if (n == 18 || n == 27 || n == 62 || n == 71 || n == 78 || n == 98) me.playSound(ModSounds.CUSTODIAN_CRACK.get(), 0.5F, 1);
        if (n == 49 || n == 63) o.playSound(ModSounds.PEELED_STRETCH.get(), 0.6F, 0.9F);
        if (n == 92) o.playSound(ModSounds.PEELED_AMBIENT.get(), 0.8F, 1.25F);
        return n < 160;
    }

    /** A Fox steals up on a Scutter, which rolls up; it noses the ball, listens to it with its head on one side, and trots off. */
    private static boolean nose(Meet g, PathfinderMob me, LivingEntity o, int t) {
        var fox = (net.minecraft.world.entity.animal.Fox) me;
        var ball = (io.github.rowena151.endoverhaul.prey.Scutter) o;
        if (g.there == 0) {
            boolean near = o.distanceToSqr(me) < 16;
            fox.setIsCrouching(near);
            if (near && !ball.curled()) ball.curl(120);
            if (!reach(me, o, 0.6, near ? 0.6 : 1.0, t)) {
                return t < 300;
            }
        }
        int n = g.there++;
        me.getLookControl().setLookAt(o, 30, 40);
        if (n == 0) fox.setIsCrouching(false);
        if (n == 10) fox.setIsInterested(true);
        if (n == 70) fox.setIsInterested(false);
        if (n == 78 && g.times == 0 && me.getRandom().nextBoolean() || n == 79 && g.times == 1) { // it can't leave it at that: a pat, and off it rolls
            Vec3 way = o.position().subtract(me.position()).multiply(1, 0, 1).normalize();
            if (g.times++ == 0) {
                ball.curl(200);
                if (ground(o, way)) o.setDeltaMovement(way.x * 0.5, 0.12, way.z * 0.5);
                me.playSound(net.minecraft.sounds.SoundEvents.FOX_SNIFF, 1.0F, 1.2F);
            } else g.there = 0; // and after it
        }
        if (n == 108) ball.curl(0);
        if (n == 132 && !ball.curled()) Antics.play(o, "tail_rattle", 44); // and don't come back
        if (n < 90) return true;
        if (n == 90) {
            Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(9).add(me.position());
            me.getNavigation().moveTo(off.x, off.y, off.z, 1.0);
        }
        return n < 175 && (n < 130 || !me.getNavigation().isDone());
    }

    /** A Dolphin finds something that tows it: it runs ahead of a Tideray and back round behind it, chattering, and leaps when it has had enough. */
    private static boolean race(Meet g, PathfinderMob me, LivingEntity o, int t) {
        if (!me.isInWater() || !o.isInWater()) return false;
        if (g.there++ == 0) g.at = o.position();
        if (t % 5 == 0 && t < 285 && o instanceof io.github.rowena151.endoverhaul.waterkin.WaterKin ray) { // it takes it on, and swims rounds
            Vec3 on = o.position().subtract(g.at).multiply(1, 0, 1);
            double a = on.lengthSqr() < 1 ? Math.toRadians(o.getYRot() + 90) : Math.atan2(on.z, on.x) + 0.55;
            Vec3 at = g.at.add(Math.cos(a) * 4, 0.3, Math.sin(a) * 4);
            if (me.level().getFluidState(net.minecraft.core.BlockPos.containing(at)).is(net.minecraft.tags.FluidTags.WATER)) ray.call(at, at, 12, 0.17);
        }
        if (t % 8 == 0) {
            Vec3 way = Vec3.directionFromRotation(0, o.getYRot()), side = new Vec3(-way.z, 0, way.x);
            double ahead = 3.5 * Mth.sin(t * 0.05F), out = 2.2 * Mth.cos(t * 0.05F);
            Vec3 at = o.position().add(way.scale(ahead)).add(side.scale(out));
            me.getNavigation().moveTo(at.x, at.y + 0.3, at.z, 1.5);
        }
        if (t % 90 == 30) me.playSound(net.minecraft.sounds.SoundEvents.DOLPHIN_PLAY, 1.0F, 1.0F);
        if (t % 68 == 8 && t < 240) Antics.play(o, "race_beat", 66);
        if (t == 290) Antics.play(o, "jump_roll", 40); // its own finish
        if (t < 300) return true;
        // under the open surface, one leap to finish on
        if (me.level().getFluidState(me.blockPosition().above(2)).isEmpty() && me.level().getBlockState(me.blockPosition().above(2)).isAir()) {
            Vec3 way = me.getLookAngle();
            me.setDeltaMovement(way.x * 0.4, 0.7, way.z * 0.4);
            me.playSound(net.minecraft.sounds.SoundEvents.DOLPHIN_JUMP, 1.0F, 1.0F);
        }
        return false;
    }

    /**
     * It has seen that bone walk. It raps on it and listens; nothing stirs in there. It gets up and drums on it with both forelegs, and
     * something knocks back: it is off the ground and a length away before it knows it. It lies flat, thinks about that, and leaves.
     */
    private static boolean prod(Meet g, PathfinderMob me, LivingEntity o, int t) {
        Knucklebone k = (Knucklebone) o;
        if (k.getTarget() != null) return false; // it is out, and angry
        if (g.there == 0 && !reach(me, o, 0.2, 0.8, t)) return t < 300;
        me.getLookControl().setLookAt(o, 30, 40);
        int n = g.there++;
        if (n < 158) me.getNavigation().stop();
        if (n == 8) Antics.play(me, "prod_tap", 40);
        if (n == 56) Antics.play(me, "prod_drum", 48);
        if (n == 20 || n == 26 || n >= 66 && n <= 82 && n % 3 == 0) {
            k.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.35F, 0.8F);
            k.hide(60);
        }
        if (n == 100 || n == 105) { // from inside
            k.triggerAnim(Anims.ACTION, "hurt");
            k.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.9F, 0.65F);
        }
        if (n == 107) Antics.play(me, "prod_start", 35);
        if (n == 108 && me.onGround()) {
            Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(0.5);
            me.setDeltaMovement(off.x, me.getDeltaMovement().y, off.z);
            me.playSound(ModSounds.SEAM_CRAWLER_STARTLE.get(), 0.5F, 1.4F);
        }
        if (n == 116 && me.level() instanceof ServerLevel level)
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, me.getBlockStateOn()), me.getX(), me.getY() + 0.1, me.getZ(), 14, 0.5, 0.05, 0.5, 0.08);
        if (n == 158) {
            Vec3 off = me.position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(8).add(me.position());
            me.getNavigation().moveTo(off.x, off.y, off.z, 0.9);
        }
        if (n > 163 && g.times == 0 && !k.shut()) { // and don't come back
            g.times = 1;
            k.triggerAnim(Anims.ACTION, "clack");
            k.playSound(ModSounds.KNUCKLEBONE_CLACK.get(), 0.8F, 1.0F);
        }
        return n < 158 || n < 280 && (g.times == 0 || !me.getNavigation().isDone());
    }
}
