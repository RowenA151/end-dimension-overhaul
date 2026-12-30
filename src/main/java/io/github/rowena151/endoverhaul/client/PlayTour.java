package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.registry.ModRift;
import com.mojang.blaze3d.platform.NativeImage;
import io.github.rowena151.endoverhaul.command.LocateStructures;
import io.github.rowena151.endoverhaul.gametest.TourRoute;
import io.github.rowena151.endoverhaul.dungeon.ArenaStyle;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.combat.WindUp;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Dev-only play-through by a bot: a real survival player that walks, jumps, shoots and swings through the client's own
 * input, for judging the End as it plays instead of as it looks in a staged shot. Every sound, music change, hit taken,
 * dragon attack and nearby creature is written with its game time to {@code run-tour/play/<scene>.tsv}, and five frames
 * a second (with subtitles on) beside it. Run with {@code scripts/play.sh <scene> ...} (tour stops {@code play-<scene>}).
 */
final class PlayTour {
    private PlayTour() {}

    enum Bot { OFF, STAND, WANDER, FIGHT, CLIMB, GLIDE, HUNT, LISTEN, WALK, FEED, SEEK, TREK, CHASE, SWIM, CLIFF, LIFT, DROP, MARK, USES }

    private static final String END = "execute in minecraft:the_end run ";
    private static final int FRAME_EVERY = 4;
    private static final double EDGE = 4;
    /** On the name of an arena, a Keeper's hall or a fight on the ground: the bot runs aside from the dragon's attacks, and backs off from a creature winding up close to it, once it has had {@link #NOTICE} ticks to see them. */
    private static final String CAREFUL = "_careful";
    private static final int NOTICE = 5;
    /** On a scene's name: plain iron armour and sword. */
    private static final String IRON = "_iron";
    /** Enough land in a biome, of the 81 spots {@link #room} looks at, for a minute's walk. */
    private static final int ROOMY = 45;

    /** On a dungeon's name: once its fight is on (core) or won (vault), the bot breaks the block with its bare tools. */
    private static final String BREAK_CORE = "breakcore", BREAK_VAULT = "breakvault";

    private static MinecraftServer server;
    static ServerLevel end;
    private static boolean registered;
    static volatile Bot bot = Bot.OFF;
    private static volatile PrintWriter log;
    private static volatile File folder;
    private static ExecutorService writer;
    static int ticks;
    private static int frame, headingTicks, drawTicks, stuck;
    private static float heading;
    static boolean forward, back, jump, left, right, sneak;
    private static Vec3 lastPos = Vec3.ZERO;
    /** Where the bot last died, until it has been put back there. */
    private static volatile Vec3 fell;
    private static boolean asked;
    private static Vec3 died;
    /** Where a fight is fought from: the bot stays within a few steps of it. */
    static volatile Vec3 home;
    /** Up a tower or in the air: where a CLIMB or GLIDE bot starts, and goes back to once it has been brought down. */
    static volatile Vec3 perched;
    private static int downTicks, unreached;
    /** HUNT: how long the target has been out of sight with the bot getting nowhere, since when, and how long it still walks round. */
    private static int blocked, detour;
    private static Vec3 blockedAt = Vec3.ZERO;
    private static volatile boolean careful;
    /** For a careful bot: where the nearest creature is that is about to strike it; null if none. */
    private static volatile Vec3 threat;
    /** Whether that one comes flying, in a straight line. */
    private static volatile boolean diving;
    /** Which way it steps out of a dive's line (0: none comes), and how long a Glare has been charging. */
    private static int aside, glared;
    private static int threatTicks;
    /** The perch whose towers' crystals are gone from the start (fight2, fight3); whether its dragon still has to be brought down to its last third (fight3). */
    private static int[] felled;
    private static boolean worn;
    /** For a careful bot in a dragon fight: where the dragon is while one of its attacks goes on; null if none does. */
    private static volatile Vec3 dodge;
    private static int dodgeTicks, side;
    /** The answer to a Downdraft: it crouches and shoots on. */
    private static volatile boolean crouch;
    /** The Keeper whose fist is drawn back at the bot, and what {@link #blow} knows of that punch. */
    private static ThresholdKeeper puncher;
    private static long punchAt, steppedAway, keeperHurt;
    private static double punchGap, gap;
    /** The Trial Core of the arena being played, or null. */
    private static TrialCoreBlockEntity core;
    private static String lastTrial = "";
    /** The level the scene is played in: the End, or the Dead Lattice in a Strayed Hall. */
    private static ServerLevel where;
    /** A block the bot goes to between blows: to break it ({@link #dig}), else to use it. */
    private static volatile BlockPos errand;
    private static long choreSince;
    private static volatile boolean dig;
    private static boolean breakCore, breakVault;
    /** WALK: where it is going; SEEK: what it last flew to, and when. */
    static volatile Vec3 goal;
    private static Vec3 walked = Vec3.ZERO;
    private static int sought, soughtTicks;
    /** The stray doorway being played, and its hall's plan and middle. */
    private static io.github.rowena151.endoverhaul.stray.StrayLayout.Plan hall;
    private static BlockPos doorway, middle;
    /** How much land the last {@link #room} had. */
    private static int land;
    private static String lastDragon = "", lastMusic = "";
    private static float lastDragonHealth;

