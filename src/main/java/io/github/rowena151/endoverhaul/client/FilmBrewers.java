package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.HeldWatch;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;

/**
 * End Brewers and Ingestors with a real player beside them, seen from the side ({@code scripts/film.sh} with these names):
 * {@code brew-take} what it does with each kind of thing it is given; {@code brew-work} a whole brew; {@code brew-bud} one that
 * ends in a bud; {@code brew-give} its clumps offered, taken one by one, and taken by nobody; {@code brew-look} what it makes of
 * what they hold; {@code brew-meet} two of them, and one with an Ingestor; {@code ingestor-take}, {@code ingestor-look},
 * {@code ingestor-give} the big one's; {@code brew-past}, {@code ingestor-past} what they do with themselves.
 */
final class FilmBrewers {
    private FilmBrewers() {}

    private static final int X = FilmTour.X, Y = FilmTour.Y, Z = FilmTour.Z;
    private static EndBrewer brewer;

    static void stops(ServerLevel end, List<String> onlys, VisualPassTour.Sink sink) {
        if (wanted(onlys, "brew-take")) takes(end, sink);
        if (wanted(onlys, "brew-work")) works(end, sink);
        if (wanted(onlys, "brew-bud")) buds(end, sink);
        if (wanted(onlys, "brew-give")) gives(end, sink);
        if (wanted(onlys, "brew-look")) looks(end, sink);
        if (wanted(onlys, "brew-meet")) meets(end, sink);
        if (wanted(onlys, "brew-past")) pastimes(end, "brew-past", ModBrewer.END_BREWER.get(), 2.6, sink);
        if (wanted(onlys, "ingestor-past")) pastimes(end, "ingestor-past", ModBrewer.INGESTOR.get(), 6, sink);
        if (wanted(onlys, "ingestor-take")) bigTakes(end, sink);
        if (wanted(onlys, "ingestor-look")) bigLooks(end, sink);
        if (wanted(onlys, "ingestor-give")) bigGives(end, sink);
    }

    private static boolean wanted(List<String> onlys, String film) {
        return onlys.stream().anyMatch(o -> ("film-" + film + "-").startsWith(o));
    }

