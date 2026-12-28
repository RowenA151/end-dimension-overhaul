package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.client.PlayTour.Bot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only: the {@link PlayTour} scenes that try the combat gear on a platform over the End's void, case after case with the real
 * keys: {@code combat_bench} (damage against a target that stands still), {@code combat_sling}, {@code combat_gear},
 * {@code combat_brew}, {@code combat_fray}, {@code combat_struck} and {@code combat_swim} (peaceful creatures hit once, or fought to the end) and
 * {@code combat_duels} (everything that attacks, one on one) {@code combat_crab} (the Great Crab) and {@code combat_gathered} (The Gathered) {@code combat_wyrm} (the True Wyrm). Each case logs one CASE line: how long, what each creature lost, how far it was moved, what it had on it,
 * what the player lost and what lay about after.
 */
final class PlayCombat {
    private PlayCombat() {}

    /** What the bot does each client tick of a case, {@code t} ticks into it, to the creature it is about (null once that is gone). */
    private interface Act {
        void tick(LocalPlayer me, Entity mark, int t);
    }

    /** One case: what the player holds (main hand slot 2, other hand), who comes, what the bot does, for how long at most. */
    private record Case(String name, String held, String other, int most, Runnable who, Act act) {}

    private static final class Tally {
        final String id;
        final Vec3 from;
        float last, lost;
        double far;
        int died = -1;
        final Map<String, Integer> effects = new TreeMap<>();

        Tally(LivingEntity e) {
            id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
            from = e.position();
            last = e.getHealth();
        }
    }

    private static final BlockPos MID = new BlockPos(640, 120, 0);
    private static final int WIDE = 24;

    private static final List<Case> cases = new ArrayList<>();
    private static final Map<LivingEntity, Tally> tallies = new LinkedHashMap<>();
    private static volatile Case now;
    private static volatile int mark, begun;
    /** The Brewer the player filled, or -1: not to be struck. */
    private static volatile int own = -1;
    private static int next, ticks, shots;
    private static float mine, spent;
    private static boolean was;

    static void reset() {
        cases.clear();
        tallies.clear();
        now = null;
        next = ticks = 0;
    }

    static boolean on() {
        return !cases.isEmpty();
    }

    static void scene(VisualPassTour.Sink sink, String scene, String name) {
        Runnable list = switch (name) {
            case "combat_bench" -> PlayCombat::bench;
            case "combat_sling" -> PlayCombat::sling;
            case "combat_gear" -> PlayCombat::gear;
            case "combat_brew" -> PlayCombat::brew;
            case "combat_struck" -> PlayCombat::struck;
            case "combat_swim" -> PlayCombat::swim;
            case "combat_duels" -> PlayCombat::duels;
            case "combat_crab" -> PlayCombat::crab;
            case "combat_gathered" -> PlayCombat::gathered;
            case "combat_wyrm" -> PlayCombat::wyrm;
            default -> PlayCombat::fray;
        };
        list.run();
        int most = cases.stream().mapToInt(c -> c.most + 25).sum();
        cases.clear();
        PlayTour.scene(sink, scene, () -> {
            level().getChunkAt(MID);
            for (BlockPos p : BlockPos.betweenClosed(MID.offset(-WIDE, -1, -WIDE), MID.offset(WIDE, -1, WIDE))) level().setBlock(p, Blocks.END_STONE.defaultBlockState(), 2);
            list.run();
            stand();
        }, most + 100, Bot.USES, "effect give @s night_vision infinite 0 true");
    }

    // ---- the cases ----

    /** A target that stands still, ten blocks off, for ten seconds each. */
    private static void bench() {
        Act bow = draw(20, 3.0, 0.05), sling = draw(12, 2.2, 0.03);
        target("sword, Sharpness IV", "", "", PlayCombat::strike);
        target("bow", "minecraft:bow", "minecraft:arrow 64", bow);
        target("bow Power IV", "minecraft:bow[enchantments={levels:{'minecraft:power':4}}]", "minecraft:arrow 64", bow);
        target("crossbow", "minecraft:crossbow", "minecraft:arrow 64", crossbow(3.15));
        target("Chained crossbow", "minecraft:crossbow[endoverhaul:enhancements=[\"chained\"]]", "minecraft:arrow 64", crossbow(3.15));
        target("sling, flint", "endoverhaul:slingshot", "minecraft:flint 64", sling);
        target("sling, fire charge", "endoverhaul:slingshot", "minecraft:fire_charge 64", draw(12, 2.2, 0));
        target("sling, wind charge", "endoverhaul:slingshot", "minecraft:wind_charge 64", draw(12, 2.2, 0));
        target("sling, chorus fruit", "endoverhaul:slingshot", "minecraft:chorus_fruit 64", sling);
        String harm = "[minecraft:potion_contents={potion:'minecraft:strong_poison'}]";
        target("sling, splash of Poison II", "endoverhaul:slingshot", "minecraft:splash_potion" + harm, draw(12, 1.1, 0.05));
        target("sling, clump of Poison II", "endoverhaul:slingshot", "endoverhaul:potion_clump" + harm + " 16", sling);
        target("pith sling, flint", "endoverhaul:pith_slingshot", "minecraft:flint 64", draw(12, 2.53, 0.03));
        target("thrown splash of Poison II", "minecraft:splash_potion" + harm, "", throwIt(20, 0.5, 0.05));
    }

    private static void target(String name, String held, String other, Act act) {
        add(name, held, other, 200, () -> {
            Mob m = come("minecraft:cow", 10, 0);
            m.setNoAi(true);
            m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            m.setHealth(1000);
        }, act);
    }

