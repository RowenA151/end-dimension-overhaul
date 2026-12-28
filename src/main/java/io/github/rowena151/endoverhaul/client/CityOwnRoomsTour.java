package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.CityPiece;
import io.github.rowena151.endoverhaul.city.CityRoomPiece;
import io.github.rowena151.endoverhaul.city.CityState;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.custodian.Custodian;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.gametest.CityLoadSmoke;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;

/**
 * Dev-only: the End Cities' own rooms ({@code city/CityRoomPiece}) where world gen built them, as {@code st-ownrooms} shows them alone:
 * {@code scripts/tour.sh cityown} looks at each room of a living city and of a ruin from the eyes of who walks through it, and from outside.
 * {@code cityown-keeper}: a survival player walks into the Custodian's hall and fights it; {@code TOUR keeper} lines tell what it does.
 */
final class CityOwnRoomsTour {
    private CityOwnRoomsTour() {}

    private static final String END = "execute in minecraft:the_end run ";

    static void stops(MinecraftServer server, ClusterLattice l, List<String> onlys, VisualPassTour.Sink sink) {
        ServerLevel end = server.getLevel(Level.END);
        List<StructureStart> cities = new ArrayList<>(CityLoadSmoke.laidOut(end, l, l.cluster(2, 1), 144));
        cities.removeIf(s -> state(s) != CityState.DOMAIN);
        sink.add("cityown-go", List.of("gamerule sendCommandFeedback false", "gamerule doMobSpawning false", "gamemode spectator @s", "effect clear @s", "time set noon"), 20, null);
        if (onlys.stream().anyMatch(o -> !o.startsWith("cityown-keeper") && o.startsWith("cityown"))) rooms(server, end, l, cities, sink);
        if (onlys.stream().anyMatch("cityown-keeper"::startsWith)) keeper(end, cities, sink); // last: the player may well die of it
    }

    private static void rooms(MinecraftServer server, ServerLevel end, ClusterLattice l, List<StructureStart> living, VisualPassTour.Sink sink) {
        List<StructureStart> cities = new ArrayList<>(living);
        var dead = l.cluster(1, 2);
        server.submit(() -> DomainRegistry.get(server).setState(dead.cell(), DomainState.SLAIN, end.getGameTime() - (EndOverhaulConfig.cityDecayDays() + 1) * 24000L)).join();
        cities.addAll(CityLoadSmoke.laidOut(end, l, dead, 100));
        Set<String> shown = new HashSet<>();
        for (StructureStart s : cities)
            for (StructurePiece p : s.getPieces()) {
                if (!(p instanceof CityRoomPiece r) || state(s) == CityState.DECAYING && !r.endoverhaul$sound()) continue;
                String name = "cityown-" + r.room().name().toLowerCase(Locale.ROOT) + (state(s) == CityState.DOMAIN ? "-living" : "-ruin");
                if (!shown.add(name)) continue;
                EndOverhaul.LOGGER.info("TOUR {}: {} {} at {}", name, r.room(), r.kind(), r.corner());
                List<BlockPos> walk = r.walk();
                BlockPos mid = p.getBoundingBox().getCenter();
                sink.add(name + "-there", List.of("gamemode spectator @s", look(mid.getX() + 22, mid.getY() + 9, mid.getZ() + 20, mid)), 300, null);
                sink.add(name + "-below", List.of(look(mid.getX() - 19, mid.getY() - 4, mid.getZ() + 21, mid)), 60, null);
                for (int i = 0; i < walk.size(); i++) {
                    BlockPos at = walk.get(i), to = walk.get((i + 1) % walk.size());
                    sink.add(name + "-" + (char) ('a' + i), List.of(look(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, to.above())), 60, null);
                }
            }
    }

    private static CityState state(StructureStart s) {
        return ((CityPiece) s.getPieces().get(0)).endoverhaul$cityState();
    }

    private static String look(double x, double y, double z, BlockPos at) {
        return END + "tp @s " + x + " " + y + " " + z + " facing " + (at.getX() + 0.5) + " " + (at.getY() + 0.5) + " " + (at.getZ() + 0.5);
    }

