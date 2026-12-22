package io.github.rowena151.endoverhaul.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.first.FirstRole;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Dev-only films of every creature for the design book ({@code scripts/book-films.sh}). Each film has two parts:
 * the creature living (its real AI, with the player walking up, feeding it, fighting it), then every clip it has, in the
 * states the game plays them in ({@code book/creatures/states.js}, handed over as {@code run-tour/bookfilm/reels.json}).
 * Beside the frames it writes {@code film.json}: the chapters and every sound played, each with its frame, so the book
 * can name what is on screen and {@code scripts/book-film-sound.py} can lay the mod's sounds under the picture.
 * Frames are taken by game time while the game runs slowly, so a slow machine still films smoothly.
 */
final class BookFilmTour {
    private BookFilmTour() {}

    private static final int FPS = 24, X = 1400, Y = 100, Z = 300;
    private static final String END_ID = "minecraft:the_end";
    private static final Gson GSON = new Gson();

    /** What stands round the stage: nothing, a cave wall, chorus, or a pool of void tears. */
    private enum Set { FLOOR, WALL, CHORUS, POOL, SKY }

    /** One creature's film. {@code dist}: camera distance in blocks in the first part; {@code life}: its beats. */
    private record Film(String id, String type, Set set, double dist, String nbt, Life life) {}

    private interface Life {
        void beats(Beats b);
    }

    /** Collects the beats of a film's first part: a chapter name, what the viewer sees, game ticks, and what happens. */
    private static final class Beats {
        private final List<Object[]> list = new ArrayList<>();

        Beats at(String name, String why, int ticks, Runnable run) {
            list.add(new Object[] {name, why, ticks, run});
            return this;
        }

        /** Goes on with the last chapter. */
        Beats then(int ticks, Runnable run) {
            return at(null, null, ticks, run);
        }
    }

    private static ServerLevel end;
    private static MinecraftServer server;
    private static boolean registered;
    private static volatile Mob actor;
    private static volatile Vec3 walkTo;
    private static volatile boolean facing, sneaking;
    private static volatile Float face;
    private static volatile int jumping;

    // ---- the films ----

    private static final int[][] LOOP = {{4, 1}, {-4, 2}, {-3, 5}, {3, 4}, {0, 0}};

    private static void stroll(Beats b, String why) {
        for (int i = 0; i < LOOP.length; i++) {
            int[] w = LOOP[i];
            if (i == 0) b.at("Walking", why, 45, () -> go(w[0], w[1], 1.0));
            else b.then(i == 1 ? 60 : 45, () -> go(w[0], w[1], 1.0));
        }
    }

    private static void die(Beats b) {
        b.at("Hurt", "Hit once", 30, () -> hit(1));
        b.at("Death", "", 60, () -> actor.hurt(end.damageSources().playerAttack(player()), 1.0E6F));
    }

    private static void hunted(Beats b, String why, int ticks) {
        b.at("Hunting", why, ticks / 2, () -> {
            actor.moveTo(X - 4.5, Y, Z + 1.5, -90, 0);
            cast(4.5, 1.5, 90);
            facing = true;
            actor.setTarget(player());
        });
        b.then(ticks - ticks / 2, () -> actor.setTarget(player()));
    }

    private static Life hunter(String idle, String walk, String hunt, int huntTicks) {
        return b -> {
            b.at("Standing about", idle, 120, null);
            stroll(b, walk);
            hunted(b, hunt, huntTicks);
            b.then(1, BookFilmTour::away);
            die(b);
        };
    }

    private static Life crawler(String hunt) {
        return b -> {
            b.at("Standing about", "Still, tasting the air, grooming", 100, null);
            stroll(b, "Short quick bursts with stops between them");
            b.at("Climbing", "Straight up a cave wall", 110, () -> {
                actor.moveTo(X + 0.5, Y, Z + 6.2, 0, 0);
                go(0, 9, 1.0);
            });
            hunted(b, hunt, 300);
            b.then(1, BookFilmTour::away);
            die(b);
        };
    }

    private static Life mild(String idle, String walk) {
        return b -> {
            b.at("Standing about", idle, 140, null);
            stroll(b, walk);
            die(b);
        };
    }

    private static Life flier(String fly) {
        return b -> {
            b.at("In the air", fly, 300, null);
            die(b);
        };
    }