    private static void sling() {
        String pith = "endoverhaul:pith_slingshot";
        Act mob = draw(12, 1.72, 0.04), flint = draw(12, 2.53, 0.03), bottle = draw(12, 1.26, 0.05);
        add("Endermite onto a Custodian by an Enderman", pith + load("minecraft:endermite"), "", 500, () -> come("endoverhaul:custodian", 9, 0, "minecraft:enderman", 12, 4), once(mob, 40));
        add("Endermite onto an Aberrant by two Endermen", pith + load("minecraft:endermite"), "", 500, () -> come("endoverhaul:aberrant_enderman", 9, 0, "minecraft:enderman", 12, 4, "minecraft:enderman", 12, -4), once(mob, 40));
        add("Endermite at an Enderman", pith + load("minecraft:endermite"), "", 400, () -> come("minecraft:enderman", 9, 0), once(mob, 40));
        add("Silverfish onto a Seam Crawler", pith + load("minecraft:silverfish"), "", 400, () -> come("endoverhaul:seam_crawler", 10, 0), once(mob, 30));
        for (String who : new String[] {"endoverhaul:aberrant_enderman", "endoverhaul:peeled", "endoverhaul:custodian", "endoverhaul:shellward", "endoverhaul:seam_crawler", "endoverhaul:yoked"})
            add("Scutter ball at " + who.substring(12), pith + load("endoverhaul:scutter"), "", 160, () -> come(who, 8, 0), once(mob, 30));
        add("Scutter ball at an Aberrant with Floating", pith + load("endoverhaul:scutter"), "", 200, () -> come("endoverhaul:aberrant_enderman", 8, 0).addEffect(new MobEffectInstance(effect("minecraft:levitation"), 200, 0)), once(mob, 30));
        add("Scutter ball, one Peeled behind the other", pith + load("endoverhaul:scutter"), "", 300, () -> come("endoverhaul:peeled", 7, 0, "endoverhaul:aberrant_enderman", 9.5, 0), once(mob, 20));
        add("Tear Cube among three Endermen", pith + load("endoverhaul:tear_cube"), "", 300, () -> come("minecraft:enderman", 9, 0, "minecraft:enderman", 10, 2, "minecraft:enderman", 10, -2), once(mob, 30));
        add("Slime at a Peeled", pith + load("minecraft:slime"), "", 200, () -> come("endoverhaul:peeled", 12, 0), once(mob, 20));
        add("Magma Cube at a Peeled", pith + load("minecraft:magma_cube"), "", 200, () -> come("endoverhaul:peeled", 12, 0), once(mob, 20));
        add("Knucklebone at a Peeled", pith + load("endoverhaul:knucklebone"), "", 300, () -> come("endoverhaul:peeled", 12, 0), once(mob, 20));
        add("flint against a Peeled", pith, "minecraft:flint 64", 500, () -> come("endoverhaul:peeled", 14, 0), flint);
        add("flint against a leaping Seam Crawler", pith, "minecraft:flint 64", 500, () -> come("endoverhaul:seam_crawler", 14, 0), flint);
        add("flint against three Phantoms", pith, "minecraft:flint 64", 600, () -> come("minecraft:phantom", 14, 0, "minecraft:phantom", 14, 5, "minecraft:phantom", 14, -5), flint);
        add("chorus fruit at an Aberrant", pith, "minecraft:chorus_fruit 16", 200, () -> come("endoverhaul:aberrant_enderman", 9, 0), once(flint, 30));
        add("Mote among five", pith, "endoverhaul:bottled_void_mote 4", 500, PlayCombat::five, once(bottle, 50));
        add("Weight at three Phantoms", pith, potion("splash_potion", "endoverhaul:strong_weight"), 400, () -> come("minecraft:phantom", 12, 0, "minecraft:phantom", 12, 3, "minecraft:phantom", 12, -3), bottle);
        add("Weight at a Skylance", pith, potion("splash_potion", "endoverhaul:strong_weight"), 300, () -> come("endoverhaul:skylance", 10, 0), bottle);
        add("Pinning splash at two Endermen", pith, potion("splash_potion", "endoverhaul:pinning"), 300, () -> come("minecraft:enderman", 9, 0, "minecraft:enderman", 9, 2), once(bottle, 30));
        add("Pinning clump at an Enderman", pith, potion("potion_clump", "endoverhaul:pinning") + " 8", 300, () -> come("minecraft:enderman", 9, 0), once(flint, 30));
    }