    /** The player {@code gap} blocks before the creature, and the camera {@code back} to the side of both, {@code up} over the ground. */
    private static void set(ServerLevel end, String film, double gap, double back, double up, double aim, VisualPassTour.Sink sink) {
        sink.add("film-" + film + "-set", List.of("tick rate 20", "gamemode survival @s", "clear @s", stand(gap)), 30, () -> FilmHerds.stage(end, 11));
        sink.add("film-" + film + "-roll", List.of("tick rate 10", stand(gap)), 10, () -> {
            FilmTour.fixed = new Vec3(X + 0.5 + gap * 0.42, Y + aim, Z + 2.5);
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                ArmorStand eye = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
                eye.moveTo(X + 0.5 + gap * 0.42 + 0.6, Y + up - eye.getEyeHeight(), Z + 2.5 - back, 0, 0); // its last place too, or the camera swings in from afar
                mc.setCameraEntity(eye);
            });
            FilmTour.roll(film);
        });
    }

    private static void end(String film, VisualPassTour.Sink sink) {
        sink.add("film-" + film + "-cut", List.of("tick rate 20", "clear @s", "gamemode spectator @s"), 5, () -> {
            FilmTour.cut();
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> mc.setCameraEntity(mc.player));
        });
    }

    private static String stand(double gap) {
        return FilmTour.END + "tp @s " + (X + 0.5 + gap) + " " + Y + " " + (Z + 2.5) + " 90 22";
    }

    private static ServerPlayer player(ServerLevel end) {
        return end.players().getFirst();
    }

    private static void hold(ServerLevel end, ItemStack what) {
        player(end).setItemInHand(InteractionHand.MAIN_HAND, what);
    }

    private static void bring(ServerLevel end, String type, String nbt) {
        FilmTour.strike(end);
        brewer = (EndBrewer) FilmTour.bring(end, "endoverhaul:" + type, nbt, X + 0.5, Z + 2.5, -90);
    }

    private static void click(ServerLevel end) {
        ServerPlayer p = player(end);
        p.swing(InteractionHand.MAIN_HAND, true);
        FilmHerds.say("click " + p.getMainHandItem(), p.interactOn(brewer, InteractionHand.MAIN_HAND).consumesAction());
    }

    private static void log(String film, String what) {
        EndOverhaul.LOGGER.info("FILM LABEL {} {} {}", film, FilmTour.frames, what);
    }

    private static ItemStack potion() {
        return PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
    }

    private static final String READY = ",BrewState:2,Clumps:3,Potion:\"minecraft:swiftness\"", BREWING = ",BrewState:1,BrewTicks:260,Potion:\"minecraft:fire_resistance\"";

    private record Given(String name, String nbt, Supplier<ItemStack> what, int before, int after) {}

    private static void takes(ServerLevel end, VisualPassTour.Sink sink) {
        String film = "brew-take";
        set(end, film, 1.75, 4.6, 1.5, 0.85, sink);
        for (Given g : List.of(new Given("sweet", "", () -> new ItemStack(Items.SUGAR), 70, 110), new Given("bitter", "", () -> new ItemStack(Items.SPIDER_EYE), 40, 110),
                new Given("fizz", "", () -> new ItemStack(Items.BLAZE_POWDER), 40, 100), new Given("glug", "", () -> bottled(), 40, 100),
                new Given("chew", "", () -> new ItemStack(Items.BROWN_MUSHROOM), 40, 120), new Given("gel", "", () -> new ItemStack(ModMaterials.BREATH_GEL.get()), 40, 100),
                new Given("powder", BREWING, () -> new ItemStack(Items.GUNPOWDER), 30, 100), new Given("refuse", "", () -> new ItemStack(Items.STICK), 30, 70))) {
            sink.add("film-" + film + "-" + g.name, List.of(stand(1.75)), g.before, () -> {
                bring(end, "end_brewer", g.nbt);
                hold(end, g.what.get());
                log(film, g.name);
            });
            sink.add("film-" + film + "-" + g.name + "-2", List.of(), g.after, () -> {
                EndBrewer.BREATHY_FOR_TESTS.set(true);
                click(end);
                EndBrewer.BREATHY_FOR_TESTS.remove();
                log(film, g.name + " given");
            });
        }
        end(film, sink);
    }

    private static ItemStack bottled() {
        return io.github.rowena151.endoverhaul.brewer.Cultures.bottled(new ItemStack(Items.GHAST_TEAR));
    }

    private static void works(ServerLevel end, VisualPassTour.Sink sink) {
        String film = "brew-work";
        set(end, film, 1.9, 4.2, 1.4, 0.75, sink);
        sink.add("film-" + film + "-feed", List.of(), 30, () -> {
            bring(end, "end_brewer", "");
            hold(end, new ItemStack(Items.GOLDEN_CARROT));
        });
        sink.add("film-" + film + "-given", List.of(), 60, () -> {
            click(end);
            log(film, "given");
        });
        // they go and leave it to it
        sink.add("film-" + film + "-by-itself", List.of("clear @s", stand(6.5)), EndOverhaulConfig.brewerBrewTicks() - 60 + 120, () -> log(film, "alone"));
        end(film, sink);
    }

    private static void buds(ServerLevel end, VisualPassTour.Sink sink) {
        String film = "brew-bud";
        set(end, film, 1.9, 4.2, 1.4, 0.75, sink);
        sink.add("film-" + film + "-feed", List.of("clear @s", stand(6.5)), EndOverhaulConfig.brewerBrewTicks() / 2 + 170, () -> bring(end, "end_brewer", ",BrewState:1,Budding:1b,BrewTicks:" + EndOverhaulConfig.brewerBrewTicks() / 2));
        end(film, sink);
    }

    private static void gives(ServerLevel end, VisualPassTour.Sink sink) {
        String film = "brew-give";
        set(end, film, 1.75, 4.2, 1.3, 0.75, sink);
        sink.add("film-" + film + "-done", List.of("clear @s", stand(6.5)), 130, () -> {
            bring(end, "end_brewer", ",BrewState:1,BrewTicks:30,Potion:\"minecraft:swiftness\"");
            log(film, "nearly done");
        });
        sink.add("film-" + film + "-near", List.of(stand(1.75)), 110, () -> log(film, "somebody comes"));
        for (int i = 0; i < 3; i++) {
            int k = i;
            sink.add("film-" + film + "-take-" + i, List.of("clear @s"), i == 2 ? 110 : 75, () -> {
                click(end);
                log(film, "clump " + k);
            });
        }
        sink.add("film-" + film + "-nobody", List.of("clear @s", stand(6.5)), 560, () -> {
            bring(end, "end_brewer", READY);
            log(film, "nobody");
        });
        end(film, sink);
    }

    private static void look(ServerLevel end, String film, String type, double gap, String name, String nbt, Supplier<ItemStack> what, int ticks, Consumer<ServerPlayer> then, VisualPassTour.Sink sink) {
        sink.add("film-" + film + "-" + name, List.of(stand(gap + 0.4)), ticks / 2, () -> {
            bring(end, type, nbt);
            hold(end, what.get());
            log(film, name);
        });
        // the thing in their hand moves, and they with it
        sink.add("film-" + film + "-" + name + "-2", List.of(FilmTour.END + "tp @s " + (X + 0.5 + gap - 0.1) + " " + Y + " " + (Z + 3.4) + " 115 15"), ticks - ticks / 2, () -> {
            log(film, name + " " + HeldWatch.at(brewer) + " " + HeldWatch.clip(brewer));
            then.accept(player(end));
        });
    }

    private static void looks(ServerLevel end, VisualPassTour.Sink sink) {
        String film = "brew-look", b = "end_brewer";
        double g = 2.0;
        set(end, film, g, 4.4, 1.45, 0.85, sink);
        Consumer<ServerPlayer> no = p -> {};
        look(end, film, b, g, "wanted", "", () -> new ItemStack(Items.SUGAR), 440, no, sink);
        look(end, film, b, g, "dull", "", () -> new ItemStack(Items.BREAD), 110, no, sink);
        look(end, film, b, g, "potion", "", FilmBrewers::potion, 110, no, sink);
        look(end, film, b, g, "bottle", "", () -> new ItemStack(Items.GLASS_BOTTLE), 130, no, sink);
        look(end, film, b, g, "blade", "", () -> new ItemStack(Items.IRON_SWORD), 220, p -> p.swing(InteractionHand.MAIN_HAND, true), sink);
        look(end, film, b, g, "cage", "", () -> new ItemStack(ModBrewer.BREWER_CAGE_ITEM.get()), 120, no, sink);
        look(end, film, b, g, "clump", "", () -> new ItemStack(ModBrewer.POTION_CLUMP.get()), 120, no, sink);
        look(end, film, b, g, "powder", BREWING, () -> new ItemStack(Items.GUNPOWDER), 110, no, sink);
        look(end, film, b, g, "work", BREWING, () -> ItemStack.EMPTY, 110, no, sink);
        look(end, film, b, g, "ready", READY, () -> ItemStack.EMPTY, 160, no, sink);
        look(end, film, b, g, "nothing", "", () -> ItemStack.EMPTY, 40, no, sink);
        sink.add("film-" + film + "-hands", List.of(stand(1.7)), 100, () -> FilmHerds.say("peer_up", io.github.rowena151.endoverhaul.alive.antic.Antics.ask(brewer, "peer_up")));
        end(film, sink);
    }

    private static void meets(ServerLevel end, VisualPassTour.Sink sink) {
        String film = "brew-meet";
        set(end, film, 1.9, 6.4, 2.0, 1.1, sink);
        sink.add("film-" + film + "-bowls", List.of("clear @s", stand(8)), 280, () -> {
            bring(end, "end_brewer", "");
            meet(end, "bowls", brewer, "end_brewer", 2.6);
        });
        sink.add("film-" + film + "-bend", List.of(), 420, () -> {
            bring(end, "end_brewer", "");
            brewer.moveTo(X - 1.6, Y, Z + 2.5, -90, 0);
            meet(end, "bend", brewer, "ingestor", 2.6);
        });
        end(film, sink);
    }

    private static void meet(ServerLevel end, String name, PathfinderMob one, String type, double off) {
        FilmHerds.say(name, Encounters.ask(one, name, FilmTour.bring(end, "endoverhaul:" + type, "", X + 0.5 + off, Z + 2.5, 90)));
    }

    /** Each of its pastimes, seen from its front and a little to the side as soon as it is there. */
    private static void pastimes(ServerLevel end, String film, EntityType<?> type, double back, VisualPassTour.Sink sink) {
        sink.add("film-" + film + "-set", List.of("tick rate 20", "gamemode spectator @s", FilmTour.END + "tp @s " + (X + 0.5) + " " + (Y + 3) + " " + (Z - 4) + " 0 20"), 30, () -> {
            FilmHerds.stage(end, 11);
            io.github.rowena151.endoverhaul.gametest.PastimeYard.lay((p, s) -> end.setBlock(p.offset(X, Y, Z), s, 18));
        });
        boolean first = true;
        for (var p : Pastimes.of(type)) {
            boolean roll = first;
            first = false;
            sink.add("film-" + film + "-" + p.clip(), List.of("tick rate 10"), 75, () -> {
                FilmTour.strike(end);
                String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
                brewer = (EndBrewer) FilmTour.bring(end, "endoverhaul:" + id, "", X + 0.5, Z + 0.5, 160);
                io.github.rowena151.endoverhaul.gametest.PastimeYard.ready(brewer, p.clip());
                FilmTour.fixed = null;
                FilmTour.follow(brewer);
                if (roll) FilmTour.roll(film);
                FilmHerds.say(p.clip(), Pastimes.ask(brewer, p.clip()));
            });
            sink.add("film-" + film + "-" + p.clip() + "-2", List.of(), p.ticks() + 60, () -> {
                log(film, p.clip() + " " + Pastimes.at(brewer) + " " + brewer.position());
                // from its side, half before it; at a wall that is where the room is
                double yaw = Math.toRadians(brewer.yBodyRot + (p.clip().equals("wall_lean") ? -100 : p.clip().equals("one_peg") ? -60 : 60));
                Vec3 at = brewer.position().add(-Math.sin(yaw) * back, back * 0.42, Math.cos(yaw) * back);
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    ArmorStand eye = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
                    eye.moveTo(at.x, at.y - eye.getEyeHeight() + 0.3, at.z, 0, 0);
                    mc.setCameraEntity(eye);
                });
            });
        }
        end(film, sink);
    }

    private static final double WIDE = 2.9;

    private static void bigTakes(ServerLevel end, VisualPassTour.Sink sink) {
        String film = "ingestor-take";
        set(end, film, WIDE, 7, 2.6, 1.8, sink);
        for (Given g : List.of(new Given("chorus", "", () -> new ItemStack(Items.CHORUS_FRUIT), 110, 130), new Given("potion", "", FilmBrewers::potion, 60, 120), new Given("no", "", () -> new ItemStack(Items.STICK), 30, 80))) {
            sink.add("film-" + film + "-" + g.name, List.of(stand(WIDE)), g.before, () -> {
                bring(end, "ingestor", g.nbt);
                hold(end, g.what.get());
                log(film, g.name);
            });
            sink.add("film-" + film + "-" + g.name + "-2", List.of(), g.after, () -> {
                click(end);
                log(film, g.name + " given");
            });
        }
        end(film, sink);
    }

    private static void bigLooks(ServerLevel end, VisualPassTour.Sink sink) {
        String film = "ingestor-look", b = "ingestor";
        set(end, film, WIDE, 7, 2.4, 1.6, sink);
        Consumer<ServerPlayer> no = p -> {};
        look(end, film, b, WIDE, "wanted", "", () -> new ItemStack(Items.CHORUS_FRUIT), 440, no, sink);
        look(end, film, b, WIDE, "dull", "", () -> new ItemStack(Items.BREAD), 110, no, sink);
        look(end, film, b, WIDE, "blade", "", () -> new ItemStack(Items.IRON_SWORD), 220, p -> p.swing(InteractionHand.MAIN_HAND, true), sink);
        sink.add("film-" + film + "-seed", List.of(stand(WIDE)), 100, () -> {
            bring(end, b, "");
            hold(end, potion());
            click(end);
            for (int i = 0; i < 3; i++) ((Ingestor) brewer).ageCulture(EndOverhaulConfig.ingestorGrowTicks());
            hold(end, new ItemStack(Items.GLASS_BOTTLE));
            log(film, "bottle");
        });
        sink.add("film-" + film + "-bottle", List.of(), 110, () -> log(film, "bottle " + HeldWatch.clip(brewer)));
        end(film, sink);
    }

    private static void bigGives(ServerLevel end, VisualPassTour.Sink sink) {
        String film = "ingestor-give";
        set(end, film, WIDE, 7, 2.6, 1.8, sink);
        sink.add("film-" + film + "-seed", List.of(), 110, () -> {
            bring(end, "ingestor", "");
            hold(end, new ItemStack(Items.CHORUS_FRUIT));
            click(end);
            hold(end, ItemStack.EMPTY);
        });
        for (int i = 1; i <= EndOverhaulConfig.ingestorStock(); i++) {
            int k = i;
            if (i > 2 && i < EndOverhaulConfig.ingestorStock()) continue;
            sink.add("film-" + film + "-grow-" + i, List.of(), 100, () -> {
                ((Ingestor) brewer).ageCulture((long) EndOverhaulConfig.ingestorGrowTicks() * (k > 2 ? EndOverhaulConfig.ingestorStock() : 1));
                log(film, "grows " + k);
            });
        }
        sink.add("film-" + film + "-self", List.of(), 300, () -> log(film, "by itself"));
        sink.add("film-" + film + "-give", List.of("clear @s"), 110, () -> {
            click(end);
            log(film, "given");
        });
        end(film, sink);
    }
}
