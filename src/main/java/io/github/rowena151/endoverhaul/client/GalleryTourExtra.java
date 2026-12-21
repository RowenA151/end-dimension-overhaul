package io.github.rowena151.endoverhaul.client;

import com.mojang.authlib.GameProfile;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Attack;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * Gallery tour, section "extra" (Dec 21 gallery follow-up): what the first gallery pass missed. Prefixes:
 * {@code gal-extra-mob} (small creatures one at a time on a lit stage), {@code gal-extra-spy} (the Amethyst Spyglass),
 * {@code gal-extra-atk} (dragon attacks frozen mid-telegraph with {@code tick freeze}: the drawn chain, Abyss Barrage,
 * Spiral Breath, Storm Call, Downdraft) and {@code gal-extra-city} (an End City and the mod's vaults and altar in it;
 * run last, nothing here marks domains). The attacks target a fake player standing on the arena floor, so the camera
 * is free to stand anywhere.
 */
final class GalleryTourExtra {
    private GalleryTourExtra() {}

    private static final String OW = "execute in minecraft:overworld run ";
    private static final String END = "execute in minecraft:the_end run ";

    private static MinecraftServer server;
    private static ClusterLattice l;
    private static int e;
    private static Cluster c;
    /** Server ticks until the tick rate freezes (counted by a server tick listener), or -1. */
    private static volatile int freezeIn = -1;
    /** Server ticks until the tour's own drawn chain flies from the dragon's head at the stand-in (the attack's own chain
     *  aims at the fake target, which no level can look up by UUID, so it is drawn back at once), or -1. */
    private static volatile int chainIn = -1;
    private static boolean listening;