    private static void gear() {
        String chain = "minecraft:crossbow[endoverhaul:enhancements=[\"chained\"]]", iron = "minecraft:arrow 64";
        for (String who : new String[] {"minecraft:enderman", "endoverhaul:aberrant_enderman", "endoverhaul:peeled", "endoverhaul:seam_crawler", "endoverhaul:shellward", "endoverhaul:yoked", "endoverhaul:chime_crawler", "endoverhaul:wyrm", "endoverhaul:skyray", "minecraft:phantom"})
            add("Chained crossbow at " + who.replaceAll(".*:", ""), chain, iron, 300, () -> come(who, 15, 0), then(crossbow(3.15)));
        for (String who : new String[] {"minecraft:enderman", "endoverhaul:aberrant_enderman", "endoverhaul:vaulter", "endoverhaul:wyrm_shadow", "endoverhaul:skyray", "minecraft:phantom", "endoverhaul:peeled", "endoverhaul:wyrm"})
            add("Chained Arrow at " + who.replaceAll(".*:", ""), "minecraft:bow", "endoverhaul:chained_arrow 16", 300, () -> come(who, 12, 0), then(draw(20, 3.0, 0.08)));
        add("Pinning arrows at an Enderman", "minecraft:bow", potion("tipped_arrow", "endoverhaul:pinning") + " 32", 500, () -> come("minecraft:enderman", 12, 0), draw(20, 3.0, 0.05));
        add("plain arrows at an Enderman", "minecraft:bow", iron, 400, () -> come("minecraft:enderman", 12, 0), draw(20, 3.0, 0.05));
        for (String who : new String[] {"minecraft:skeleton", "minecraft:shulker", "minecraft:blaze", "minecraft:ghast", "endoverhaul:shellward", "endoverhaul:peeled"}) {
            add("Rebound shield against " + who.replaceAll(".*:", ""), "minecraft:diamond_sword", "minecraft:shield[endoverhaul:enhancements=[\"rebound\"]]", 700, () -> foe(who), shield(true));
            if (!who.contains("overhaul")) add("Rebound shield, tapped all the time, against " + who.replaceAll(".*:", ""), "minecraft:diamond_sword", "minecraft:shield[endoverhaul:enhancements=[\"rebound\"]]", 500, () -> foe(who), shield(false));
        }
    }

    private static void foe(String who) {
        Mob m = come(who, who.contains("ghast") ? 20 : 12, 0);
        if (m instanceof EndBrewer b) io.github.rowena151.endoverhaul.brewer.Overfull.wild(b, b.getRandom());
        m.setTarget(player());
    }

    private static void fray() {
        String[][] pairs = {{"endoverhaul:custodian", "endoverhaul:aberrant_enderman"}, {"endoverhaul:aberrant_enderman", "endoverhaul:seam_crawler"}, {"endoverhaul:peeled", "endoverhaul:custodian"},
                {"minecraft:shulker", "endoverhaul:aberrant_enderman"}, {"endoverhaul:shellless_shulker", "endoverhaul:chorus_crawler"}, {"endoverhaul:shellward", "endoverhaul:peeled"}};
        for (String[] p : pairs) {
            Runnable who = () -> {
                come(p[0], 9, 3, p[1], 9, -3);
                for (LivingEntity e : List.copyOf(tallies.keySet())) if (e instanceof Mob m) m.setTarget(player());
            };
            String both = p[0].replaceAll(".*:", "") + " and " + p[1].replaceAll(".*:", "");
            add("baited: " + both, "minecraft:diamond_sword", "", 900, who, PlayCombat::bait);
            add("fought: " + both, "minecraft:diamond_sword", "", 900, who, PlayCombat::strike);
        }
        String pith = "endoverhaul:pith_slingshot";
        add("a Mote among five, stand back", pith, "endoverhaul:bottled_void_mote 4", 900, PlayCombat::five, once(draw(12, 1.26, 0.05), 30));
    }

    /** Those that strike back ({@code combat/FightBack}): hit once and stood before, then fought to the end. */
    private static void struck() {
        Object[][] sets = {{"endoverhaul:vaulter", 5, 0}, {"endoverhaul:vaulter", 5, 0, "endoverhaul:vaulter", 7, 2, "endoverhaul:vaulter", 7, -2},
                {"endoverhaul:skylance", 7, 0, "endoverhaul:skylance", 8, 2, "endoverhaul:skylance", 8, -2, "endoverhaul:skylance", 10, 0}, {"endoverhaul:elder_wyrm", 14, 0}};
        for (Object[] who : sets) {
            boolean flies = !who[0].equals("endoverhaul:vaulter");
            String name = who.length / 3 + " " + ((String) who[0]).substring(12);
            Act blow = flies ? once(draw(20, 3.0, 0.05), 20) : hitOnce();
            add(name + ", struck once", flies ? "minecraft:bow" : "minecraft:diamond_sword", flies ? "minecraft:arrow 16" : "", 700, () -> come(who), blow);
            add(name + ", fought", flies ? "minecraft:bow" : "minecraft:diamond_sword", flies ? "minecraft:arrow 64" : "", 900, () -> come(who), flies ? draw(20, 3.0, 0.05) : PlayCombat::strike);
        }
    }

    /** The swimmers that strike back, in a basin of their own water. */
    private static void swim() {
        Object[][] swims = {{"endoverhaul:reedlance", 3, 0}, {"endoverhaul:tideray", 3, 0}, {"endoverhaul:void_drifter", 8, 0, "endoverhaul:void_drifter", 10, 5, "endoverhaul:void_drifter", 10, -5}};
        for (Object[] who : swims)
            for (boolean once : new boolean[] {true, false})
                add(who.length / 3 + " " + ((String) who[0]).substring(12) + (once ? ", struck once" : ", fought"), "minecraft:diamond_sword", "", 600, () -> {
                    run("item replace entity @s hotbar.0 with minecraft:" + (once ? "wooden" : "diamond") + "_sword"); // {@link #strike} uses this one; the smallest should outlive one blow
                    pool(who.length > 3 ? io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState() : Blocks.WATER.defaultBlockState());
                    come(who);
                }, once ? hitOnce() : PlayCombat::strike);
    }

