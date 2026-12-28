package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.DragonAttackConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.dragon.DragonAttacks;
import io.github.rowena151.endoverhaul.dragon.DragonCollision;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;

/**
 * A whole fight on a real nest, flown tick by tick at someone standing in it (Rowen, 2026-12-22: attacks "reasonably
 * coreographed"): each phase begins with a roar and its own attack, attacks come in strings no longer than set, and it
 * rests between them. The log holds the fight's whole score. Fought twice: at the nest, and with the player on the First's
 * stair, where its blows must reach down between the hill's sides.
 */
final class DragonFightSmoke {
    private DragonFightSmoke() {}

    static void run(MinecraftServer server, ServerLevel end, ClusterLattice l, boolean onStair) {
        ClusterDragon d = ClusterFights.ensureDragon(end, l.cluster(0, 0), true);
        SmokeTest.require(d != null, "no dragon came");
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "dragon_fighter"), false);
        var p = new ServerPlayer(server, end, cookie.gameProfile(), cookie.clientInformation());
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(conn);
        server.getPlayerList().placeNewPlayer(conn, p, cookie);
        var clock = (ServerLevelData) server.overworld().getLevelData();
        long was = clock.getGameTime();
        List<CompoundTag> crystals = new ArrayList<>(); // put back after: other checks count them
        try {
            var o = d.getFightOrigin();
            // six minutes pass here in two seconds: land still loading would come up round a dragon in flight, and hold it (it stays within 105 blocks)
            for (int cx = (o.getX() - 144) >> 4; cx <= (o.getX() + 144) >> 4; cx++)
                for (int cz = (o.getZ() - 144) >> 4; cz <= (o.getZ() + 144) >> 4; cz++) end.getChunk(cx, cz);
            int x = onStair ? o.getX() : o.getX() + 12, z = onStair ? o.getZ() - 16 : o.getZ();
            p.teleportTo(end, x + 0.5, SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, 0, 0);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var life = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
            life.setBaseValue(1000); // it can be hit and aimed at, but outlives the fight
            // nothing hurts a player on their way between worlds, or in their first three seconds
            p.hasChangedDimension();
            for (int i = 0; i < 61; i++) p.tick();
            d.getRandom().setSeed(20261222L);
            d.seenForTests();
            List<String> score = new ArrayList<>();
            EnumSet<Attack> seen = EnumSet.noneOf(Attack.class);
            Map<String, Integer> hits = new TreeMap<>(); // what hurt the player itself, not counting clouds and bolts left behind
            int roars = 0, attacks = 0, string = 0, longest = 0, quiet = 0, slowest = 0;
            String now = "";
            int since = 0, caught = 0, rising = 0, landings = 0;
            Attack opened = null;
            boolean awaiting = false, slipping = false;
            List<String> slips = new ArrayList<>();
            for (int t = 0; t < 7200; t++) {
                clock.setGameTime(clock.getGameTime() + 1);
                if (t % 100 == 0) d.provoke();
                p.setHealth(1000);
                p.invulnerableTime = 0;
                // again each second: a far tower whose chunk was still loading brings its crystal late, and one is enough to hold phase 1
                if (t >= 2000 && t % 20 == 0) for (EndCrystal c : end.getEntitiesOfClass(EndCrystal.class, new AABB(o).inflate(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pillarRingMax() + 12, 96, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.pillarRingMax() + 12))) {
                    CompoundTag tag = new CompoundTag();
                    c.save(tag);
                    crystals.add(tag);
                    if (t > 2000) EndOverhaul.LOGGER.info("SMOKE fight: a crystal came late, {} ticks in, at {}", t, c.blockPosition().toShortString());
                    c.discard();
                }
                if (t == 4600) d.setHealth(d.getMaxHealth() * 0.3F);
                else if (t % 200 == 0) d.setHealth(t < 4600 ? d.getMaxHealth() : d.getMaxHealth() * 0.3F);
                d.tickCount++;
                Attack by = d.attacks().playing();
                d.tick();
                if (p.getHealth() < 1000) hits.merge(by != null ? by.name() : d.getPhaseManager().getCurrentPhase().getPhase().toString(), 1, Integer::sum);
                if (d.slippingThrough() && !slipping) slips.add(d.getPhaseManager().getCurrentPhase().getPhase() + " " + d.attacks().playing() + " at " + d.blockPosition().toShortString());
                slipping = d.slippingThrough();
                var phase = d.getPhaseManager().getCurrentPhase();
                boolean down = phase.isSitting() || phase.getPhase() == EnderDragonPhase.LANDING || phase.getPhase() == EnderDragonPhase.TAKEOFF;
                caught = !down && DragonCollision.embedded(d) ? caught + 1 : 0;
                rising = phase.getPhase() == EnderDragonPhase.TAKEOFF ? rising + 1 : 0;
                SmokeTest.require(rising < 100, "it never got up off its perch, " + t + " ticks in: " + score);
                if (phase.isSitting() && phase.getPhase() != EnderDragonPhase.HOVERING) landings++;
                SmokeTest.require(caught < 40, "it hangs caught in blocks in " + phase.getPhase() + " at " + d.blockPosition().toShortString() + ", " + t + " ticks in: " + score);
                Attack a = d.attacks().playing();
                String is = d.attacks().roaring() ? "ROAR" : d.attacks().beat() != DragonAttacks.Beat.NONE ? d.attacks().beat().name().toLowerCase(java.util.Locale.ROOT) : a != null ? a.name() : d.isWindingUp() ? "windup" : down ? "perch" : phase.getPhase() == EnderDragonPhase.LANDING_APPROACH ? "landing" : "-";
                if (is.equals(now)) continue;
                score.add(now + " " + (t - since));
                if (!now.equals("-") && !now.equals("perch") && !now.equals("landing")) slowest = Math.max(slowest, t - since);
                if (is.equals("ROAR")) {
                    roars++;
                    awaiting = true;
                    string = 0;
                } else if (a != null) {
                    if (awaiting) opened = a;
                    awaiting = false;
                    attacks++;
                    seen.add(a);
                    string = string == 0 || now.equals("-") && t - since > DragonAttackConfig.LINK.i() + 25 ? 1 : string + 1;
                    longest = Math.max(longest, string);
                }
                if (d.attacks().beat() != DragonAttacks.Beat.NONE) string = 0; // nobody hits it here, so it is sizing someone up at the end of a rest, or roars at a new phase
                if (is.equals("perch") || is.equals("landing")) string = 0; // on the ground it rests, and may be up a tick before it attacks
                if (now.equals("-")) quiet += t - since;
                now = is;
                since = t;
            }
            score.add(now + " " + (7200 - since));
            EndOverhaul.LOGGER.info("SMOKE fight {} at {}: hurt by {}, {} attacks, {} kinds, {} roars, {} quiet ticks of 7200, longest string {}, struck {}, slipped through blocks {}: {}",
                    onStair ? "on the stair" : "at the nest", p.blockPosition().toShortString(), hits, attacks, seen.size(), roars, quiet,
                    longest, !d.attacks().struckForTests().isEmpty(), slips, score);
            // slipping free is its way out of a corner it cannot climb from: now and then, never a habit
            SmokeTest.require(slips.size() <= 1, "it was wedged and slipped through the land: " + slips);
            int turns = crystals.isEmpty() ? 1 : 2; // a nest with no crystals begins in the Hunt
            SmokeTest.require(roars == turns, "it roared " + roars + " times over " + (turns + 1) + " phases" + ", crystals left " + d.crystalsAlive() + ", phase " + d.fightPhase());
            SmokeTest.require(landings > 0, "it never came down in " + (7200 - 4600) + " ticks of phase 3");
            SmokeTest.require(opened == Attack.STARFALL_DIVE, "phase 3 opened with " + opened);
            SmokeTest.require(attacks >= 20 && seen.size() >= 7, attacks + " attacks of " + seen + " in six minutes");
            SmokeTest.require(hits.size() >= 3, "a player " + (onStair ? "on the stair" : "at the nest") + " is hurt only by " + hits);
            // the longest is a flight of its own, or a dive with its time on the ground after it and its spring up again
            SmokeTest.require(slowest <= DragonAttackConfig.FLIGHT.i() + 90 + DragonAttackConfig.DIVE_RECOVER.i(), "something went on for " + slowest + " ticks: " + score);
            SmokeTest.require(longest <= DragonAttackConfig.STRING[2].i(), "a string of " + longest);
        } finally {
            clock.setGameTime(was);
            for (CompoundTag tag : crystals) EntityType.create(tag, end).ifPresent(end::addFreshEntity);
            server.getPlayerList().remove(p);
            if (!d.isRemoved()) d.discard();
        }
    }
}