    private static final List<Film> FILMS = List.of(
            new Film("seam-crawler", "seam_crawler", Set.WALL, 6, "", crawler("It crouches, then pounces at where you stood; a miss leaves it sprawled, a hit slows you and it runs for the dark")),
            new Film("chime-crawler", "chime_crawler", Set.WALL, 6, "", crawler("It bites, then rings its crystals, rising, and bursts")),
            new Film("chainbound-crawler", "chainbound_crawler", Set.WALL, 6, "", crawler("It rears, lashes its chain and hauls you in")),
            new Film("chorus-crawler", "chorus_crawler", Set.CHORUS, 4.5, "", b -> {
                b.at("Standing about", "Idle, with its variations", 100, null);
                stroll(b, "Walks, and scurries when it is in a hurry");
                b.at("Working chorus", "Left to itself among chorus plants", 240, null);
                b.at("The puff", "Hurt, it swells, then blinks whoever is close a few blocks away", 90, () -> {
                    cast(1.8, 0.5, 60);
                    hit(1);
                });
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("scutter", "scutter", Set.FLOOR, 4, "", b -> {
                b.at("Standing about", "Sniffing, grooming, nosing the dust", 160, null);
                stroll(b, "Pottering along");
                b.at("Fed", "A player crouches and holds out food", 100, () -> { cast(1.6, 0.5, 90); sneaking = true; facing = true; feed(); });
                b.then(1, BookFilmTour::away);
                b.at("Curled", "Hurt, it rolls into a ball for four seconds, then unrolls", 130, () -> hit(1));
                b.at("Death", "", 60, () -> actor.hurt(end.damageSources().genericKill(), 1.0E6F));
            }),
            new Film("shardmole", "shardmole", Set.FLOOR, 4, "", b -> {
                b.at("Standing about", "Sniffing and scratching", 140, null);
                stroll(b, "Waddling");
                b.at("Digging in", "A player walks up: it digs in until only its crystals show", 110, () -> { cast(6, 2, 90); walkTo = new Vec3(X + 2.2, Y, Z + 1); });
                b.at("Climbing out", "The player leaves, and after a while it comes back up", 200, BookFilmTour::away);
                die(b);
            }),
            new Film("chorus-moth", "chorus_moth", Set.CHORUS, 4.5, "", b -> {
                b.at("Among the chorus", "Flies about and settles on a flower", 460, null);
                b.at("Startled", "A player runs up", 90, () -> { cast(6, 0, 90); walkTo = actor.position(); });
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("shellward", "shellward", Set.FLOOR, 6.5, ",Awake:1b", hunter("On guard", "A heavy four-beat walk", "It closes in, shoves, then braces, opens and fires its Glare", 320)),
            new Film("shellless-shulker", "shellless_shulker", Set.FLOOR, 4, "", hunter("Bare, shivering, curling up", "On stubby feet", "It scuttles in, leaps and bites", 200)),
            new Film("threshold-keeper", "threshold_keeper", Set.FLOOR, 9, ",Phase:1", hunter("Standing its post", "A slow, heavy stride", "It pulls you in on its chain, sweeps, slams, and stands open for a moment after", 520)),
            new Film("breath-grazer", "breath_grazer", Set.SKY, 9, "", b -> {
                b.at("Drifting", "Hanging in the air, letting its orbs trail", 260, null);
                b.at("An orb popped", "A player’s hit pops one orb into Breath Gel", 70, () -> ((io.github.rowena151.endoverhaul.entity.BreathGrazer) actor).hurtOrb(0, end.damageSources().playerAttack(player()), 1));
                b.at("Fleeing", "With two gone it makes off", 120, () -> ((io.github.rowena151.endoverhaul.entity.BreathGrazer) actor).hurtOrb(1, end.damageSources().playerAttack(player()), 1));
                die(b);
            }),
            new Film("end-brewer", "end_brewer", Set.FLOOR, 5, "", b -> {
                b.at("Standing about", "Bubbling to itself", 120, null);
                stroll(b, "Trotting on its three legs");
                b.at("Fed", "A player hands it one ingredient", 70, () -> { cast(2, 0.5, 90); facing = true; use(new ItemStack(net.minecraft.world.item.Items.SUGAR)); });
                b.at("Brewing", "It works in the potion’s colour", 120, null);
                b.at("The brew is ready", "Sticky clumps, taken one at a time with an empty hand", 50, () -> ((io.github.rowena151.endoverhaul.brewer.EndBrewer) actor).hurry(100000));
                b.then(50, () -> use(ItemStack.EMPTY));
                b.then(50, () -> use(ItemStack.EMPTY));
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("ingestor", "ingestor", Set.FLOOR, 9, "", b -> {
                b.at("Standing about", "Swirling, gulping, stamping", 140, null);
                stroll(b, "A slow, sloshing walk");
                b.at("Fed a seed", "It takes in one ingredient to grow more of", 90, () -> { cast(3.4, 0, 90); facing = true; use(new ItemStack(net.minecraft.world.item.Items.CHORUS_FRUIT)); });
                b.at("Cultivating", "", 100, null);
                b.at("Harvest", "Grown copies, taken with an empty hand", 60, () -> { ((io.github.rowena151.endoverhaul.brewer.Ingestor) actor).ageCulture(200000); use(ItemStack.EMPTY); });
                b.at("Poured out", "Sneak with an empty hand", 70, () -> { player().setShiftKeyDown(true); use(ItemStack.EMPTY); });
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("tear-frog", "tear_frog", Set.POOL, 5, "", b -> {
                b.at("By the pool", "Croaking, looking about, hopping in for a swim", 320, null);
                b.at("Feeding", "Its tongue takes a small Tear Cube, which leaves a Void Froglight", 260, () -> {
                    for (int i = 0; i < 3; i++) bring("endoverhaul:tear_cube", ",Size:0", X - 2.5 + 2 * i, Y, Z + 0.5, 0);
                });
                die(b);
            }),
            new Film("tear-cube", "tear_cube", Set.FLOOR, 5.5, ",Size:1", b -> {
                b.at("Idle", "Wobbling between hops", 160, null);
                hunted(b, "Hops after a player", 200);
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("the-first", "the_first", Set.FLOOR, 8, "", b -> {
                b.at("Standing about", "Hands folded, halo turning", 200, null);
                stroll(b, "Its stretched walk");
                b.at("A player comes near", "It turns to listen", 180, () -> { cast(7, 1, 90); walkTo = new Vec3(X + 3, Y, Z + 1); facing = true; });
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("hollow", "hollow", Set.FLOOR, 8, "", mild("Drifting in place, half remembering", "Drifting on")),
            new Film("peeled", "peeled", Set.FLOOR, 7.5, "", hunter("Picking, twitching, stumbling", "An unsteady walk", "Stared at, it stares back, then runs at you", 200)),
            new Film("aberrant-enderman", "aberrant_enderman", Set.FLOOR, 7.5, "", hunter("Standing about", "Walking", "It comes at you", 200)),
            new Film("vaulter", "vaulter", Set.FLOOR, 7.5, "", b -> {
                b.at("Standing about", "Rearing, stretching, rolling", 200, null);
                stroll(b, "An easy looping walk");
                b.at("Fed", "A player offers it food", 120, () -> { cast(3, 0.5, 90); facing = true; feed(); });
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("custodian", "custodian", Set.FLOOR, 8, "", b -> {
                b.at("Its round", "Tending the place on its own", 160, null);
                stroll(b, "A slow walk");
                b.at("Watched", "Rigid and shut for as long as you look at it", 90, () -> { actor.moveTo(X - 3.5, Y, Z + 1.5, -90, 0); cast(3.5, 1.5, 90); facing = true; actor.setTarget(player()); });
                b.at("Unwatched", "Look away and it blinks in and strikes", 240, () -> { facing = false; face = -90F; });
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("puffwisp", "puffwisp", Set.SKY, 5.5, "", flier("Drifting on slow pulses")),
            new Film("void-mote", "void_mote", Set.SKY, 3.2, "", flier("Drifting and fluttering")),
            new Film("onlooker", "onlooker", Set.SKY, 8, "", b -> {
                b.at("In the air", "One slow eye, looking about", 160, null);
                b.at("Paying in", "Sneak and hold its gaze: it draws your levels in", 160, () -> { cast(3, -2, 40); player().giveExperienceLevels(20); facing = true; sneaking = true; });
                b.at("Paying out", "Stand and hold its gaze: it gives them back", 160, () -> sneaking = false);
                b.then(1, BookFilmTour::away);
                b.at("Hit", "It spills a quarter of what it holds and blinks away", 70, () -> hit(1));
                b.at("Death", "", 60, () -> actor.hurt(end.damageSources().genericKill(), 1.0E6F));
            }),
            new Film("skyray", "skyray", Set.SKY, 9, "", b -> school(b, "Beating and gliding in a loose wedge")),
            new Film("moonfish", "moonfish", Set.SKY, 8, "", b -> school(b, "Hanging in a round cloud, bubbles swelling")),
            new Film("wyrm", "wyrm", Set.SKY, 7, "", b -> {
                b.at("Hovering", "Drifting, looking about, preening", 260, null);
                b.at("Angry", "Hurt, it warns, then hunts and bites", 260, () -> { cast(4, 0, 90); facing = true; ((io.github.rowena151.endoverhaul.entity.Wyrm) actor).provoke(player()); });
                b.then(1, BookFilmTour::away);
                b.at("Curling up", "It settles into a hollow and coils", 220, () -> ((io.github.rowena151.endoverhaul.entity.Wyrm) actor).curlUp(new BlockPos(X, Y - 1, Z + 2), 9999));
                die(b);
            }),
            new Film("elder-wyrm", "elder_wyrm", Set.SKY, 15, "", b -> {
                b.at("In the breath", "Hovering and gliding over a living domain", 340, null);
                b.at("Fed", "Coral Dust, held out by a player", 90, () -> { cast(5, 0, 90); facing = true; feed(); });
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("wyrm-shadow", "wyrm_shadow", Set.SKY, 10, "", b -> {
                b.at("Circling", "Gliding round, high over its mark", 260, () -> { cast(0, 2, 180); actor.setTarget(player()); });
                b.at("Swooping", "Down on a player, a bite, and up again", 300, () -> actor.setTarget(player()));
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("void-drifter", "void_drifter", Set.POOL, 9, ",Large:1b", b -> {
                b.at("In the tears", "Drifting and turning slowly", 300, null);
                b.at("Fed", "Driftberries or Tendril Pods, by hand", 90, () -> { cast(3, -4, 0); facing = true; feed(); });
                b.at("Ridden", "It carries a player with no saddle", 80, () -> player().startRiding(actor, true));
                b.at("The leap", "Hold jump and let go: up out of the tears and a glide down", 60, () -> { jumping = 34; facing = false; face = 0F; });
                b.then(200, null);
                b.then(1, () -> { player().stopRiding(); away(); });
                b.at("Stranded", "On land it only creeps", 100, () -> actor.moveTo(X, Y, Z - 5, 90, 0));
                die(b);
            }),
            new Film("lith", "lith", Set.SKY, 16, ",NoGravity:1b,NoAI:1b", null),
            new Film("sky-dragon", "sky_dragon", Set.SKY, 30, "", b -> {
                var d = (java.util.function.Supplier<io.github.rowena151.endoverhaul.skylife.SkyDragon>) () -> (io.github.rowena151.endoverhaul.skylife.SkyDragon) actor;
                b.at("Soaring", "Wide circles round an island", 300, () -> { d.get().moveTo(X + 30, Y + 22, Z, 0, 0); d.get().keepTo(new BlockPos(X, Y - 1, Z), 9); });
                b.at("Coming down to perch", "", 260, () -> d.get().comeDown(end));
                b.at("Hunting", "Struck, it circles its attacker, spits breath and stoops", 440, () -> { cast(0, 0, 0); facing = true; d.get().hunt(player()); });
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("wild-dragon-young", "young_dragon", Set.SKY, 12, "", b -> {
                b.at("Gliding", "Slow circles over its island", 300, null);
                b.at("Fleeing", "A player comes too close", 160, () -> { cast(0, 0, 0); ((io.github.rowena151.endoverhaul.young.YoungDragon) actor).fleeFrom(player()); });
                b.then(1, BookFilmTour::away);
                die(b);
            }),
            new Film("cluster-dragon", "cluster_dragon", Set.SKY, 30, ",NoAI:1b", null),
            new Film("wild-dragon", "cluster_dragon", Set.SKY, 30, ",NoAI:1b", null));

    private static void school(Beats b, String why) {
        b.at("Schooling", why, 360, null);
        b.at("Scattering", "One of them is hit", 160, () -> hit(1));
        b.at("Death", "", 70, () -> actor.hurt(end.damageSources().genericKill(), 1.0E6F));
    }

    // ---- the stops ----

    static void stops(MinecraftServer srv, List<String> onlys, VisualPassTour.Sink sink) {
        server = srv;
        end = srv.getLevel(Level.END);
        if (!registered) {
            registered = true;
            NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> frame(e.getPartialTick().getGameTimeDeltaPartialTick(false)));
            NeoForge.EVENT_BUS.addListener(BookFilmTour::look);
            NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov e) -> {
                e.setFOV(38.6);
                place(e.getCamera());
            });
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> keys());
            NeoForge.EVENT_BUS.addListener(BookFilmTour::heard);
        }
        String rate = System.getProperty("endoverhaul.filmRate", "10");
        JsonObject reels = reels();
        sink.add("book-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamerule doMobLoot false", "gamerule keepInventory true", "gamemode spectator @s",
                "difficulty normal", "execute in minecraft:the_end run tp @s " + (X + 0.5) + " " + (Y + 6) + " " + (Z - 12) + " 0 0"), 160, () -> onClient(() -> {
                    Minecraft.getInstance().options.hideGui = true;
                    Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
                }));
        for (Film f : FILMS)
            if (onlys.stream().anyMatch(o -> ("book-" + f.id() + "-").startsWith(o))) shoot(f, reels, rate, sink);
        sink.add("book-done", List.of("tick rate 20"), 20, BookFilmTour::cut);
    }

    private static JsonObject reels() {
        try {
            return JsonParser.parseString(Files.readString(new File(Minecraft.getInstance().gameDirectory, "bookfilm/reels.json").toPath())).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("No run-tour/bookfilm/reels.json: run scripts/book-films.sh", e);
        }
    }

    private static void shoot(Film f, JsonObject reels, String rate, VisualPassTour.Sink sink) {
        String n = "book-" + f.id();
        sink.add(n + "-set", List.of("tick rate 20"), 40, () -> {
            cut();
            away();
            clear();
            build(f.set(), f.dist());
            // a Dragon Heart's zone round the stage: the creatures of the breath live here as in a living domain
            var hearts = io.github.rowena151.endoverhaul.domain.HeartRegistry.get(server);
            if (hearts.in(END_ID).isEmpty()) hearts.add(END_ID, new BlockPos(X, Y - 3, Z));
        });
        boolean started = false;
        if (f.life() != null) {
            started = true;
            Beats b = new Beats();
            f.life().beats(b);
            sink.add(n + "-roll", List.of("tick rate " + rate), 10, () -> enter(f, false));
            sink.add(n + "-action", List.of(), 2, () -> onClient(() -> {
                near = f.dist() * 0.78;
                orbit = false;
                open(f.id());
            }));
            int i = 0;
            for (Object[] beat : b.list) {
                sink.add(n + "-life-" + i++, List.of(), (Integer) beat[2], () -> {
                    if (beat[0] != null) onClient(() -> mark("life", (String) beat[0], (String) beat[1], null));
                    if (beat[3] == null) return;
                    try {
                        ((Runnable) beat[3]).run();
                    } catch (RuntimeException e) { // one beat that doesn't work must not lose the whole reel
                        EndOverhaul.LOGGER.error("BOOKFILM {}: beat {} failed", f.id(), beat[0], e);
                    }
                });
            }
        }
        if (!reels.has(f.id())) { // no clips of its own (a vanilla model)
            sink.add(n + "-cut", List.of("tick rate 20"), 5, BookFilmTour::cut);
            return;
        }
        JsonObject reel = reels.getAsJsonObject(f.id());
        boolean first = !started;
        sink.add(n + "-reel-set", List.of("tick rate 20"), 40, () -> {
            onClient(() -> paused = true);
            away();
            clear();
            build(f.set() == Set.POOL || f.set() == Set.WALL || f.set() == Set.CHORUS ? Set.FLOOR : f.set(), reel.get("dist").getAsDouble());
        });
        sink.add(n + "-reel-roll", List.of("tick rate " + rate), 12, () -> enter(f, true));
        sink.add(n + "-reel-action", List.of(), 6, () -> onClient(() -> {
            near = reel.get("dist").getAsDouble();
            orbit = true;
            aim = eye = was = line = null;
            rolled = Minecraft.getInstance().level.getGameTime() / 20.0;
            if (first) open(f.id());
        }));
        int i = 0;
        String state = null;
        for (JsonElement el : reel.getAsJsonArray("clips")) {
            JsonObject c = el.getAsJsonObject();
            String s = c.get("state").getAsString(), clip = c.get("clip").getAsString();
            boolean fresh = !s.equals(state);
            state = s;
            sink.add(n + "-clip-" + i++ + "-" + clip, List.of(), Math.max(4, (int) Math.round(c.get("secs").getAsDouble() * 20)), () -> {
                if (actor instanceof io.github.rowena151.endoverhaul.entity.TheFirst t) dress(t, clip);
                onClient(() -> {
                    play(c.get("name").getAsString(), c.get("loop").getAsBoolean());
                    paused = false;
                    mark("reel", s, fresh ? c.get("why").getAsString() : null, clip);
                });
            });
        }
        sink.add(n + "-cut", List.of("tick rate 20"), 5, BookFilmTour::cut);
    }

    /** The First's role clips are shown on that role. */
    private static void dress(io.github.rowena151.endoverhaul.entity.TheFirst t, String clip) {
        for (FirstRole r : FirstRole.values())
            if (clip.contains(r.name().toLowerCase(java.util.Locale.ROOT))) {
                t.setRole(r);
                return;
            }
        t.setRole(FirstRole.NONE);
    }

    // ---- the stage (server thread) ----


    private static ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    /** Brings the creature on. For the reel it stands still, a little up in the air if it flies. */
    private static void enter(Film f, boolean reel) {
        boolean air = f.set() == Set.SKY;
        double up = !air ? 0 : reel ? Math.max(1, f.dist() * 0.12) : f.dist() * 0.25;
        String nbt = f.nbt() + (reel ? ",NoAI:1b,NoGravity:1b" : "");
        if (f.id().equals("skyray") || f.id().equals("moonfish")) {
            if (!reel) {
                var type = f.id().equals("skyray") ? io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYRAY.get() : io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get();
                var species = f.id().equals("skyray") ? io.github.rowena151.endoverhaul.skylife.Skyfish.Species.SKYRAY : io.github.rowena151.endoverhaul.skylife.Skyfish.Species.MOONFISH;
                actor = io.github.rowena151.endoverhaul.skylife.Skyfish.place(end, type, species, new Vec3(X + 0.5, Y + 9, Z + 3), 11).get(0);
                star = actor.getId();
                return;
            }
        }
        double y = f.set() == Set.POOL && f.id().equals("void-drifter") && !reel ? -0.6 : up;
        actor = bring("endoverhaul:" + f.type(), nbt, X + 0.5, Y + y, Z + 1.5, reel ? 180 : 200);
        if (f.id().equals("wild-dragon") && actor instanceof io.github.rowena151.endoverhaul.dragon.ClusterDragon d) d.setWild(1);
        star = actor.getId();
        EndOverhaul.LOGGER.info("BOOKFILM {}: {} at {}", f.id(), actor, actor.position());
    }

    private static Mob bring(String type, String nbt, double x, double y, double z, float yaw) {
        Mob m = (Mob) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(type)).create(end);
        try {
            var tag = m.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            tag.merge(net.minecraft.nbt.TagParser.parseTag("{PersistenceRequired:1b" + nbt + "}"));
            m.load(tag);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
        m.moveTo(x, y, z, yaw, 0);
        m.setYBodyRot(yaw);
        m.setYHeadRot(yaw);
        end.addFreshEntity(m);
        return m;
    }

    private static void go(double dx, double dz, double speed) {
        actor.getNavigation().stop();
        actor.getNavigation().moveTo(X + 0.5 + dx, Y, Z + 0.5 + dz, speed);
    }

    private static void hit(float damage) {
        actor.invulnerableTime = 0;
        actor.hurt(end.damageSources().playerAttack(player()), damage);
    }

    /** The player steps on at this spot of the stage: nothing hurts them, and every creature sees them. */
    private static void cast(double dx, double dz, float yaw) {
        ServerPlayer p = player();
        walkTo = null;
        facing = sneaking = false;
        p.setGameMode(GameType.SURVIVAL);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 4, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.SATURATION, -1, 0, false, false));
        p.teleportTo(end, X + 0.5 + dx, Y, Z + 0.5 + dz, yaw, 0);
        face = yaw;
    }

    /** The player leaves the stage (a spectator, unseen by all). */
    private static void away() {
        ServerPlayer p = player();
        walkTo = null;
        facing = sneaking = false;
        face = null;
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setGameMode(GameType.SPECTATOR);
        p.teleportTo(end, X + 0.5, Y + 6, Z - 12, 0, 0);
    }

    private static void use(ItemStack held) {
        ServerPlayer p = player();
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        var r = p.interactOn(actor, InteractionHand.MAIN_HAND);
        p.swing(InteractionHand.MAIN_HAND, true);
        EndOverhaul.LOGGER.info("BOOKFILM use {} on {}: {}", held, actor.getType(), r);
    }

    /** Feeds it whatever it eats: the first of the mod's own foods for it, else any. */
    private static void feed() {
        Predicate<ItemStack> food = s -> actor instanceof net.minecraft.world.entity.animal.Animal a && a.isFood(s);
        ItemStack best = ItemStack.EMPTY;
        for (var item : BuiltInRegistries.ITEM) {
            ItemStack s = new ItemStack(item);
            if (!food.test(s)) continue;
            boolean ours = BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(EndOverhaul.MODID);
            if (best.isEmpty() || ours) best = s;
            if (ours) break;
        }
        use(best);
    }

    private static void clear() {
        List<Entity> all = new ArrayList<>();
        for (Entity e : end.getAllEntities()) if (!(e instanceof net.minecraft.world.entity.player.Player)) all.add(e);
        all.forEach(Entity::discard);
    }

    /** A small island of End Stone, wide enough for the shot, with what the set needs on it. */
    private static void build(Set set, double dist) {
        BlockState stone = Blocks.END_STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int r = Mth.clamp((int) Math.round(dist * 1.6), 12, 26);
        for (BlockPos p : BlockPos.betweenClosed(X - 28, Y - 8, Z - 28, X + 28, Y + 30, Z + 28)) {
            double d = Math.hypot(p.getX() - X, p.getZ() - Z - 1) + Math.sin(p.getX() * 0.9) * 0.8 + Math.cos(p.getZ() * 0.7) * 0.8;
            int deep = d > r ? 0 : 1 + (int) ((1 - d / r) * 6);
            boolean ground = p.getY() < Y && p.getY() >= Y - deep;
            boolean wall = set == Set.WALL && p.getZ() >= Z + 7 && d <= r + 2 && p.getY() < Y + 6;
            BlockState want = ground || wall ? stone : air;
            if (end.getBlockState(p) != want) end.setBlock(p, want, 2);
        }
        var random = net.minecraft.util.RandomSource.create(7);
        if (set == Set.POOL) {
            Block tears = BuiltInRegistries.BLOCK.get(EndOverhaul.id("void_tears"));
            boolean sea = dist > 7;
            for (int x = -r; x <= r; x++)
                for (int z = -3; z <= (sea ? r - 2 : 6); z++) {
                    double d = sea ? Math.hypot(x, z - 7) / 11 : Math.hypot(x / 4.5, (z - 3) / 2.6);
                    if (d < 1) for (int y = 1; y <= (sea ? 3 : 1); y++) {
                        BlockPos p = new BlockPos(X + x, Y - y, Z + z);
                        end.setBlock(p, tears.defaultBlockState(), 2);
                        if (end.getBlockState(p.below()).isAir()) end.setBlock(p.below(), stone, 2);
                        for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) if (end.getBlockState(p.relative(side)).isAir()) end.setBlock(p.relative(side), stone, 2);
                    }
                }
        }
        int[][] chorus = set == Set.CHORUS ? new int[][] {{-3, 3}, {2, 4}, {-7, 7}} : set == Set.WALL || set == Set.POOL ? new int[0][] : new int[][] {{-r + 4, r / 2}, {r - 5, r / 2 + 2}};
        for (int[] at : chorus) net.minecraft.world.level.block.ChorusFlowerBlock.generatePlant(end, new BlockPos(X + at[0], Y, Z + at[1]), random, set == Set.CHORUS ? 5 : 8);
    }

    // ---- the player's part (client) ----


    /** Plays the player with the real keys: walk to a spot, look at the creature, sneak, jump. */
    private static void keys() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 to = walkTo;
        boolean walk = to != null && !mc.player.isSpectator() && mc.player.position().subtract(to).horizontalDistance() > 0.5;
        mc.options.keyUp.setDown(walk);
        mc.options.keyShift.setDown(sneaking);
        mc.options.keyJump.setDown(jumping > 0);
        if (jumping > 0) jumping--;
        Entity m = mc.level.getEntity(star);
        Vec3 at = walk ? to.add(0, 1.2, 0) : facing && m != null ? m.position().add(0, m.getBbHeight() * 0.5, 0) : null;
        if (at != null) {
            Vec3 d = at.subtract(mc.player.getEyePosition());
            mc.player.setYRot((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90);
            mc.player.setXRot((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
        } else if (face != null) {
            mc.player.setYRot(face);
            mc.player.setXRot(0);
        }
    }

    // ---- the reel (render thread) ----

    /** Puts one clip on the creature in place of its own controllers. */
    private static void play(String name, boolean loop) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.level.getEntity(star) instanceof GeoEntity g)) {
            EndOverhaul.LOGGER.warn("BOOKFILM no creature on the client for {}", name);
            return;
        }
        clip = loop ? RawAnimation.begin().thenLoop(name) : RawAnimation.begin().thenPlayAndHold(name);
        var manager = g.getAnimatableInstanceCache().getManagerForId(star);
        if (manager.getAnimationControllers().containsKey("bookfilm")) return;
        for (String c : List.copyOf(manager.getAnimationControllers().keySet())) manager.removeController(c);
        manager.addController(new AnimationController<>(g, "bookfilm", 5, s -> s.setAndContinue(clip)));
    }

    private static volatile RawAnimation clip;

    // ---- camera and film (render thread) ----

    private static volatile File folder;
    private static volatile int star = -1;
    private static volatile boolean paused;
    private static boolean orbit;
    private static double near = 6, firstFrame = Double.NaN;
    private static int frames;
    private static double filmed, lastTime = Double.NaN;
    private static Vec3 aim, eye, was, line;
    private static double rolled;
    private static ExecutorService writer;
    private static JsonArray chapters, sounds;

    private static void onClient(Runnable r) {
        Minecraft.getInstance().execute(r);
    }

    private static void open(String name) {
        File dir = new File(Minecraft.getInstance().gameDirectory, "bookfilm/" + name);
        dir.mkdirs();
        File[] old = dir.listFiles((d, s) -> s.endsWith(".jpg"));
        if (old != null) for (File o : old) o.delete();
        frames = 0;
        filmed = 0;
        lastTime = Double.NaN;
        aim = eye = was = line = null;
        paused = false;
        chapters = new JsonArray();
        sounds = new JsonArray();
        writer = Executors.newFixedThreadPool(2);
        folder = dir;
    }

    private static void mark(String part, String state, String why, String clipName) {
        if (chapters == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("t", Math.round(filmed * 1000) / 1000.0);
        o.addProperty("part", part);
        o.addProperty("state", state);
        if (why != null) o.addProperty("why", why);
        if (clipName != null) o.addProperty("clip", clipName);
        chapters.add(o);
    }

    private static void heard(PlaySoundEvent e) {
        var s = e.getSound();
        if (folder == null || paused || s == null) return;
        double x = s.getX(), y = s.getY(), z = s.getZ(), t = filmed;
        String id = s.getLocation().toString(), source = s.getSource().getName();
        if (source.equals("music") || source.equals("ambient")) return;
        onClient(() -> {
            if (sounds == null) return;
            JsonObject o = new JsonObject();
            o.addProperty("t", Math.round(t * 1000) / 1000.0);
            o.addProperty("id", id);
            o.addProperty("d", eye == null ? near : Math.round(eye.distanceTo(new Vec3(x, y, z)) * 10) / 10.0);
            sounds.add(o);
        });
    }

    private static void cut() {
        onClient(() -> {
            if (folder == null) return;
            File dir = folder;
            folder = null;
            writer.shutdown();
            try {
                writer.awaitTermination(120, TimeUnit.SECONDS);
                JsonObject o = new JsonObject();
                o.addProperty("fps", FPS);
                o.addProperty("frames", frames);
                o.add("chapters", chapters);
                o.add("sounds", sounds);
                Files.writeString(new File(dir, "film.json").toPath(), GSON.toJson(o));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                EndOverhaul.LOGGER.error("BOOKFILM {} not written", dir, e);
            }
            EndOverhaul.LOGGER.info("BOOKFILM {}: {} frames", dir.getName(), frames);
        });
    }

    /** Moves the camera: round the creature for the reel, or keeping it in shot like someone filming it. */
    private static void look(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Entity m = star < 0 ? null : mc.level.getEntity(star);
        double now = (mc.level.getGameTime() + e.getPartialTick()) / 20.0;
        double dt = Double.isNaN(camTime) ? 0 : Mth.clamp(now - camTime, 0, 0.25);
        camTime = now;
        if (m != null) {
            Vec3 at = m.getPosition((float) e.getPartialTick()).add(0, m.getBbHeight() * 0.5, 0);
            if (was != null && was.distanceTo(at) > 2.5 && aim != null) { // it was put somewhere else: a cut, not a swing
                Vec3 jump = at.subtract(aim);
                aim = at;
                if (eye != null) eye = eye.add(jump);
            }
            was = at;
            Entity co = mc.player.isSpectator() || mc.player.getVehicle() == m ? null : mc.player;
            if (co != null && co.distanceTo(m) < near * 1.6) at = at.lerp(co.getPosition((float) e.getPartialTick()).add(0, 0.9, 0), 0.35); // both in shot
            aim = aim == null ? at : aim.lerp(at, 1 - Math.exp(-dt * (orbit ? 20 : 4.5)));
            line = co == null || co.distanceTo(m) > near * 1.6 ? null : co.position().subtract(m.position()).multiply(1, 0, 1);
        }
        if (aim == null) return;
        if (orbit) {
            double a = Math.toRadians(62) * Math.sin((now - rolled) * Math.PI * 2 / 20 + 0.5), up = Math.toRadians(9);
            eye = aim.add(new Vec3(Math.sin(a) * Math.cos(up), Math.sin(up), -Math.cos(a) * Math.cos(up)).scale(near));
        } else {
            if (eye == null) eye = new Vec3(X + 0.5, Math.max(Y + 1.6, aim.y - near * 0.1), Z + 0.5 - near);
            Vec3 d = eye.subtract(aim);
            double flat = Math.max(0.01, d.horizontalDistance()), want = Mth.clamp(flat, near * 0.8, near * 1.25);
            double dx = d.x / flat, dz = d.z / flat;
            if (line != null && line.length() > 0.3) { // side on to the two of them, so that neither hides the other
                Vec3 side = new Vec3(-line.z, 0, line.x).normalize();
                if (side.z > 0) side = side.scale(-1);
                dx = side.x;
                dz = side.z;
            }
            Vec3 to = new Vec3(aim.x + dx * want, Math.max(Y + 1.6, aim.y + (near > 6.5 ? near * 0.06 : 0)), aim.z + dz * want);
            if (to.z > Z + 5) to = new Vec3(to.x, to.y, Z + 5); // never behind the back of the set
            eye = eye.lerp(to, 1 - Math.exp(-dt * 1.6));
        }
        Vec3 d = aim.subtract(eye);
        e.setYaw((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90);
        e.setPitch((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private static double camTime = Double.NaN;
    private static java.lang.reflect.Method setPosition;

    /** The camera is set up on the player; this puts it where {@link #look} wants it, before anything is drawn. */
    private static void place(net.minecraft.client.Camera camera) {
        if (eye == null) return;
        try {
            if (setPosition == null) {
                setPosition = net.minecraft.client.Camera.class.getDeclaredMethod("setPosition", Vec3.class);
                setPosition.setAccessible(true);
            }
            setPosition.invoke(camera, eye);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void frame(float partial) {
        File dir = folder;
        Minecraft mc = Minecraft.getInstance();
        if (dir == null || mc.level == null) return;
        double now = (mc.level.getGameTime() + partial) / 20.0;
        double dt = Double.isNaN(lastTime) ? 0 : Math.max(0, now - lastTime);
        lastTime = now;
        if (paused) return;
        filmed += dt;
        int due = (int) Math.floor(filmed * FPS);
        if (due < frames) return;
        NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        int from = frames;
        frames = due + 1;
        writer.execute(() -> FilmTour.write(dir, shot, from, due));
    }
}