    static void stops(MinecraftServer srv, VisualPassTour.Sink sink) {
        server = srv;
        l = EndLattice.get(srv);
        e = l.settings().endScale();
        c = l.cluster(0, 0);
        if (!listening) {
            listening = true;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post ev) -> {
                if (chainIn > 0 && --chainIn == 0) fireChain();
                if (freezeIn > 0 && --freezeIn == 0) {
                    ev.getServer().tickRateManager().setFrozen(true);
                    freezeIn = -1;
                }
            });
        }
        mobs(sink);
        spyglass(sink);
        attacks(sink);
        cities(sink);
    }

    // ---------------------------------------------------------------- helpers

    private static ServerLevel end() {
        return server.getLevel(Level.END);
    }

    private static ServerPlayer player() {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static void gui(boolean shown) {
        Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().options.hideGui = !shown;
            Minecraft.getInstance().gui.getChat().clearMessages(false);
            Minecraft.getInstance().getToasts().clear();
        });
    }

    private static void camera(CameraType t) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(t));
    }

    private static void look(ServerLevel lv, double x, double y, double z, double tx, double ty, double tz) {
        double lx = tx - x, ly = ty - y, lz = tz - z;
        float yaw = (float) (Math.toDegrees(Math.atan2(lz, lx)) - 90);
        float pitch = (float) -Math.toDegrees(Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)));
        // (x, y, z) is where the eye goes: the player stands its eye height lower
        player().teleportTo(lv, x, y - player().getEyeHeight(), z, yaw, pitch);
    }

    private static void look(ServerLevel lv, Vec3 from, Vec3 to) {
        look(lv, from.x, from.y, from.z, to.x, to.y, to.z);
    }

    private static int ground(ServerLevel lv, int x, int z) {
        lv.getChunk(x >> 4, z >> 4);
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(lv, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static Entity tagged(ServerLevel lv, String tag) {
        for (Entity x : lv.getAllEntities()) if (x.isAlive() && x.getTags().contains(tag)) return x;
        return null;
    }

    // ---------------------------------------------------------------- small creatures, one at a time

    private static final int SX = 6000, SY = 230, SZ = 6400;

    /** {id, extra NBT, yaw, camera distance, look-at height over the mob's feet}. */
    private static final Object[][] MOBS = {
            {"puffwisp", ",NoGravity:1b", 200f, 3.4, 0.6},
            {"void_mote", ",NoGravity:1b", 200f, 1.9, 0.3},
            {"void_drifter", ",Large:1b", 215f, 6.0, 0.6},
            {"vaulter", "", 235f, 4.6, 0.5},
            {"chorus_crawler", "", 210f, 1.5, 0.15},
            {"chorus_moth", ",NoGravity:1b", 200f, 2.2, 0.3},
            {"shardmole", "", 215f, 2.6, 0.4},
            {"shellless_shulker", "", 210f, 2.6, 0.45}};

    private static void mobs(VisualPassTour.Sink sink) {
        sink.add("gal-extra-mob-go", List.of("gamerule sendCommandFeedback false", "gamemode spectator @s", "time set noon", "weather clear",
                "effect clear @s", OW + "tp @s " + SX + " " + (SY + 4) + " " + (SZ - 8) + " 0 20"), 200, () -> gui(false));
        for (Object[] m : MOBS) {
            String id = (String) m[0];
            boolean drifter = id.equals("void_drifter");
            boolean floats = ((String) m[1]).contains("NoGravity");
            double y = drifter ? SY - 0.35 : SY + 1 + (floats ? 0.8 : 0);
            List<String> b = new ArrayList<>(List.of(OW + "kill @e[tag=galx]",
                    OW + "fill " + (SX - 6) + " " + SY + " " + (SZ - 10) + " " + (SX + 6) + " " + SY + " " + (SZ + 6) + " minecraft:end_stone_bricks",
                    OW + "fill " + (SX - 6) + " " + (SY + 1) + " " + (SZ - 10) + " " + (SX + 6) + " " + (SY + 10) + " " + (SZ + 6) + " minecraft:air"));
            if (drifter) b.add(OW + "fill " + (SX - 5) + " " + SY + " " + (SZ - 5) + " " + (SX + 5) + " " + SY + " " + (SZ + 5) + " endoverhaul:void_tears");
            b.add(OW + "summon endoverhaul:" + id + " " + (SX + 0.5) + " " + y + " " + (SZ + 0.5)
                    + " {PersistenceRequired:1b,NoAI:1b,Silent:1b,Invulnerable:1b,Rotation:[" + m[2] + "f,0f]" + m[1] + ",Tags:[\"galx\"]}");
            sink.add("gal-extra-mob-" + id + "-set", b, 40, () -> {
                for (Entity q : server.overworld().getAllEntities()) if (q.getTags().contains("galx")) q.discard();
            });
            sink.add("gal-extra-mob-" + id, List.of(), 30, () -> mobView(m, 0));
            sink.add("gal-extra-mob-" + id + "-b", List.of(), 20, () -> mobView(m, 1));
        }
        sink.add("gal-extra-mob-done", List.of(OW + "kill @e[tag=galx]"), 5, null);
        // The Lith only exists on a lane: find one over the open sea halfway to the next cluster, freeze it and frame it.
        Cluster c2 = l.cluster(1, 0);
        int mx = (c.centerX() + c2.centerX()) / 2 * e, mz = (c.centerZ() + c2.centerZ()) / 2 * e;
        String lith = "@e[type=endoverhaul:lith,limit=1,sort=nearest]";
        sink.add("gal-extra-mob-lith-go", List.of("effect give @s minecraft:night_vision infinite 0 true", END + "tp @s " + (mx + 0.5) + " 90 " + (mz + 0.5)), 200, null);
        sink.add("gal-extra-mob-lith-find", List.of("execute in minecraft:the_end positioned " + mx + " 64 " + mz + " run endoverhaul lith find",
                "execute in minecraft:the_end at " + lith + " run tp @s ~9 ~4 ~9 facing entity " + lith), 80, null);
        for (int k = 0; k < 2; k++) {
            int view = k;
            sink.add("gal-extra-mob-lith" + (k == 0 ? "" : "-b"), List.of("tick freeze"), 30, () -> {
                var lv = end();
                Entity x = null;
                double best = Double.MAX_VALUE;
                for (Entity q : lv.getAllEntities())
                    if (q instanceof io.github.rowena151.endoverhaul.lith.Lith && q.distanceToSqr(player()) < best) {
                        best = q.distanceToSqr(player());
                        x = q;
                    }
                if (x == null) return;
                double s = Math.max(x.getBbWidth(), x.getBbHeight());
                Vec3 t = x.position().add(0, x.getBbHeight() * 0.5, 0);
                double ang = Math.toRadians(view == 0 ? 30 : 200), dist = s * 1.1 + 2.0;
                look(lv, t.add(Math.sin(ang) * dist, view == 0 ? s * 0.6 + 1.5 : -s * 0.2, -Math.cos(ang) * dist), t);
            });
        }
        sink.add("gal-extra-mob-lith-done", List.of("tick unfreeze"), 5, null);
    }

    /** Frames the staged mob: 3/4 front, mob filling about half the frame; view 1 is lower and closer. */
    private static void mobView(Object[] m, int view) {
        var lv = server.overworld();
        Entity x = tagged(lv, "galx");
        if (x == null) {
            EndOverhaul.LOGGER.warn("TOUR gal-extra no mob {}", m[0]);
            return;
        }
        float yaw = (Float) m[2];
        x.setYRot(yaw);
        x.setYHeadRot(yaw);
        if (x instanceof net.minecraft.world.entity.LivingEntity le) {
            le.setYBodyRot(yaw);
            le.yBodyRotO = yaw;
        }
        double dist = (Double) m[3] * (view == 1 ? 0.8 : 1.0);
        Vec3 t = new Vec3(x.getX(), x.getY() + (Double) m[4], x.getZ());
        double ang = Math.toRadians(view == 1 ? -35 : 25);
        double up = view == 1 ? dist * 0.15 : dist * 0.4;
        Vec3 cam = t.add(Math.sin(ang) * dist, up, -Math.cos(ang) * dist);
        look(lv, cam, t);
    }

    // ---------------------------------------------------------------- the Amethyst Spyglass

    private static final int PX = 6100, PY = 230, PZ = 6400;

    private static void spyglass(VisualPassTour.Sink sink) {
        List<String> b = new ArrayList<>(List.of("gamemode spectator @s", "time set noon", "weather clear", "effect clear @s", OW + "kill @e[tag=galxs]",
                OW + "fill " + (PX - 6) + " " + (PY - 1) + " " + (PZ - 10) + " " + (PX + 6) + " " + (PY - 1) + " " + (PZ + 1) + " minecraft:end_stone_bricks",
                OW + "fill " + (PX - 6) + " " + PY + " " + (PZ - 10) + " " + (PX + 6) + " " + (PY + 7) + " " + PZ + " minecraft:air",
                OW + "fill " + (PX - 4) + " " + PY + " " + (PZ + 1) + " " + (PX + 4) + " " + (PY + 5) + " " + (PZ + 1) + " minecraft:white_concrete",
                OW + "summon minecraft:item_display " + (PX + 0.5) + " " + (PY + 2.6) + " " + (PZ + 0.3) + " {Tags:[\"galxs\"],item_display:\"fixed\","
                        + "item:{id:\"endoverhaul:amethyst_spyglass\",count:1},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
                        + "translation:[0f,0f,0f],scale:[2.6f,2.6f,2.6f]}}",
                OW + "summon minecraft:item_frame " + (PX - 2.5) + " " + (PY + 1) + " " + PZ + " {Facing:2b,Fixed:1b,Tags:[\"galxs\"],Item:{id:\"minecraft:spyglass\",count:1}}",
                OW + "summon minecraft:item_frame " + (PX + 3.5) + " " + (PY + 1) + " " + PZ + " {Facing:2b,Fixed:1b,Tags:[\"galxs\"],Item:{id:\"endoverhaul:amethyst_spyglass\",count:1}}",
                OW + "tp @s " + (PX + 0.5) + " " + (PY + 2.6) + " " + (PZ - 4.2) + " 0 0"));
        sink.add("gal-extra-spy-go", List.of(OW + "tp @s " + (PX + 0.5) + " " + (PY + 2.6) + " " + (PZ - 4.2) + " 0 0"), 120, () -> gui(false));
        sink.add("gal-extra-spy-build", b, 40, null);
        sink.add("gal-extra-spy-display", List.of(OW + "tp @s " + (PX + 0.5) + " " + (PY + 2.4) + " " + (PZ - 3.4) + " 0 0"), 30, null);
        sink.add("gal-extra-spy-frames", List.of(OW + "tp @s " + (PX + 0.5) + " " + (PY + 2.0) + " " + (PZ - 5.6) + " 0 6"), 30, null);
        // Held, seen from the front in third person (HUD hidden): the player stands facing the camera.
        sink.add("gal-extra-spy-held", List.of("gamemode creative @s", "clear @s", "item replace entity @s weapon.mainhand with endoverhaul:amethyst_spyglass",
                OW + "tp @s " + (PX + 0.5) + " " + PY + " " + (PZ - 5.5) + " 160 10"), 40, () -> camera(CameraType.THIRD_PERSON_FRONT));
        sink.add("gal-extra-spy-held-2", List.of(OW + "tp @s " + (PX + 0.5) + " " + PY + " " + (PZ - 5.5) + " 200 -5"), 25, null);
        sink.add("gal-extra-spy-done", List.of("clear @s", "gamemode spectator @s", OW + "kill @e[tag=galxs]"), 5, () -> camera(CameraType.FIRST_PERSON));
    }

    // ---------------------------------------------------------------- dragon attacks, frozen

    private static ServerPlayer fake;

    private static ServerPlayer target(ServerLevel lv, Vec3 at) {
        fake = FakePlayerFactory.get(lv, new GameProfile(UUID.fromString("6a1e7c2e-0000-4000-8000-000000000a11"), "gal_target"));
        fake.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        fake.setHealth(fake.getMaxHealth());
        fake.moveTo(at.x, at.y, at.z, 0, 0);
        return fake;
    }

    private static ClusterDragon dragonOf() {
        var ds = new ArrayList<ClusterDragon>();
        end().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(ClusterDragon.class), d -> true, ds);
        return ds.isEmpty() ? null : ds.get(0);
    }

    private static int[] perch() {
        return DragonArena.perch(c, e, io.github.rowena151.endoverhaul.config.EndOverhaulConfig.perchOffset());
    }

    /** The victim's spot: the middle of a clean end stone stage out in the void west of the arena. */
    private static Vec3 spot() {
        int[] p = perch();
        return new Vec3(p[0] - 140 + 0.5, STAGE_Y + 1, p[1] + 0.5);
    }

    private static final int STAGE_Y = 110, STAGE_R = 22;

    private static void buildStage() {
        var lv = end();
        int[] p = perch();
        int cx = p[0] - 140, cz = p[1];
        for (int x = -STAGE_R; x <= STAGE_R; x++)
            for (int z = -STAGE_R; z <= STAGE_R; z++) {
                lv.setBlock(new BlockPos(cx + x, STAGE_Y, cz + z), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState(), 2);
                for (int y = 1; y <= 40; y++) {
                    BlockPos q = new BlockPos(cx + x, STAGE_Y + y, cz + z);
                    if (!lv.getBlockState(q).isAir()) lv.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
            }
    }

    private static void fireChain() {
        var d = dragonOf();
        var lv = end();
        Entity stand = tagged(lv, "galxa");
        if (d == null || stand == null) return;
        io.github.rowena151.endoverhaul.chain.ChainShot.fire(lv, io.github.rowena151.endoverhaul.chain.ChainShot.Kind.DRAGON, d.head.position(), stand,
                1.4, 0F, 0, null);
        EndOverhaul.LOGGER.info("TOUR gal-extra chain fired from {}", d.head.position());
    }

    /**
     * {attack, dragon start offset from the spot, frames: {freeze tick, camera offset xyz, look-at offset xyz}...}.
     * Spiral Breath works round the fight origin, not the spot: its offsets are from the origin.
     */
    private static final Object[][] ATTACKS = {
            {Attack.GROUNDING_CHAIN, new double[] {0, 14, 22}, new double[][] {{31, -10, 9, 10, 0, 8.5, 10}, {34, -10, 9, 10, 0, 8.5, 10}, {34, -7, 7, 5, 0, 7, 6}}},
            {Attack.ABYSS_BARRAGE, new double[] {0, 24, 6}, new double[][] {{40, -9, 8, -9, 0, 0, 0}, {46, -9, 8, -9, 0, 0, 0}, {44, -18, 18, -18, 0, 8, 0}}},
            {Attack.SPIRAL_BREATH, new double[] {0, 12, 8}, new double[][] {{30, -6, 30, -6, 0, 0, 0}, {60, -6, 30, -6, 0, 0, 0}, {60, -18, 22, -18, 0, 6, 0}}},
            {Attack.STORM_CALL, new double[] {0, 8, 10}, new double[][] {{28, -7, 6, -7, 0, 0, 0}, {41, -16, 10, -14, 0, 6, 3}, {42, -10, 5, -12, 0, 5, 2}}},
            {Attack.DOWNDRAFT, new double[] {0, 10, 4}, new double[][] {{16, -13, 6, -11, 0, 3, 0}, {21, -13, 6, -11, 0, 3, 0}, {22, -18, 4, -6, 0, 5, 0}}}};

    private static void attacks(VisualPassTour.Sink sink) {
        int[] perch = perch();
        String wake = END + "endoverhaul dragon " + c.cell().i() + " " + c.cell().j() + " spawn";
        sink.add("gal-extra-atk-wake", List.of("tick unfreeze", "endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " active", "clear @s",
                "gamemode spectator @s", "time set noon", "effect give @s minecraft:night_vision infinite 0 true",
                END + "tp @s " + (perch[0] - 45.5) + " 120 " + (perch[1] - 45.5) + " -45 30", wake), 300, () -> gui(false));
        sink.add("gal-extra-atk-spawn", List.of(wake, END + "kill @e[type=minecraft:enderman,distance=..300]", END + "tp @s " + (perch[0] - 140) + " " + (STAGE_Y + 20) + " " + (perch[1] - 30) + " 0 30"), 100, () -> {
            buildStage();
        });
        for (Object[] a : ATTACKS) {
            Attack atk = (Attack) a[0];
            String n = "gal-extra-atk-" + atk.name().toLowerCase().replace('_', '-');
            double[][] frames = (double[][]) a[2];
            for (int k = 0; k < frames.length; k++) {
                double[] fr = frames[k];
                int f = (int) fr[0];
                sink.add(n + "-" + k + "-go", List.of("tick unfreeze", END + "kill @e[type=minecraft:enderman,distance=..300]",
                        END + "kill @e[type=minecraft:enderman,distance=..300]"), 40, () -> setUp(atk, a, fr));
                sink.add(n + "-" + k + "-run", List.of(), f + 6, () -> {
                    var d = dragonOf();
                    if (d == null) {
                        EndOverhaul.LOGGER.warn("TOUR gal-extra no dragon");
                        return;
                    }
                    freezeIn = f;
                    if (atk == Attack.GROUNDING_CHAIN) chainIn = 20;
                    boolean ok = d.attacks().startForTests(end(), atk, fake);
                    EndOverhaul.LOGGER.info("TOUR gal-extra attack {} started {} freeze in {}", atk, ok, f);
                });
                sink.add(n + "-" + k, List.of(), 12, () -> {
                    Vec3 o = origin(atk);
                    var d = dragonOf();
                    EndOverhaul.LOGGER.info("TOUR gal-extra frame {} {} dragon at {} origin {}", atk, f, d == null ? null : d.position(), o);
                });
            }
        }
        sink.add("gal-extra-atk-end", List.of("tick unfreeze", END + "kill @e[type=minecraft:armor_stand,tag=galxa]"), 5, () -> {
            var d = dragonOf();
            if (d != null && home != null) d.setFightOrigin(home);
        });
    }

    private static Vec3 origin(Attack atk) {
        if (atk != Attack.SPIRAL_BREATH) return spot();
        var d = dragonOf();
        BlockPos o = d != null ? d.getFightOrigin() : new BlockPos(perch()[0], 64, perch()[1]);
        return new Vec3(o.getX() + 0.5, ground(end(), o.getX(), o.getZ()), o.getZ() + 0.5);
    }

    private static BlockPos home;

    private static void setUp(Attack atk, Object[] a, double[] fr) {
        var d = dragonOf();
        if (d == null) return;
        var lv = end();
        Vec3 s = spot(), o = origin(atk);
        double[] dOff = (double[]) a[1];
        // the grounding chain is for fliers: its target hangs a few blocks over the floor, on a little pillar
        Vec3 victim = atk == Attack.GROUNDING_CHAIN ? s.add(0, 4, 0) : s;
        for (Entity q : lv.getAllEntities()) if (q.getTags().contains("galxa")) q.discard();
        if (atk == Attack.SPIRAL_BREATH) {
            if (home == null) home = d.getFightOrigin();
            d.setFightOrigin(BlockPos.containing(s.x, s.y - 1, s.z));
            o = origin(atk);
        }
        target(lv, victim);
        // a visible stand-in where the fake target stands
        var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(lv);
        if (stand != null) {
            stand.moveTo(victim.x, victim.y, victim.z, 90, 0);
            stand.addTag("galxa");
            stand.setNoGravity(true);
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
            lv.addFreshEntity(stand);
        }
        d.setNoAi(false);
        d.moveTo(o.x + dOff[0], o.y + dOff[1], o.z + dOff[2], 180, 0);
        d.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        look(lv, o.add(fr[1], fr[2], fr[3]), o.add(fr[4], fr[5], fr[6]));
    }

    // ---------------------------------------------------------------- an End City (last: generates far chunks)

    private static BoundingBox cityBox;
    private static BlockPos topVault, guarded, altar;

    private static void cities(VisualPassTour.Sink sink) {
        sink.add("gal-extra-city-find", List.of("tick unfreeze", "gamemode spectator @s", "time set noon",
                "effect give @s minecraft:night_vision infinite 0 true"), 20, () -> {
            var the = end();
            var city = the.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                    .getHolderOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.END_CITY);
            var found = the.getChunkSource().getGenerator().findNearestMapStructure(the, net.minecraft.core.HolderSet.direct(city),
                    new BlockPos(c.centerX() * e, 64, c.centerZ() * e), 100, false);
            if (found == null) {
                EndOverhaul.LOGGER.warn("TOUR gal-extra no city");
                return;
            }
            var start = the.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(found.getFirst()), city.value(),
                    the.getChunk(found.getFirst().getX() >> 4, found.getFirst().getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS));
            if (start == null || !start.isValid()) return;
            cityBox = start.getBoundingBox();
            BlockPos mid = cityBox.getCenter();
            int r = Math.max(cityBox.getXSpan(), cityBox.getZSpan());
            EndOverhaul.LOGGER.info("TOUR gal-extra city at {} box {}", found.getFirst(), cityBox);
            look(the, mid.getX() - r * 0.6, cityBox.maxY() + 6, mid.getZ() - r * 0.6, mid.getX(), cityBox.minY() + cityBox.getYSpan() * 0.4, mid.getZ());
        });
        sink.add("gal-extra-city-load", List.of(), 700, null);
        sink.add("gal-extra-city-wide", List.of(), 40, () -> {
            if (cityBox == null) return;
            BlockPos mid = cityBox.getCenter();
            int r = Math.max(cityBox.getXSpan(), cityBox.getZSpan());
            look(end(), mid.getX() - r * 0.75, cityBox.minY() + cityBox.getYSpan() * 0.7, mid.getZ() - r * 0.55,
                    mid.getX(), cityBox.minY() + cityBox.getYSpan() * 0.42, mid.getZ());
        });
        sink.add("gal-extra-city-wide-2", List.of(), 200, () -> {
            if (cityBox == null) return;
            BlockPos mid = cityBox.getCenter();
            int r = Math.max(cityBox.getXSpan(), cityBox.getZSpan());
            look(end(), mid.getX() + r * 0.7, cityBox.minY() + cityBox.getYSpan() * 0.35, mid.getZ() + r * 0.6,
                    mid.getX(), cityBox.minY() + cityBox.getYSpan() * 0.45, mid.getZ());
        });
        sink.add("gal-extra-city-scan", List.of(), 10, () -> {
            if (cityBox == null) return;
            var the = end();
            for (BlockPos p : BlockPos.betweenClosed(cityBox.minX(), cityBox.minY(), cityBox.minZ(), cityBox.maxX(), cityBox.maxY(), cityBox.maxZ())) {
                var b = the.getBlockState(p).getBlock();
                if (topVault == null && b instanceof io.github.rowena151.endoverhaul.block.TopVaultBlock) topVault = p.immutable();
                else if (guarded == null && b instanceof io.github.rowena151.endoverhaul.block.GuardedVaultBlock) guarded = p.immutable();
                else if (altar == null && b instanceof io.github.rowena151.endoverhaul.block.VoidAltarBlock) altar = p.immutable();
                else if (guarded == null && b instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlock) guarded = p.immutable();
            }
            EndOverhaul.LOGGER.info("TOUR gal-extra city top vault {} vault {} altar {}", topVault, guarded, altar);
        });
        sink.add("gal-extra-city-topvault", List.of(), 60, () -> closeLook(topVault, 4.2, 1.4));
        sink.add("gal-extra-city-vault", List.of(), 60, () -> closeLook(guarded, 3.4, 1.3));
        sink.add("gal-extra-city-altar", List.of(), 60, () -> closeLook(altar, 3.4, 1.5));
    }

    /** Stands the camera in front of the block at {@code p} (its facing if it has one, else the side with most room). */
    private static void closeLook(BlockPos p, double dist, double up) {
        if (p == null) return;
        var lv = end();
        var st = lv.getBlockState(p);
        Direction best = null;
        if (st.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) best = st.getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (best == null || !roomy(lv, p, best, 3)) {
            int bestRoom = -1;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int room = 0;
                while (room < 5 && roomy(lv, p, dir, room + 1)) room++;
                if (room > bestRoom) {
                    bestRoom = room;
                    best = dir;
                }
            }
            dist = Math.min(dist, Math.max(1.6, bestRoom - 0.4));
        }
        Vec3 t = Vec3.atCenterOf(p);
        Direction side = best.getClockWise();
        Vec3 cam = t.add(best.getStepX() * dist + side.getStepX() * 1.2, up, best.getStepZ() * dist + side.getStepZ() * 1.2);
        look(lv, cam, t.add(0, 0.2, 0));
    }

    private static boolean roomy(ServerLevel lv, BlockPos p, Direction dir, int n) {
        BlockPos q = p.relative(dir, n);
        return !lv.getBlockState(q).isSolid() && !lv.getBlockState(q.above()).isSolid();
    }
}
