package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.antic.Antics;
import io.github.rowena151.endoverhaul.alive.antic.Pastime;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.registry.ModYoungDragons;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What dragons, their young and the Wyrms do with themselves (alive/antic/GreatPastimes): each has its own ground here, and the grown dragons are held on it. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class GreatPastimeGameTests {
    /** Those {@link PastimeGameTests} leaves to this. */
    static final Set<EntityType<?>> KINDS = Set.of(ModDragon.CLUSTER_DRAGON.get(), ModSkyLife.SKY_DRAGON.get(), ModYoungDragons.YOUNG_DRAGON.get(), ModWyrms.WYRM.get(), ModElderWyrms.ELDER_WYRM.get(),
            ModWyrms.WYRM_SHADOW.get());
    /** The ground they stand on, over the test's own floor. */
    private static final int UP = 10;

    @GameTestGenerator
    public static Collection<TestFunction> everyGreatOneKeepsItselfBusy() {
        return List.of(
                test("sovereign", h -> each(h, ModDragon.CLUSTER_DRAGON.get(), (clip, holds) -> dragon(h, holds, false), List.of("shoulder_rub", "dig_sniff", "flea_gnaw", "claw_scratch", "nothing_bristle", "rag_tend", "rim_peek"))),
                test("ragwing", h -> each(h, ModDragon.CLUSTER_DRAGON.get(), (clip, holds) -> dragon(h, holds, true), List.of("web_preen", "jaw_rub", "cat_stretch", "breath_yawn", "mote_watch", "nest_tread", "low_peek"))),
                test("sky_dragon", h -> each(h, ModSkyLife.SKY_DRAGON.get(), (clip, holds) -> {
                    if (clip.equals("bow_greet")) {
                        for (BlockPos p : BlockPos.betweenClosed(-3, UP, -13, 8, UP + 12, 3)) h.setBlock(p, Blocks.AIR); // another test's wall may stand between them
                        veilwing(h, holds, 2.5, -9.5, 0);
                    }
                    return veilwing(h, holds, 2.5, 4.5, 180);
                }, List.of())),
                test("young_dragon", h -> each(h, ModYoungDragons.YOUNG_DRAGON.get(), (clip, holds) -> {
                    if (clip.equals("box_play")) eyas(h, 5.5, 3.5);
                    return eyas(h, 2.5, 2.5);
                }, List.of("ambush_play"))),
                test("wyrm", h -> each(h, ModWyrms.WYRM.get(), (clip, holds) -> swimmer(h, ModWyrms.WYRM.get(), clip), List.of())),
                test("elder_wyrm", h -> each(h, ModElderWyrms.ELDER_WYRM.get(), (clip, holds) -> swimmer(h, ModElderWyrms.ELDER_WYRM.get(), clip), List.of())),
                test("wyrm_shadow", h -> each(h, ModWyrms.WYRM_SHADOW.get(), (clip, holds) -> swimmer(h, ModWyrms.WYRM_SHADOW.get(), clip), List.of())));
    }

    private static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction("past_" + name, "past_" + name, EndOverhaul.MODID + ":empty5", Rotation.NONE, 6000, 0, true, body);
    }

    /** A new one for each, asked till it is at it. */
    private static void each(GameTestHelper h, EntityType<?> type, BiFunction<String, List<Runnable>, Mob> one, List<String> not) {
        MobLifeWaterGameTests.force(h, true);
        boolean flies = type == ModElderWyrms.ELDER_WYRM.get(); // only where a Heart holds it up
        String here = h.getLevel().dimension().location().toString();
        BlockPos heart = h.absolutePos(new BlockPos(2, UP, 2));
        if (flies) HeartRegistry.get(h.getLevel().getServer()).add(here, heart);
        if (type == ModYoungDragons.YOUNG_DRAGON.get()) PastimeYard.lay((p, s) -> h.setBlock(p.offset(2, PastimeYard.DROP + 2, 2), s));
        else reef(h);
        List<String> left = new ArrayList<>(Pastimes.of(type).stream().map(Pastime::clip).filter(c -> !not.contains(c)).distinct().toList());
        Mob[] it = {null};
        List<Runnable> holds = new ArrayList<>();
        h.onEachTick(() -> {
            holds.forEach(Runnable::run);
            if (left.isEmpty()) return;
            String clip = left.getFirst();
            if (it[0] == null || it[0].isRemoved()) {
                holds.clear();
                it[0] = one.apply(clip, holds);
                boolean brink = clip.endsWith("_peek") || clip.equals("mist_sip");
                if (type != ModYoungDragons.YOUNG_DRAGON.get()) for (BlockPos p : BlockPos.betweenClosed(-10, UP - 1, -16, 14, UP - 1, 0)) h.setBlock(p, brink ? Blocks.AIR : Blocks.END_STONE);
            }
            boolean did = clip.equals(Pastimes.doing(it[0]));
            if (did || Pastimes.at(it[0]) == null && it[0].tickCount > 800) { // or it has gone too far off to find the place again: another one
                if (did) left.removeFirst();
                for (var e : h.getLevel().getEntities((net.minecraft.world.entity.Entity) null, it[0].getBoundingBox().inflate(40), e -> e instanceof Mob && e.getType() == type)) e.discard();
                it[0] = null;
            } else if (Pastimes.at(it[0]) == null && h.getTick() % 10 == 5) Pastimes.ask(it[0], clip);
        });
        h.succeedWhen(() -> {
            h.assertTrue(left.isEmpty(), "never did " + left + "; " + h.getLevel().getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(2, UP, 2))).inflate(48), e -> e instanceof Mob && e.getType() == type).stream()
                    .map(e -> (Mob) e).map(m -> h.relativeVec(m.position()) + " " + m.tickCount + " ticks old, at " + Pastimes.at(m) + ", shows " + Antics.at(m) + (m instanceof SkyDragon d ? ", mode " + d.mode() + (d.isWarning() ? " warns" : "") + ", sees " + h.getLevel().getEntitiesOfClass(SkyDragon.class, d.getBoundingBox().inflate(30), o -> o != d && d.hasLineOfSight(o)).size() : "")).toList());
            if (flies) HeartRegistry.get(h.getLevel().getServer()).remove(here, heart);
        });
    }

    /** One that is struck leaves off at once. */
    @GameTest(template = "empty5", batch = "past_great_fight", timeoutTicks = 700)
    public static void aStruckDragonDropsWhatItIsAt(GameTestHelper h) {
        MobLifeWaterGameTests.force(h, true);
        reef(h);
        List<Runnable> holds = new ArrayList<>();
        ClusterDragon d = dragon(h, holds, false);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(2.5, UP, -15.5));
        long[] struck = {0};
        h.onEachTick(() -> {
            holds.forEach(Runnable::run);
            if (struck[0] == 0 && "cat_stretch".equals(Pastimes.doing(d))) {
                struck[0] = h.getTick();
                d.hurt(d.damageSources().playerAttack(p), 1);
            } else if (struck[0] == 0 && h.getTick() % 10 == 0) Pastimes.ask(d, "cat_stretch");
            if (struck[0] > 0 && h.getTick() > struck[0] + 2) {
                h.assertFalse(d.calm(), "the blow did not rouse it");
                h.assertTrue(Pastimes.at(d) == null, "it is still at " + Pastimes.at(d));
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(struck[0] > 0 && h.getTick() > struck[0] + 40, "never began");
            d.discard(); // up here nothing clears it away
        });
    }

    /** An Eyas goes for the tail of a grown one, and that one plays along. */
    @GameTest(template = "empty5", batch = "past_great_tail", timeoutTicks = 6000) // it may nap first
    public static void anEyasHuntsAGrownOnesTail(GameTestHelper h) {
        MobLifeWaterGameTests.force(h, true); // the Eyas sits outside the template
        reef(h);
        List<Runnable> holds = new ArrayList<>();
        ClusterDragon great = dragon(h, holds, true);
        YoungDragon small = eyas(h, 3.5, 12.5);
        small.setPos(h.absoluteVec(new Vec3(3.5, UP, 12.5)));
        small.settle(small.blockPosition(), 0);
        small.sit(90_000); // here, not where it was put first
        boolean[] both = {false};
        h.onEachTick(() -> {
            holds.forEach(Runnable::run);
            if ("ambush_play".equals(Pastimes.doing(small)) && io.github.rowena151.endoverhaul.alive.antic.GreatAntics.minds(great) == small) both[0] = true;
            else if (Pastimes.at(small) == null && h.getTick() % 10 == 0) Pastimes.ask(small, "ambush_play");
        });
        h.succeedWhen(() -> {
            h.assertTrue(both[0], "small one at " + Pastimes.at(small) + " " + h.relativeVec(small.position()) + ", great one minds " + io.github.rowena151.endoverhaul.alive.antic.GreatAntics.minds(great) + ", at ease " + great.atEase());
            small.discard();
            great.discard();
        });
    }

    // ---- who, and where ----

    /** Ground high up, with a pillar by itself, a shelf over nothing, a wall and a lamp over it. */
    private static void reef(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(-14, UP - 1, -16, 18, UP - 1, 18)) h.setBlock(p, Blocks.END_STONE);
        for (int y = 0; y < 8; y++) h.setBlock(new BlockPos(12, UP + y, 10), Blocks.PURPUR_PILLAR);
        for (BlockPos p : BlockPos.betweenClosed(-12, UP + 9, 8, -8, UP + 9, 12)) h.setBlock(p, Blocks.END_STONE_BRICKS);
        for (BlockPos p : BlockPos.betweenClosed(-3, UP, 17, 5, UP + 7, 17)) h.setBlock(p, Blocks.END_STONE_BRICKS);
        h.setBlock(new BlockPos(-10, UP + 2, -8), Blocks.SEA_LANTERN);
    }

    private static Mob swimmer(GameTestHelper h, EntityType<? extends Mob> type, String clip) {
        Vec3 at = switch (clip) {
            case "grip_round" -> new Vec3(8.5, UP + 2.5, 7.5);
            case "lip_doze" -> new Vec3(-4.5, UP + 6, 8.5);
            case "bark_rub" -> new Vec3(1.5, UP + 3, 12.5);
            case "lamp_wonder" -> new Vec3(-6.5, UP + 3, -5.5);
            case "leaf_fall" -> new Vec3(2.5, UP + 11, 2.5);
            case "feeler_sift", "ground_sprawl" -> new Vec3(2.5, UP + 3, -2.5);
            default -> new Vec3(2.5, UP + 6, 2.5);
        };
        if (clip.equals("tag_play") || clip.equals("brow_rub") || clip.equals("over_pair_sail")) MobLifeWaterGameTests.put(h, type, 8.5, UP + 6, 3.5, 250).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 6000));
        Mob m = MobLifeWaterGameTests.put(h, type, at.x, at.y, at.z, 180);
        m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 6000)); // a shadow is a phantom, and burns by the test world's day
        return m;
    }

    private static ClusterDragon dragon(GameTestHelper h, List<Runnable> holds, boolean wild) {
        ClusterDragon d = held(h, holds, ModDragon.CLUSTER_DRAGON.get(), 2.5, wild ? 3 : 4.5, 0); // the smaller one nearer the brink, for its nose to be over it
        d.setCell(new CellPos(9999, wild ? 9998 : 9999));
        if (wild) d.setWild(1);
        d.setFightOrigin(BlockPos.containing(d.position()));
        holds.add(() -> {
            if (d.isRemoved() || !d.calm()) return;
            if (d.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.SITTING_SCANNING) d.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
            d.stirNow(100);
        });
        return d;
    }

    private static SkyDragon veilwing(GameTestHelper h, List<Runnable> holds, double x, double z, float yaw) {
        SkyDragon d = held(h, holds, ModSkyLife.SKY_DRAGON.get(), x, z, yaw);
        d.keepTo(d.blockPosition(), 0); // with no island of its own it is off to find one
        d.sitForTests();
        return d;
    }

    private static YoungDragon eyas(GameTestHelper h, double x, double z) {
        YoungDragon d = MobLifeWaterGameTests.put(h, ModYoungDragons.YOUNG_DRAGON.get(), x, PastimeYard.DROP + 2, z, 180);
        var tag = d.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        tag.putLong("CalmUntil", h.getLevel().getGameTime() + 100_000);
        d.load(tag);
        d.settle(d.blockPosition(), 0);
        d.sit(90_000);
        return d;
    }

    private static <T extends Mob> T held(GameTestHelper h, List<Runnable> holds, EntityType<T> type, double x, double z, float yaw) {
        T m = MobLifeWaterGameTests.put(h, type, x, UP, z, yaw);
        Vec3 at = m.position();
        holds.add(() -> {
            if (m.isRemoved()) return;
            m.setPos(at);
            m.setYRot(yaw);
        });
        return m;
    }
}