    /** Fills a basin on the platform, five deep, with the player in it, who can breathe there; {@link #stand} is on its floor. Air empties it. */
    private static void pool(BlockState of) {
        for (var p : level().players()) p.addEffect(new MobEffectInstance(effect("minecraft:water_breathing"), 1200, 0, false, false));
        for (BlockPos p : BlockPos.betweenClosed(MID.offset(-11, 0, -14), MID.offset(20, 5, 14))) {
            boolean wall = p.getX() == MID.getX() - 11 || p.getX() == MID.getX() + 20 || Math.abs(p.getZ()) == 14;
            level().setBlock(p, of.isAir() ? of : wall ? Blocks.END_STONE.defaultBlockState() : p.getY() < MID.getY() + 5 ? of : Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    /** Everything on foot that attacks a player, alone against the sword; {@code -Dendoverhaul.duels=peeled,stilled*5}: only those, that often. */
    private static void duels() {
        String[] all = {"minecraft:enderman", "minecraft:endermite", "minecraft:shulker", "endoverhaul:aberrant_enderman", "endoverhaul:peeled", "endoverhaul:hushed_peeled",
                "endoverhaul:seam_crawler", "endoverhaul:chime_crawler", "endoverhaul:chorus_crawler", "endoverhaul:chainbound_crawler", "endoverhaul:shellward", "endoverhaul:shellless_shulker",
                "endoverhaul:custodian", "endoverhaul:yoked", "endoverhaul:stilled", "endoverhaul:ingestor", "endoverhaul:tear_cube", "endoverhaul:wyrm_shadow", "minecraft:phantom"};
        String only = System.getProperty("endoverhaul.duels", "");
        var often = new java.util.HashMap<String, Integer>();
        for (String one : only.isBlank() ? new String[0] : only.split(",")) {
            String[] part = one.trim().split("\\*", 2);
            if (java.util.Arrays.stream(all).noneMatch(who -> who.endsWith(":" + part[0])) || part.length > 1 && !part[1].matches("[1-9]\\d?"))
                throw new IllegalArgumentException("endoverhaul.duels: \"" + one + "\" is not NAME or NAME*TIMES of " + String.join(", ", all));
            often.put(part[0], part.length > 1 ? Integer.parseInt(part[1]) : 1);
        }
        for (String who : all) for (int i = often.isEmpty() ? 1 : often.getOrDefault(who.replaceAll(".*:", ""), 0); i > 0; i--)
                add("duel: " + who.replaceAll(".*:", ""), "minecraft:diamond_sword", "", 900, () -> foe(who), PlayCombat::strike);
    }

    /** The Great Crab, called by its house: fought with a sword from wherever one happens to stand, then only shot at. */
    private static void crab() {
        Runnable called = () -> {
            BlockPos door = MID.offset(9, 0, 0);
            for (int side = -1; side <= 1; side++) for (int up = 0; up < 3; up++) if (side != 0 || up == 2) level().setBlockAndUpdate(door.offset(0, up, side), Blocks.BONE_BLOCK.defaultBlockState());
            level().setBlockAndUpdate(door.above(3), Blocks.DRAGON_HEAD.defaultBlockState());
            Mob c = io.github.rowena151.endoverhaul.boss.BossCalls.crab(level(), door.above(3), player());
            tallies.put(c, new Tally(c));
            mark = c.getId();
        };
        add("the Great Crab, sword", "minecraft:diamond_sword", "", 3600, called, PlayCombat::strike);
        add("the Great Crab, bow", "minecraft:bow", "minecraft:arrow 64", 1200, called, draw(20, 3.0, 0.05));
    }

    /**
     * The Gathered, called at a ring of the platform's own: fought with a sword by somebody who keeps still and quiet while it
     * listens, by somebody who never does, and then only shot at.
     */
    private static void gathered() {
        Runnable called = () -> {
            BlockPos well = MID.offset(9, 0, 0);
            level().setBlockAndUpdate(well.below(), Blocks.SCULK_CATALYST.defaultBlockState());
            List<BlockPos> places = new ArrayList<>();
            for (int k = 0; k < 7; k++) places.add(well.offset((int) Math.round(4 * Math.cos(k * Math.PI * 2 / 7)), 2, (int) Math.round(4 * Math.sin(k * Math.PI * 2 / 7))));
            for (int k = 0; k < 7; k++) io.github.rowena151.endoverhaul.boss.BossCalls.stand(level(), well.below(), places, player(), new ItemStack(net.minecraft.world.item.Items.ECHO_SHARD));
            io.github.rowena151.endoverhaul.boss.BossCalls.pour(level(), well.below(), player(), new ItemStack(io.github.rowena151.endoverhaul.registry.ModFirst.FIRST_LIQUID.get()));
            for (var g : level().getEntitiesOfClass(io.github.rowena151.endoverhaul.boss.TheGathered.class, new AABB(well).inflate(3))) {
                tallies.put(g, new Tally(g));
                mark = g.getId();
            }
        };
        Act quiet = (me, m, t) -> {
            if (m instanceof io.github.rowena151.endoverhaul.boss.TheGathered g && g.act() == io.github.rowena151.endoverhaul.boss.TheGathered.HUSH) {
                PlayTour.sneak = true;
            } else {
                PlayTour.sneak = false;
                strike(me, m, t);
            }
        };
        add("The Gathered, sword, quiet when it listens", "minecraft:diamond_sword", "", 3600, called, quiet);
        add("The Gathered, sword, never quiet", "minecraft:diamond_sword", "", 2400, called, PlayCombat::strike);
        add("The Gathered, bow", "minecraft:bow", "minecraft:arrow 64", 1200, called, draw(20, 3.0, 0.05));
    }

    /** The True Wyrm, called over the platform: boarded as it comes by and fought on its back with a sword, then only shot at. */
    private static void wyrm() {
        Runnable called = () -> {
            // a small island, as those up there are: the edge it comes by is never far
            for (BlockPos p : BlockPos.betweenClosed(MID.offset(-WIDE, -1, -WIDE), MID.offset(WIDE, -1, WIDE)))
                if (p.distSqr(MID) > 12 * 12) level().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            var light = EntityType.END_CRYSTAL.create(level());
            light.moveTo(Vec3.atBottomCenterOf(MID.offset(9, 0, 0)));
            light.setShowBottom(false);
            level().addFreshEntity(light);
            Mob w = io.github.rowena151.endoverhaul.boss.TrueWyrm.call(level(), Vec3.atBottomCenterOf(MID), light, player());
            tallies.put(w, new Tally(w));
            mark = w.getId();
        };
        add("the True Wyrm, sword, on its back", "minecraft:diamond_sword", "", 9000, called, PlayCombat::board);
        add("the True Wyrm, bow", "minecraft:bow", "minecraft:arrow 64", 1500, called, draw(20, 3.0, 0.05));
    }

    private static int bestride;

    private static String where(io.github.rowena151.endoverhaul.boss.TrueWyrm w, Entity e) {
        double[] at = w.locate(e.position());
        var s = w.spot(at[0]);
        return String.format("%.1f behind its head, %.2f aside of %.2f, %.2f over its back, climbing %.2f, rolled %.0f", at[0], at[1], io.github.rowena151.endoverhaul.boss.WyrmRules.width(at[0]) / 2,
                at[2] - io.github.rowena151.endoverhaul.boss.WyrmRules.back(at[0]), s.fy, w.rollAt(at[0]));
    }

    /** Up onto it when it comes by, along it to the nearest star, and held on to as it rolls. */
    private static void board(LocalPlayer me, Entity m, int t) {
        Minecraft mc = Minecraft.getInstance();
        PlayTour.forward = PlayTour.left = PlayTour.right = PlayTour.jump = PlayTour.sneak = false;
        me.getInventory().selected = 0;
        if (!(m instanceof io.github.rowena151.endoverhaul.boss.TrueWyrm w)) return;
        boolean on = io.github.rowena151.endoverhaul.boss.WyrmBack.aboard();
        if (on != bestride > 0) {
            bestride = on ? 1 : 0;
            PlayTour.note("RIDE", (on ? "on it" : "off it") + String.format(" at %.1f %.1f %.1f, act %d, ", me.getX(), me.getY(), me.getZ(), w.act()) + where(w, me));
        }
        if (on) {
            if (w.act() == io.github.rowena151.endoverhaul.boss.TrueWyrm.SHAKE || w.act() == io.github.rowena151.endoverhaul.boss.TrueWyrm.WRITHE) {
                PlayTour.sneak = true;
                PlayTour.look(me, me.getEyePosition().add(w.flow(20).scale(20)), 0.2F);
                return;
            }
            Entity at = null;
            for (var p : w.getParts()) if ((w.burning() == 0 || p.star >= 0 && w.burns(p.star)) && (at == null || p.distanceTo(me) < at.distanceTo(me))) at = p;
            Vec3 c = at.getBoundingBox().getCenter();
            // along the middle of its back, so as not to step off where it bends
            double mine = w.locate(me.position())[0], its = w.locate(c)[0], by = its - mine;
            PlayTour.look(me, Math.abs(by) > 3 ? w.top(mine + Math.signum(by) * 2.5, 0, 1.2) : c, 0.5F);
            PlayTour.forward = Math.hypot(c.x - me.getX(), c.z - me.getZ()) > 2.4;
            if (c.distanceTo(me.getEyePosition()) < 3.6 && me.getAttackStrengthScale(0) >= 1) {
                mc.gameMode.attack(me, at);
                me.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            return;
        }
        if (!me.onGround()) { // in the air: at its back
            Vec3 back = w.top(w.locate(me.position())[0], 0, 0);
            PlayTour.look(me, back, 0.5F);
            PlayTour.forward = back.distanceTo(me.position()) < 7 && !me.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING);
            return;
        }
        int act = w.act();
        if (act == io.github.rowena151.endoverhaul.boss.TrueWyrm.RUSH || act == io.github.rowena151.endoverhaul.boss.TrueWyrm.DIVE || act == io.github.rowena151.endoverhaul.boss.TrueWyrm.BREATHE) {
            PlayTour.look(me, w.position(), 0.4F);
            boolean in = me.getZ() > PlayTour.home.z; // toward the middle of the platform, across its line
            float yaw = me.getYRot() * Mth.DEG_TO_RAD;
            boolean leftIsIn = Math.sin(yaw) < 0 != in;
            PlayTour.left = leftIsIn;
            PlayTour.right = !leftIsIn;
            return;
        }
        double[] at = w.locate(me.position());
        Vec3 back = w.top(at[0], 0, 0);
        double flat = Math.hypot(back.x - me.getX(), back.z - me.getZ()), up = back.y - me.getY();
        if (t % 10 == 0) PlayTour.note("WYRM", String.format("act %d, its nearest place %.0f behind its head, %.1f off, %.1f up", act, at[0], flat, up));
        PlayTour.look(me, flat < 18 ? back : w.position(), 0.5F);
        if (flat < 16 && up < 3 && up > -12 && at[0] > 4 && at[0] < 70) {
            PlayTour.forward = true;
            me.setSprinting(true);
            Vec3 ahead = Vec3.directionFromRotation(0, me.getYRot());
            boolean brink = mc.level.getBlockState(BlockPos.containing(me.position().add(ahead.scale(0.9))).below()).isAir();
            boolean soon = mc.level.getBlockState(BlockPos.containing(me.position().add(ahead.scale(2.6))).below()).isAir();
            PlayTour.jump = brink && flat < 6 || flat < 3.5;
            if (soon && flat > 6) { // too wide yet
                PlayTour.forward = false;
                me.setSprinting(false);
            }
        }
    }

    /** The Overfull Brewer: a wild one let come, shot, held, settled; one's own among monsters. */
    private static void brew() {
        String pith = "endoverhaul:pith_slingshot", brewer = "endoverhaul:end_brewer";
        Act flint = draw(12, 2.53, 0.03), look = (me, m, t) -> {
            Minecraft.getInstance().options.keyUse.setDown(false);
            if (m != null) PlayTour.look(me, m.getBoundingBox().getCenter(), 0.3F);
        };
        add("a wild one, let come", "minecraft:diamond_sword", "", 300, () -> foe(brewer), look);
        add("a wild one, sword", "minecraft:diamond_sword", "", 300, () -> foe(brewer), PlayCombat::strike);
        add("a wild one, flint", pith, "minecraft:flint 64", 300, () -> foe(brewer), flint);
        add("a wild one, chorus fruit", pith, "minecraft:chorus_fruit 16", 300, () -> foe(brewer), once(flint, 10));
        add("a wild one, Chained Arrow", "minecraft:bow", "endoverhaul:chained_arrow 16", 400, () -> foe(brewer), draw(20, 3.0, 0.08));
        add("a wild one reeled in", "minecraft:crossbow[endoverhaul:enhancements=[\"chained\"]]", "minecraft:arrow 64", 300, () -> foe(brewer), once(crossbow(3.15), 0));
        add("a wild one among five, shot", pith, "minecraft:flint 64", 500, () -> {
            foe(brewer);
            five();
        }, flint);
        add("one's own with poison, against a Peeled and an Aberrant", "minecraft:diamond_sword", "", 500, () -> {
            fill(net.minecraft.world.item.Items.SPIDER_EYE);
            come("endoverhaul:peeled", 11, 2, "endoverhaul:aberrant_enderman", 11, -2);
        }, look);
        add("one's own with healing, against a Peeled", "minecraft:diamond_sword", "", 500, () -> {
            fill(net.minecraft.world.item.Items.GLISTERING_MELON_SLICE);
            come("endoverhaul:peeled", 10, 0);
        }, PlayCombat::strike);
    }

    /** A Brewer filled by the player: what it is to brew, then gunpowder until it is Overfull. */
    private static void fill(net.minecraft.world.item.Item brew) {
        Mob b = come("endoverhaul:end_brewer", 3, 0);
        own = b.getId();
        ServerPlayer p = player();
        ItemStack had = p.getMainHandItem();
        for (var i : List.of(brew, net.minecraft.world.item.Items.GUNPOWDER, net.minecraft.world.item.Items.GUNPOWDER, net.minecraft.world.item.Items.GUNPOWDER, net.minecraft.world.item.Items.GUNPOWDER)) {
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(i));
            b.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, had);
        PlayTour.note("OWN", "overfull " + ((EndBrewer) b).overfull());
    }

    private static void five() {
        come("endoverhaul:peeled", 10, 0, "endoverhaul:peeled", 11, 3, "endoverhaul:aberrant_enderman", 11, -3, "endoverhaul:seam_crawler", 13, 1, "endoverhaul:chorus_crawler", 13, -2);
    }

    // ---- what they are made of ----

    private static void add(String name, String held, String other, int most, Runnable who, Act act) {
        cases.add(new Case(name, held, other, most, who, act));
    }

    private static String load(String id) {
        return "[endoverhaul:slung_mob={id:'" + id + "'" + (id.contains("slime") || id.contains("cube") ? ",Size:0" : "") + "}]";
    }

    private static String potion(String item, String of) {
        return (item.equals("potion_clump") ? "endoverhaul:" : "minecraft:") + item + "[minecraft:potion_contents={potion:'" + of + "'}]";
    }

    private static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect(String id) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(id)).orElseThrow();
    }

