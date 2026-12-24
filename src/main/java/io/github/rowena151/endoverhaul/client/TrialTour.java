package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NbtUtils;

/**
 * Tour stops for the Trial Core and Trial Vault, prefix {@code trial}, in the End's own light: every look of both side by
 * side on a Void Slate deck far out over the void (core: ready, fighting, keyed, done, resting; vault: locked, owed,
 * emptied), from across an arena and close up, its prizes, a run at three points of its waves and time, and beside vanilla's Trial Spawner and Vault, which they should pass for kin of.
 */
final class TrialTour {
    private TrialTour() {}

    private static final String END = "execute in minecraft:the_end run ";
    private static final int X = 2600, Y = 150, Z = -2900;

    static void stops(VisualPassTour.Sink sink) {
        UUID me = Minecraft.getInstance().player == null ? Minecraft.getInstance().getUser().getProfileId() : Minecraft.getInstance().player.getUUID();
        String id = NbtUtils.createUUID(me).toString();
        long now = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime(), far = now + 1_000_000L;
        long clock = now + DungeonConfig.runTicks() * 3L / 4, wait = now + DungeonConfig.cooldownTicks() * 2L / 3;
        String fight = "theme:\"endoverhaul:hollow_pith_alive\",phase:\"ACTIVE\",wave:1,waves:3,endsAt:" + clock + "L,nextWaveAt:" + far + "L,lastFighterSeen:" + far + "L";
        String[] cores = {"idle]{}", "active]{" + fight + "}", "active]{" + fight + ",keyed:1b}",
                "cleared]{phase:\"RESTING\",cleared:1b,waves:3,restsUntil:" + far + "L,cooldowns:[{player:" + id + ",until:" + wait + "L}]}",
                "cooling]{phase:\"RESTING\",waves:3,restsUntil:" + far + "L}"};
        String prizes = "prizes:[\"endoverhaul:trial_key\",\"endoverhaul:draconic_compass\",\"endoverhaul:amethyst_spyglass\",\"endoverhaul:end_respawn_anchor\",\"endoverhaul:hoard_crystal\"]";
        String[] vaults = {"false]{" + prizes + "}", "true]{" + prizes + ",owed:[{player:" + id + ",theme:\"\",keyed:0b,until:" + far + "L}]}", "false]{paid:[{player:" + id + ",until:" + far + "L}]}"};
        sink.add("trial-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "difficulty normal", "weather clear", "effect clear @s",
                END + "tp @s " + (X + 8) + " " + (Y + 5) + " " + (Z - 14) + " 0 14"), 200, () -> Minecraft.getInstance().options.hideGui = true);
        List<String> build = new java.util.ArrayList<>(List.of(
                END + "fill " + (X - 6) + " " + Y + " " + (Z - 8) + " " + (X + 44) + " " + Y + " " + (Z + 10) + " endoverhaul:void_slate_tiles",
                END + "fill " + (X - 6) + " " + (Y + 1) + " " + (Z - 8) + " " + (X + 44) + " " + (Y + 12) + " " + (Z + 10) + " minecraft:air"));
        for (int i = 0; i < cores.length; i++) build.add(END + "setblock " + (X + i * 4) + " " + (Y + 1) + " " + Z + " endoverhaul:trial_core[state=" + cores[i]);
        for (int i = 0; i < vaults.length; i++)
            build.add(END + "setblock " + (X + 2 + i * 6) + " " + (Y + 1) + " " + (Z + 7) + " endoverhaul:trial_vault[facing=north,ready=" + vaults[i]);
        String[] kin = {"minecraft:trial_spawner[trial_spawner_state=waiting_for_players]", "endoverhaul:trial_core", "endoverhaul:trial_vault[facing=north]", "minecraft:vault[facing=north,vault_state=active]"};
        for (int i = 0; i < kin.length; i++) build.add(END + "setblock " + (X - 5 + i * 2) + " " + (Y + 1) + " " + (Z - 6) + " " + kin[i]);
        // A run at its start, half through and near its end, seen as a fighter sees them: eye height, ten and sixteen blocks off.
        double[] share = {0.97, 0.55, 0.2};
        for (int w = 0; w < share.length; w++)
            build.add(END + "setblock " + (X + 30 + w * 4) + " " + (Y + 1) + " " + Z + " endoverhaul:trial_core[state=active]{theme:\"endoverhaul:hollow_pith_alive\",phase:\"ACTIVE\",wave:" + w
                    + ",waves:3,endsAt:" + (now + 300 + (long) (DungeonConfig.runTicks() * share[w])) + "L,nextWaveAt:" + far + "L,lastFighterSeen:" + far + "L}");
        sink.add("trial-build", build, 60, null);
        sink.add("trial-wave-close", List.of(at(X + 34.5, Y + 1, Z - 5.5, 0, 6)), 30, null);
        sink.add("trial-wave-ten", List.of(at(X + 34.5, Y + 1, Z - 9.5, 0, 6)), 20, null);
        sink.add("trial-wave-far", List.of(at(X + 34.5, Y + 1, Z - 15.5, 0, 5)), 20, null);
        for (int w = 0; w < share.length; w++) sink.add("trial-wave-" + (w + 1), List.of(at(X + 30 + w * 4 + 2.2, Y + 1.2, Z - 1.6, 37, 25)), 20, null);
        sink.add("trial-all", List.of(at(X + 8.5, Y + 4.5, Z - 9.5, 0, 14)), 30, null);
        sink.add("trial-far", List.of(at(X + 8.5, Y + 5, Z - 24.5, 0, 8)), 20, null);
        sink.add("trial-vanilla", List.of(at(X - 1.5, Y + 1.6, Z - 10.2, 0, 18)), 20, null);
        String[] names = {"ready", "fighting", "keyed", "done", "resting"};
        for (int i = 0; i < names.length; i++) sink.add("trial-core-" + names[i], List.of(at(X + i * 4 + 1.7, Y + 0.9, Z - 1.1, 37, 23)), 20, null);
        String[] vn = {"locked", "owed", "emptied"};
        for (int i = 0; i < vn.length; i++) sink.add("trial-vault-" + vn[i], List.of(at(X + 2 + i * 6 + 1.8, Y + 0.7, Z + 5.3, 37, 22)), 20, null);
        // what it may hold, one after another, seen from in front
        for (int i = 0; i < 5; i++) {
            sink.add("trial-prize-" + i, List.of(at(X + 2.5, Y + 0.5, Z + 5.7, 0, 24)), 40, null);
            sink.add("trial-prize-owed-" + i, List.of(at(X + 8.5, Y + 0.5, Z + 5.7, 0, 24)), 13, null);
        }
        sink.add("trial-end", List.of(), 5, () -> Minecraft.getInstance().options.hideGui = false);
    }

    private static String at(double x, double y, double z, int yaw, int pitch) {
        return END + "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch;
    }
}