    // ---- the hall's keeper ----

    private static BlockPos goal;
    private static boolean fights;
    private static int ticks;

    private static void keeper(ServerLevel end, List<StructureStart> cities, VisualPassTour.Sink sink) {
        CityRoomPiece hall = null;
        for (StructureStart s : cities) for (StructurePiece p : s.getPieces()) if (hall == null && p instanceof CityRoomPiece r && r.room() == CityRoomPiece.Room.HALL) hall = r;
        if (hall == null) return;
        CityRoomPiece at = hall;
        BlockPos porch = at.at(new BlockPos(10, 1, 11)), vault = at.heart();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Pre e) -> tick(end, at));
        sink.add("cityown-keeper-go", List.of(look(porch.getX() + 0.5, porch.getY(), porch.getZ() + 0.5, vault)), 300, () -> ticks = 1);
        sink.add("cityown-keeper-porch", List.of(END + "kill @e[type=minecraft:shulker,distance=..80]", "item replace entity @s armor.head with iron_helmet", "item replace entity @s armor.chest with iron_chestplate",
                "item replace entity @s armor.legs with iron_leggings", "item replace entity @s armor.feet with iron_boots", "item replace entity @s weapon.mainhand with iron_sword", "effect give @s minecraft:resistance infinite 2 true", "gamemode survival @s"), 100,
                () -> goal = at.at(new BlockPos(10, 1, 17)));
        for (int i = 1; i <= 4; i++) sink.add("cityown-keeper-enters" + i, List.of(), 20, i == 4 ? () -> fights = true : null);
        for (int i = 1; i <= 16; i++) sink.add(String.format(Locale.ROOT, "cityown-keeper-fight%02d", i), List.of(), 60, null);
        sink.add("cityown-keeper-done", List.of("gamemode spectator @s"), 5, () -> {
            goal = null;
            fights = false;
            ticks = 0;
        });
    }

    private static void tick(ServerLevel end, CityRoomPiece hall) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || ticks == 0) return;
        ticks++;
        var o = mc.options;
        net.minecraft.world.entity.Entity foe = null;
        if (fights) for (var c : p.level().getEntitiesOfClass(Custodian.class, p.getBoundingBox().inflate(40))) foe = c;
        BlockPos to = foe != null ? foe.blockPosition() : goal;
        double off = to == null ? 0 : Math.hypot(to.getX() + 0.5 - p.getX(), to.getZ() + 0.5 - p.getZ());
        if (to != null) {
            p.setYRot((float) Math.toDegrees(Math.atan2(-(to.getX() + 0.5 - p.getX()), to.getZ() + 0.5 - p.getZ())));
            p.setXRot(0);
        }
        o.keyUp.setDown(to != null && off > (foe != null ? 2.2 : 0.8));
        o.keyJump.setDown(foe != null && p.horizontalCollision);
        if (foe != null && off < 3 && p.getAttackStrengthScale(0) >= 1 && mc.gameMode != null) {
            mc.gameMode.attack(p, foe);
            p.swing(InteractionHand.MAIN_HAND);
        }
        if (!p.isAlive()) fights = false;
        if (ticks % 20 != 0) return;
        String me = String.format(Locale.ROOT, "%.1f %.1f %.1f, health %.1f", p.getX(), p.getY(), p.getZ(), p.getHealth());
        end.getServer().execute(() -> {
            var keepers = end.getEntitiesOfClass(Custodian.class, AABB.of(hall.getBoundingBox()).inflate(24));
            for (Custodian c : keepers)
                EndOverhaul.LOGGER.info("TOUR keeper {} s: it is at {} ({} from the vault), {}, {}, health {}, player at {}", ticks / 20, c.blockPosition().toShortString(),
                        c.blockPosition().subtract(hall.heart()).toShortString(), c.phase(), c.getTarget() == null ? "no foe" : "after its foe", c.getHealth(), me);
            if (keepers.isEmpty()) EndOverhaul.LOGGER.info("TOUR keeper {} s: none is there (its land is {}), player at {}", ticks / 20, end.isLoaded(hall.heart()) ? "loaded" : "not loaded", me);
        });
    }
}
