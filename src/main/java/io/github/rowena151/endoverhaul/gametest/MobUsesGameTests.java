package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.Keeping;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModSkyfish;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.skylife.Slipstream;
import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import io.github.rowena151.endoverhaul.waterkin.Bellfish;
import io.github.rowena151.endoverhaul.waterkin.Deepwisp;
import io.github.rowena151.endoverhaul.waterkin.Reedlance;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the creatures are good for, at home and away from it (Rowen 2026-12-22, config {@code mobUses}). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class MobUsesGameTests {
    private static void floor(GameTestHelper h, Block b) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), b);
    }

    /** One nobody keeps: the helper's own spawn marks every mob as kept. */
    private static <T extends Entity> T wild(GameTestHelper h, EntityType<T> type, Vec3 at) {
        T e = type.create(h.getLevel());
        Vec3 to = h.absoluteVec(at);
        e.moveTo(to.x, to.y, to.z, 0, 0);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static Player holding(GameTestHelper h, ItemStack s) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        return p;
    }

    @GameTest(template = "empty5", batch = "mobuses_ore", timeoutTicks = 500)
    public static void aFedShardmoleDigsInOverBuriedOre(GameTestHelper h) {
        for (int y = 0; y < 4; y++) for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        BlockPos ore = new BlockPos(3, 1, 3);
        h.setBlock(ore, Blocks.IRON_ORE);
        h.setBlock(new BlockPos(1, 3, 1), Blocks.GOLD_ORE); // in plain sight: nobody needs telling
        Shardmole m = h.spawn(ModPrey.SHARDMOLE.get(), new Vec3(1.5, 4, 1.5));
        Player p = holding(h, new ItemStack(Items.AMETHYST_SHARD, 2));
        h.assertTrue(p.interactOn(m, InteractionHand.MAIN_HAND).consumesAction(), "it took no shard");
        h.assertTrue(h.absolutePos(ore).equals(m.ore()), "it is after " + m.ore() + ", not the iron");
        h.assertTrue(p.getMainHandItem().getCount() == 1 && m.isPersistenceRequired(), "shards left " + p.getMainHandItem() + ", kept " + m.isPersistenceRequired());
        boolean[] dug = {false}, stood = {false};
        h.onEachTick(() -> stood[0] |= m.stancing() && !m.burrowed());
        h.succeedWhen(() -> {
            if (!dug[0]) {
                h.assertTrue(m.pointing() && m.burrowed(), "not dug in over it yet");
                h.assertTrue(stood[0] && !m.stancing(), "it dug in without pointing at it first, or points still");
                Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(ore));
                h.assertTrue(Math.hypot(m.getX() - at.x, m.getZ() - at.z) < 1, "dug in at " + m.position() + ", the ore is at " + at);
                h.assertTrue(m.smell() == null, "it would show the same ore again");
                Shardmole again = ModPrey.SHARDMOLE.get().create(h.getLevel());
                again.load(m.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
                h.assertTrue(again.smell() == null, "saved and loaded, it would show the same ore again");
                h.setBlock(ore, Blocks.STONE);
                h.setBlock(ore.north(), Blocks.IRON_ORE);
                h.assertTrue(m.smell() == null, "the first ore dug up, it would show the rest of its vein");
                h.setBlock(ore.north(), Blocks.STONE);
                dug[0] = true;
            }
            h.assertTrue(m.ore() == null, "it still points at ore that is gone");
            m.discard();
        });
    }

    @GameTest(template = "empty5", batch = "mobuses_far", timeoutTicks = 600)
    public static void aShardmoleThatCantReachTheOreGivesTheShardBack(GameTestHelper h) {
        BlockPos ore = new BlockPos(4, 0, 4);
        h.setBlock(ore, Blocks.IRON_ORE);
        for (int y = 1; y < 4; y++) h.setBlock(new BlockPos(0, y, 0), Blocks.STONE); // up on a pillar: too far to jump
        for (int y = 4; y < 5; y++) for (BlockPos p : new BlockPos[] {new BlockPos(1, y, 0), new BlockPos(0, y, 1), new BlockPos(1, y, 1)}) h.setBlock(p, Blocks.GLASS);
        Shardmole m = h.spawn(ModPrey.SHARDMOLE.get(), new Vec3(0.5, 4, 0.5));
        m.seek(h.absolutePos(ore));
        h.succeedWhen(() -> {
            h.assertTrue(m.ore() == null && !m.pointing(), "still after it");
            h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(2), i -> i.getItem().is(Items.AMETHYST_SHARD)).isEmpty(), "it kept the shard");
            m.discard();
        });
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void aShardmoleWithNoOreNearKeepsNoShard(GameTestHelper h) {
        floor(h, Blocks.STONE);
        Shardmole m = h.spawn(ModPrey.SHARDMOLE.get(), new Vec3(2.5, 1, 2.5));
        m.setNoAi(true);
        Player p = holding(h, new ItemStack(Items.AMETHYST_SHARD));
        if (m.smell() == null) {
            p.interactOn(m, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getMainHandItem().getCount() == 1 && m.ore() == null, "it ate the shard and found nothing");
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void aScutterFindsThingsInOtherGround(GameTestHelper h) {
        for (Block b : new Block[] {Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.GRAVEL, Blocks.SOUL_SAND, Blocks.CRIMSON_NYLIUM, Blocks.END_STONE}) {
            floor(h, b);
            Scutter s = h.spawn(ModPrey.SCUTTER.get(), new Vec3(2.5, 1, 2.5));
            s.setNoAi(true);
            h.assertTrue(!s.dig(h.getLevel(), true).isEmpty(), "it found nothing in " + b);
            s.discard();
        }
        floor(h, Blocks.STONE_BRICKS);
        Scutter s = h.spawn(ModPrey.SCUTTER.get(), new Vec3(2.5, 1, 2.5));
        h.assertTrue(s.dig(h.getLevel(), true).isEmpty(), "it dug something up out of bricks");
        s.discard();
        h.killAllEntitiesOfClass(ItemEntity.class);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses_night")
    public static void aMothTendsCropsByNightOnly(GameTestHelper h) {
        BlockPos crop = new BlockPos(2, 1, 2);
        h.setBlock(crop.below(), Blocks.FARMLAND);
        h.setBlock(crop, Blocks.WHEAT);
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(0.5, 3, 0.5));
        m.setNoAi(true);
        long was = h.getLevel().getDayTime();
        h.getLevel().setDayTime(6000);
        h.getLevel().updateSkyBrightness();
        BlockPos day = ChorusMoth.perchNear(h.getLevel(), m.blockPosition());
        h.getLevel().setDayTime(18000);
        h.getLevel().updateSkyBrightness();
        BlockPos night = ChorusMoth.perchNear(h.getLevel(), m.blockPosition());
        for (int i = 0; i < 200; i++) m.pollinate(h.absolutePos(crop));
        int age = h.getBlockState(crop).getValue(CropBlock.AGE);
        h.setBlock(crop, Blocks.PITCHER_CROP);
        h.assertFalse(m.pollinate(h.absolutePos(crop)), "it grew half a Pitcher Crop");
        h.setBlock(crop, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
        BlockPos grown = ChorusMoth.perchNear(h.getLevel(), m.blockPosition());
        h.getLevel().setDayTime(was);
        h.getLevel().updateSkyBrightness();
        m.discard();
        h.assertTrue(!h.absolutePos(crop).equals(day), "it tends crops by day");
        h.assertTrue(h.absolutePos(crop).equals(night), "by night it settles on " + night);
        h.assertTrue(age == 7, "the wheat got to age " + age);
        h.assertTrue(!h.absolutePos(crop).equals(grown), "it goes on tending ripe wheat");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void aLedPeeledStaysOnceItIsLetGo(GameTestHelper h) {
        floor(h, Blocks.GRASS_BLOCK);
        for (var type : java.util.List.of(io.github.rowena151.endoverhaul.registry.ModPeeled.PEELED.get(), io.github.rowena151.endoverhaul.registry.ModVariants.HUSHED_PEELED.get()))
            for (var lead : new net.minecraft.world.item.Item[] {Items.LEAD, io.github.rowena151.endoverhaul.registry.ModMounts.TETHER_LEAD.get()}) {
                var m = wild(h, type, new Vec3(1.5, 1, 1.5));
                h.assertFalse(m.isPersistenceRequired(), "a wild one is kept");
                holding(h, new ItemStack(lead)).interactOn(m, InteractionHand.MAIN_HAND);
                h.assertTrue(m.isLeashed(), m + " took no " + lead);
                m.dropLeash(true, false);
                h.assertTrue(m.isPersistenceRequired(), m + ", led by a " + lead + " and let go, would despawn");
                m.discard();
            }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void aLedCreatureStaysOnceItIsLetGo(GameTestHelper h) {
        floor(h, Blocks.GRASS_BLOCK);
        Shardmole m = wild(h, ModPrey.SHARDMOLE.get(), new Vec3(1.5, 1, 1.5));
        h.assertFalse(m.isPersistenceRequired(), "a wild one is kept");
        Player p = holding(h, new ItemStack(Items.LEAD));
        p.interactOn(m, InteractionHand.MAIN_HAND);
        m.dropLeash(true, false);
        h.assertTrue(m.isPersistenceRequired(), "led and let go, it would despawn");
        var boat = h.spawn(EntityType.BOAT, new Vec3(3.5, 1, 3.5));
        TearFrog f = wild(h, ModTearPond.TEAR_FROG.get(), new Vec3(3.5, 1, 3.5));
        ShelllessShulker s = wild(h, ModShellless.SHELLLESS.get(), new Vec3(3.5, 1, 1.5));
        f.startRiding(boat, true);
        s.startRiding(boat, true);
        h.assertTrue(f.isPersistenceRequired(), "a frog carried in a boat would despawn");
        h.assertFalse(s.isPersistenceRequired(), "a monster that sat in a boat is kept");
        for (Entity e : new Entity[] {m, f, s, boat}) e.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void aBellfishGoesInABucketSpentOrNot(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), Blocks.WATER);
        Bellfish b = h.spawn(ModWaterKin.BELLFISH.get(), new Vec3(2.5, 1, 2.5));
        b.setNoAi(true);
        b.setFull(false);
        Player p = holding(h, new ItemStack(Items.WATER_BUCKET));
        // the pick up itself wants a real player for its criterion; what it stores is ours
        ItemStack bucket = b.getBucketItemStack();
        b.saveToBucketTag(bucket);
        b.discard();
        h.assertTrue(bucket.is(ModWaterKin.BELLFISH_BUCKET.get()), "it went into " + bucket);
        ModWaterKin.BELLFISH_BUCKET.get().checkExtraContent(p, h.getLevel(), bucket, h.absolutePos(new BlockPos(2, 1, 2)));
        var out = h.getLevel().getEntitiesOfClass(Bellfish.class, h.getBounds());
        h.assertTrue(out.size() == 1 && !out.get(0).full() && out.get(0).kept() && out.get(0).shouldBeSaved(), "out of the bucket came " + out);
        out.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses_fish", timeoutTicks = 500)
    public static void aKeptReedlanceLeavesItsCatch(GameTestHelper h) {
        for (int y = 0; y < 5; y++) for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++)
            h.setBlock(new BlockPos(x, y, z), y == 0 || x == 0 || z == 0 || x == 4 || z == 4 ? Blocks.GLASS : Blocks.WATER);
        Reedlance r = h.spawn(ModWaterKin.REEDLANCE.get(), new Vec3(1.7, 2, 1.7));
        r.setPersistenceRequired();
        // nobody's, or it is no prey; but a wild one would despawn whenever the only players are other tests', far off
        var cod = new net.minecraft.world.entity.animal.Cod(EntityType.COD, h.getLevel()) {
            @Override
            public boolean removeWhenFarAway(double distance) {
                return false;
            }
        };
        cod.moveTo(h.absoluteVec(new Vec3(3.2, 2, 3.2)));
        h.getLevel().addFreshEntity(cod);
        h.onEachTick(() -> {
            if (r.state() == Reedlance.SWIMS && cod.isAlive() && r.tickCount % 20 == 0) r.hunt(h.getLevel());
        });
        h.succeedWhen(() -> {
            h.assertFalse(cod.isAlive(), "the cod is alive");
            h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(2), i -> i.getItem().is(Items.COD) || i.getItem().is(Items.BONE_MEAL)).isEmpty(), "it left nothing");
            r.discard();
        });
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void aTearFrogEatsSilverfishAndSmallMagmaCubes(GameTestHelper h) {
        floor(h, Blocks.STONE);
        TearFrog f = h.spawn(ModTearPond.TEAR_FROG.get(), new Vec3(1.5, 1, 1.5));
        f.setNoAi(true);
        var fish = h.spawn(EntityType.SILVERFISH, new Vec3(3.5, 1, 3.5));
        var cube = h.spawn(EntityType.MAGMA_CUBE, new Vec3(3.5, 1, 1.5));
        cube.setSize(1, true);
        h.assertTrue(TearFrog.eatsExtra(f, fish), "it won't eat Silverfish");
        f.doHurtTarget(fish);
        h.assertFalse(fish.isAlive(), "the Silverfish got away");
        f.doHurtTarget(cube);
        h.assertFalse(cube.isAlive(), "the Magma Cube got away");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(2), i -> i.getItem().is(f.colour().froglight().asItem())).isEmpty(), "no Void Froglight");
        f.discard();
        h.killAllEntitiesOfClass(ItemEntity.class);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses_shell", timeoutTicks = 200)
    public static void aShelllessGivenAShellIsAShulkerAgain(GameTestHelper h) {
        floor(h, Blocks.PURPUR_BLOCK);
        ShelllessShulker s = h.spawn(ModShellless.SHELLLESS.get(), new Vec3(2.5, 1, 2.5));
        Player p = holding(h, new ItemStack(Items.SHULKER_SHELL, 2));
        h.assertTrue(p.interactOn(s, InteractionHand.MAIN_HAND).consumesAction(), "it took no shell");
        p.interactOn(s, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 1, "it took a second shell");
        h.succeedWhen(() -> {
            var shulkers = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Shulker.class, h.getBounds());
            h.assertTrue(shulkers.size() == 1 && shulkers.get(0).isPersistenceRequired() && shulkers.get(0).getTags().contains(ShelllessShulker.RESHELLED) && s.isRemoved(), "shulkers " + shulkers);
            shulkers.get(0).discard();
        });
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void aKnuckleboneHoardsWhatThePlaceHas(GameTestHelper h) {
        var tables = h.getLevel().getServer().reloadableRegistries();
        for (String place : new String[] {"sky", "sea", "nether", "overworld"})
            h.assertTrue(tables.getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    EndOverhaul.id("gameplay/knucklebone_hoard_" + place))) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "no hoard for " + place);
        floor(h, Blocks.BONE_BLOCK);
        Knucklebone k = h.spawn(ModBoneShoals.KNUCKLEBONE.get(), new Vec3(2.5, 1, 2.5));
        var sea = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.withDefaultNamespace("beach"));
        var biomes = h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        h.assertTrue(Knucklebone.hoardOf(biomes.getHolderOrThrow(sea)).location().getPath().endsWith("_sea"), "on a beach: " + Knucklebone.hoardOf(biomes.getHolderOrThrow(sea)));
        h.assertTrue(Knucklebone.hoardOf(biomes.getHolderOrThrow(net.minecraft.world.level.biome.Biomes.NETHER_WASTES)).location().getPath().endsWith("_nether"), "in the Nether");
        h.assertTrue(Knucklebone.hoardOf(biomes.getHolderOrThrow(net.minecraft.world.level.biome.Biomes.END_BARRENS)).equals(Knucklebone.HOARD), "at home");
        k.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses_fox", timeoutTicks = 500)
    public static void aFoxNosesAScutterThatRollsUp(GameTestHelper h) {
        floor(h, Blocks.GRASS_BLOCK);
        var fox = h.spawn(EntityType.FOX, new Vec3(1.5, 1, 1.5));
        Scutter s = h.spawn(ModPrey.SCUTTER.get(), new Vec3(3.5, 1, 3.5));
        s.setPersistenceRequired();
        boolean[] seen = {false};
        h.onEachTick(() -> {
            if (!Encounters.at(fox, "nose") && fox.tickCount % 20 == 5) Encounters.ask(fox, "nose", s);
            if (Encounters.at(fox, "nose") && s.curled() && fox.isInterested()) seen[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue(seen[0], "at it " + Encounters.at(fox, "nose") + ", curled " + s.curled());
            h.assertTrue(s.getHealth() == s.getMaxHealth(), "it bit the Scutter");
            fox.discard();
            s.discard();
        });
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void onlyASmallDeepwispGoesInABucketAndKeepsItsSize(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), Blocks.WATER);
        Deepwisp w = h.spawn(ModWaterKin.DEEPWISP.get(), new Vec3(2.5, 1, 2.5));
        w.setNoAi(true);
        w.getAttribute(Attributes.SCALE).setBaseValue(1.5);
        h.assertTrue(w.getBucketItemStack().isEmpty(), "a big one fits");
        w.getAttribute(Attributes.SCALE).setBaseValue(0.9);
        ItemStack bucket = w.getBucketItemStack();
        h.assertTrue(bucket.is(ModWaterKin.DEEPWISP_BUCKET.get()), "a small one went into " + bucket);
        w.saveToBucketTag(bucket);
        w.discard();
        ModWaterKin.DEEPWISP_BUCKET.get().checkExtraContent(null, h.getLevel(), bucket, h.absolutePos(new BlockPos(2, 1, 2)));
        var out = h.getLevel().getEntitiesOfClass(Deepwisp.class, h.getBounds());
        h.assertTrue(out.size() == 1 && Math.abs(out.get(0).getScale() - 0.9) < 1e-3 && out.get(0).kept(), "out of the bucket came " + out + (out.isEmpty() ? "" : " of size " + out.get(0).getScale()));
        out.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void shearsTakeACobwebOffASprawledSeamCrawlerOnce(GameTestHelper h) {
        floor(h, Blocks.STONE);
        SeamCrawler c = h.spawn(ModCaves.SEAM_CRAWLER.get(), new Vec3(2.5, 1, 2.5));
        c.setNoAi(true);
        Player p = holding(h, new ItemStack(Items.SHEARS));
        p.interactOn(c, InteractionHand.MAIN_HAND);
        h.assertTrue(webs(h) == 0, "it gave web standing up");
        c.sprawlNow();
        p.interactOn(c, InteractionHand.MAIN_HAND);
        p.interactOn(c, InteractionHand.MAIN_HAND);
        h.assertTrue(webs(h) == 1 && p.getMainHandItem().getDamageValue() == 1, webs(h) + " webs, shears " + p.getMainHandItem().getDamageValue());
        c.discard();
        h.succeed();
    }

    private static int webs(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(2), i -> i.getItem().is(Items.COBWEB)).stream().mapToInt(i -> i.getItem().getCount()).sum();
    }

    @GameTest(template = "empty5", batch = "mobuses_school", timeoutTicks = 200)
    public static void ledSkyfishMakeASchoolWhereTheyAreLetGo(GameTestHelper h) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        p.moveTo(at.x, at.y, at.z);
        List<Skyfish> fish = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Skyfish f = wild(h, ModSkyfish.MOONFISH.get(), new Vec3(1.2 + i, 3, 2.5));
            h.assertTrue(f.canBeLeashed() && !f.shouldBeSaved(), "a wild one takes no lead, or is saved already");
            Keeping.keep(f);
            f.setLeashedTo(p, true);
            fish.add(f);
        }
        h.runAfterDelay(60, () -> {
            for (Skyfish f : fish) {
                h.assertTrue(f.isLeashed() && f.distanceTo(p) < 6, "a led one is " + f.distanceTo(p) + " blocks off, on its lead: " + f.isLeashed());
                h.assertTrue(Slipstream.by(p, Skyfish.Species.MOONFISH) == 0, "led ones carry their holder");
                f.dropLeash(true, false);
                var tag = f.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                Skyfish through = ModSkyfish.MOONFISH.get().create(h.getLevel().getServer().getLevel(net.minecraft.world.level.Level.END));
                through.load(tag);
                h.assertTrue(f.home() != null && through.home() == null, "through a portal it still has its patch at " + through.home());
                f.setLeashedTo(p, true);
            }
            fish.forEach(f -> f.dropLeash(true, false));
            h.assertTrue(Slipstream.by(p, Skyfish.Species.MOONFISH) == 3, "let go, they are no school");
        });
        h.runAfterDelay(120, () -> {
            for (Skyfish f : fish) {
                h.assertTrue(f.shouldBeSaved(), "it is not kept");
                h.assertTrue(f.home() != null && f.home().center().distanceTo(at) < 12 && f.home().center().y > at.y, "its patch is " + f.home());
                h.assertTrue(f.home().center().distanceTo(fish.get(0).home().center()) < 1e-6, "they are not one school");
            }
            fish.forEach(Entity::discard);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "mobuses_race", timeoutTicks = 300)
    public static void aDolphinRacesATideray(GameTestHelper h) {
        for (int y = 0; y < 5; y++) for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++)
            h.setBlock(new BlockPos(x, y, z), y == 0 || x == 0 || z == 0 || x == 4 || z == 4 ? Blocks.GLASS : Blocks.WATER);
        var ray = h.spawn(ModWaterKin.TIDERAY.get(), new Vec3(2.5, 2, 2.5));
        ray.setNoAi(true);
        var dolphin = h.spawn(EntityType.DOLPHIN, new Vec3(1.5, 2, 1.5));
        // swimming about or looking round in so small a pool can keep it busy the whole test: they rank the same as a meeting
        dolphin.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal || g instanceof net.minecraft.world.entity.ai.goal.RandomLookAroundGoal);
        h.onEachTick(() -> {
            if (!Encounters.at(dolphin, "race")) Encounters.ask(dolphin, "race", ray);
        });
        h.succeedWhen(() -> {
            h.assertTrue(Encounters.at(dolphin, "race"), "it takes no notice");
            dolphin.discard();
            ray.discard();
        });
    }

    @GameTest(template = "empty5", batch = "mobuses_call", timeoutTicks = 500)
    public static void aTunedChimeCrawlerComesAllTheWayToRungAmethyst(GameTestHelper h) {
        // a deck high over the other tests, longer than it strays from its place
        for (int x = 0; x < 24; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 24, z), Blocks.STONE);
        for (int x = 0; x <= 24; x += 8) force(h, x, true); // only the test's own chunk ticks by itself
        BlockPos amethyst = new BlockPos(22, 25, 2);
        h.setBlock(amethyst, Blocks.AMETHYST_BLOCK);
        ChimeCrawler c = wild(h, ModUnder.CHIME_CRAWLER.get(), new Vec3(1.5, 25, 2.5));
        c.tune();
        io.github.rowena151.endoverhaul.under.AmethystHush.ring(h.getLevel(), h.absolutePos(amethyst));
        h.succeedWhen(() -> {
            h.assertTrue(c.distanceToSqr(h.absolutePos(amethyst).getCenter()) < 3 * 3, "it stopped short of the amethyst, at " + h.relativeVec(c.position()));
            c.discard();
            for (int x = 0; x < 24; x++) for (int z = 0; z < 5; z++) for (int y = 24; y < 26; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            for (int x = 0; x <= 24; x += 8) force(h, x, false);
        });
    }

    private static void force(GameTestHelper h, int x, boolean on) {
        for (int z = 0; z < 5; z += 4) {
            var c = new net.minecraft.world.level.ChunkPos(h.absolutePos(new BlockPos(x, 0, z)));
            h.getLevel().setChunkForced(c.x, c.z, on);
        }
    }

    @GameTest(template = "empty5", batch = "mobuses_chime")
    public static void aHushedChimeCrawlerGivenAShardIsTunedAndRingsAtMonsters(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ChimeCrawler c = wild(h, ModUnder.CHIME_CRAWLER.get(), new Vec3(1.5, 1, 1.5));
        Player p = holding(h, new ItemStack(Items.AMETHYST_SHARD, 2));
        p.interactOn(c, InteractionHand.MAIN_HAND);
        h.assertFalse(c.isTuned() || p.getMainHandItem().getCount() != 2, "tuned while it was awake");
        c.hush(60);
        p.interactOn(c, InteractionHand.MAIN_HAND);
        h.assertTrue(c.isTuned() && !c.hushed() && c.isPersistenceRequired() && p.getMainHandItem().getCount() == 1, "not tuned for its shard");
        h.assertTrue(c.canBeLeashed() && !c.lightShy() && !c.canBeSeenAsEnemy(), "tuned, it takes no lead, shuns light or is hunted");
        c.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        c.setTarget(p);
        h.assertTrue(c.getTarget() == null, "tuned, it went for a player");
        ChimeCrawler pack = wild(h, ModUnder.CHIME_CRAWLER.get(), new Vec3(3.5, 1, 1.5));
        h.assertTrue(c.watch(h.getLevel()) == 0, "it rang at its own kind");
        pack.discard();
        var zombie = wild(h, EntityType.ZOMBIE, new Vec3(3.5, 1, 3.5));
        h.assertTrue(c.watch(h.getLevel()) == 1 && zombie.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), "it let a Zombie by");
        zombie.setPersistenceRequired();
        h.assertTrue(c.watch(h.getLevel()) == 0, "it rings at a kept Zombie");
        zombie.discard();
        BlockPos far = c.blockPosition().above(20); // much farther than a wild one is hushed
        h.getLevel().setBlockAndUpdate(far, Blocks.AMETHYST_BLOCK.defaultBlockState());
        int hushed = io.github.rowena151.endoverhaul.under.AmethystHush.ring(h.getLevel(), far);
        h.getLevel().setBlockAndUpdate(far, Blocks.AIR.defaultBlockState());
        h.assertTrue(hushed == 0 && far.equals(c.getRestrictCenter()), "it didn't hear amethyst rung 20 blocks off");
        var tag = new net.minecraft.nbt.CompoundTag();
        c.saveWithoutId(tag);
        ChimeCrawler back = ModUnder.CHIME_CRAWLER.get().create(h.getLevel());
        back.load(tag);
        h.assertTrue(back.isTuned() && back.getRestrictCenter().equals(c.getRestrictCenter()), "reloaded, it is wild again or lost its place");
        tag.putString("PlaceIn", "minecraft:the_nether");
        tag.putLong("Place", 0);
        back.load(tag);
        back.moveTo(c.position());
        back.aiStep();
        h.assertTrue(back.getRestrictCenter().equals(back.blockPosition()), "through a portal, it looks for its old place");
        BlockPos amethyst = new BlockPos(3, 1, 3);
        h.setBlock(amethyst, Blocks.AMETHYST_BLOCK);
        h.assertTrue(io.github.rowena151.endoverhaul.under.AmethystHush.ring(h.getLevel(), h.absolutePos(amethyst)) == 0 && !c.hushed(), "rung amethyst froze it");
        h.assertTrue(c.getRestrictCenter().equals(h.absolutePos(amethyst)), "it does not come to rung amethyst");
        c.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses")
    public static void aWyrmShadowSwoopsIntoAGlassBottle(GameTestHelper h) {
        WyrmShadow s = wild(h, ModWyrms.WYRM_SHADOW.get(), new Vec3(2.5, 2, 2.5));
        s.setNoAi(true);
        Player p = holding(h, new ItemStack(Items.GLASS_BOTTLE));
        s.addTag(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG);
        h.assertFalse(s.bottle(p, InteractionHand.MAIN_HAND), "a Trial's shadow went into a bottle");
        s.removeTag(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.MOB_TAG);
        h.assertFalse(s.doHurtTarget(p) || s.snapped(), "it bit through the bottle");
        var potion = p.getMainHandItem().get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        h.assertTrue(potion != null && potion.is(net.minecraft.world.item.alchemy.Potions.INVISIBILITY) && s.isRemoved(), "the bottle holds " + p.getMainHandItem());
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "mobuses_guard", timeoutTicks = 200)
    public static void aTendedWyrmsShadowHuntsWhatHuntsAPlayer(GameTestHelper h) {
        Wyrm w = h.spawn(ModWyrms.WYRM.get(), new Vec3(2.5, 3, 2.5));
        w.setNoAi(true);
        WyrmShadow wild = wild(h, ModWyrms.WYRM_SHADOW.get(), new Vec3(1.5, 3, 1.5));
        wild.castBy(w);
        h.assertFalse(wild.isGuard(), "a wild Wyrm's shadow guards people");
        wild.discard();
        w.setTended(w.blockPosition());
        WyrmShadow s = wild(h, ModWyrms.WYRM_SHADOW.get(), new Vec3(2.5, 4, 2.5));
        s.setPersistenceRequired(); // a wild one goes at once when the only players about are other tests', far off
        s.castBy(w);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        s.setTarget(p);
        h.assertTrue(s.isGuard() && s.getTarget() == null, "it hunts a player");
        h.assertFalse(s.bottle(holding(h, new ItemStack(Items.GLASS_BOTTLE)), InteractionHand.MAIN_HAND), "a guard went into a bottle");
        var zombie = h.spawn(EntityType.ZOMBIE, new Vec3(3.5, 1, 3.5));
        zombie.setNoAi(true);
        zombie.setTarget(p);
        boolean[] went = {false};
        h.onEachTick(() -> {
            if (s.getTarget() != zombie) return;
            went[0] = true;
            s.setTarget(p); // as vanilla's own goal does, every few seconds
            h.assertTrue(s.getTarget() == zombie, "a player near made it drop the Zombie");
        });
        h.succeedWhen(() -> {
            h.assertTrue(went[0], "it left the Zombie alone");
            s.discard();
            zombie.discard();
            w.discard();
        });
    }

    @GameTest(template = "empty5", batch = "mobuses_home", timeoutTicks = 100)
    public static void aShadowWithNobodyToHuntCirclesItsWyrm(GameTestHelper h) {
        Wyrm w = h.spawn(ModWyrms.WYRM.get(), new Vec3(2.5, 3, 2.5));
        w.setNoAi(true);
        WyrmShadow s = wild(h, ModWyrms.WYRM_SHADOW.get(), new Vec3(2.5, 4, 2.5));
        s.setPersistenceRequired(); // a wild one goes at once when the only players about are other tests', far off
        s.castBy(w);
        h.succeedWhen(() -> {
            h.assertTrue(((io.github.rowena151.endoverhaul.mixin.PhantomAnchorAccessor) s).endoverhaul$anchor().equals(w.blockPosition().above(6)), "it circles somewhere else");
            s.discard();
            w.discard();
        });
    }

    /** A free Stilled somebody led to {@code at}. */
    private static io.github.rowena151.endoverhaul.stilled.Stilled led(GameTestHelper h, BlockPos at) {
        var s = h.spawn(io.github.rowena151.endoverhaul.registry.ModCityFolk.STILLED.get(), at);
        s.setFree();
        s.setHome(h.absolutePos(at));
        var tag = new net.minecraft.nbt.CompoundTag();
        s.addAdditionalSaveData(tag);
        tag.putBoolean("Settled", true);
        s.readAdditionalSaveData(tag);
        return s;
    }

    private static final BlockPos YARD = new BlockPos(1, 0, 1), YARD_END = new BlockPos(13, 3, 13);

    /** A walled yard of dirt with a plank wall across it. */
    private static void yard(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(YARD, new BlockPos(13, 2, 13))) h.setBlock(p, p.getY() == 2 ? Blocks.COARSE_DIRT : Blocks.DIRT);
        for (int i = 0; i <= 14; i++) for (int y = 3; y <= 5; y++) for (BlockPos p : List.of(new BlockPos(i, y, 0), new BlockPos(i, y, 14), new BlockPos(0, y, i), new BlockPos(14, y, i))) h.setBlock(p, Blocks.OBSIDIAN);
        for (int z = 6; z <= 8; z++) h.setBlock(new BlockPos(9, 3, z), z == 7 ? Blocks.GLASS : Blocks.OAK_PLANKS);
    }

    private static java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> look(GameTestHelper h) {
        var all = new java.util.HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
        for (BlockPos p : BlockPos.betweenClosed(YARD, YARD_END)) all.put(p.immutable(), h.getBlockState(p));
        return all;
    }

    private static long gone(GameTestHelper h, java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> was) {
        return was.entrySet().stream().filter(e -> h.getBlockState(e.getKey()).getBlock() != e.getValue().getBlock()).count();
    }

    private static void blow(GameTestHelper h, Entity by, Vec3 at) {
        Vec3 to = h.absoluteVec(at);
        h.getLevel().explode(by, to.x, to.y, to.z, 2.5F, net.minecraft.world.level.Level.ExplosionInteraction.MOB);
    }

    @GameTest(template = "empty27", batch = "mobuses_blast", timeoutTicks = 6000)
    public static void aFreeStilledBuildsUpWhatACreeperBlewUp(GameTestHelper h) {
        yard(h);
        var was = look(h);
        h.setBlock(new BlockPos(8, 3, 9), Blocks.LANTERN);
        var s = led(h, new BlockPos(4, 3, 4));
        var creeper = h.spawn(EntityType.CREEPER, new BlockPos(8, 3, 7));
        creeper.setNoAi(true);
        h.runAfterDelay(5, () -> {
            blow(h, creeper, new Vec3(8.5, 3.3, 7.5));
            creeper.discard();
            h.assertTrue(gone(h, was) <= 1, "the wall went before the blast was over"); // the lantern is no part of the yard as it was
        });
        h.runAfterDelay(10, () -> {
            long hole = was.entrySet().stream().filter(e -> h.getBlockState(e.getKey()).isAir() && !e.getValue().isAir()).count();
            h.assertTrue(hole > 5, "the blast took only " + hole);
            h.assertTrue(s.remembered() == hole, "it gathered " + s.remembered() + " of " + hole);
            h.assertTrue(h.getEntities(EntityType.ITEM).stream().allMatch(i -> i.getItem().is(Items.LANTERN)) && h.getEntities(EntityType.ITEM).size() <= 1, "blocks it gathered dropped as well");
            h.getEntities(EntityType.ITEM).forEach(Entity::discard);
            h.succeedWhen(() -> {
                s.hurryUp();
                h.assertBlockPresent(Blocks.AIR, new BlockPos(8, 3, 9)); // a lantern dropped, so it must not come back too
                h.assertTrue(gone(h, was) == 0, gone(h, was) + " still missing, " + s.remembered() + " in hand; it is at " + h.relativePos(s.blockPosition()));
                h.assertTrue(s.remembered() == 0 && h.getEntities(EntityType.ITEM).isEmpty(), "it still holds " + s.remembered() + ", or let something fall");
            });
        });
    }

    @GameTest(template = "empty27", batch = "mobuses_blastdrop", timeoutTicks = 100)
    public static void aStilledTakesNothingThatIsYours(GameTestHelper h) {
        yard(h);
        var s = led(h, new BlockPos(4, 3, 4));
        blow(h, h.makeMockPlayer(GameType.SURVIVAL), new Vec3(12.5, 3.3, 12.5));
        h.assertTrue(s.remembered() == 0, "it gathered what a player blew up");
        h.getEntities(EntityType.ITEM).forEach(Entity::discard);
        var creeper = h.spawn(EntityType.CREEPER, new BlockPos(8, 3, 7));
        blow(h, creeper, new Vec3(8.5, 3.3, 7.5));
        creeper.discard();
        h.runAfterDelay(5, () -> {
            int n = s.remembered();
            h.assertTrue(n > 0 && h.getEntities(EntityType.ITEM).isEmpty(), "gathered " + n);
            s.hurt(h.getLevel().damageSources().genericKill(), 1000);
            // the Purpur Blocks are its own, not the yard's
            int dropped = h.getEntities(EntityType.ITEM).stream().filter(i -> !i.getItem().is(Items.PURPUR_BLOCK)).mapToInt(i -> i.getItem().getCount()).sum();
            h.assertTrue(dropped == n || dropped == n - 1, "it died with " + n + " blocks and " + dropped + " fell"); // glass never drops
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "mobuses_cut", timeoutTicks = 1200)
    public static void aHivesCrawlerCutsCaneIntoTheBarrelUnderIt(GameTestHelper h) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
        BlockPos hive = new BlockPos(4, 2, 4), barrel = hive.below(), cane = new BlockPos(7, 1, 6);
        h.setBlock(barrel, Blocks.BARREL);
        h.setBlock(hive, io.github.rowena151.endoverhaul.registry.ModCrawlers.CHORUS_HIVE.get());
        h.setBlock(cane.below().east(), Blocks.WATER);
        for (int i = 0; i < 3; i++) h.setBlock(cane.above(i), Blocks.SUGAR_CANE);
        var c = h.spawn(io.github.rowena151.endoverhaul.registry.ModCrawlers.CHORUS_CRAWLER.get(), new BlockPos(5, 1, 5));
        c.setHive(h.absolutePos(hive), true);
        h.succeedWhen(() -> {
            var in = (net.minecraft.world.level.block.entity.BarrelBlockEntity) h.getBlockEntity(barrel);
            h.assertTrue(in.countItem(Items.SUGAR_CANE) == 2, "in the barrel " + in.countItem(Items.SUGAR_CANE) + ", in its jaws " + c.cut() + " at " + h.relativePos(c.blockPosition()));
            h.assertBlockPresent(Blocks.SUGAR_CANE, cane);
            h.assertBlockPresent(Blocks.AIR, cane.above());
        });
    }

    private static io.github.rowena151.endoverhaul.rasp.Rasp friendly(GameTestHelper h, Vec3 at) {
        var r = io.github.rowena151.endoverhaul.registry.ModMoult.RASP.get().create(h.getLevel());
        Vec3 from = h.absoluteVec(at);
        r.setPos(from.x, from.y, from.z);
        h.assertTrue(r.cling(from, new Vec3(0, -3, 0)), "nothing to lie on");
        var tag = new net.minecraft.nbt.CompoundTag();
        r.addAdditionalSaveData(tag);
        tag.putUUID("Friend", java.util.UUID.randomUUID());
        tag.put("Home", net.minecraft.core.GlobalPos.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, net.minecraft.core.GlobalPos.of(h.getLevel().dimension(), r.blockPosition())).getOrThrow());
        r.readAdditionalSaveData(tag);
        r.setPersistenceRequired();
        h.getLevel().addFreshEntity(r);
        return r;
    }

    @GameTest(template = "empty27", batch = "mobuses_copper", timeoutTicks = 3000)
    public static void aFriendlyRaspScrapesCopperButNotWaxed(GameTestHelper h) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        List<BlockPos> copper = List.of(new BlockPos(5, 0, 5), new BlockPos(6, 0, 5), new BlockPos(6, 1, 7));
        for (BlockPos p : copper) h.setBlock(p, Blocks.WEATHERED_COPPER);
        h.setBlock(new BlockPos(5, 0, 6), Blocks.WAXED_OXIDIZED_COPPER);
        var r = friendly(h, new Vec3(2.5, 1.5, 2.5));
        // whoever fed it still holds the rest of its food: a wild one waits for that, a friend's works on
        var feeder = h.makeMockServerPlayerInLevel();
        feeder.setGameMode(GameType.CREATIVE);
        feeder.moveTo(h.absoluteVec(new Vec3(1.5, 1, 7.5)));
        feeder.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModMoult.DRAGON_SLOUGH_ITEM.get()));
        h.succeedWhen(() -> {
            for (BlockPos p : copper) h.assertBlockPresent(Blocks.COPPER_BLOCK, p);
            h.assertBlockPresent(Blocks.WAXED_OXIDIZED_COPPER, new BlockPos(5, 0, 6));
            r.discard();
            h.getLevel().getServer().getPlayerList().remove(feeder);
        });
    }

    @GameTest(template = "empty27", batch = "mobuses_scute", timeoutTicks = 1200)
    public static void aFriendlyRaspScrapesAScuteOffAnArmadillo(GameTestHelper h) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        for (int i = 0; i < 9; i++) for (BlockPos p : List.of(new BlockPos(i, 1, 0), new BlockPos(i, 1, 8), new BlockPos(0, 1, i), new BlockPos(8, 1, i))) h.setBlock(p, Blocks.STONE_BRICK_WALL);
        var a = h.spawn(EntityType.ARMADILLO, new BlockPos(6, 1, 6));
        var r = friendly(h, new Vec3(2.5, 1.5, 2.5));
        h.runAfterDelay(20, () -> h.assertTrue(r.toArmadillo(h.getLevel()), "it finds no way to the Armadillo: scared " + a.isScared() + " at " + h.relativePos(a.blockPosition())));
        h.succeedWhen(() -> {
            h.assertTrue(h.getEntities(EntityType.ITEM).stream().anyMatch(i -> i.getItem().is(Items.ARMADILLO_SCUTE)), "no scute yet; it lies at " + h.relativePos(r.blockPosition()) + " in mode " + r.mode());
            r.discard();
            a.discard();
        });
    }
}
