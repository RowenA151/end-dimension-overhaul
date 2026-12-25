package io.github.rowena151.endoverhaul.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.first.Gatherer;
import io.github.rowena151.endoverhaul.first.VillageSculk;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T19: every mod sound is defined and subtitled; the new blocks sound as their own; the First's sculk. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class SoundAndSculkGameTests {
    private static final BlockPos HEART = new BlockPos(2, 1, 2);

    private static JsonObject asset(String... path) throws java.io.IOException {
        Path p = net.neoforged.fml.ModList.get().getModFileById(EndOverhaul.MODID).getFile().findResource(path);
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }

    /** Subtitle-free by convention, as vanilla: music, loops (a bed, not an event) and block falls. */
    private static boolean unsubtitled(String path) {
        return path.startsWith("music.") || path.startsWith("music_disc.") || path.endsWith(".loop") || path.startsWith("block.") && path.endsWith(".fall");
    }

    @GameTest(template = "empty")
    public static void everyRegisteredSoundHasASoundsJsonEntryAndASubtitle(GameTestHelper h) throws java.io.IOException {
        JsonObject sounds = asset("assets", EndOverhaul.MODID, "sounds.json"), lang = asset("assets", EndOverhaul.MODID, "lang", "en_us.json");
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (ResourceLocation id : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (!id.getNamespace().equals(EndOverhaul.MODID)) continue;
            n++;
            String path = id.getPath();
            if (!sounds.has(path)) {
                bad.add("no sounds.json entry: " + path);
                continue;
            }
            JsonObject def = sounds.getAsJsonObject(path);
            if (!def.has("subtitle")) {
                if (!unsubtitled(path)) bad.add("no subtitle: " + path);
                continue;
            }
            String key = def.get("subtitle").getAsString();
            if (!lang.has(key) && !key.startsWith("subtitles.block.generic.")) bad.add("subtitle not in lang: " + key);
        }
        h.assertTrue(n > 150, "only " + n + " mod sounds registered");
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theNewBlocksSoundAsTheirOwn(GameTestHelper h) {
        h.assertTrue(ModGround.VOID_SLATE.get().defaultBlockState().getSoundType() == ModSounds.VOID_SLATE, "Void Slate keeps deepslate's sounds");
        h.assertTrue(ModGround.VOID_SLATE_BRICKS.get().defaultBlockState().getSoundType() == ModSounds.VOID_SLATE_BRICKS, "Void Slate Bricks");
        h.assertTrue(ModGround.POLISHED_VOID_SLATE_STAIRS.get().defaultBlockState().getSoundType() == ModSounds.POLISHED_VOID_SLATE, "polished stairs");
        h.assertTrue(ModGround.CHORUS_LOAM.get().defaultBlockState().getSoundType() == ModSounds.CHORUS_LOAM, "Chorus Loam");
        h.assertTrue(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL_BLOCK.get().defaultBlockState().getSoundType() == ModSounds.BREATH_GEL,
                "Breath Gel Block");
        h.assertTrue(ModSounds.VOID_SLATE.getBreakSound().getLocation().equals(EndOverhaul.id("block.void_slate.break")), "the break sound is not the mod's own");
        h.succeed();
    }

    /** Every block the mod adds has sounds of its own family, none a vanilla block's (Rowen 2026-12-22). */
    @GameTest(template = "empty")
    public static void everyBlockSoundsLikeTheEnd(GameTestHelper h) {
        java.util.List<String> borrowed = new java.util.ArrayList<>();
        for (net.minecraft.world.level.block.Block b : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b);
            if (!id.getNamespace().equals(EndOverhaul.MODID) || b instanceof net.minecraft.world.level.block.LiquidBlock
                    || b instanceof net.minecraft.world.level.block.AbstractCauldronBlock) continue; // a cauldron of tears is still a vanilla cauldron
            net.minecraft.world.level.block.SoundType s = b.defaultBlockState().getSoundType();
            if (!s.getBreakSound().getLocation().getNamespace().equals(EndOverhaul.MODID)) borrowed.add(id.getPath() + " (" + s.getBreakSound().getLocation() + ")");
        }
        h.assertTrue(Blocks.END_STONE.defaultBlockState().getSoundType() == ModSounds.END_STONE, "End Stone keeps stone's sounds");
        h.assertTrue(borrowed.isEmpty(), "blocks with a vanilla block's sounds: " + borrowed);
        h.succeed();
    }

    /** A village with an End Stone floor (sculk spreads into it) and a Sculk Catalyst set in the floor by the well. */
    private static WellHeartBlockEntity village(GameTestHelper h) {
        for (int x = 0; x <= 4; x++)
            for (int z = 0; z <= 4; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        return FirstRoleGameTests.village(h);
    }

    /**
     * The court as a village has it: an End Stone floor, open above, with the catalyst set in it clear of the well and
     * of the test's barrier walls. (Up against a wall the bloom's veins cling to the barriers: a foothold no real court
     * has, which once hid a bloom that died over its own catalyst, and a walk over the walls that could spend the
     * charge before it reached the floor.)
     */
    private static final BlockPos OPEN_CATALYST = new BlockPos(8, 0, 8);

    /** Sculk anywhere the bloom could reach from {@link #OPEN_CATALYST}: the floor, its edges and the stone below. */
    private static int sculkAroundOpenCatalyst(GameTestHelper h) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(OPEN_CATALYST.offset(-8, -3, -8), OPEN_CATALYST.offset(8, 3, 8)))
            if (h.getBlockState(p).is(Blocks.SCULK)) n++;
        return n;
    }

    @GameTest(template = "empty27", batch = "village_sculk", timeoutTicks = 400)
    public static void xpAGathererPoursIntoTheWellFeedsTheVillageCatalyst(GameTestHelper h) {
        for (int x = 0; x <= 12; x++)
            for (int z = 0; z <= 12; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        WellHeartBlockEntity be = FirstRoleGameTests.village(h);
        // The First stand still: a walking First trails sculk veins (TheFirst.trail), over the wells too, and the
        // catalyst's charge, which runs along any vein, would wander off along them and spend itself off this floor.
        for (TheFirst f : h.getLevel().getEntitiesOfClass(TheFirst.class, new net.minecraft.world.phys.AABB(h.absolutePos(HEART)).inflate(24)))
            f.setNoAi(true);
        h.setBlock(OPEN_CATALYST, Blocks.SCULK_CATALYST);
        TheFirst g = be.first(h.getLevel()).get(0);
        g.carry(40);
        Gatherer.pour(h.getLevel(), g, h.absolutePos(HEART));
        h.assertTrue(be.gatheredTotal() >= 40 && g.carried() == 0, "the pour did not reach the well");
        h.assertTrue(h.getBlockState(OPEN_CATALYST).getValue(net.minecraft.world.level.block.SculkCatalystBlock.PULSE), "the catalyst did not bloom");
        // Sculk veins never cover a catalyst, so a charge set over the catalyst itself would find nothing to cling to in
        // an open court and die: the bloom starts on the ground beside it, as a mob dying there would.
        var cursors = ((net.minecraft.world.level.block.entity.SculkCatalystBlockEntity) h.getBlockEntity(OPEN_CATALYST)).getListener().getSculkSpreader().getCursors();
        h.assertTrue(!cursors.isEmpty(), "the bloom set no charge");
        for (var c : cursors)
            h.assertTrue(h.getLevel().getBlockState(c.getPos().below()).is(Blocks.END_STONE), "the bloom's charge starts at " + c.getPos() + ", not on the court's ground");
        h.succeedWhen(() -> h.assertTrue(sculkAroundOpenCatalyst(h) >= 3, "the catalyst has spread only " + sculkAroundOpenCatalyst(h) + " sculk"));
    }

    @GameTest(template = "empty5", batch = "village_sculk_drops", timeoutTicks = 60)
    public static void aMobDyingByTheVillageCatalystStillDropsItsXp(GameTestHelper h) {
        village(h);
        h.setBlock(new BlockPos(0, 0, 4), Blocks.SCULK_CATALYST);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var zombie = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(0, 1, 3));
        zombie.hurt(h.getLevel().damageSources().playerAttack(player), 1000);
        h.succeedWhen(() -> h.assertFalse(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(0, 1, 3))).inflate(4)).isEmpty(), "the catalyst ate the zombie's XP"));
    }

    @GameTest(template = "empty5", batch = "village_sculk_none")
    public static void aWellWithNoCatalystNearGrowsNoSculk(GameTestHelper h) {
        village(h);
        h.assertTrue(VillageSculk.bloom(h.getLevel(), h.absolutePos(HEART), 40) == null, "a catalyst bloomed with none near the well");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "village_shriek", timeoutTicks = 100)
    public static void aShriekerByTheWellCallsItsWellkeeperNotAWarden(GameTestHelper h) {
        WellHeartBlockEntity be = village(h);
        List<TheFirst> fs = be.first(h.getLevel());
        TheFirst keeper = fs.stream().filter(f -> f.role() == FirstRole.WELLKEEPER).findFirst().orElseThrow();
        for (TheFirst f : fs) {
            f.setPersistenceRequired();
            if (f != keeper) f.discard();
        }
        BlockPos corner = h.absolutePos(new BlockPos(0, 1, 0));
        keeper.teleportTo(corner.getX() + 0.5, corner.getY(), corner.getZ() + 0.5);
        BlockPos shrieker = new BlockPos(3, 1, 4);
        h.setBlock(shrieker, Blocks.SCULK_SHRIEKER.defaultBlockState().setValue(SculkShriekerBlock.CAN_SUMMON, true));
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        // Through the real game event, as a shrieker sends it.
        h.getLevel().gameEvent(GameEvent.SHRIEK, h.absolutePos(shrieker), GameEvent.Context.of(player));
        h.assertFalse(h.getBlockState(shrieker).getValue(SculkShriekerBlock.CAN_SUMMON), "a shrieker by a well can still summon a Warden");
        double d = keeper.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(shrieker)));
        h.assertTrue(d <= 3.6, "the Wellkeeper did not come: " + d + " blocks off");
        h.assertTrue(keeper.watchingNow(), "the Wellkeeper is not watching");
        // Called once, it does not hop again at once.
        h.assertTrue(VillageSculk.shrieked(h.getLevel(), h.absolutePos(shrieker), player) == null, "the Wellkeeper answered twice in a row");
        h.succeed();
    }

    /** The End's music (docs/16): every creature and item that can bring in a phrase, and every biome with a mood, exists. */
    @GameTest(template = "empty5", batch = "end_music")
    public static void theMusicBookNamesRealThings(GameTestHelper h) {
        io.github.rowena151.endoverhaul.sound.MusicBook book;
        try (var in = new java.io.InputStreamReader(EndOverhaul.class.getResourceAsStream("/assets/endoverhaul/music.json"), java.nio.charset.StandardCharsets.UTF_8)) {
            book = io.github.rowena151.endoverhaul.sound.MusicBook.read(in);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        for (String id : book.entities().keySet())
            h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(net.minecraft.resources.ResourceLocation.parse(id)), "no creature " + id);
        for (String id : book.items().keySet())
            h.assertTrue(id.startsWith("#") || net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(id)), "no item " + id);
        var biomes = h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        for (String id : book.biomes().keySet()) h.assertTrue(biomes.containsKey(net.minecraft.resources.ResourceLocation.parse(id)), "no biome " + id);
        h.succeed();
    }

    /** An item without a model is a purple and black square, and only a client would say so. */
    @GameTest(template = "empty5")
    public static void everyItemHasAModel(GameTestHelper h) {
        var jar = net.neoforged.fml.ModList.get().getModFileById(EndOverhaul.MODID).getFile();
        List<String> none = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet())
            if (id.getNamespace().equals(EndOverhaul.MODID) && !Files.isRegularFile(jar.findResource("assets", EndOverhaul.MODID, "models", "item", id.getPath() + ".json"))) none.add(id.getPath());
        h.assertTrue(none.isEmpty(), "no item model: " + none);
        h.succeed();
    }
}
