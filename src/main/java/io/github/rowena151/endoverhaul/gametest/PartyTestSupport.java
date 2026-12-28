package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Dev only: the mod played by three real clients on one real dedicated server ({@code scripts/party.sh [scene ...]};
 * scenes in {@link PartyScenes}). The scenes run on a thread of their own and hand every look at the world to the server
 * thread; the players are told what to do in system messages ({@code client/PartyBot}), and what their games show comes
 * back in one small file each. Every check is a {@code PARTY PASS} or {@code PARTY FAIL} line in the log.
 */
final class PartyTestSupport {
    private PartyTestSupport() {}

    static final List<String> NAMES = List.of("Ash", "Birch", "Cedar");
    static MinecraftServer server;
    static ServerLevel end;
    static Path views;
    static int passed, failed;

    static <T> T on(Supplier<T> what) {
        return server.isSameThread() ? what.get() : server.submit(what).join();
    }

    static void run(Runnable what) {
        server.submit(what).join();
    }

    static void check(String what, boolean good, Object seen) {
        if (good) passed++;
        else failed++;
        EndOverhaul.LOGGER.info("PARTY {} {}{}", good ? "PASS" : "FAIL", what, " [" + seen + "]");
    }

    static void note(String s, Object... a) {
        EndOverhaul.LOGGER.info("PARTY NOTE " + s, a);
    }

    /** Waits until {@code good} (asked on the server thread) holds, for at most that many seconds of game time. */
    static boolean wait(double seconds, BooleanSupplier good) {
        int until = on(server::getTickCount) + (int) (seconds * 20);
        while (true) {
            if (on(good::getAsBoolean)) return true;
            if (on(server::getTickCount) >= until) return false;
            sleep(100);
        }
    }

    /** Waits and checks. */
    static boolean until(String what, double seconds, BooleanSupplier good, Supplier<Object> seen) {
        boolean ok = wait(seconds, good);
        check(what, ok, on(seen::get));
        return ok;
    }

    static void pause(double seconds) {
        wait(seconds, () -> false);
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The player of that name, or null while they are away. */
    static ServerPlayer p(String name) {
        return server.getPlayerList().getPlayerByName(name);
    }

    static void tell(String name, String order) {
        run(() -> p(name).sendSystemMessage(Component.literal("#party " + order)));
    }

    static void tellAll(String order) {
        for (String n : NAMES) if (on(() -> p(n) != null)) tell(n, order);
    }

    /** Sends a player away (their game drops the connection) for about that long. */
    static void leave(String name, double seconds) {
        tell(name, "leave " + (int) (seconds * 20));
    }

    static void command(String c) {
        run(() -> {
            CommandSourceStack s = server.createCommandSourceStack().withSuppressedOutput().withLevel(end);
            server.getCommands().performPrefixedCommand(s, c);
        });
    }

    /** What {@code name}'s own game shows now. */
    static Map<String, String> view(String name) {
        Map<String, String> m = new HashMap<>();
        try {
            for (String l : Files.readAllLines(views.resolve(name + ".txt"))) {
                int i = l.indexOf('=');
                if (i > 0) m.put(l.substring(0, i), l.substring(i + 1));
            }
        } catch (IOException e) {
            m.put("error", e.toString());
        }
        return m;
    }

    static boolean fresh(String name) {
        return System.currentTimeMillis() - Long.parseLong(view(name).getOrDefault("time", "0")) < 1500;
    }

    /** Where {@code name} sees {@code e}, or null when they don't. */
    static Vec3 seen(String name, Entity e) {
        String s = view(name).get("see@" + e.getId());
        if (s == null && e == p(name)) s = view(name).get("me");
        if (s == null) return null;
        String[] a = s.split(",");
        return new Vec3(Double.parseDouble(a[0]), Double.parseDouble(a[1]), Double.parseDouble(a[2]));
    }

    static void at(String name, ServerLevel level, Vec3 to) {
        run(() -> {
            p(name).stopRiding();
            p(name).fallDistance = 0;
            p(name).teleportTo(level, to.x, to.y, to.z, 0, 0);
        });
    }

    /** On a floor about {@code away} from {@code middle}, the {@code k}th player of a ring of three. */
    static Vec3 spot(ServerLevel level, BlockPos middle, int away, int k) {
        return on(() -> {
            for (int i = 0; i < 96; i++)
                for (int dy = 2; dy >= -3; dy--) {
                    double a = k * Math.PI * 2 / 3 + (i % 24) * Math.PI / 12, d = away - i / 24;
                    BlockPos q = middle.offset((int) Math.round(Math.cos(a) * d), dy, (int) Math.round(Math.sin(a) * d));
                    if (level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()
                            && !level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) return Vec3.atBottomCenterOf(q);
                }
            return Vec3.atBottomCenterOf(middle.above());
        });
    }

    /** Full health, empty pack, diamond gear with a sword and a bow; survival, and the sky open to them. */
    static void gear(String n) {
        for (String c : List.of("clear " + n, "effect clear " + n, "gamemode survival " + n,
                "item replace entity " + n + " armor.head with diamond_helmet[enchantments={levels:{'minecraft:protection':3}}]",
                "item replace entity " + n + " armor.chest with diamond_chestplate[enchantments={levels:{'minecraft:protection':3}}]",
                "item replace entity " + n + " armor.legs with diamond_leggings[enchantments={levels:{'minecraft:protection':3}}]",
                "item replace entity " + n + " armor.feet with diamond_boots[enchantments={levels:{'minecraft:protection':3,'minecraft:feather_falling':4}}]",
                "item replace entity " + n + " hotbar.0 with diamond_sword[enchantments={levels:{'minecraft:sharpness':4}}]",
                "item replace entity " + n + " hotbar.1 with bow[enchantments={levels:{'minecraft:power':4,'minecraft:infinity':1}}]",
                "item replace entity " + n + " inventory.0 with arrow 64", "effect give " + n + " instant_health 1 4", "effect give " + n + " saturation 1 10")) command(c);
    }

    static int count(String name, net.minecraft.world.item.Item i) {
        return on(() -> p(name).getInventory().countItem(i));
    }

    static String f(double d) {
        return String.format(Locale.ROOT, "%.2f", d);
    }
}