    static void stops(MinecraftServer srv, List<String> onlys, int ax, int az, Cluster c, int e, VisualPassTour.Sink sink) {
        server = srv;
        end = srv.getLevel(Level.END);
        register();
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        String cell = c.cell().i() + " " + c.cell().j();
        sink.add("play-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning true", "gamerule keepInventory true",
                "gamerule doImmediateRespawn true", "difficulty normal", "effect clear @s", "endoverhaul domain set " + cell + " active"), 20, () -> onClient(() -> {
                    var o = Minecraft.getInstance().options;
                    o.showSubtitles().set(true);
                    o.hideGui = false;
                }));
        for (String only : onlys) {
            if (!only.startsWith("play-") || only.equals("play-go") || only.equals("play-done")) continue;
            String scene = only.substring(5);
            if (!scene.matches("[a-z0-9_]+")) { // it names a folder too
                EndOverhaul.LOGGER.warn("PLAY no such scene: {}", scene);
                continue;
            }
            String name = scene.replace(CAREFUL, "").replace(IRON, ""); // what is played; the rest says how
            switch (name) {
                case "arrive" -> scene(sink, scene, () -> stand(ax - 5.5, az - 7.5), 2400, Bot.WANDER);
                // the dragon's three phases: its towers standing, its towers down, and down to its last quarter
                case "fight", "fight2", "fight3" -> scene(sink, scene, () -> {
                    arena(perch);
                    felled = name.equals("fight") ? null : perch;
                    worn = name.equals("fight3");
                }, 3600, Bot.FIGHT);
                // for the attacks only a player off the ground meets: up a tower by its crystal, and gliding with the towers down
                case "fighttower" -> scene(sink, scene, () -> {
                    arena(perch);
                    tower(perch);
                }, 2000, Bot.CLIMB);
                // the whole of it: up every tower whose crystal can't be shot from the ground, and then the dragon (PlayWhole)
                case "fightwhole" -> scene(sink, scene, () -> PlayWhole.start(perch, c), 20000, Bot.TREK);
                case "fightglide" -> scene(sink, scene, () -> {
                    arena(perch);
                    for (Entity x : near(EndCrystal.class, perch)) x.discard();
                    perched = home.add(0, 45, 0);
                }, 2000, Bot.GLIDE);
                // the Threshold Keeper in its hall
                case "keeper", "keeper2", "keeper3" ->
                        scene(sink, scene, () -> keeper(ax, az, name.equals("keeper2") ? 1 : name.equals("keeper3") ? 2 : 0), 1700, Bot.HUNT);
                // the trial hall under an End City, and the arenas' Core or Vault broken: mid-fight, or with loot still owed
                case "undercroft" -> scene(sink, scene, () -> undercroft(c), 7200, Bot.TREK);
                case BREAK_CORE, BREAK_VAULT -> scene(sink, scene, () -> trial(name.equals(BREAK_CORE) ? ArenaStyle.CHAIN_FORGE : ArenaStyle.WAYFARER, c), name.equals(BREAK_CORE) ? 1200 : 3600, Bot.HUNT);
                // from a cave through a stray doorway, by the drawing doors to the last platform, and its fight
                case "stray", "stray_grotto", "stray_crystal", "stray_lantern", "stray_heart", "stray_breach" ->
                        scene(sink, scene, () -> stray(c, name.substring("stray".length()).replace("_", "")), 4000, Bot.WALK);
                case "cocoon" -> scene(sink, scene, () -> cocoon(ax, az), 2400, Bot.FEED);
                // on an elytra: at the giant Puffwisps and Skyrays that live in a sky biome, and in the pull of an Inverted Shelf
                case "skyglide" -> scene(sink, scene, () -> {
                    biome("starward_shoals");
                    home = player().position();
                    perched = home.add(0, 40, 0);
                }, 3600, Bot.SEEK);
                case "shelfglide" -> scene(sink, scene, PlayTour::shelf, 2400, Bot.GLIDE);
                // from the islet over the stepping stones into a ruin of the Starward Shoals, to its loot and back
                case "torntower" -> scene(sink, scene, () -> ruin(io.github.rowena151.endoverhaul.skylayer.SkyRuins.Kind.TORN_TOWER, c), 2400, Bot.TREK);
                case "mooring" -> scene(sink, scene, () -> ruin(io.github.rowena151.endoverhaul.skylayer.SkyRuins.Kind.SLIPPED_MOORING, c), 2400, Bot.TREK);
                case "strandedship" -> scene(sink, scene, () -> ruin(io.github.rowena151.endoverhaul.skylayer.SkyRuins.Kind.STRANDED_SHIP, c), 2400, Bot.TREK);
                // the newest places, on foot, in the water and on the wing (PlayPlaces)
                case "moult", "boneshoals", "waters", "cliffglide", "cityaltar", "journey", "eyriebow", "eyriesword" -> PlayPlaces.scene(sink, scene, name, ax, az, perch, c);
                // creatures put to use as a player would, mostly at home in the Overworld (PlayUses)
                case "uses_lith", "uses_chime", "uses_shadow", "uses_mole", "uses_moth", "uses_stilled", "uses_hive", "uses_rasp" -> PlayUses.scene(sink, scene, name);
                case "combat_bench", "combat_sling", "combat_gear", "combat_brew", "combat_fray", "combat_struck", "combat_swim", "combat_duels", "combat_crab", "combat_gathered", "combat_wyrm" -> PlayCombat.scene(sink, scene, name);
                case "relays", "kelpclimb", "cradleway", "mothlead", "quarrels", "wayposts", "wellbed", "waystones" -> PlayTreks.scene(sink, scene, name, perch);
                case "fightveilwing", "fightwyrms", "fightelder" -> scene(sink, scene, () -> PlaySky.place(name), 1500, Bot.USES, "advancement grant @s only minecraft:end/kill_dragon"); // the sky's dragonkind (PlaySky)
                case "voidworm" -> scene(sink, scene, () -> PlayWorm.place(perch[0] - 160.5, perch[1] - 160.5), 6000, Bot.USES); // Alex's Mobs' Void Worm (PlayWorm)
                case "domain" -> scene(sink, scene, () -> stand(perch[0] - 160.5, perch[1] - 160.5), 1200, Bot.WANDER);
                // the sky's dungeons, their Trial Cores started as the bot comes in
                case "aerie", "observatory" -> scene(sink, scene, () -> skyTrial(name.equals("aerie"), c), 4800, Bot.HUNT);
                // the deep layer's: in the Drowned Reliquary's well hall
                case "reliquary" -> scene(sink, scene, PlayTour::reliquary, 2400, Bot.HUNT);
                default -> {
                    // beside one creature, or a herd of eight, for half a minute, to hear what it sounds like: mob_scutter, herd_scutter
                    if (scene.startsWith("mob_") || scene.startsWith("herd_") || scene.startsWith("moments_")) {
                        listen(sink, scene, ax, az);
                        break;
                    }
                    // an arena of each kind, its Trial Core started as the bot comes in: trial_chain_forge ...
                    ArenaStyle style = null;
                    for (ArenaStyle a : ArenaStyle.values()) if (name.equals("trial_" + a.name().toLowerCase(java.util.Locale.ROOT))) style = a;
                    ArenaStyle arena = style;
                    ArenaStyle deep = null;
                    for (ArenaStyle a : ArenaStyle.values()) if (name.equals("halls_" + a.name().toLowerCase(java.util.Locale.ROOT))) deep = a;
                    ArenaStyle under = deep;
                    if (arena != null) scene(sink, scene, () -> trial(arena, c), 1900, Bot.HUNT);
                    // the same dungeon from open ground outside: on foot past its urns and lesser vaults to the core, then its trial: halls_chain_forge ...
                    else if (under != null) scene(sink, scene, () -> halls(under, c), 7200, Bot.TREK);
                    else scene(sink, scene, () -> {
                        if (!structure(name)) biome(name);
                    }, 1200, Bot.WANDER);
                }
            }
        }
        sink.add("play-done", List.of(), 40, () -> {
            cut();
            onClient(() -> Minecraft.getInstance().options.showSubtitles().set(false));
        });
    }

    /** One scene: put down kitted out as a player who has got this far would be, then left to the bot. */
    static void scene(VisualPassTour.Sink sink, String scene, Runnable place, int length, Bot how, String... more) {
        List<String> kit = new ArrayList<>(List.of("gamemode spectator @s", "clear @s", "effect clear @s"));
        sink.add("play-" + scene + "-place", kit, 160, () -> {
            cut();
            core = null;
            home = null;
            fell = died = null;
            puncher = null;
            dodge = null;
            crouch = false;
            dodgeTicks = 0;
            dug = 0;
            unreached = drawTicks = blocked = detour = 0;
            lastTrial = "";
            where = end;
            errand = null;
            goal = null;
            hall = null;
            doorway = middle = null;
            trialAhead = null;
            outside = null;
            trialsLeft.clear();
            sights.clear();
            route = null;
            PlayPlaces.reset();
            PlayWhole.reset();
            PlayUses.reset();
            PlayCombat.reset();
            PlayTreks.reset();
            PlayWorm.reset();
            PlaySky.reset();
            breaks.clear();
            atRest = false;
            TourRoute.avoid.clear();
            fellShort.clear();
            opened = false;
            linger = 0;
            lost = 0;
            breakCore = scene.startsWith(BREAK_CORE);
            breakVault = scene.startsWith(BREAK_VAULT);
            place.run();
        });
        List<String> gear = new ArrayList<>(List.of("gamemode survival @s",
                "item replace entity @s armor.head with diamond_helmet[enchantments={levels:{'minecraft:protection':3}}]",
                "item replace entity @s armor.chest with diamond_chestplate[enchantments={levels:{'minecraft:protection':3}}]",
                "item replace entity @s armor.legs with diamond_leggings[enchantments={levels:{'minecraft:protection':3}}]",
                "item replace entity @s armor.feet with diamond_boots[enchantments={levels:{'minecraft:protection':3,'minecraft:feather_falling':4}}]",
                "item replace entity @s hotbar.0 with diamond_sword[enchantments={levels:{'minecraft:sharpness':4}}]",
                "item replace entity @s hotbar.1 with bow[enchantments={levels:{'minecraft:power':4,'minecraft:infinity':1}}]",
                "give @s arrow 64", "xp set @s 0 levels", "effect give @s instant_health 1 4", "effect give @s saturation 1 10"));
        if (scene.contains(IRON)) gear.replaceAll(g -> g.startsWith("item replace") && g.contains("diamond_") ? g.replaceAll("\\[enchantments.*", "").replace("diamond_", "iron_") : g);
        if (scene.startsWith(BREAK_CORE)) gear.addAll(List.of("effect give @s resistance 600 4", "effect give @s haste 600 19")); // or six creatures kill it long before the Core gives
        if (how == Bot.SEEK || how == Bot.TREK) gear.add("advancement grant @s only minecraft:end/kill_dragon"); // or the dragon's chain pulls it down from the sky
        if (how == Bot.FEED) gear.add("item replace entity @s hotbar.3 with endoverhaul:stabilised_chorus_fruit 16");
        if (how == Bot.GLIDE || how == Bot.SEEK) {
            gear.add("item replace entity @s armor.chest with elytra");
            gear.add("item replace entity @s hotbar.2 with firework_rocket[fireworks={flight_duration:1}] 64");
        }
        gear.addAll(List.of(more));
        sink.add("play-" + scene + "-start", gear, length, () -> {
            var p = player();
            p.fallDistance = 0;
            roll(scene);
            careful = scene.contains(CAREFUL);
            walked = p.position();
            sought = -1;
            soughtTicks = 0;
            if (scene.startsWith("keeper")) fresh(p);
            if (core != null) EndOverhaul.LOGGER.info("PLAY trial started: {}", core.tryStart(p, net.minecraft.world.item.ItemStack.EMPTY));
            bot = how;
        });
        sink.add("play-" + scene + "-cut", how == Bot.FEED ? List.of("gamerule randomTickSpeed 3") : List.of(), 10, () -> {
            for (var i : player().getInventory().items) if (!i.isEmpty()) note("HAS", i.getCount() + " " + BuiltInRegistries.ITEM.getKey(i.getItem()));
            cut();
        });
    }

    /** What {@link Bot#LISTEN} stands beside. */
    private static final List<Mob> company = new ArrayList<>();

    private static void listen(VisualPassTour.Sink sink, String scene, int ax, int az) {
        String creature = scene.substring(scene.indexOf('_') + 1);
        var type = BuiltInRegistries.ENTITY_TYPE.stream().filter(t -> {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            return id.getNamespace().equals(EndOverhaul.MODID) && io.github.rowena151.endoverhaul.sound.SmallTable.creature(id.getPath(), false).equals(creature);
        }).findFirst().orElseThrow(() -> new IllegalArgumentException("no creature " + creature));
        sink.add("play-" + scene + "-place", List.of("gamemode spectator @s", "clear @s", "gamerule doMobSpawning false", "stopsound @s"), 60, () -> {
            cut();
            stand(ax - 45.5, az - 7.5); // open ground, off the arrival court
            onClient(() -> Minecraft.getInstance().options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0.0));
        });
        sink.add("play-" + scene + "-start", List.of("gamemode creative @s"), 560, () -> {
            var p = player();
            alone(p);
            moments = scene.startsWith("moments_") ? creature : null;
            wet = type.create(end) instanceof io.github.rowena151.endoverhaul.waterkin.WaterKin;
            if (wet) tank(p.blockPosition(), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
            for (int i = 0; i < (scene.startsWith("herd_") ? 8 : 1); i++) {
                if (!(type.create(end) instanceof Mob m)) return;
                double far = 3 + m.getBbWidth() / 2 + i / 3 * 2;
                m.moveTo(p.getX() + (i % 3) * 2, p.getY() + 0.1, p.getZ() + far, 180, 0);
                m.setPersistenceRequired();
                end.addFreshEntity(m);
                company.add(m);
            }
            roll(scene);
            note("CLOCK", Long.toString(System.currentTimeMillis())); // to find the scene in PLAY_AUDIO's recording
            bot = Bot.LISTEN;
            sneak = creature.equals("knucklebone"); // it shuts itself in for anyone who walks up to it
        });
        sink.add("play-" + scene + "-cut", List.of(), 10, () -> {
            cut();
            company.forEach(Entity::discard);
            company.clear();
            if (wet) tank(player().blockPosition(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            wet = false;
            moments = null;
            io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = -1;
            end.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(true, server);
            onClient(() -> Minecraft.getInstance().options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(1.0));
        });
    }

    /** The creature whose one-off clips are played in turn, or null; and whether it is one of the water's, in {@link #tank}. */
    private static String moments;
    private static boolean wet;

    /** Water before the listener, held in by barriers; or air, to take it away. */
    private static void tank(BlockPos at, net.minecraft.world.level.block.state.BlockState fill) {
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-7, -1, 1), at.offset(7, 6, 14))) {
            int x = b.getX() - at.getX(), y = b.getY() - at.getY(), z = b.getZ() - at.getZ();
            boolean wall = Math.abs(x) == 7 || y == -1 || z == 1 || z == 14;
            if (y == -1 && !end.getBlockState(b).isAir() && !end.getBlockState(b).is(net.minecraft.world.level.block.Blocks.BARRIER)) continue;
            end.setBlock(b, wall && !fill.isAir() ? net.minecraft.world.level.block.Blocks.BARRIER.defaultBlockState() : fill, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    /** Plays the next of the clips that {@link io.github.rowena151.endoverhaul.sound.ClipTable} has a sound for. */
    private static void moment(Mob m, int n) {
        var file = software.bernie.geckolib.cache.GeckoLibCache.getBakedAnimations().get(EndOverhaul.id("animations/" + moments + ".animation.json"));
        if (file == null || Minecraft.getInstance().level == null || !(Minecraft.getInstance().level.getEntity(m.getId()) instanceof software.bernie.geckolib.animatable.GeoEntity shown)) return;
        List<String> clips = file.animations().keySet().stream().map(c -> c.substring(c.lastIndexOf('.') + 1)).filter(c -> io.github.rowena151.endoverhaul.sound.ClipTable.of(c) != null).sorted().toList();
        if (clips.isEmpty()) return;
        String clip = clips.get(n % clips.size());
        boolean played = false;
        for (var c : shown.getAnimatableInstanceCache().getManagerForId(m.getId()).getAnimationControllers().values()) played |= c.tryTriggerAnimation(clip);
        // an idle variant can't be asked for by name: the next of them, whichever that is
        io.github.rowena151.endoverhaul.anim.Anims.forcedIdle = played ? -1 : 1 + n % 5;
        note("CLIP", played ? clip : "idle variant " + (1 + n % 5));
    }

    /** No other creature near, so what is heard is the company's. */
    private static void alone(ServerPlayer p) {
        for (Mob m : end.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48))) if (!company.contains(m)) m.discard();
    }

    static ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void onClient(Runnable r) {
        Minecraft.getInstance().execute(r);
    }

    /** On the ground at (x, z), or at the nearest land to it. */
    static void stand(double x, double z) {
        for (int ring = 0; ring < 12; ring++)
            for (int k = 0; k < Math.max(1, ring * 6); k++) {
                double a = k * Math.PI * 2 / Math.max(1, ring * 6);
                int bx = Mth.floor(x + Math.cos(a) * ring * 6), bz = Mth.floor(z + Math.sin(a) * ring * 6);
                end.getChunk(bx >> 4, bz >> 4);
                int y = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
                BlockPos at = new BlockPos(bx, y, bz);
                if (y < 20 || !end.getFluidState(at.below()).isEmpty() || !end.getBlockState(at.above()).isAir()) continue;
                player().teleportTo(end, bx + 0.5, y, bz + 0.5, 0, 0);
                EndOverhaul.LOGGER.info("PLAY placed at {}", at);
                return;
            }
        EndOverhaul.LOGGER.warn("PLAY no land near {} {}", x, z);
        player().teleportTo(end, x, 120, z, 0, 0);
    }

    static <T extends Entity> List<T> near(Class<T> type, int[] perch) {
        return end.getEntitiesOfClass(type, new net.minecraft.world.phys.AABB(perch[0] - 200, -64, perch[1] - 200, perch[0] + 200, 400, perch[1] + 200));
    }

    /** On the flattest open ground 26 to 62 blocks from the perch, where most of the tower crystals can be seen: a spot a player would pick to fight from. */
    static void arena(int[] perch) {
        for (int cx = (perch[0] - 80) >> 4; cx <= (perch[0] + 80) >> 4; cx++) for (int cz = (perch[1] - 80) >> 4; cz <= (perch[1] + 80) >> 4; cz++) end.getChunk(cx, cz);
        List<EndCrystal> crystals = near(EndCrystal.class, perch);
        Vec3 best = null;
        double bestScore = -1.0E9;
        for (int r = 26; r <= 62; r += 6)
            for (int k = 0; k < 36; k++) {
                int x = perch[0] + (int) (Math.cos(k * Math.PI / 18) * r), z = perch[1] + (int) (Math.sin(k * Math.PI / 18) * r);
                int y = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z);
                if (y < 40) continue;
                double rough = 0;
                for (int dx = -12; dx <= 12; dx += 3)
                    for (int dz = -12; dz <= 12; dz += 3) rough += Math.min(8, Math.abs(SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x + dx, z + dz) - y));
                Vec3 eye = new Vec3(x + 0.5, y + 1.62, z + 0.5);
                int seen = 0;
                for (EndCrystal c : crystals)
                    if (end.clip(new ClipContext(eye, c.position().add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, c)).getType() == HitResult.Type.MISS) seen++;
                double score = seen * 12 - rough;
                if (score > bestScore) {
                    bestScore = score;
                    best = new Vec3(x + 0.5, y, z + 0.5);
                }
            }
        if (best == null) best = new Vec3(perch[0] + 0.5, 120, perch[1] + 0.5);
        home = best;
        player().teleportTo(end, best.x, best.y, best.z, 0, 0);
        EndOverhaul.LOGGER.info("PLAY fight ground at {} (score {}, {} crystals)", best, bestScore, crystals.size());
    }

    /** On the highest footing beside the tower crystal nearest the fight ground, below its top, as a player climbing for it would be. */
    private static void tower(int[] perch) {
        List<EndCrystal> crystals = new ArrayList<>(near(EndCrystal.class, perch));
        crystals.removeIf(c -> !c.showsBottom());
        crystals.sort(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(home)));
        for (EndCrystal c : crystals) {
            BlockPos at = c.blockPosition();
            for (int dy = 1; dy >= -12; dy--)
                for (int dx = -4; dx <= 4; dx++)
                    for (int dz = -4; dz <= 4; dz++) {
                        BlockPos p = at.offset(dx, dy, dz);
                        if (Math.max(Math.abs(dx), Math.abs(dz)) < 2 || !end.getBlockState(p).isAir() || !end.getBlockState(p.above()).isAir()
                                || end.getBlockState(p.below()).getCollisionShape(end, p.below()).isEmpty()) continue;
                        perched = Vec3.atBottomCenterOf(p);
                        player().teleportTo(end, perched.x, perched.y, perched.z, 0, 0);
                        EndOverhaul.LOGGER.info("PLAY up a tower at {}, its crystal at {}", p, at);
                        return;
                    }
        }
        EndOverhaul.LOGGER.warn("PLAY no footing on any of {} towers", crystals.size());
    }

    /** In the nearest arena of this kind, a few steps from its Trial Core. */
    private static void trial(ArenaStyle style, Cluster c) {
        var lat = EndLattice.get(server);
        double e = lat.settings().endScale();
        for (var s : WildDungeonSites.near(lat, c.centerX() * e, c.centerZ() * e, 16_000)) {
            if (s.style() != style) continue;
            var rooms = io.github.rowena151.endoverhaul.structure.TrialHallsPiece.in(end, s.chunkX(), s.chunkZ());
            for (var room : rooms)
                if (room.core() != null) {
                    BlockPos at = room.core();
                    for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) end.getChunk((at.getX() >> 4) + cx, (at.getZ() >> 4) + cz);
                    if (!(end.getBlockEntity(at) instanceof TrialCoreBlockEntity t)) continue;
                    core = t;
                    EndOverhaul.LOGGER.info("PLAY in a {}", room.chamber());
                    beside(at, 5);
                    return;
                }
            for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) end.getChunk((s.x() >> 4) + cx, (s.z() >> 4) + cz);
            for (int cx = -1; cx <= 1; cx++)
                for (int cz = -1; cz <= 1; cz++)
                    for (var be : end.getChunk((s.x() >> 4) + cx, (s.z() >> 4) + cz).getBlockEntities().values())
                        if (be instanceof TrialCoreBlockEntity t) {
                            core = t;
                            beside(t.getBlockPos(), 5);
                            return;
                        }
        }
        EndOverhaul.LOGGER.warn("PLAY no {} arena", style);
    }

    /** On open ground outside the nearest dungeon of this kind that has halls: its side rooms' vaults and its cores are what the bot goes to see. */
    private static void halls(ArenaStyle style, Cluster c) {
        var lat = EndLattice.get(server);
        double e = lat.settings().endScale();
        for (var s : WildDungeonSites.near(lat, c.centerX() * e, c.centerZ() * e, 40_000)) {
            if (s.style() != style) continue;
            var rooms = io.github.rowena151.endoverhaul.structure.TrialHallsPiece.in(end, s.chunkX(), s.chunkZ());
            if (rooms.isEmpty()) continue;
            plan(rooms);
            home = Vec3.atBottomCenterOf(outside(rooms.get(0).court()));
            outside = home;
            player().teleportTo(end, home.x, home.y, home.z, 0, 0);
            EndOverhaul.LOGGER.info("PLAY halls {} from {}: {}", rooms.stream().map(r -> r.chamber() == null ? r.kind().name() : r.chamber().name()).toList(), home, sights);
            return;
        }
        EndOverhaul.LOGGER.warn("PLAY no {} halls", style);
    }

    /** What a bot has to see to in a dungeon of these rooms: its lesser vaults, then its trials. */
    private static void plan(List<? extends io.github.rowena151.endoverhaul.structure.TrialHallsPiece> rooms) {
        for (var room : rooms) {
            var b = room.getBoundingBox();
            for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++) for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) end.getChunk(x, z);
            if (room.lesserVault() != null) sights.add(room.lesserVault());
        }
        for (var room : rooms)
            if (room.core() != null && end.getBlockEntity(room.core()) instanceof TrialCoreBlockEntity t) {
                if (trialAhead == null) {
                    sights.add(room.core());
                    trialAhead = room.core();
                } else trialsLeft.add(room.core());
            }
    }

    /** On open ground some way off from the court, where it can be walked to: as a player comes upon it. The court itself if there is none. */
    private static BlockPos outside(BlockPos court) {
        for (int r = 34; r > 12; r -= 7)
            for (int i = 0; i < 16; i++) {
                int x = court.getX() + (int) Math.round(Math.cos(i * Math.PI / 8) * r), z = court.getZ() + (int) Math.round(Math.sin(i * Math.PI / 8) * r);
                end.getChunk(x >> 4, z >> 4);
                BlockPos at = TourRoute.footing(end, new BlockPos(x, end.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z), 1);
                if (at == null || Math.abs(at.getY() - court.getY()) > 14) continue;
                var way = TourRoute.find(end, at, court, 3);
                if (way == null) continue;
                EndOverhaul.LOGGER.info("PLAY outside {}: {} steps to the court {}", at, way.size(), court);
                return at;
            }
        EndOverhaul.LOGGER.warn("PLAY no way in on foot to the court {}", court);
        return court;
    }

    /** Where a halls_ scene set out from, to walk back to once every trial is done; and its trials after the first. */
    private static Vec3 outside;
    private static final List<BlockPos> trialsLeft = new ArrayList<>();

    /** The Trial Core a TREK ends at, started when the bot gets there. */
    private static BlockPos trialAhead;

    /** Beside the Trial Core of the hall under the End City nearest the spawn cluster. */
    private static void undercroft(Cluster c) {
        double e = EndLattice.get(server).settings().endScale();
        for (var u : io.github.rowena151.endoverhaul.command.LocateUndercrofts.near(end, BlockPos.containing(c.centerX() * e, 64, c.centerZ() * e), 12)) {
            plan(u.rooms());
            home = Vec3.atBottomCenterOf(u.head());
            outside = home;
            player().teleportTo(end, home.x, home.y, home.z, 0, 0);
            EndOverhaul.LOGGER.info("PLAY undercroft {} from {}: {}", u.rooms().stream().map(r -> r.chamber() == null ? r.kind().name() : r.chamber().name()).toList(), home, sights);
            return;
        }
        EndOverhaul.LOGGER.warn("PLAY no undercroft");
    }

    /** In a cave, some steps before the nearest stray doorway; {@code cave} is part of the cave biome's name, or empty for any. */
    private static void stray(Cluster c, String cave) {
        var lat = EndLattice.get(server);
        double e = lat.settings().endScale();
        for (var d : io.github.rowena151.endoverhaul.command.LocateDoorways.find(io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity.sites(lat), BlockPos.containing(c.centerX() * e, 80, c.centerZ() * e), 16000, cave.isEmpty() ? 6 : 200)) {
            if (!d.site().kind().id().contains(cave)) continue;
            BlockPos at = d.pos();
            for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) end.getChunk((at.getX() >> 4) + cx, (at.getZ() >> 4) + cz);
            for (int y = at.getY() - 7; y <= at.getY() + 7; y++) {
                if (!end.getBlockState(at.atY(y)).is(io.github.rowena151.endoverhaul.registry.ModStray.STRAY_DOOR.get())) continue;
                doorway = at.atY(y);
                // out from it as far as one can walk straight back in: the bot finds no way round
                BlockPos p = doorway.relative(d.door().face(), 1);
                int out = 1;
                step:
                for (; out < 8; out++) {
                    for (int dy : new int[] {0, -1, 1}) {
                        BlockPos q = p.relative(d.door().face()).above(dy);
                        if (!free(q) || !free(q.above()) || free(q.below()) || dy < 0 && !free(q.above(2)) || dy > 0 && !free(p.above(2))) continue;
                        p = q;
                        continue step;
                    }
                    break;
                }
                player().teleportTo(end, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                home = player().position();
                EndOverhaul.LOGGER.info("PLAY {} blocks before the stray doorway at {} ({})", out, doorway, d.site().kind().id());
                return;
            }
        }
        EndOverhaul.LOGGER.warn("PLAY no stray doorway");
    }

    private static boolean free(BlockPos p) {
        return where.getBlockState(p).getCollisionShape(where, p).isEmpty();
    }

    /** On open ground by a wall, with a Chorus Moth; blocks tick two hundred times as fast, so the cocoon's half hour is over in seconds. */
    private static void cocoon(int ax, int az) {
        stand(ax - 45.5, az - 7.5);
        BlockPos at = player().blockPosition();
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 5; y++) end.setBlockAndUpdate(at.offset(x, y, 6), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState());
        end.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING).set(600, server);
        var moth = io.github.rowena151.endoverhaul.registry.ModPrey.CHORUS_MOTH.get().create(end);
        moth.moveTo(at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 3.5, 180, 0);
        end.addFreshEntity(moth);
        home = player().position();
    }

    /** Off the rim of the nearest plain Inverted Shelf, level with the air under it, to circle in and out of its pull. */
    private static void shelf() {
        int[] at = InvertedShelfTour.plainSpot(EndLattice.get(server));
        if (at == null) {
            EndOverhaul.LOGGER.warn("PLAY no Inverted Shelf");
            return;
        }
        for (int cx = -5; cx <= 5; cx++) for (int cz = -5; cz <= 5; cz++) end.getChunk((at[0] >> 4) + cx, (at[1] >> 4) + cz);
        InvertedShelfTour.place(end, at[0], at[1], 2, -22);
        perched = player().position();
        home = perched.add(-14, 0, 0);
        EndOverhaul.LOGGER.info("PLAY gliding round {}", home);
    }

    /** In the well hall of the Drowned Reliquary nearest the spawn Eyrie, a few steps from its Trial Core. */
    private static void reliquary() {
        var s = io.github.rowena151.endoverhaul.gametest.DeepBreachSmoke.nearest(EndLattice.get(server), 24, io.github.rowena151.endoverhaul.under.DrownedReliquary::at);
        if (s == null) {
            EndOverhaul.LOGGER.warn("PLAY no Drowned Reliquary");
            return;
        }
        BlockPos at = io.github.rowena151.endoverhaul.under.DrownedReliquary.core(s);
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) end.getChunk((at.getX() >> 4) + cx, (at.getZ() >> 4) + cz);
        if (end.getBlockEntity(at) instanceof TrialCoreBlockEntity t) core = t;
        beside(at, 5);
    }

    /** In the Elder Aerie over the spawn Eyrie, or in the nearest Starward Observatory, a few steps from its Trial Core. */
    private static void skyTrial(boolean aerie, Cluster c) {
        var lat = EndLattice.get(server);
        var p = io.github.rowena151.endoverhaul.config.SkyConfig.layout();
        int[] at = null;
        if (aerie) {
            var a = io.github.rowena151.endoverhaul.skylayer.SkyLayout.roost(lat, p, c).aerie();
            if (a != null) at = a.core();
        } else
            for (int i = -6; i <= 6; i++)
                for (int j = -6; j <= 6; j++) {
                    var h = io.github.rowena151.endoverhaul.skylayer.SkyLayout.halo(lat, p, i, j);
                    var o = h == null ? null : io.github.rowena151.endoverhaul.skylayer.SkyObservatory.at(p.observatory(), h);
                    if (o != null && (at == null || Math.hypot(o.x(), o.z()) < Math.hypot(at[0], at[2]))) at = o.core();
                }
        if (at == null) {
            EndOverhaul.LOGGER.warn("PLAY no such dungeon in the sky");
            return;
        }
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) end.getChunk((at[0] >> 4) + cx, (at[2] >> 4) + cz);
        BlockPos core0 = new BlockPos(at[0], at[1], at[2]);
        if (end.getBlockEntity(core0) instanceof TrialCoreBlockEntity t) core = t;
        beside(core0, 5);
    }

    /** Beside the nearest structure of this name (ours, or the End's own such as end_city), to walk about it; false if there is none. */
    static boolean structure(String name) {
        var all = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        for (var id : List.of(EndOverhaul.id(name), net.minecraft.resources.ResourceLocation.withDefaultNamespace(name))) {
            var holder = all.getHolder(id).orElse(null);
            if (holder == null) continue;
            for (var hit : LocateStructures.nearest(end, holder, new BlockPos(1500, 64, 1500), 1, 16000)) {
                var chunk = end.getChunk(hit.pos().getX() >> 4, hit.pos().getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS);
                var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), holder.value(), chunk);
                if (start == null || !start.isValid()) continue;
                var box = start.getBoundingBox();
                for (int cx = (box.minX() >> 4) - 2; cx <= (box.maxX() >> 4) + 2; cx++) for (int cz = (box.minZ() >> 4) - 2; cz <= (box.maxZ() >> 4) + 2; cz++) end.getChunk(cx, cz);
                stand(box.minX() - 3, box.getCenter().getZ());
                home = Vec3.atCenterOf(box.getCenter()).multiply(1, 0, 1).add(0, player().getY(), 0);
                EndOverhaul.LOGGER.info("PLAY {} at {}", name, box);
                return true;
            }
            EndOverhaul.LOGGER.warn("PLAY no {} within reach", name);
            return true;
        }
        return false;
    }

    /** In the {@code nth} nearest Keeper's dungeon to the spawn cluster (0: the nearest), across the hall from its post. */
    private static void keeper(int ax, int az, int nth) {
        var holder = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolderOrThrow(KeeperDungeonStructure.KEY);
        for (var hit : LocateStructures.nearest(end, holder, new BlockPos(ax, 64, az), nth + 1, 24000).stream().skip(nth).toList()) {
            var chunk = end.getChunk(hit.pos().getX() >> 4, hit.pos().getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS);
            var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), holder.value(), chunk);
            if (start == null || !start.isValid() || !(start.getPieces().get(0) instanceof KeeperDungeonPiece piece)) continue;
            var box = piece.getBoundingBox();
            for (int cx = (box.minX() >> 4) - 1; cx <= (box.maxX() >> 4) + 1; cx++) for (int cz = (box.minZ() >> 4) - 1; cz <= (box.maxZ() >> 4) + 1; cz++) end.getChunk(cx, cz);
            beside(piece.post(), 8);
            return;
        }
        EndOverhaul.LOGGER.warn("PLAY no Keeper's dungeon");
    }

    /** A Keeper saved with the world keeps the strength it was made with: gives the ones about the player the config's. */
    private static void fresh(ServerPlayer p) {
        for (ThresholdKeeper k : end.getEntitiesOfClass(ThresholdKeeper.class, p.getBoundingBox().inflate(32))) {
            k.getAttribute(Attributes.MAX_HEALTH).setBaseValue(EndOverhaulConfig.keeperHealth());
            k.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(EndOverhaulConfig.keeperAttack());
            k.setHealth(k.getMaxHealth());
            EndOverhaul.LOGGER.info("PLAY Keeper health {}, attack {}", k.getMaxHealth(), EndOverhaulConfig.keeperAttack());
        }
    }

    /** On a floor about {@code away} from {@code at} and near its height, facing it; the bot then stays about there. */
    private static void beside(BlockPos at, int away) {
        home = Vec3.atBottomCenterOf(at);
        for (int k = 0; k < 64; k++)
            for (int dy = 2; dy >= -3; dy--) {
                double a = k % 16 * Math.PI / 8, d = away - k / 16;
                BlockPos p = at.offset(Mth.floor(Math.cos(a) * d), dy, Mth.floor(Math.sin(a) * d));
                if (!where.getBlockState(p).getCollisionShape(where, p).isEmpty() || !where.getBlockState(p.above()).getCollisionShape(where, p.above()).isEmpty()
                        || where.getBlockState(p.below()).getCollisionShape(where, p.below()).isEmpty()) continue;
                player().teleportTo(where, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                EndOverhaul.LOGGER.info("PLAY placed at {}, beside {}", p, at);
                return;
            }
        EndOverhaul.LOGGER.warn("PLAY no floor beside {}", at);
    }

    /** On the floor of the nearest {@code name} biome to the main domain. */
    static void biome(String name) {
        var found = end.findClosestBiome3d(b -> b.is(EndOverhaul.id(name)), new BlockPos(1500, 64, 1500), 6400, 32, 24);
        if (found == null) {
            EndOverhaul.LOGGER.warn("PLAY no biome {}", name);
            return;
        }
        BlockPos at = found.getFirst();
        EndOverhaul.LOGGER.info("PLAY {} found at {}", name, at);
        boolean surface = at.getY() > 30 && at.getY() < 128 && !name.endsWith("hollow") && !name.endsWith("grotto") && !name.equals("deep_breach");
        if (surface) {
            // the nearest match from here is often a scrap: look from a few places and take the roomiest
            Vec3 room = room(name, at);
            for (int i = 0; i < 3 && land < ROOMY; i++) {
                var other = end.findClosestBiome3d(b -> b.is(EndOverhaul.id(name)), new BlockPos(i == 0 ? 5000 : 1500, 64, i == 1 ? 5000 : i == 2 ? -4000 : 1500), 6400, 32, 24);
                int before = land;
                Vec3 there = other == null ? null : room(name, other.getFirst());
                if (land > before) room = there;
                else land = before;
            }
            stand(room.x, room.z);
            return;
        }
        // Under the ground or up in the sky: any floor with headroom that is itself in the biome.
        for (int ring = 0; ring < 48; ring++)
            for (int k = 0; k < Math.max(1, ring * 6); k++) {
                double a = k * Math.PI * 2 / Math.max(1, ring * 6);
                int bx = Mth.floor(at.getX() + Math.cos(a) * ring * 3), bz = Mth.floor(at.getZ() + Math.sin(a) * ring * 3);
                end.getChunk(bx >> 4, bz >> 4);
                for (int dy = 0; dy < 200; dy++) {
                    BlockPos p = new BlockPos(bx, at.getY() + ((dy & 1) == 0 ? dy / 2 : -dy / 2), bz);
                    if (!end.getBlockState(p).isAir() || !end.getBlockState(p.above()).isAir() || !end.getBlockState(p.below()).isSolid()) continue;
                    if (!end.getBiome(p).is(EndOverhaul.id(name))) continue;
                    player().teleportTo(end, bx + 0.5, p.getY(), bz + 0.5, 0, 0);
                    EndOverhaul.LOGGER.info("PLAY placed at {}", p);
                    return;
                }
            }
        EndOverhaul.LOGGER.warn("PLAY no floor in {} near {}", name, at);
        player().teleportTo(end, at.getX(), at.getY(), at.getZ(), 0, 0);
    }

    /** Within 128 blocks of {@code at}, the spot with the most walkable land of the biome round it (the nearest match is often a crumb of an islet). */
    private static Vec3 room(String name, BlockPos at) {
        Vec3 best = Vec3.atBottomCenterOf(at);
        int bestLand = -1;
        for (int cx = -7; cx <= 7; cx++) for (int cz = -7; cz <= 7; cz++) end.getChunk((at.getX() >> 4) + cx, (at.getZ() >> 4) + cz);
        for (int dx = -80; dx <= 80; dx += 8)
            for (int dz = -80; dz <= 80; dz += 8) {
                int x = at.getX() + dx, z = at.getZ() + dz, y = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), round = 0;
                if (y < 20 || !end.getBiome(new BlockPos(x, y, z)).is(EndOverhaul.id(name))) continue;
                for (int i = -24; i <= 24; i += 6)
                    for (int j = -24; j <= 24; j += 6) {
                        int h = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + i, z + j);
                        if (Math.abs(h - y) <= 6 && end.getBiome(new BlockPos(x + i, h, z + j)).is(EndOverhaul.id(name))) round++;
                    }
                if (round > bestLand) {
                    bestLand = round;
                    best = new Vec3(x + 0.5, y, z + 0.5);
                }
            }
        EndOverhaul.LOGGER.info("PLAY {}: {} of 81 spots round {} are its land", name, bestLand, best);
        land = bestLand;
        return best;
    }

    // ---- the record ----

    private static void register() {
        if (registered) return;
        registered = true;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> clientTick());
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent e) -> {
            if (bot == Bot.OFF) return;
            var in = e.getInput();
            in.forwardImpulse = forward ? 1 : back ? -1 : 0;
            in.leftImpulse = (left ? 1 : 0) - (right ? 1 : 0);
            in.up = forward;
            in.down = back;
            in.jumping = jump && !crouch && !sneak;
            in.shiftKeyDown = crouch || sneak;
        });
        NeoForge.EVENT_BUS.addListener((PlaySoundEvent e) -> sound(e.getSound()));
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            var from = e.getSource().getEntity();
            if (from instanceof ThresholdKeeper && e.getEntity() instanceof ServerPlayer) keeperHurt = end.getGameTime();
            if (e.getEntity() instanceof ServerPlayer p)
                note("HURT", String.format("%.1f by %s (%s) health %.1f", e.getNewDamage(), e.getSource().getMsgId(),
                        from == null ? "-" : BuiltInRegistries.ENTITY_TYPE.getKey(from.getType()), p.getHealth()));
            else if (from instanceof ServerPlayer)
                note("HIT", String.format("%.1f to %s health %.1f", e.getNewDamage(), BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType()), e.getEntity().getHealth()));
        });
        // told by the server: the client can have its new body before it ever saw itself dead
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> {
            if (bot == Bot.OFF || !(e.getEntity() instanceof ServerPlayer p)) return;
            note("DEAD", String.format("at %.0f %.0f %.0f in %s", p.getX(), p.getY(), p.getZ(), p.level().dimension().location().getPath()));
            died = p.position();
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) -> {
            fell = died;
            died = null;
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Post e) ->
                note("LOOT", e.getOriginalStack().getCount() + " " + BuiltInRegistries.ITEM.getKey(e.getOriginalStack().getItem())));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> dragonTick());
    }

    static synchronized void note(String kind, String what) {
        PrintWriter out = log;
        if (out != null && end != null) out.println(end.getGameTime() + "\t" + kind + "\t" + what);
    }

    private static void sound(SoundInstance s) {
        Minecraft mc = Minecraft.getInstance();
        if (s == null || log == null || mc.player == null) return;
        s.resolve(mc.getSoundManager());
        double d = s.isRelative() ? 0 : Math.sqrt(mc.player.distanceToSqr(s.getX(), s.getY(), s.getZ()));
        var file = s.getSound();
        double vol = file == null ? 0 : s.getVolume();
        double reach = file == null ? 0 : Math.max(vol, 1) * file.getAttenuationDistance();
        String how = s.getAttenuation() == SoundInstance.Attenuation.NONE || d <= reach ? "heard" : "too far";
        note("SOUND", String.format("%s %s vol %.2f pitch %.2f dist %.0f %s at %.1f %.1f %.1f", s.getLocation(), s.getSource().getName(), vol, file == null ? 0 : s.getPitch(), d, how, s.getX(), s.getY(), s.getZ()));
    }

    /** The dragon's attack, phase and health, whenever they change. */
    private static void dragonTick() {
        if (log == null) return;
        if (bot == Bot.LISTEN && end.getGameTime() % 10 == 0) {
            alone(player());
            if (moments != null && end.getGameTime() % 90 == 0 && !company.isEmpty()) {
                int n = (int) (end.getGameTime() / 90);
                Mob m = company.get(0);
                onClient(() -> moment(m, n));
            }
            for (Mob m : company) { // one that wanders or flies off is brought back
                Vec3 by = player().position();
                double far = 3 + m.getBbWidth() / 2;
                if (m.isAlive() && m.position().distanceTo(by) > far + 6) m.teleportTo(by.x, by.y + 0.1, by.z + far);
            }
        }
        threat = careful ? winding(player()) : null;
        blow(player());
        if (bot == Bot.WALK) lead(player());
        if (bot == Bot.TREK) trek(player());
        PlayPlaces.serverTick(player());
        PlayWhole.serverTick(player());
        PlayUses.serverTick();
        PlayCombat.serverTick();
        PlayTreks.serverTick(player());
        PlayWorm.serverTick();
        PlaySky.serverTick();
        if (bot == Bot.SEEK || bot == Bot.GLIDE && perched != null) flight(player());
        // its chunk may have been away while the bot was dead: the one that stands there now
        if (core != null && where.isLoaded(core.getBlockPos()) && where.getBlockEntity(core.getBlockPos()) instanceof TrialCoreBlockEntity t) core = t;
        if (core != null) {
            String now = core.run().phase() + " wave " + core.run().wave() + " mobs " + core.liveMobs().size();
            if (!now.equals(lastTrial)) note("TRIAL", now);
            lastTrial = now;
            chores(player());
        }
        var ds = new ArrayList<ClusterDragon>();
        end.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(ClusterDragon.class), d -> true, ds, 1);
        if (ds.isEmpty()) return;
        ClusterDragon d = ds.get(0);
        ServerPlayer p = player();
        // (a tower's crystal, or the dragon, can come out of its chunk's file only a while after the bot stands there)
        if (bot == Bot.FIGHT && felled != null) for (Entity x : near(EndCrystal.class, felled)) x.discard();
        if (bot == Bot.FIGHT && worn && d.tickCount > 20) {
            worn = false;
            d.setHealth(d.getMaxHealth() * 0.3F);
        }
        // up there the bot doesn't fight, and a dragon nobody troubles goes back to sleep
        if ((bot == Bot.CLIMB || bot == Bot.GLIDE) && end.getGameTime() % 200 == 0) d.provoke();
        // its towers down before it began, it lies in its nest where the bot's arrows can't always reach it: the fight is on all the same
        if (bot == Bot.FIGHT && end.getGameTime() % 100 == 0 && d.crystalsAlive() == 0 && d.calm()) d.provoke();
        String now = d.fightPhase() + " " + d.getPhaseManager().getCurrentPhase().getPhase() + " attack " + d.attacks().playing() + " crystals " + d.crystalsAlive();
        if (!now.equals(lastDragon) || end.getGameTime() % 100 == 0) note("DRAGON", now + String.format(" at %.0f %.0f %.0f, %.0f from the player", d.getX(), d.getY(), d.getZ(), d.distanceTo(p)));
        lastDragon = now;
        // how much of a fight is within reach: to its middle, and to the nearest of its boxes
        if (end.getGameTime() % 10 == 0 && d.isAlive()) {
            double box = 1e9;
            for (var part : d.getParts()) box = Math.min(box, Math.sqrt(part.getBoundingBox().distanceToSqr(p.getEyePosition())));
            note("REACH", String.format("%.1f %.1f %d %.3f %s", d.distanceTo(p), box, d.crystalsAlive(), d.getHealth() / d.getMaxHealth(), d.attacks().beat()));
        }
        var attack = d.isAlive() ? d.attacks().playing() : null;
        // a strafe is answered by shooting on, as the plain bot does
        dodgeTicks = careful && attack != null && attack != DragonFightPlan.Attack.BREATH_STRAFE ? dodgeTicks + 1 : 0;
        crouch = dodgeTicks > NOTICE && attack == DragonFightPlan.Attack.DOWNDRAFT;
        dodge = dodgeTicks > NOTICE && !crouch ? d.position() : null;
        if (d.getHealth() != lastDragonHealth) note("DRAGON_HP", String.format("%.1f / %.0f", d.getHealth(), d.getMaxHealth()));
        lastDragonHealth = d.getHealth();
    }

    /** What there is to do at a Trial Core besides fighting: break it as its fight goes on, or open or break the vault that owes loot. */
    private static void chores(ServerPlayer p) {
        ServerLevel l = where;
        BlockPos at = core.getBlockPos(), was = errand;
        var run = core.run();
        errand = null;
        if (breakCore) {
            if (l.getBlockEntity(at) == core && run.phase() == io.github.rowena151.endoverhaul.dungeon.TrialRun.Phase.ACTIVE) errand = at;
            dig = true;
        } else if (run.phase() != io.github.rowena151.endoverhaul.dungeon.TrialRun.Phase.ACTIVE) {
            var vault = was != null && l.getBlockEntity(was) instanceof io.github.rowena151.endoverhaul.dungeon.TrialVaultBlockEntity v ? v : was == null && end.getGameTime() % 20 == 0 ? core.nearestVault(l) : null;
            if (vault != null && vault.owes(p.getUUID())) errand = vault.getBlockPos();
            dig = breakVault;
        }
        if (outside != null && was != null && errand == null && run.phase() != io.github.rowena151.endoverhaul.dungeon.TrialRun.Phase.ACTIVE) { // won and emptied: on to the next, or out
            home = outside;
            core = null;
            if (trialsLeft.isEmpty()) note("TREK", "back out");
            else {
                trialAhead = trialsLeft.remove(0);
                sights.add(trialAhead);
                note("TREK", "to the next chamber");
            }
            route = null;
            bot = Bot.TREK;
        }
        if (!java.util.Objects.equals(was, errand)) choreSince = end.getGameTime();
        else if (errand != null && route != null && end.getGameTime() - choreSince > 600) { // it fell off the way, or something holds it: found anew
            route = null;
            choreSince = end.getGameTime();
        } else if (errand != null && route == null && p.onGround() && (end.getGameTime() - choreSince) % 100 == 99) { // up on a gallery, or round a wall: the way there on foot
            BlockPos from = TourRoute.footing(l, BlockPos.containing(p.position().add(0, 0.1, 0)), 1);
            leg = 0;
            route = from == null ? null : TourRoute.find(l, from, errand, 3);
            note("ROUTE", route == null ? "NO WAY to it on foot" : "to it, " + route.size() + " steps");
        }
        if (!java.util.Objects.equals(was, errand)) note("CHORE", errand == null ? "done" : (dig ? "break " : "use ") + BuiltInRegistries.BLOCK.getKey(l.getBlockState(errand).getBlock()) + " at " + errand.toShortString());
    }

    /** WALK: to the doorway, then by the doors that lead on, and to the fight once on the last platform. */
    private static void lead(ServerPlayer p) {
        if (p.position().distanceTo(walked) > 6) note("DOOR", String.format("%.0f %.0f %.0f to %.0f %.0f %.0f in %s", walked.x, walked.y, walked.z, p.getX(), p.getY(), p.getZ(), p.level().dimension().location().getPath()));
        walked = p.position();
        if (doorway == null) return;
        if (p.level() == end) {
            goal = Vec3.atBottomCenterOf(doorway);
            route = null;
            return;
        }
        if (!io.github.rowena151.endoverhaul.deadlattice.DeadLattice.isDead(p.level())) return; // died on the way: on its way back
        where = p.serverLevel();
        if (hall == null) {
            var halls = io.github.rowena151.endoverhaul.stray.StrayHalls.halls(server);
            int i = halls.indexAt(p.blockPosition());
            if (i < 0) return;
            hall = halls.hall(i).plan();
            middle = halls.middle(i);
        }
        int room = 0;
        for (int i = 1; i < hall.rooms().size(); i++) if (off(p, i) < off(p, room)) room = i;
        if (room < hall.arena()) {
            for (var d : hall.doors())
                if (d.room() == room && d.to() == io.github.rowena151.endoverhaul.stray.StrayLayout.To.ON) onwards(p, middle.offset(d.x(), d.y(), d.z()));
            return;
        }
        route = null;
        var a = hall.rooms().get(room);
        BlockPos at = middle.offset(a.x(), a.y() + 1, a.z());
        if (!(where.getBlockEntity(at) instanceof TrialCoreBlockEntity t)) return;
        core = t;
        home = Vec3.atBottomCenterOf(at);
        note("START", "trial " + t.tryStart(p, net.minecraft.world.item.ItemStack.EMPTY));
        bot = Bot.HUNT;
    }

    /** WALK in a hall: the way on foot to the door that leads on, found anew when it gets no further. */
    private static void onwards(ServerPlayer p, BlockPos door) {
        Vec3 to = Vec3.atBottomCenterOf(door);
        if (!to.equals(goal)) {
            goal = to;
            route = null;
        }
        List<Vec3> on = route;
        if (on != null) {
            int at = leg; // the client moves it on
            stay = at == stayLeg ? stay + 1 : 0;
            stayLeg = at;
            if (stay <= 80 || at >= on.size()) return;
            note("STUCK", String.format("at %.2f %.2f %.2f, can't step to %s", p.getX(), p.getY(), p.getZ(), on.get(at)));
            TourRoute.avoid.add(BlockPos.containing(on.get(at)));
            stay = 0;
            route = null;
        } else if (p.onGround() && end.getGameTime() % 20 == 0 && p.position().distanceTo(to) > 3) {
            BlockPos from = TourRoute.footing(p.serverLevel(), BlockPos.containing(p.position().add(0, 0.1, 0)), 1);
            var way = from == null ? null : io.github.rowena151.endoverhaul.gametest.StrayHallChecks.way(p.serverLevel(), from, door, io.github.rowena151.endoverhaul.gametest.StrayHallChecks.INTO);
            note("ROUTE", "to the door at " + door.toShortString() + (way == null ? ": NO WAY" : ": " + way.size() + " steps"));
            leg = stay = 0;
            route = way;
        }
    }

    private static double off(ServerPlayer p, int room) {
        var r = hall.rooms().get(room);
        return p.distanceToSqr(middle.getX() + r.x(), middle.getY() + r.y(), middle.getZ() + r.z());
    }

    /** TREK: what is left to visit, the way to the first of it, and where the walk began. */
    static final List<BlockPos> sights = new java.util.concurrent.CopyOnWriteArrayList<>();
    /** Of the sights, the ones it breaks though they are neither chest nor urn. */
    static final java.util.Set<BlockPos> breaks = java.util.concurrent.ConcurrentHashMap.newKeySet();
    static volatile List<Vec3> route;
    static volatile int leg;
    private static int lost, stay, stayLeg, fought;
    /** Steps it has fallen short of once. */
    private static final java.util.Set<BlockPos> fellShort = new java.util.HashSet<>();
    /** Whether it is fighting something on its way. */
    private static volatile boolean busy;

    /** On the islet the nearest ruin of this kind lies off, before its stepping stones, with its vault or urns to visit. */
    private static void ruin(io.github.rowena151.endoverhaul.skylayer.SkyRuins.Kind kind, Cluster c) {
        var lat = EndLattice.get(server);
        double e = lat.settings().endScale(), cx = c.centerX() * e, cz = c.centerZ() * e;
        io.github.rowena151.endoverhaul.skylayer.SkyRuins.Ruin r = null;
        for (int i = -24; i <= 24; i++)
            for (int j = -24; j <= 24; j++) {
                var q = io.github.rowena151.endoverhaul.skylayer.SkyRuins.ruin(lat, io.github.rowena151.endoverhaul.config.SkyConfig.layout(), i, j);
                if (q != null && q.kind() == kind && (r == null || Math.hypot(q.x() - cx, q.z() - cz) < Math.hypot(r.x() - cx, r.z() - cz))) r = q;
            }
        if (r == null) {
            EndOverhaul.LOGGER.warn("PLAY no {}", kind);
            return;
        }
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) end.getChunk((r.x() >> 4) + x, (r.z() >> 4) + z);
        for (BlockPos p : BlockPos.betweenClosed(r.x() - 14, r.ground() - 64, r.z() - 14, r.x() + 14, r.ground() + 26, r.z() + 14)) {
            var s = end.getBlockState(p);
            if (s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get()) || s.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) sights.add(p.immutable());
        }
        BlockPos from = TourRoute.footing(end, new BlockPos(r.x() + (int) Math.round(Math.cos(r.toward()) * 19), r.ground(), r.z() + (int) Math.round(Math.sin(r.toward()) * 19)), 5);
        EndOverhaul.LOGGER.info("PLAY {}: from {} to {}", r, from, sights);
        if (from == null) return;
        home = Vec3.atBottomCenterOf(from);
        player().teleportTo(end, home.x, home.y, home.z, 0, 0);
    }

    /** TREK on the server: finds the way to the next sight, and back at the end. */
    private static void trek(ServerPlayer p) {
        if (home == null || p.isDeadOrDying()) return;
        List<Vec3> on = route; // the client drops both once a sight is done
        BlockPos sight = sights.stream().findFirst().orElse(null);
        if (on != null) {
            if (sight != null && end.getGameTime() % 10 == 0 && leg >= on.size() && end.getBlockState(sight).isAir()) {
                Vec3 at = Vec3.atCenterOf(sight);
                StringBuilder b = new StringBuilder();
                for (var i : end.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, net.minecraft.world.phys.AABB.ofSize(at, 12, 40, 12)))
                    b.append(String.format(" %s (%.1f off, %.1f down)", i.getItem(), i.position().subtract(at).horizontalDistance(), at.y - i.getY()));
                note("DROPS", b.isEmpty() ? "none left" : b.substring(1));
            }
            Vec3 to = on.get(Math.min(leg, on.size() - 1));
            stay = leg == stayLeg && leg < on.size() ? stay + (busy && stay < 80 && ++fought < 400 ? 0 : 1) : 0; // a fight on the way is no wall
            if (leg != stayLeg) fought = 0;
            stayLeg = leg;
            if (stay > 80) { // it can't make this step: another way round it
                note("STUCK", String.format("at %.2f %.2f %.2f, can't step to %.1f %.1f %.1f", p.getX(), p.getY(), p.getZ(), to.x, to.y, to.z));
                // it fell off its way: the step may well be good, so it gets a second try
                if (p.getY() > to.y - 1.3 || !fellShort.add(BlockPos.containing(to))) TourRoute.avoid.add(BlockPos.containing(to));
                stay = 0;
                route = null;
                return;
            }
            lost = p.getY() < to.y - 5 || p.position().distanceTo(to) > 6 ? lost + 1 : 0;
            if (lost > 60) {
                note("LOST", String.format("at %.0f %.0f %.0f, step %d of %d", p.getX(), p.getY(), p.getZ(), leg, on.size()));
                route = null;
                if (p.getY() < to.y - 5) p.teleportTo(end, home.x, home.y, home.z, 0, 0);
                p.fallDistance = 0;
            }
            return;
        }
        if (!p.onGround() || end.getGameTime() % 10 != 0) return;
        if (sight == null && trialAhead != null) {
            if (!(end.getBlockEntity(trialAhead) instanceof TrialCoreBlockEntity t)) return;
            core = t;
            trialAhead = null;
            home = Vec3.atBottomCenterOf(core.getBlockPos());
            note("TREK", "at the core: " + core.tryStart(p, net.minecraft.world.item.ItemStack.EMPTY));
            bot = Bot.HUNT;
            return;
        }
        if (sight == null && PlayTreks.pitching()) return;
        if (sight == null && PlayPlaces.next()) return;
        if (sight != null && !end.isLoaded(sight)) return; // set down only just now: the land comes a moment later
        lost = 0;
        BlockPos to = sight == null ? BlockPos.containing(home) : sight, from = TourRoute.footing(end, BlockPos.containing(p.position().add(0, 0.1, 0)), 1);
        var way = from == null ? null : TourRoute.find(end, from, to, sight == null ? 2 : 4, PlayPlaces.level);
        note("ROUTE", (sight == null ? "back to " : "to ") + to.toShortString() + (way == null ? ": NO WAY" + (from == null ? "" : " past " + TourRoute.nearest.toShortString()) : ": " + way.size() + " steps"));
        if (way == null) {
            if (sight == null) {
                bot = Bot.STAND;
                ClientTour.soon(100);
            } else sights.remove(0);
            return;
        }
        leg = 0;
        route = way;
    }

    /** TREK on the client: along the way found, shooting the Shulkers it can see, and at its end the Cracked Vault is opened or the urn broken. */
    private static void follow(Minecraft mc, LocalPlayer me) {
        if (PlayTreks.pitching(mc, me)) return;
        Mob foe = null;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof net.minecraft.world.entity.monster.Shulker s && s.isAlive() && s.distanceTo(me) < 16 && (s.getClientPeekAmount(1) > 0.2F || s.distanceTo(me) < 3.4) /* shut, it turns arrows */ && me.hasLineOfSight(s) && (foe == null || s.distanceTo(me) < foe.distanceTo(me))) foe = s;
        if (foe != null && (foe.distanceTo(me) < 3.4 || me.onGround() || me.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION))) {
            busy = true;
            if (foe.distanceTo(me) < 3.4) swing(mc, me, foe);
            else shootAt(mc, me, foe.getBoundingBox().getCenter());
            return;
        }
        mc.options.keyUse.setDown(false);
        Mob after = foe(mc, me, 4);
        busy = after != null || me.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
        if (after != null) {
            swing(mc, me, after);
            return;
        }
        if (route == null) return;
        if (along(mc, me)) {
            if (sights.isEmpty()) {
                note("TREK", "back where it began");
                ClientTour.soon(100);
                bot = Bot.STAND;
                return;
            }
            BlockPos at = sights.get(0);
            look(me, Vec3.atCenterOf(at), 0.5F);
            me.getInventory().selected = 0;
            if (linger > 0 && mc.level.getBlockState(at).isAir()) {
                if (--linger > 0) { // up to what fell out of it
                    if (me.position().distanceTo(Vec3.atBottomCenterOf(at)) > 0.8) walk(mc, me, yawTo(me, Vec3.atCenterOf(at)));
                    return;
                }
                dug = 0;
                sights.remove(0);
                route = null;
                return;
            }
            var there = mc.level.getBlockState(at);
            if (!breaks.contains(at) && !there.is(net.minecraft.world.level.block.Blocks.CHEST) && !there.is(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get())) {
                note("REACHED", BuiltInRegistries.BLOCK.getKey(there.getBlock()) + " at " + at.toShortString());
                if (there.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.VOID_ALTAR.get()) || there.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.CRACKED_VAULT.get()))
                    mc.gameMode.useItemOn(me, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
                if (BuiltInRegistries.BLOCK.getKey(there.getBlock()).getPath().equals("ender_relay")) { // a pearl for it, in the hand's fourth slot
                    me.getInventory().selected = 3;
                    note("USE", mc.gameMode.useItemOn(me, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false)).toString());
                }
                if (there.is(ModRift.RIFT_GATE.get())) PlayTreks.pitch(at); // before the sight goes: the server asks for the next one
                sights.remove(0);
                route = null;
                return;
            }
            linger = 60;
            if (mc.level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.CHEST) && !opened) {
                opened = true;
                mc.gameMode.useItemOn(me, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
                return;
            }
            dig(mc, me, at);
            return;
        }
    }

    /** One tick along the way found; true at its end. */
    static boolean along(Minecraft mc, LocalPlayer me) {
        List<Vec3> way = route;
        if (way == null) return false;
        if (leg >= way.size()) return true;
        Vec3 to = way.get(leg), off = to.subtract(me.position());
        boolean vine = me.onClimbable();
        if (off.horizontalDistance() < 0.3 && Math.abs(off.y) < (vine ? 0.5 : 0.8)) {
            leg++;
            return leg >= way.size();
        }
        // on a vine: let go to slide, jump to climb; else straight at the next step, whatever lies beside it
        boolean plumb = vine && off.horizontalDistance() < (me.verticalCollision && !me.onGround() ? 0.1 : 0.3); // nearer the middle when its head catches on a hatch's edge
        if (!plumb) {
            aim(me, yawTo(me, to), 15, 0.6F);
            forward = Math.abs(Mth.wrapDegrees(yawTo(me, to) - me.getYRot())) < 25;
        }
        jump = vine && off.y > 0.3 || me.onGround() && (off.y > 0.6 && off.horizontalDistance() < 1.6 || off.horizontalDistance() > 1.7 && forward && brink(me, off) || me.horizontalCollision && forward);
        me.setSprinting(forward && off.horizontalDistance() > 2.2);
        return false;
    }

    /** Whether the next stride that way would leave the ground: the place to leap from. */
    private static boolean brink(LocalPlayer me, Vec3 off) {
        Vec3 ahead = off.multiply(1, 0, 1).normalize().scale(0.25);
        return me.level().noCollision(me, me.getBoundingBox().inflate(-0.25, 0, -0.25).move(ahead.x, -0.6, ahead.z));
    }

    private static int linger;
    private static boolean opened;

    /** How a glide goes: speed, climb and what holds it up, twice a second. */
    private static void flight(ServerPlayer p) {
        if (end.getGameTime() % 10 != 0) return;
        Vec3 v = p.getKnownMovement();
        StringBuilder b = new StringBuilder();
        p.getActiveEffects().forEach(x -> b.append(' ').append(x.getEffect().getRegisteredName().replaceAll(".*:", "")));
        note("FLY", String.format("%s at %.0f %.0f %.0f speed %.2f climb %.2f gravity %.3f%s", p.isFallFlying() ? "gliding" : p.onGround() ? "standing" : "falling", p.getX(), p.getY(), p.getZ(), v.length(), v.y, p.getGravity(), b));
    }

    /** Each punch of a Keeper: how far off the bot was as the fist went back and as it came, when it first stepped away, and whether it was hit. */
    private static void blow(ServerPlayer p) {
        if (puncher == null) {
            for (ThresholdKeeper k : p.serverLevel().getEntitiesOfClass(ThresholdKeeper.class, p.getBoundingBox().inflate(8), k -> k.isAlive() && k.isPunching())) puncher = k;
            if (puncher == null) return;
            punchAt = end.getGameTime();
            punchGap = gap = puncher.distanceTo(p);
            steppedAway = -1;
            return;
        }
        long now = end.getGameTime() - punchAt;
        double was = gap;
        gap = puncher.distanceTo(p);
        if (steppedAway < 0 && gap > was + 0.03) steppedAway = now;
        if (puncher.isPunching() && puncher.isAlive() && now < 200) return;
        note("BLOW", String.format("after %d ticks, gap %.2f then %.2f, first step away %s, %s, %s", now, punchGap, gap,
                steppedAway < 0 ? "never" : "at " + steppedAway, p.isSprinting() ? "sprinting" : "walking", end.getGameTime() - keeperHurt <= 1 ? "HIT" : "missed"));
        puncher = null;
    }

    /** The nearest creature within 7 blocks of the player that has been winding up a blow for {@link #NOTICE} ticks. */
    private static Vec3 winding(ServerPlayer p) {
        Mob near = null;
        for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(7), Mob::isAlive)) {
            boolean up = m instanceof ThresholdKeeper k ? k.isWindingUp() || k.isPunching()
                    : WindUp.of(m);
            if (up && (near == null || m.distanceToSqr(p) < near.distanceToSqr(p))) near = m;
        }
        diving = near instanceof io.github.rowena151.endoverhaul.entity.Wyrm;
        threatTicks = near == null ? 0 : threatTicks + 1;
        return threatTicks > NOTICE ? near.position() : null;
    }

    private static void roll(String scene) {
        File dir = new File(Minecraft.getInstance().gameDirectory, "play/" + scene);
        dir.mkdirs();
        File[] old = dir.listFiles((d, n) -> n.endsWith(".jpg"));
        if (old != null) for (File o : old) o.delete();
        lastDragon = "";
        try {
            log = new PrintWriter(new FileWriter(new File(dir, "log.tsv")), true);
        } catch (IOException ex) {
            throw new java.io.UncheckedIOException(ex);
        }
        writer = Executors.newSingleThreadExecutor();
        frame = ticks = 0;
        folder = dir;
    }

    private static void cut() {
        bot = Bot.OFF;
        sneak = false;
        forward = back = jump = left = right = false;
        folder = null;
        onClient(() -> Minecraft.getInstance().options.keyUse.setDown(false));
        if (log != null) log.close();
        log = null;
        if (writer != null) writer.shutdown();
        writer = null;
    }

    private static void clientTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (bot == Bot.OFF || me == null || mc.level == null) return;
        if (mc.screen != null) mc.setScreen(null);
        ticks++;
        if (me.isDeadOrDying()) {
            if (!asked) me.respawn();
            asked = true;
            return;
        }
        asked = false;
        if (fell != null) {
            // the server has a new player for it now: back to where it died, to carry on
            Vec3 at = fell;
            fell = null;
            boolean inside = (bot == Bot.HUNT || bot == Bot.WALK) && home != null || where != end; // an arena or a hall, maybe under the ground
            server.execute(() -> {
                if (PlayWhole.on()) PlayWhole.back();
                else if (PlayCombat.on()) PlayCombat.stand();
                else if (PlayWorm.on()) stand(home.x, home.z);
                else if (PlaySky.on()) player().teleportTo(end, home.x, home.y, home.z, 0, 0);
                else if (bot == Bot.USES) PlayUses.back();
                else if (inside) beside(BlockPos.containing(home), 8);
                else stand(at.x, at.z);
            });
            return;
        }
        if (ticks % 100 == 0) census(mc, me);
        if (ticks % FRAME_EVERY == 0) shoot(mc);
        forward = back = jump = left = right = false;
        switch (bot) {
            case WANDER -> wander(mc, me);
            case FIGHT -> fight(mc, me);
            case HUNT -> hunt(mc, me);
            case CLIMB -> climb(mc, me);
            case GLIDE -> glide(mc, me);
            case WALK -> {
                Vec3 to = goal;
                if (to == null) break;
                if (route != null) {
                    if (along(mc, me)) route = null;
                    break;
                }
                look(me, to.add(0, 1.2, 0), 0.4F);
                if (doorway != null && mc.level.dimension() == net.minecraft.world.level.Level.END) { // the way in was tried step by step: straight up it
                    forward = true;
                    jump = me.horizontalCollision;
                    break;
                }
                if (detour > 0) detour--;
                else heading = yawTo(me, to);
                walk(mc, me, heading);
                if (stuck == 0 && headingTicks == 60) { // it got nowhere and turned away: round whatever it is
                    headingTicks = 0;
                    detour = 25;
                }
            }
            case FEED -> feed(mc, me);
            case SEEK -> seek(mc, me);
            case TREK -> follow(mc, me);
            case CHASE -> PlayPlaces.chase(mc, me);
            case SWIM -> PlayPlaces.swim(mc, me);
            case CLIFF -> PlayPlaces.cliff(mc, me);
            case LIFT -> PlayWhole.ride(mc, me);
            case DROP -> PlayWhole.drop(mc, me);
            case MARK -> PlayWhole.shoot(mc, me);
            case USES -> {
                if (PlayCombat.on()) PlayCombat.tick(mc, me);
                else if (PlayWorm.on()) PlayWorm.tick(mc, me);
                else if (PlaySky.on()) PlaySky.tick(mc, me);
                else PlayUses.tick(mc, me);
            }
            case LISTEN -> {
                for (Entity e : mc.level.entitiesForRendering())
                    if (e instanceof Mob) {
                        look(me, e.getBoundingBox().getCenter(), 0.1F);
                        break;
                    }
            }
            default -> {}
        }
    }

    /** What is about, what the music is and how the game is running, every five seconds. */
    private static void census(Minecraft mc, LocalPlayer me) {
        Map<String, Integer> n = new TreeMap<>();
        Map<String, Double> near = new TreeMap<>();
        for (Entity e : mc.level.entitiesForRendering())
            if (e != me && e instanceof LivingEntity) {
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
                n.merge(id, 1, Integer::sum);
                near.merge(id, (double) e.distanceTo(me), Math::min);
            }
        // what a player really sees about it: our own creatures within 48 blocks
        int ours = 0;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof LivingEntity && e.distanceTo(me) < 48 && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals(EndOverhaul.MODID)) ours++;
        StringBuilder b = new StringBuilder("ours in 48: " + ours + "; ");
        n.forEach((k, v) -> b.append(k).append(" x").append(v).append(String.format(" (%.0f) ", near.get(k))));
        var biome = mc.level.getBiome(me.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?");
        note("ABOUT", String.format("%s at %.0f %.0f %.0f light %d fps %d tick %.1f ms particles %s: %s", biome, me.getX(), me.getY(), me.getZ(),
                mc.level.getMaxLocalRawBrightness(me.blockPosition()), mc.getFps(), server.getAverageTickTimeNanos() / 1.0E6, mc.particleEngine.countParticles(), b));
    }

    private static void shoot(Minecraft mc) {
        File dir = folder;
        ExecutorService w = writer;
        if (dir == null || w == null) return;
        NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        File to = new File(dir, String.format("%05d.jpg", frame++));
        w.execute(() -> {
            try (shot) {
                BufferedImage img = new BufferedImage(shot.getWidth(), shot.getHeight(), BufferedImage.TYPE_INT_RGB);
                int[] px = shot.getPixelsRGBA();
                for (int i = 0; i < px.length; i++) px[i] = (px[i] & 0xFF) << 16 | px[i] & 0xFF00 | px[i] >> 16 & 0xFF;
                img.setRGB(0, 0, img.getWidth(), img.getHeight(), px, 0, img.getWidth());
                javax.imageio.ImageIO.write(img, "jpg", to);
            } catch (IOException ex) {
                EndOverhaul.LOGGER.warn("PLAY frame {} not saved", to, ex);
            }
        });
    }

    // ---- the bot ----

    /** Walks about, turning at ledges and walls, and hits back at whatever comes for it. */
    private static void wander(Minecraft mc, LocalPlayer me) {
        Mob foe = foe(mc, me, 12);
        if (foe != null) {
            swing(mc, me, foe);
            return;
        }
        if (home != null && me.position().distanceTo(home) > 28 && headingTicks <= 0) {
            heading = yawTo(me, home);
            headingTicks = 160;
        } else if (headingTicks-- <= 0) turn(me, me.getRandom().nextFloat() * 90 - 45, 160);
        walk(mc, me, heading);
        aim(me, heading, 6, 0.15F);
    }

    /** Goes after every monster about, the nearest first, and keeps to the arena it was put in. */
    private static void hunt(Minecraft mc, LocalPlayer me) {
        Vec3 from = threat;
        if (from != null) {
            mc.options.keyUse.setDown(false);
            Vec3 off = me.position().subtract(from).multiply(1, 0, 1);
            if (diving) { // out of the line of a dive, to the side the arena lies on: backing off along it only meets it later
                Vec3 side = new Vec3(-off.z, 0, off.x);
                if (aside == 0) aside = home != null && side.dot(home.subtract(me.position())) < 0 ? -1 : 1; // and it keeps to that side
                heading = yawTo(me, me.position().add(side.scale(aside)));
            } else heading = yawTo(me, me.position().add(off));
            look(me, from.add(0, 1.5, 0), 0.5F); // it keeps its eyes on it as it goes
            walk(mc, me, heading);
            return;
        }
        aside = 0;
        if (careful && hide(mc, me)) return;
        BlockPos job = errand;
        if (job != null) {
            mc.options.keyUse.setDown(false);
            if (route != null) {
                if (along(mc, me)) route = null;
                return;
            }
            if (reach(mc, me, job)) {
                var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(job), net.minecraft.core.Direction.UP, job, false);
                if (dig) {
                    me.getInventory().selected = 0;
                    dig(mc, me, job);
                } else if (ticks % 20 == 0) mc.gameMode.useItemOn(me, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            } else dug = 0;
            return;
        }
        Mob foe = null;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof Mob m && m.isAlive() && (m instanceof Enemy || m.isAggressive() || angry(m)) && !(m instanceof net.minecraft.world.entity.monster.EnderMan && !m.isAggressive())
                    && m.distanceTo(me) < 24 && Math.abs(m.getY() - me.getY()) < 6 && (foe == null || m.distanceTo(me) < foe.distanceTo(me))) foe = m;
        if (foe != null && detour > 0) {
            detour--;
            walk(mc, me, heading);
            aim(me, heading, 6, 0.3F);
            return;
        }
        if (foe != null) {
            // behind a wall: after two seconds on the same spot it walks round
            if (me.hasLineOfSight(foe) || me.position().distanceToSqr(blockedAt) > 2.25) {
                blocked = 0;
                blockedAt = me.position();
            } else if (++blocked > 40) {
                blocked = 0;
                detour = 50;
                mc.options.keyUse.setDown(false);
                turn(me, me.getRandom().nextBoolean() ? 100 : -100, 60);
                return;
            }
            // it can't be walked to (up a ledge, over a drop): three arrows, then it tries to walk again
            if (unreached > 115) unreached = 0;
            unreached = foe.distanceTo(me) > 3.5 && me.position().distanceToSqr(me.xo, me.yo, me.zo) < 0.001 ? unreached + 1 : Math.max(0, unreached - 4);
            if (unreached > 40 || angry(foe) && foe.distanceTo(me) > 5) shootAt(mc, me, foe.getBoundingBox().getCenter());
            else swing(mc, me, foe);
            return;
        }
        mc.options.keyUse.setDown(false);
        drawTicks = 0;
        if (home != null && me.position().distanceTo(home) > 9) heading = yawTo(me, home);
        else if (headingTicks-- <= 0) turn(me, me.getRandom().nextFloat() * 120 - 60, 60);
        walk(mc, me, heading);
        aim(me, heading, 6, 0.15F);
    }

    /** From a Shellward's Glare, once it has seen it charge, to the nearest place its Eye can't see; false if none charges or there is none. */
    private static boolean hide(Minecraft mc, LocalPlayer me) {
        io.github.rowena151.endoverhaul.entity.Shellward eye = null;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof io.github.rowena151.endoverhaul.entity.Shellward s && s.isAlive() && s.isCharging() && s.distanceTo(me) < 16) eye = s;
        glared = eye == null ? 0 : glared + 1;
        if (glared <= NOTICE) return false;
        Vec3 from = eye.getEyePosition(), to = null;
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++)
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos p = me.blockPosition().offset(dx, dy, dz);
                    Vec3 at = Vec3.atBottomCenterOf(p);
                    if (to != null && at.distanceToSqr(me.position()) >= to.distanceToSqr(me.position()) || !mc.level.getBlockState(p).getCollisionShape(mc.level, p).isEmpty()
                            || !mc.level.getBlockState(p.above()).getCollisionShape(mc.level, p.above()).isEmpty() || mc.level.getBlockState(p.below()).getCollisionShape(mc.level, p.below()).isEmpty()) continue;
                    if (mc.level.clip(new net.minecraft.world.level.ClipContext(at.add(0, me.getEyeHeight(), 0), from, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                            net.minecraft.world.level.ClipContext.Fluid.NONE, me)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) to = at;
                }
        if (to == null) return false;
        mc.options.keyUse.setDown(false);
        look(me, from, 0.5F);
        if (to.distanceToSqr(me.position()) > 0.1) steer(me, yawTo(me, to)); // walk() keeps off walls, and this one it wants
        return true;
    }

    /** An angered Wyrm is no monster and never says it is aggressive; it is shot at until it dives within reach. */
    private static boolean angry(Mob m) {
        return m instanceof io.github.rowena151.endoverhaul.entity.Wyrm w && w.state() == io.github.rowena151.endoverhaul.entity.Wyrm.STATE_ANGRY;
    }

    /** The nearest hostile that is after the player or has just hurt it. */
    static Mob foe(Minecraft mc, LocalPlayer me, double range) {
        Mob best = null;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof Mob m && !(e instanceof ClusterDragon) && m.isAlive() && (m.isAggressive() || m == me.getLastHurtByMob() || m instanceof Enemy && me.hurtTime > 0)
                    && m.distanceTo(me) < range && (best == null || m.distanceTo(me) < best.distanceTo(me))) best = m;
        return best;
    }

    static void swing(Minecraft mc, LocalPlayer me, Entity foe) {
        mc.options.keyUse.setDown(false);
        me.getInventory().selected = 0;
        look(me, foe.getBoundingBox().getCenter(), 0.5F);
        if (foe.distanceTo(me) > 2.5) walk(mc, me, me.getYRot());
        if (me.isInFluidType()) { // under water it swims at the height of what it is after
            jump = foe.getY() > me.getY() + 0.4;
            sneak = foe.getY() < me.getY() - 0.4;
            forward |= foe.distanceTo(me) > 2.5; // walk sees no floor there
        } else sneak = false;
        if (foe.distanceTo(me) < 3 + foe.getBbWidth() / 2 && me.getAttackStrengthScale(0) >= 1) {
            mc.gameMode.attack(me, foe);
            me.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    /** Until the dragon has left its perch the bot attacks nothing but it, with the bow if it has one. */
    static boolean atRest;

    /** The dragon's fight as a fair player plays it: crystals first with the bow, then the dragon, the sword when it sits; always moving. */
    private static void fight(Minecraft mc, LocalPlayer me) {
        ClusterDragon dragon = null;
        Entity crystal = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof ClusterDragon d && d.isAlive()) dragon = d;
            if (e instanceof EndCrystal c && c.distanceTo(me) < 90 && sees(mc, me, c.position().add(0, 1, 0)) && (crystal == null || c.distanceTo(me) < crystal.distanceTo(me))) crystal = c;
        }
        // an attack is on: it runs across the dragon's line, to the side its home is on, and keeps to that side
        Vec3 from = dodge;
        if (from != null && dragon != null) {
            mc.options.keyUse.setDown(false);
            float line = yawTo(me, from);
            if (side == 0) side = home != null && Mth.wrapDegrees(yawTo(me, home) - line) < 0 ? -1 : 1;
            heading = Mth.wrapDegrees(line + 90 * side);
            aim(me, heading, 0, 0.6F);
            walk(mc, me, heading);
            me.setSprinting(forward);
            return;
        }
        side = 0;
        Mob foe = foe(mc, me, 5);
        if (foe != null) {
            swing(mc, me, foe);
            return;
        }
        if (dragon != null && dragon.getPhaseManager().getCurrentPhase().isSitting() && dragon.distanceTo(me) < 40 && !(atRest && me.getInventory().hasAnyMatching(i -> i.getItem() instanceof BowItem))) {
            Entity part = dragon.head;
            for (var x : dragon.getSubEntities()) if (x.distanceTo(me) < part.distanceTo(me)) part = x;
            swing(mc, me, part);
            return;
        }
        if (home != null && me.position().distanceTo(home) > 14) {
            heading = yawTo(me, home);
            headingTicks = 30;
        }
        // Breath on the ground: it walks out of all of it at once, still shooting, unless it is getting round something.
        Vec3 out = Vec3.ZERO;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof net.minecraft.world.entity.AreaEffectCloud c && me.position().distanceTo(c.position()) < c.getRadius() + 1) out = out.add(me.position().subtract(c.position()));
        if (out.lengthSqr() > 1e-4 && headingTicks <= 10) {
            heading = yawTo(me, me.position().add(out));
            headingTicks = 10;
        }
        // Sidesteps the way it is going, turning back at a ledge.
        if (headingTicks-- <= 0) turn(me, 60 + me.getRandom().nextFloat() * 90, 50);
        if (dragon != null && !dragon.getPhaseManager().getCurrentPhase().isSitting()) atRest = false;
        if (atRest) crystal = null; // first the dragon itself, to see what that does
        Entity target = crystal != null ? crystal : dragon != null && dragon.distanceTo(me) < 90 ? dragon : null;
        if (target == null) {
            mc.options.keyUse.setDown(false);
            walk(mc, me, heading);
            aim(me, heading, 0, 0.2F);
            return;
        }
        Vec3 at = target.getBoundingBox().getCenter();
        if (target == dragon) at = at.add(dragon.position().subtract(dragon.xo, dragon.yo, dragon.zo).scale(at.distanceTo(me.getEyePosition()) / 2.7));
        shootAt(mc, me, at);
        walk(mc, me, heading);
    }

    /** One tick of drawing the bow at a point and letting go once it is fully drawn. */
    static void shootAt(Minecraft mc, LocalPlayer me, Vec3 at) {
        me.getInventory().selected = 1;
        aim(me, yawTo(me, at), arc(at.subtract(me.getEyePosition())), 0.6F);
        if (me.getUseItem().getItem() instanceof BowItem && ++drawTicks > 22) {
            mc.options.keyUse.setDown(false);
            drawTicks = 0;
        } else mc.options.keyUse.setDown(true);
    }

    /** How far through a block it is. */
    private static float dug;

    /** One tick of mining, told to the server as a client's own is: the game's mining stops by itself while the mouse isn't held in its window. */
    private static void dig(Minecraft mc, LocalPlayer me, BlockPos at) {
        var tell = net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK;
        boolean start = dug == 0;
        dug += mc.level.getBlockState(at).getDestroyProgress(me, mc.level, at);
        if (dug >= 1) {
            if (!start) tell = net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK; // else it gives at the first blow
            dug = 0;
        }
        if (start || dug == 0) me.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerActionPacket(tell, at, net.minecraft.core.Direction.UP));
        me.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    /** Walks up to a block, looking at it; true once it is within reach. */
    private static boolean reach(Minecraft mc, LocalPlayer me, BlockPos at) {
        Vec3 to = Vec3.atCenterOf(at);
        look(me, to, 0.5F);
        if (me.getEyePosition().distanceTo(to) < 3.2) return true;
        if (detour > 0) detour--;
        else heading = yawTo(me, to);
        float was = heading;
        walk(mc, me, heading);
        if (heading != was && detour == 0) detour = 20;
        return false;
    }

    private static int stage = -1;

    /** Feeds the moth all it takes, watches it spin, and takes the wings out of the cocoon once it has opened. */
    private static void feed(Minecraft mc, LocalPlayer me) {
        for (BlockPos p : BlockPos.betweenClosed(me.blockPosition().offset(-10, -4, -10), me.blockPosition().offset(10, 8, 10))) {
            var s = mc.level.getBlockState(p);
            if (!(s.getBlock() instanceof io.github.rowena151.endoverhaul.moth.MothCocoonBlock)) continue;
            int now = s.getValue(io.github.rowena151.endoverhaul.moth.MothCocoonBlock.STAGE);
            if (now != stage) note("COCOON", "stage " + now + " lit " + s.getValue(io.github.rowena151.endoverhaul.moth.MothCocoonBlock.LIT) + " at " + p.toShortString());
            stage = now;
            BlockPos at = p.immutable();
            me.getInventory().selected = 5;
            if (reach(mc, me, at) && now == io.github.rowena151.endoverhaul.moth.MothCocoonBlock.OPEN && ticks % 20 == 0)
                mc.gameMode.useItemOn(me, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
            return;
        }
        if (stage >= 0) note("COCOON", "gone");
        stage = -1;
        io.github.rowena151.endoverhaul.prey.ChorusMoth moth = null;
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof io.github.rowena151.endoverhaul.prey.ChorusMoth m && m.isAlive() && (moth == null || m.distanceTo(me) < moth.distanceTo(me))) moth = m;
        if (moth == null) return;
        if (ticks % 40 == 0) note("MOTH", String.format("meals %d, %.1f away, y %.1f", moth.meals(), moth.distanceTo(me), moth.getY() - me.getY()));
        me.getInventory().selected = 3;
        look(me, moth.getBoundingBox().getCenter(), 0.5F);
        if (moth.full()) { // back to the wall, the fruit still in its hand
            if (home != null && me.position().distanceTo(home) > 3) walk(mc, me, yawTo(me, home));
            return;
        }
        if (moth.distanceTo(me) > 2.5) walk(mc, me, yawTo(me, moth.position()));
        else if (ticks % 10 == 0) mc.gameMode.interact(me, moth, net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    /** Glides at the nearest giant Puffwisp, from above, or into the nearest Skyrays; then at another. */
    private static void seek(Minecraft mc, LocalPlayer me) {
        Entity to = null;
        for (Entity e : mc.level.entitiesForRendering())
            if ((e instanceof io.github.rowena151.endoverhaul.puffwisp.Puffwisp w && w.giant() || e.getType() == io.github.rowena151.endoverhaul.skylife.Skyfish.type(io.github.rowena151.endoverhaul.skylife.Skyfish.Species.SKYRAY))
                    && e.getId() != sought && e.distanceTo(me) < 110 && (to == null || e.distanceTo(me) < to.distanceTo(me))) to = e;
        if (perched != null && me.getY() < perched.y - 70) lift(); // too low for anything that lives up there
        if (!me.isFallFlying() || to == null) {
            glide(mc, me);
            return;
        }
        downTicks = 0;
        Vec3 at = to.getBoundingBox().getCenter(), off = at.subtract(me.position());
        boolean giant = to instanceof io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
        if (giant && off.horizontalDistance() > 10) at = at.add(0, 12, 0);
        else if (!giant) at = at.add(to.position().subtract(to.xo, to.yo, to.zo).scale(10));
        look(me, at, 0.2F);
        if (ticks % 40 == 0) note("SEEK", String.format("%s %.0f away, %.0f below", giant ? "giant Puffwisp" : "Skyray", to.distanceTo(me), -off.y));
        // touched, or flown round for too long: another one next
        if (to.distanceTo(me) < 4 && giant || ++soughtTicks > (giant ? 300 : 500)) {
            note("SEEK", (to.distanceTo(me) < 8 ? "reached " : "gave up on ") + to.getType().toShortString());
            sought = to.getId();
            soughtTicks = 0;
        }
        if (me.getDeltaMovement().length() < 0.7 && ticks % 20 == 0) {
            me.getInventory().selected = 2;
            mc.gameMode.useItem(me, net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    /** Stays by the crystal it has climbed to, facing the dragon, and climbs back ten seconds after being knocked off. */
    private static void climb(Minecraft mc, LocalPlayer me) {
        if (perched == null) return;
        downTicks = me.getY() < perched.y - 3 ? downTicks + 1 : 0;
        if (downTicks > 200) lift();
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof ClusterDragon d) look(me, d.position(), 0.3F);
    }

    /** Circles the fight ground on an elytra, rockets keeping it up, and is back in the air five seconds after being brought down. */
    static void glide(Minecraft mc, LocalPlayer me) {
        if (perched == null || home == null) return;
        if (!me.isFallFlying()) {
            downTicks = me.onGround() ? downTicks + 1 : 0;
            if (downTicks > 100 || ticks == 1) lift();
            jump = !me.onGround() && ticks % 2 == 0; // a fresh press in the air opens the wings
            return;
        }
        downTicks = 0;
        Vec3 out = me.position().subtract(home);
        float round = yawTo(me, home) + (out.horizontalDistance() > 34 ? 50 : 100);
        aim(me, round, me.getY() < perched.y ? -20 : 8, 0.15F);
        if (me.getDeltaMovement().length() < 0.8 && ticks % 20 == 0) {
            me.getInventory().selected = 2;
            mc.gameMode.useItem(me, net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    static void lift() {
        downTicks = 0;
        Vec3 to = perched;
        server.execute(() -> {
            player().fallDistance = 0;
            player().teleportTo(end, to.x, to.y, to.z, 0, 0);
        });
    }

    /** The flattest pitch that drops a fully drawn arrow on a point {@code to} away (3 blocks a tick, 1% drag, 0.05 gravity). */
    private static float arc(Vec3 to) {
        double flat = to.horizontalDistance(), bestMiss = Double.MAX_VALUE;
        float best = 0;
        for (float pitch = 60; pitch >= -89; pitch -= 0.5F) {
            double vx = 3 * Math.cos(Math.toRadians(pitch)), vy = -3 * Math.sin(Math.toRadians(pitch)), x = 0, y = 0;
            for (int t = 0; t < 80 && x + vx < flat; t++) {
                x += vx;
                y += vy;
                vx *= 0.99;
                vy = vy * 0.99 - 0.05;
            }
            double miss = Math.abs(y + vy * (flat - x) / Math.max(0.01, vx) - to.y);
            if (miss < bestMiss - 0.3) {
                bestMiss = miss;
                best = pitch;
            }
        }
        return best;
    }

    private static boolean sees(Minecraft mc, LocalPlayer me, Vec3 at) {
        return mc.level.clip(new ClipContext(me.getEyePosition(), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, me)).getType() == HitResult.Type.MISS;
    }

    private static void turn(LocalPlayer me, float by, int forTicks) {
        heading = Mth.wrapDegrees(heading + by);
        headingTicks = forTicks;
    }

    /** Moves along {@code yaw} whatever way the player faces: jumps what it can, turns from ledges and walls. */
    static void walk(Minecraft mc, LocalPlayer me, float yaw) {
        for (int i = 0; i < 12 && !safe(mc, me, yaw); i++) yaw = heading = Mth.wrapDegrees(heading + 30);
        if (!safe(mc, me, yaw)) return;
        steer(me, yaw);
        stuck = me.position().distanceToSqr(lastPos) < 0.001 ? stuck + 1 : 0;
        lastPos = me.position();
        if (stuck > 25) {
            stuck = 0;
            turn(me, 100, 60);
        }
    }

    /** Holds the keys that take it toward {@code yaw}, wherever it looks. */
    private static void steer(LocalPlayer me, float yaw) {
        float off = Mth.wrapDegrees(yaw - me.getYRot());
        forward = Math.abs(off) < 67;
        back = Math.abs(off) > 113;
        right = off > 22 && off < 158;
        left = off < -22 && off > -158;
        jump = me.horizontalCollision || me.isInFluidType();
    }

    private static boolean safe(Minecraft mc, LocalPlayer me, float yaw) {
        double r = Math.toRadians(yaw);
        for (double d = 1; d <= 3; d++) {
            BlockPos p = BlockPos.containing(me.getX() - Math.sin(r) * d, me.getY() + 1.1, me.getZ() + Math.cos(r) * d);
            if (d <= 2 && !mc.level.getBlockState(p).getCollisionShape(mc.level, p).isEmpty()) return false; // a wall it can't jump
            boolean floor = false;
            for (int y = 0; y <= EDGE + 1 && !floor; y++) {
                var st = mc.level.getBlockState(p.below(y));
                if (!st.getFluidState().isEmpty()) return false;
                floor = !st.getCollisionShape(mc.level, p.below(y)).isEmpty();
            }
            if (!floor) return false;
        }
        return true;
    }

    static float yawTo(LocalPlayer me, Vec3 at) {
        return (float) (Mth.atan2(at.z - me.getZ(), at.x - me.getX()) * Mth.RAD_TO_DEG) - 90;
    }

    static void look(LocalPlayer me, Vec3 at, float share) {
        Vec3 d = at.subtract(me.getEyePosition());
        aim(me, yawTo(me, at), (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG), share);
    }

    static void aim(LocalPlayer me, float yaw, float pitch, float share) {
        me.setYRot(me.getYRot() + Mth.wrapDegrees(yaw - me.getYRot()) * share);
        me.setXRot(me.getXRot() + (pitch - me.getXRot()) * share);
    }
}