    private static ServerLevel level() {
        return PlayTour.end;
    }

    private static ServerPlayer player() {
        return PlayTour.player();
    }

    static void stand() {
        PlayTour.home = Vec3.atBottomCenterOf(MID.offset(-6, 0, 0));
        player().teleportTo(level(), PlayTour.home.x, PlayTour.home.y, PlayTour.home.z, -90, 0);
    }

    /** Creatures as {@code id, blocks ahead, blocks aside, ...}; the first is the one the bot aims at. */
    private static Mob come(Object... list) {
        Mob first = null;
        for (int i = 0; i < list.length; i += 3) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse((String) list[i]));
            Vec3 at = Vec3.atBottomCenterOf(MID).add(((Number) list[i + 1]).doubleValue() - 6, 0, ((Number) list[i + 2]).doubleValue());
            boolean flies = list[i].toString().matches(".*(phantom|sky|wyrm|ghast).*");
            if (!(type.spawn(level(), BlockPos.containing(at).above(flies ? 7 : 0), MobSpawnType.MOB_SUMMONED) instanceof Mob m)) {
                EndOverhaul.LOGGER.warn("PLAY no {}", list[i]);
                continue;
            }
            if (m instanceof io.github.rowena151.endoverhaul.entity.VoidDrifter d) d.setLarge(true); // a wild grown one: any that is kept stands up to nobody
            else m.setPersistenceRequired();
            m.setYRot(90);
            tallies.put(m, new Tally(m));
            if (first == null) first = m;
        }
        if (tallies.keySet().iterator().hasNext()) mark = tallies.keySet().iterator().next().getId();
        return first;
    }

    // ---- the server's side ----

    static void serverTick() {
        if (cases.isEmpty() || PlayTour.bot != Bot.USES) return;
        ServerPlayer p = player();
        if (now == null) {
            if (next >= cases.size()) return;
            if (ticks++ == 0) {
                for (Entity e : level().getEntities((Entity) null, new AABB(MID).inflate(90), e -> !(e instanceof ServerPlayer))) e.discard();
                if (!level().getBlockState(MID.offset(20, 0, 0)).isAir()) pool(Blocks.AIR.defaultBlockState());
                tallies.clear();
                own = -1;
                run("gamerule doMobSpawning false"); // nobody else on the platform
                stand();
                p.setHealth(p.getMaxHealth());
                p.removeAllEffects();
                p.addEffect(new MobEffectInstance(effect("minecraft:night_vision"), -1, 0, true, false));
                p.clearFire();
                p.getFoodData().eat(20, 1);
                Case c = cases.get(next);
                run("item replace entity @s hotbar.2 with " + (c.held.isEmpty() ? "air" : c.held));
                run("item replace entity @s weapon.offhand with " + (c.other.isEmpty() ? "air" : c.other));
            }
            if (ticks < 15) return;
            Case c = cases.get(next);
            c.who.run();
            mine = p.getHealth();
            spent = 0;
            ticks = shots = 0;
            begun++;
            now = c;
            return;
        }
        ticks++;
        float h = p.getHealth();
        if (h < mine) spent += mine - h;
        mine = h;
        boolean left = false;
        for (Entity e : level().getEntities((Entity) null, new AABB(MID).inflate(60), e -> e instanceof Projectile s && s.getOwner() == p && e.tickCount <= 1)) shots++;
        for (var e : tallies.entrySet()) {
            LivingEntity m = e.getKey();
            Tally t = e.getValue();
            if (t.died >= 0) continue;
            if (m.getHealth() < t.last) t.lost += t.last - m.getHealth();
            t.last = m.getHealth();
            t.far = Math.max(t.far, m.position().subtract(t.from).length());
            for (MobEffectInstance f : m.getActiveEffects()) t.effects.merge(f.getEffect().unwrapKey().orElseThrow().location().getPath(), 1, Integer::sum);
            if (!m.isAlive()) t.died = ticks;
            else left = true;
        }
        if (left && ticks < now.most && p.isAlive()) return;
        if (!left && ticks < now.most && ticks < 40) return; // what it dropped, what a mite does next
        StringBuilder b = new StringBuilder(now.name).append(" | ").append(ticks).append(" ticks, ").append(shots).append(" shots, player lost ").append(String.format("%.1f", spent)).append(p.isAlive() ? "" : " and DIED");
        for (Tally t : tallies.values())
            b.append(String.format(" | %s lost %.1f of it%s, moved %.1f, had %s", t.id, t.lost, t.died >= 0 ? ", dead at " + t.died : ", " + String.format("%.0f left", t.last), t.far, t.effects));
        Map<String, Integer> lies = new TreeMap<>();
        int xp = 0;
        for (Entity e : level().getEntities((Entity) null, new AABB(MID).inflate(60), e -> true)) {
            if (e instanceof ItemEntity i) lies.merge(BuiltInRegistries.ITEM.getKey(i.getItem().getItem()).getPath(), i.getItem().getCount(), Integer::sum);
            if (e instanceof ExperienceOrb o) xp += o.getValue();
        }
        PlayTour.note("CASE", b.append(" | lying ").append(lies).append(" xp ").append(xp).toString());
        now = null;
        ticks = 0;
        next++;
        if (next >= cases.size()) {
            PlayTour.note("CASE", "all done");
            ClientTour.soon(40);
            run("gamerule doMobSpawning true");
        }
    }

    private static void run(String command) {
        level().getServer().getCommands().performPrefixedCommand(player().createCommandSourceStack().withPermission(4), command);
    }

    // ---- the bot's side ----

    private static int seen, t;

    static void tick(Minecraft mc, LocalPlayer me) {
        Case c = now;
        if (c == null) {
            mc.options.keyUse.setDown(false);
            return;
        }
        if (seen != begun) {
            seen = begun;
            t = 0;
            fired = was = false;
        }
        me.getInventory().selected = 2;
        Entity m = mc.level.getEntity(mark);
        if (m == null || !m.isAlive()) m = another(mc, me);
        c.act.tick(me, m, t++);
    }

    /** The next one of those that came, once the first is dead: the nearest creature but one's own Brewer. */
    private static Entity another(Minecraft mc, LocalPlayer me) {
        Entity best = null;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof Mob && e.isAlive() && e.getId() != own && (best == null || e.distanceTo(me) < best.distanceTo(me))) best = e;
        return best;
    }

    private static boolean fired;

    /** Pitch (degrees, down is positive) for a shot of {@code speed} and {@code gravity} to come down on {@code d}. */
    static float pitch(Vec3 d, double speed, double gravity) {
        double flat = d.horizontalDistance(), best = Double.MAX_VALUE;
        float at = 0;
        for (float up = -60; up <= 45; up += 0.5F) {
            double x = 0, y = 0, vx = Math.cos(up * Mth.DEG_TO_RAD) * speed, vy = Math.sin(up * Mth.DEG_TO_RAD) * speed;
            for (int i = 0; i < 80 && x + vx < flat; i++) {
                x += vx;
                y += vy;
                vx *= 0.99;
                vy = vy * 0.99 - gravity;
            }
            double off = Math.abs(y + vy * (flat - x) / Math.max(vx, 1.0E-3) - d.y);
            if (off < best) {
                best = off;
                at = -up;
            }
        }
        return at;
    }

    private static void aim(LocalPlayer me, Entity m, double speed, double gravity) {
        Vec3 to = m.getBoundingBox().getCenter(), d = to.subtract(me.getEyePosition());
        double time = d.length() / speed;
        d = d.add(new Vec3(m.getX() - m.xo, 0, m.getZ() - m.zo).scale(time)); // where it will be
        PlayTour.aim(me, (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90, pitch(d, speed, gravity), 0.6F);
    }

    /** Draws for {@code full} ticks and lets go, over and over, aimed for a shot of that speed and drop. */
    private static Act draw(int full, double speed, double gravity) {
        return (me, m, t) -> {
            var use = Minecraft.getInstance().options.keyUse;
            if (m == null) {
                use.setDown(false);
                return;
            }
            aim(me, m, speed, gravity);
            if (t < 8) return; // first it takes aim
            use.setDown(!(me.isUsingItem() && me.getTicksUsingItem() >= full));
            if (!use.isDown()) fired = true;
        };
    }

    /** One shot, {@code after} ticks in; then only looks on. */
    private static Act once(Act act, int after) {
        return (me, m, t) -> {
            if (t >= after && !fired) act.tick(me, m, t);
            else {
                Minecraft.getInstance().options.keyUse.setDown(false);
                if (m != null) PlayTour.look(me, m.getBoundingBox().getCenter(), 0.2F);
            }
        };
    }

    /** One shot, then whatever is within reach gets the sword. */
    private static Act then(Act act) {
        return (me, m, t) -> {
            if (!fired) act.tick(me, m, t);
            else strike(me, m, t);
        };
    }

    private static Act crossbow(double speed) {
        return (me, m, t) -> {
            var use = Minecraft.getInstance().options.keyUse;
            ItemStack held = me.getMainHandItem();
            if (m == null) {
                use.setDown(false);
                return;
            }
            aim(me, m, speed, 0.05);
            if (CrossbowItem.isCharged(held)) {
                boolean go = t % 3 == 0;
                use.setDown(go);
                was = true;
            } else {
                if (was) fired = true;
                was = false;
                use.setDown(!(me.isUsingItem() && me.getTicksUsingItem() > CrossbowItem.getChargeDuration(held, me) + 4)); // a server a tick behind would not call it loaded
            }
        };
    }

    private static Act throwIt(int every, double speed, double gravity) {
        return (me, m, t) -> {
            if (m == null) return;
            aim(me, m, speed, gravity);
            Minecraft.getInstance().options.keyUse.setDown(t % every == every - 1);
        };
    }

    /** Raised as a shot comes near ({@code timed}), or let go and raised again all the time. */
    private static Act shield(boolean timed) {
        int[] until = {0}; // up for the whole of a volley, as a person holds it: a raise counts only from rest
        return (me, m, t) -> {
            if (t < 2) until[0] = 0;
            var use = Minecraft.getInstance().options.keyUse;
            Entity shot = null;
            for (Entity e : Minecraft.getInstance().level.entitiesForRendering())
                if (e instanceof Projectile p && p.getOwner() != me && p.distanceTo(me) < 40 && p.getDeltaMovement().dot(me.getEyePosition().subtract(p.position())) > 0 && (shot == null || p.distanceTo(me) < shot.distanceTo(me))) shot = p;
            Entity at = shot != null ? shot : m;
            if (at != null) PlayTour.look(me, at.getBoundingBox().getCenter(), 0.6F);
            if (!timed) use.setDown(t % 10 < 8);
            else {
                if (shot != null && shot.distanceTo(me) < Math.max(3, shot.getDeltaMovement().length() * 5)) until[0] = t + 12;
                use.setDown(t < until[0]);
            }
        };
    }

    /** The kit's sword (hotbar slot 0) on whoever is nearest, walked up to. */
    private static void strike(LocalPlayer me, Entity m, int t) {
        Minecraft mc = Minecraft.getInstance();
        Entity near = another(mc, me);
        if (near != null) PlayTour.swing(mc, me, near);
    }

    /** Walks up and strikes until one blow has landed; then stands and looks on. */
    private static Act hitOnce() {
        return (me, m, t) -> {
            if (m instanceof LivingEntity l && l.hurtTime > 0) fired = true;
            if (!fired && m != null) PlayTour.swing(Minecraft.getInstance(), me, m);
            else {
                PlayTour.sneak = false;
                PlayTour.jump = me.isInFluidType(); // stays up at the top of the water
            }
            if (fired && m != null) PlayTour.look(me, m.getBoundingBox().getCenter(), 0.3F);
        };
    }

    /** Strikes nobody while both live: keeps one of the two between itself and the other, and out of reach. */
    private static void bait(LocalPlayer me, Entity m, int t) {
        List<Mob> two = new ArrayList<>();
        for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) if (e instanceof Mob b && b.isAlive() && b.distanceTo(me) < 40) two.add(b);
        if (two.size() < 2) {
            strike(me, m, t);
            return;
        }
        two.sort(java.util.Comparator.comparingDouble(me::distanceTo));
        Vec3 a = two.get(0).position(), b = two.get(1).position(), out = a.subtract(b).multiply(1, 0, 1).normalize();
        Vec3 to = a.add(out.scale(4)), mid = Vec3.atBottomCenterOf(MID);
        if (to.subtract(mid).horizontalDistance() > WIDE - 5) to = mid;
        PlayTour.aim(me, PlayTour.yawTo(me, to), 10, 0.5F);
        PlayTour.forward = to.subtract(me.position()).horizontalDistance() > 0.8;
        me.setSprinting(PlayTour.forward);
        PlayTour.jump = me.horizontalCollision;
        Minecraft.getInstance().options.keyUse.setDown(false);
    }
}
