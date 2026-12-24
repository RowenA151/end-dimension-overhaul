package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.command.LocateStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import io.github.rowena151.endoverhaul.command.LocateBiomes;
import io.github.rowena151.endoverhaul.command.LocateJobs;
import java.util.List;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * {@code /endoverhaul locate}: structures offered per dimension, the teleport button landing on ground (or in room to
 * stand underground), and the biome, point-of-interest, block, mob and domain searches finding what is there.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class LocateGameTests {
    private LocateGameTests() {}

    private static boolean has(ServerLevel level, String id) {
        ResourceLocation rl = ResourceLocation.parse(id);
        return LocateStructures.structuresIn(level).stream().anyMatch(h -> h.key().location().equals(rl));
    }

    /** The End offers End structures only; the Overworld never offers them. */
    @GameTest(template = "empty")
    public static void locateOffersOnlyThatDimensionsStructures(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ServerLevel overworld = h.getLevel().getServer().overworld();
        h.assertTrue(end != null, "no End");
        for (String id : new String[] {"endoverhaul:eyrie_spire", "endoverhaul:first_well", "endoverhaul:keeper_dungeon", "minecraft:end_city"})
            h.assertTrue(has(end, id), "the End does not offer " + id);
        for (String id : new String[] {"endoverhaul:xp_altar", "endoverhaul:threshold_stronghold", "minecraft:stronghold", "minecraft:village_plains", "minecraft:fortress"})
            h.assertFalse(has(end, id), "the End offers " + id);
        for (String id : new String[] {"endoverhaul:eyrie_spire", "endoverhaul:first_well", "endoverhaul:keeper_dungeon", "minecraft:end_city", "minecraft:fortress", "endoverhaul:xp_altar"})
            h.assertFalse(has(overworld, id), "the Overworld offers " + id);
        h.succeed();
    }

    /** The command refuses an End structure in the Overworld; the teleport button puts the player on solid ground. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void locateTeleportLandsOnGround(GameTestHelper h) throws Exception {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            var src = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            var dispatcher = level.getServer().getCommands().getDispatcher();
            boolean refused = false;
            try {
                dispatcher.execute("endoverhaul locate overworld endoverhaul:eyrie_spire", src);
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                refused = true;
            }
            h.assertTrue(refused, "an End structure was accepted for the Overworld");
            BlockPos far = h.absolutePos(BlockPos.ZERO).offset(3000, 0, 3000);
            dispatcher.execute("endoverhaul locate goto overworld " + far.getX() + " " + far.getZ(), src);
            BlockPos at = p.blockPosition();
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            h.assertTrue(p.level() == level && Math.abs(at.getX() - far.getX()) <= LocateStructures.GROUND_RADIUS
                    && Math.abs(at.getZ() - far.getZ()) <= LocateStructures.GROUND_RADIUS, "teleported to " + at + ", not near " + far);
            h.assertTrue(at.getY() == ground && !level.getBlockState(at.below()).isAir(), "not standing on the ground at " + at + " (ground " + ground + ")");
            h.succeed();
        } finally {
            level.getServer().getPlayerList().remove(p);
        }
    }

    /** A command source that keeps what it is told, so a test can read a search's answer. */
    private static final class Capture implements CommandSource {
        final StringBuilder out = new StringBuilder();

        @Override
        public void sendSystemMessage(Component c) {
            out.append(c.getString()).append('\n');
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }

    /** Runs a locate command from {@code at} in {@code level} and every search to its end; what it said. */
    private static String run(ServerLevel level, BlockPos at, String name, String command) throws Exception {
        Capture cap = new Capture();
        CommandSourceStack src = new CommandSourceStack(cap, Vec3.atBottomCenterOf(at), Vec2.ZERO, level, 4, name, Component.literal(name),
                level.getServer(), null);
        level.getServer().getCommands().getDispatcher().execute(command, src);
        LocateJobs.drain(level.getServer());
        return cap.out.toString();
    }

    /** Biome search: the worker scan finds the flat world's plains here and the End's wastes, caves sampled too. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void locateBiomeFindsBiomes(GameTestHelper h) throws Exception {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO);
        var plains = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        var scan = new LocateBiomes.Scan(level, List.of(plains), o, 512, 32, 32);
        scan.run();
        h.assertTrue(!scan.hits().isEmpty() && scan.hits().get(0).distance() < 1, "plains not found at the origin: " + scan.hits());
        String said = run(level, o, "locate-biome-test", "endoverhaul locate biome overworld minecraft:plains");
        h.assertTrue(said.contains("Plains"), "biome search said: " + said);
        ServerLevel end = level.getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        // The game-test world's End is whatever its preset made; ask for every biome it can hold.
        String endSaid = run(end, new BlockPos(1000, 60, 1000), "locate-biome-end-test", "endoverhaul locate biome end");
        h.assertTrue(endSaid.contains("Nearest biomes in the End"), "End biome search said: " + endSaid);
        h.succeed();
    }

    /** POI search reads stored points of interest: a placed lodestone is listed with its coordinates. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void locatePoiFindsALodestone(GameTestHelper h) throws Exception {
        h.setBlock(new BlockPos(1, 1, 1), Blocks.LODESTONE);
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        String said = run(h.getLevel(), at.offset(5, 0, 5), "locate-poi-test", "endoverhaul locate poi overworld minecraft:lodestone");
        h.assertTrue(said.contains("Lodestone") && said.contains("x " + at.getX() + " y " + at.getY() + " z " + at.getZ()), "POI search said: " + said);
        String all = run(h.getLevel(), at.offset(5, 0, 5), "locate-poi-all-test", "endoverhaul locate poi overworld");
        h.assertTrue(all.contains("Lodestone"), "POI overview said: " + all);
        h.succeed();
    }

    /** Block search: blocks in loaded chunks, nearest first, a tag accepted too. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void locateBlockFindsPlacedBlocks(GameTestHelper h) throws Exception {
        h.setBlock(new BlockPos(0, 1, 0), Blocks.GILDED_BLACKSTONE);
        h.setBlock(new BlockPos(2, 2, 2), Blocks.GILDED_BLACKSTONE);
        BlockPos near = h.absolutePos(new BlockPos(2, 2, 2));
        String said = run(h.getLevel(), near.offset(1, 0, 0), "locate-block-test", "endoverhaul locate block minecraft:gilded_blackstone near 2");
        int first = said.indexOf("x " + near.getX() + " y " + near.getY() + " z " + near.getZ());
        h.assertTrue(first > 0 && said.indexOf("Gilded Blackstone", first + 1) > 0, "block search said: " + said);
        String tag = run(h.getLevel(), near, "locate-block-tag-test", "endoverhaul locate block #minecraft:wool");
        h.assertTrue(tag.contains("Wool") || tag.startsWith("None found"), "a tag search said: " + tag);
        h.succeed();
    }

    /** Mob search: a loaded mob of the asked type, and the every-kind list. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void locateEntityFindsAMob(GameTestHelper h) throws Exception {
        var cow = h.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        cow.setNoAi(true);
        cow.setPersistenceRequired();
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        String said = run(h.getLevel(), at, "locate-entity-test", "endoverhaul locate entity minecraft:cow");
        h.assertTrue(said.contains("Cow"), "mob search said: " + said);
        String all = run(h.getLevel(), at, "locate-entity-all-test", "endoverhaul locate entity near");
        h.assertTrue(all.contains("Cow"), "mob overview said: " + all);
        cow.discard();
        h.succeed();
    }

    /** Structure searches run as jobs (one, a tag, every one) and the dragon-domain list answers from the lattice. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void locateStructureAndDomainSearchesAnswer(GameTestHelper h) throws Exception {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        BlockPos o = new BlockPos(2000, 64, -2000);
        String one = run(end, o, "locate-structure-test", "endoverhaul locate structure end endoverhaul:first_well near 2");
        h.assertTrue(one.contains("First Well") || one.startsWith("None found"), "structure search said: " + one);
        String all = run(end, o, "locate-structure-all-test", "endoverhaul locate structure end near");
        h.assertTrue(all.contains("Nearest structures in the End") || all.contains("Not found within"), "overview said: " + all);
        String old = run(end, o, "locate-structure-old-test", "endoverhaul locate end endoverhaul:eyrie_spire 5000");
        h.assertTrue(!old.isEmpty(), "the older form said nothing");
        String dom = run(end, o, "locate-domain-test", "endoverhaul locate domain far 3");
        h.assertTrue(dom.contains("Eyrie"), "domain search said: " + dom);
        h.succeed();
    }

    /** A biome find puts you on level ground in that biome, whatever height you ask from; vanilla's /locate suggests the same command. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void locateGotoBiomeLandsOnItsGround(GameTestHelper h) throws Exception {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            var src = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            BlockPos far = h.absolutePos(BlockPos.ZERO).offset(-3000, 0, 3000);
            p.teleportTo(level, far.getX(), level.getMaxBuildHeight() - 4, far.getZ(), 0, 0);
            level.getServer().getCommands().getDispatcher().execute("endoverhaul locate goto overworld biome minecraft:plains " + far.getX() + " " + far.getZ(), src);
            LocateJobs.drain(level.getServer());
            BlockPos at = p.blockPosition();
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            h.assertTrue(at.getY() == ground && !level.getBlockState(at.below()).isAir() && at.closerThan(far.atY(at.getY()), 64), "landed at " + at + ", ground " + ground);
        } finally {
            level.getServer().getPlayerList().remove(p);
        }
        List<String> clicks = new java.util.ArrayList<>();
        CommandSource listen = new CommandSource() {
            @Override
            public void sendSystemMessage(Component c) {
                if (c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t)
                    for (Object a : t.getArgs()) if (a instanceof Component x && x.getStyle().getClickEvent() != null) clicks.add(x.getStyle().getClickEvent().getValue());
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        var asked = new CommandSourceStack(listen, Vec3.atBottomCenterOf(h.absolutePos(BlockPos.ZERO)), Vec2.ZERO, level, 4, "landing-test", Component.literal("landing-test"),
                level.getServer(), null);
        level.getServer().getCommands().getDispatcher().execute("locate biome minecraft:plains", asked);
        h.assertTrue(clicks.size() == 1 && clicks.get(0).startsWith("/endoverhaul locate goto overworld biome minecraft:plains "), "vanilla /locate suggests " + clicks);
        h.succeed();
    }

    /** The [Teleport] button for an underground find puts you in the pocket, not on the surface above it. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void locateGotoUndergroundFindsRoom(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.AIR);
        h.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
        BlockPos pocket = h.absolutePos(new BlockPos(2, 1, 2));
        var room = LocateStructures.findRoomNear(h.getLevel(), pocket.getX(), pocket.getY() + 1, pocket.getZ(), 4);
        h.assertTrue(room.isPresent() && room.get().equals(pocket), "room found at " + room + ", not the pocket " + pocket);
        h.succeed();
    }

    /** With command feedback off the search still answers whoever asked: once, as with it on. */
    @GameTest(template = "empty5")
    public static void aSearchAnswersWithCommandFeedbackOff(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        var sent = ((io.netty.channel.embedded.EmbeddedChannel) p.connection.getConnection().channel()).outboundMessages();
        var rule = h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_SENDCOMMANDFEEDBACK);
        boolean was = rule.get();
        try {
            for (boolean on : new boolean[] {true, false}) {
                rule.set(on, h.getLevel().getServer());
                sent.clear();
                io.github.rowena151.endoverhaul.command.Locate.answer(p.createCommandSourceStack(), net.minecraft.network.chat.Component.literal("found"));
                long heard = sent.stream().filter(m -> m instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket c && c.content().getString().equals("found")).count();
                h.assertTrue(heard == 1, "feedback " + on + ": heard " + heard + " answers");
                // run as the player by the console: the console's answer, not theirs
                sent.clear();
                io.github.rowena151.endoverhaul.command.Locate.answer(h.getLevel().getServer().createCommandSourceStack().withEntity(p), net.minecraft.network.chat.Component.literal("found"));
                h.assertTrue(sent.stream().noneMatch(m -> m instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket c && c.content().getString().equals("found")),
                        "feedback " + on + ": the player heard the console's answer");
            }
        } finally {
            rule.set(was, h.getLevel().getServer());
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }
}
