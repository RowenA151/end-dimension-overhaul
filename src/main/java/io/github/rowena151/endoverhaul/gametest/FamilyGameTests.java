package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.combat.FightBack;
import io.github.rowena151.endoverhaul.config.FamilyConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.entity.WyrmEggBlock;
import io.github.rowena151.endoverhaul.entity.WyrmNests;
import io.github.rowena151.endoverhaul.family.Family;
import io.github.rowena151.endoverhaul.home.BigHomes;
import io.github.rowena151.endoverhaul.home.BroodGifts;
import io.github.rowena151.endoverhaul.home.BroodHeartBlock;
import io.github.rowena151.endoverhaul.home.HomeKind;
import io.github.rowena151.endoverhaul.home.Homes;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModHomes;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.registry.ModSkyfish;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.registry.ModWaterKin;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.registry.ModYoungDragons;
import io.github.rowena151.endoverhaul.waterkin.WaterKin;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import io.github.rowena151.endoverhaul.young.YoungDragons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Young ones for every creature that should have them (Rowen 2026-12-25): bred by hand ({@link Family}), or raised at a dragon's nest ({@link BroodGifts}). */
@GameTestHolder("endoverhaul")
@PrefixGameTestTemplate(false)
public final class FamilyGameTests {
    private FamilyGameTests() {}

    private static final Vec3 MIDDLE = new Vec3(7.5, 2, 7.5);

    /** A walled pen with a floor of End Stone, filled with {@code inside}. */
    private static void pen(GameTestHelper h, Block inside) {
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 14, 12, 14)) {
            boolean wall = p.getX() == 0 || p.getZ() == 0 || p.getX() == 14 || p.getZ() == 14 || p.getY() == 12;
            h.setBlock(p, p.getY() == 1 ? Blocks.END_STONE : wall ? Blocks.GLASS : inside);
        }
    }

    /** The first item of the creature's food tag. */
    private static ItemStack food(String tag) {
        TagKey<Item> key = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("endoverhaul", tag));
        return new ItemStack(BuiltInRegistries.ITEM.getTag(key).orElseThrow().get(0), 8);
    }

    /** Two of {@code type}, fed by a player's hand, have one young one between them; it is small, theirs for good, and grows. */
    private static void bred(GameTestHelper h, EntityType<? extends Mob> type, Block inside, String tag) {
        pen(h, inside);
        double y = inside == Blocks.WATER || type.getCategory() == net.minecraft.world.entity.MobCategory.AMBIENT ? 5 : 2;
        Mob a = h.spawn(type, new Vec3(6, y, 7.5)), b = h.spawn(type, new Vec3(9, y, 7.5));
        a.setPersistenceRequired();
        b.setPersistenceRequired();
        ServerPlayer p = TestPlayers.survivor(h, MIDDLE.add(0, 0, 3));
        ItemStack food = food(tag);
        p.setItemInHand(InteractionHand.MAIN_HAND, food);
        h.runAfterDelay(5, () -> {
            for (Mob m : List.of(a, b)) {
                int had = food.getCount();
                m.interact(p, InteractionHand.MAIN_HAND);
                h.assertTrue(Family.of(m).inLove() && food.getCount() == had - 1, type + " took no food (in love: " + Family.of(m).inLove() + ", " + food.getCount() + " of " + had + " left)");
            }
            int had = food.getCount();
            a.interact(p, InteractionHand.MAIN_HAND);
            h.assertTrue(food.getCount() == had, "one that courts ate again");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.moveTo(p.getX(), p.getY() + 40, p.getZ());
            p.setNoGravity(true);
        });
        AABB pen = new AABB(h.absolutePos(BlockPos.ZERO)).expandTowards(15, 13, 15).inflate(2);
        h.succeedWhen(() -> {
            List<? extends Mob> young = h.getLevel().getEntities(type, pen, Mob::isBaby);
            h.assertTrue(young.size() == 1, type + ": " + young.size() + " young ones");
            Mob c = young.get(0);
            h.assertTrue(c.isPersistenceRequired(), "a young one bred by hand may vanish");
            h.assertTrue(c.getBbHeight() < 0.7 * Math.max(a.getBbHeight(), b.getBbHeight()), "it is as large as its parents: " + c.getBbHeight() + " beside " + a.getBbHeight());
            h.assertFalse(Family.of(a).inLove() || Family.of(b).inLove() || Family.of(a).age() <= 0, "its parents court on");
            h.assertFalse(FightBack.may(c, a), "a young one fights");
            // kept through a save, and its age with it
            Mob back = type.create(h.getLevel());
            CompoundTag saved = c.saveWithoutId(new CompoundTag());
            back.load(saved);
            h.assertTrue(back.isBaby() && Family.of(back).age() == Family.of(c).age() && back.getBbHeight() < 0.7 * a.getBbHeight() + 0.01, "loaded again it is grown");
            // fed, it grows sooner; grown, it is as large as any
            int age = Family.of(c).age();
            Family.of(c).eat(null);
            h.assertTrue(Family.of(c).age() > age, "food does not help it grow");
            Family.of(c).setAge(-1);
            Family.of(c).tick();
            h.assertTrue(!c.isBaby() && c.getBbHeight() > 0.7 * a.getBbHeight(), "it never grew up");
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void shardmolesHaveYoung(GameTestHelper h) {
        bred(h, ModPrey.SHARDMOLE.get(), Blocks.AIR, "shardmole_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void stormShardmolesHaveYoung(GameTestHelper h) {
        bred(h, ModVariants.STORM_SHARDMOLE.get(), Blocks.AIR, "shardmole_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void chorusMothsHaveYoung(GameTestHelper h) {
        bred(h, ModPrey.CHORUS_MOTH.get(), Blocks.AIR, "chorus_moth_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void knucklebonesHaveYoung(GameTestHelper h) {
        bred(h, ModBoneShoals.KNUCKLEBONE.get(), Blocks.AIR, "knucklebone_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void eggshellKnucklebonesHaveYoung(GameTestHelper h) {
        bred(h, ModVariants.EGGSHELL_KNUCKLEBONE.get(), Blocks.AIR, "knucklebone_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void raspsHaveYoung(GameTestHelper h) {
        bred(h, ModMoult.RASP.get(), Blocks.AIR, "rasp_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void skyraysHaveYoung(GameTestHelper h) {
        bred(h, ModSkyfish.SKYRAY.get(), Blocks.AIR, "fish_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void moonfishHaveYoung(GameTestHelper h) {
        bred(h, ModSkyfish.MOONFISH.get(), Blocks.AIR, "fish_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void skylancesHaveYoung(GameTestHelper h) {
        bred(h, ModSkyfish.SKYLANCE.get(), Blocks.AIR, "fish_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void gloamfishHaveYoung(GameTestHelper h) {
        bred(h, ModSkyfish.GLOAMFISH.get(), Blocks.AIR, "fish_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void tideraysHaveYoung(GameTestHelper h) {
        bred(h, ModWaterKin.TIDERAY.get(), Blocks.WATER, "fish_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void bellfishHaveYoung(GameTestHelper h) {
        bred(h, ModWaterKin.BELLFISH.get(), Blocks.WATER, "fish_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void deepwispsHaveYoung(GameTestHelper h) {
        bred(h, ModWaterKin.DEEPWISP.get(), Blocks.WATER, "fish_breeding_food");
    }

    @GameTest(template = "empty27", timeoutTicks = 500)
    public static void reedlancesHaveYoung(GameTestHelper h) {
        bred(h, ModWaterKin.REEDLANCE.get(), Blocks.WATER, "fish_breeding_food");
    }

    /** A young one from a bucket is as young as it went in. */
    @GameTest(template = "empty5")
    public static void aBucketKeepsAYoungOneYoung(GameTestHelper h) {
        WaterKin f = ModWaterKin.BELLFISH.get().create(h.getLevel()), out = ModWaterKin.BELLFISH.get().create(h.getLevel());
        f.family().setAge(-777);
        ItemStack bucket = f.getBucketItemStack();
        f.saveToBucketTag(bucket);
        out.loadFromBucketTag(bucket.get(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA).copyTag());
        h.assertTrue(out.isBaby() && out.family().age() == -777, "out of the bucket its age is " + out.family().age());
        h.succeed();
    }

    /** Shut in, a Knucklebone takes nothing and says why; it looks out for the fish held out to it, a plain cod too, and eats then. */
    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aShutKnuckleboneLooksOutForFood(GameTestHelper h) {
        pen(h, Blocks.AIR);
        ServerLevel level = h.getLevel();
        Knucklebone crab = h.spawn(ModBoneShoals.KNUCKLEBONE.get(), MIDDLE);
        crab.setPersistenceRequired();
        crab.hide(100_000);
        ServerPlayer p = TestPlayers.survivor(h, MIDDLE.add(0, 0, 2));
        ItemStack cod = new ItemStack(net.minecraft.world.item.Items.COD, 8);
        p.setItemInHand(InteractionHand.MAIN_HAND, cod);
        crab.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue("shut".equals(crab.family().refusal(level)) && cod.getCount() == 8, "shut in it says " + crab.family().refusal(level) + ", " + cod.getCount() + " cod left");
        h.succeedWhen(() -> {
            h.assertTrue(crab.family().refusal(level) == null, "it still says " + crab.family().refusal(level));
            crab.interact(p, InteractionHand.MAIN_HAND);
            h.assertTrue(cod.getCount() == 7 && crab.family().inLove(), "out of its house it takes no cod");
            h.assertTrue("love".equals(crab.family().refusal(level)), "fed, it says " + crab.family().refusal(level));
            crab.family().setAge(500);
            crab.family().load(crab.saveWithoutId(new CompoundTag()));
            h.assertTrue("rests".equals(crab.family().refusal(level)), "at rest it says " + crab.family().refusal(level));
        });
    }

    /** Whatever a creature may answer has its line. */
    @GameTest(template = "empty5")
    public static void everyRefusalHasItsLine(GameTestHelper h) {
        for (String why : List.of("shut", "coming", "dug_in", "full", "dry", "busy", "love", "rests", "crowd", "wild", "young"))
            h.assertTrue(net.minecraft.locale.Language.getInstance().has("message.endoverhaul.family." + why), "no line for " + why);
        h.succeed();
    }

    /** Killed, a young one leaves nothing. */
    @GameTest(template = "empty5")
    public static void aYoungOneLeavesNothing(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 0, 2), Blocks.END_STONE);
        Mob m = h.spawn(ModBoneShoals.KNUCKLEBONE.get(), new Vec3(2.5, 1, 2.5));
        m.setPersistenceRequired();
        m.setBaby(true);
        m.kill();
        h.runAfterDelay(25, () -> {
            h.assertEntityNotPresent(EntityType.ITEM);
            h.assertEntityNotPresent(EntityType.EXPERIENCE_ORB);
            h.succeed();
        });
    }

    /** Two tended Wyrms, each fed, dance and lay one egg, tended as they are; a wild one takes no food. */
    @GameTest(template = "empty27", timeoutTicks = 1200, batch = "family_wyrms")
    public static void tendedWyrmsLayWhenFed(GameTestHelper h) {
        pen(h, Blocks.AIR);
        ServerLevel level = h.getLevel();
        BlockPos home = h.absolutePos(new BlockPos(7, 2, 7));
        Wyrm a = h.spawn(ModWyrms.WYRM.get(), new Vec3(5.5, 3, 7.5)), b = h.spawn(ModWyrms.WYRM.get(), new Vec3(9.5, 3, 7.5));
        a.setPersistenceRequired();
        b.setPersistenceRequired();
        h.assertFalse(WyrmNests.court(level, a), "a wild Wyrm courts for food");
        a.setTended(home);
        b.setTended(home);
        ServerPlayer p = TestPlayers.survivor(h, MIDDLE);
        ItemStack food = food("wyrm_breeding_food");
        p.setItemInHand(InteractionHand.MAIN_HAND, food);
        a.interact(p, InteractionHand.MAIN_HAND);
        h.runAfterDelay(FamilyConfig.loveTicks() - 60, () -> { // long after the first, and it still works
            b.interact(p, InteractionHand.MAIN_HAND);
            h.assertTrue(food.getCount() == 6, food.getCount() + " of 8 left after two were fed");
        });
        a.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(food.getCount() == 7, "one that courts ate again");
        h.succeedWhen(() -> {
            List<BlockPos> eggs = new ArrayList<>();
            for (BlockPos q : BlockPos.betweenClosed(home.offset(-6, -1, -6), home.offset(6, 8, 6)))
                if (level.getBlockState(q).is(ModWyrms.WYRM_EGG.get())) eggs.add(q.immutable());
            h.assertTrue(eggs.size() == 1, eggs.size() + " eggs");
            h.assertTrue(level.getBlockState(eggs.get(0)).getValue(WyrmEggBlock.TENDED), "their egg is a wild one");
            h.assertFalse(WyrmNests.court(level, a), "it lays again at once");
        });
    }

    private static BlockPos nest(GameTestHelper h, Homes.Home home) {
        pen(h, Blocks.AIR);
        BlockPos at = h.absolutePos(new BlockPos(7, 2, 7));
        h.getLevel().setBlock(at, ModHomes.BROOD_HEART.get().defaultBlockState().setValue(BroodHeartBlock.KIND, home.kind), Block.UPDATE_ALL);
        Homes.get(h.getLevel()).laid(home, at, at);
        return at;
    }

    /** Lays the whole meal on the heart at {@code at}, by a player's hand. */
    private static void feed(GameTestHelper h, ServerLevel level, BlockPos at, ServerPlayer p) {
        ItemStack food = food("young_dragon_food");
        food.setCount(FamilyConfig.heartFood() + 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, food);
        for (int i = 0; i < FamilyConfig.heartFood() + 2; i++) {
            if (i == FamilyConfig.heartFood() - 1) h.assertTrue("fed".equals(BroodGifts.says(level, at).key()), "not fed enough, it says " + BroodGifts.says(level, at));
            level.getBlockState(at).useItemOn(food, level, p, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
        }
        h.assertTrue(food.getCount() == 2, "it took " + (FamilyConfig.heartFood() + 2 - food.getCount()) + " pieces, not " + FamilyConfig.heartFood());
        h.assertTrue("due".equals(BroodGifts.says(level, at).key()), "fed, it says " + BroodGifts.says(level, at));
    }

    /** A Veilwing's fed heart brings one Eyas in its down; its parent comes for whoever hurts it, and it leaves with the heart. */
    @GameTest(template = "empty27", timeoutTicks = 500, batch = "family_veilwing")
    public static void aVeilwingsHeartRaisesAnEyas(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Homes homes = Homes.get(level);
        homes.forget("test/young");
        Homes.Home home = homes.of("test/young", HomeKind.VEILWING, 1);
        BlockPos at = nest(h, home);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(5.5, 2, 7.5));
        feed(h, level, at, p);
        BroodGifts.hasten(level, at);
        AABB about = new AABB(at).inflate(40);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(level.getEntities(ModYoungDragons.YOUNG_DRAGON.get(), about, d -> true).size() == 1, "no Eyas came"))
                .thenExecute(() -> {
                    YoungDragon d = level.getEntities(ModYoungDragons.YOUNG_DRAGON.get(), about, x -> true).get(0);
                    h.assertTrue(d.isVeil() && at.equals(d.heart()) && YoungDragons.belongs(level, d), "it is not the Veilwing's of this nest");
                    h.assertTrue("raises".equals(BroodGifts.says(level, at).key()), "its nest says " + BroodGifts.says(level, at));
                    ItemStack more = food("young_dragon_food");
                    h.assertFalse(BroodGifts.offer(level, at, more, p), "it takes food for a second one");
                    YoungDragon back = ModYoungDragons.YOUNG_DRAGON.get().create(level);
                    back.load(d.saveWithoutId(new CompoundTag()));
                    h.assertTrue(back.isVeil() && at.equals(back.heart()), "saved and loaded it has lost its nest");
                    Homes again = Homes.load(homes.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
                    h.assertTrue(again.byHeart(at) != null, "the nest was not saved");
                    var parent = BigHomes.bring(level, home, ModSkyLife.SKY_DRAGON.get(), i -> h.absoluteVec(new Vec3(7.5, 50, 7.5))).get(0);
                    var peace = level.getDifficulty();
                    level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                    try {
                        BroodGifts.hurt(level, d, p);
                        h.assertTrue(parent.isHunting(), "its parent lets them hurt it");
                    } finally {
                        level.getServer().setDifficulty(peace, true);
                        parent.discard();
                    }
                    level.removeBlock(at, false);
                    h.assertFalse(YoungDragons.belongs(level, d), "it stays though its nest is over");
                    d.discard();
                    homes.forget("test/young");
                }).thenSucceed();
    }

    /** An Elder Wyrm's fed heart brings a Wyrm Egg that may be taken; then it rests. */
    @GameTest(template = "empty27", timeoutTicks = 500, batch = "family_elder")
    public static void anElderWyrmsHeartBringsAnEgg(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Homes homes = Homes.get(level);
        homes.forget("test/egg");
        Homes.Home home = homes.of("test/egg", HomeKind.ELDER_WYRM, 1);
        BlockPos at = nest(h, home);
        feed(h, level, at, TestPlayers.survivor(h, new Vec3(5.5, 2, 7.5)));
        BroodGifts.hasten(level, at);
        h.succeedWhen(() -> {
            int eggs = 0;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -2, -4), at.offset(4, 2, 4)))
                if (level.getBlockState(q).is(ModWyrms.WYRM_EGG.get()) && level.getBlockState(q).getValue(WyrmEggBlock.TENDED)) eggs++;
            h.assertTrue(eggs == 1, eggs + " eggs by the heart");
            h.assertTrue("rests".equals(BroodGifts.says(level, at).key()), "its nest says " + BroodGifts.says(level, at));
            // with its owner gone it takes nothing
            home.state().lose(0, level.getGameTime());
            h.assertFalse(BroodGifts.offer(level, at, food("young_dragon_food"), h.getLevel().getRandomPlayer()), "a dead one's heart takes food");
            homes.forget("test/egg");
        });
    }

    /** A Ragwing's heart, in its own nest in the End, raises a pale one. */
    @GameTest(template = "empty5", timeoutTicks = 400, batch = "wildDragonYoung")
    public static void aRagwingsHeartRaisesAnEyas(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        var l = EndLattice.get(end.getServer());
        Domain w = WildDragonGameTests.someWildNest(l);
        Homes homes = Homes.get(end);
        homes.forget(Homes.ragwing(w.key()));
        ClusterDragon parent = WildDragonGameTests.raise(end, w, l.settings().endScale());
        BlockPos at = null;
        Entity young = null;
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(2.5, 2, 2.5));
        try {
            parent.setNoAi(true);
            at = homes.peek(Homes.ragwing(w.key())).heart();
            feed(h, end, at, p);
            BroodGifts.hasten(end, at);
            for (int i = 0; i < 3 && "due".equals(BroodGifts.says(end, at).key()); i++) end.getBlockState(at).tick(end, at, end.random);
            var all = end.getEntities(ModYoungDragons.YOUNG_DRAGON.get(), new AABB(at).inflate(12), d -> true);
            h.assertTrue(all.size() == 1, all.size() + " Eyases by a Ragwing's heart, which says " + BroodGifts.says(end, at));
            young = all.get(0);
            h.assertFalse(all.get(0).isVeil(), "a Ragwing raised a Veilwing's");
            h.assertTrue(YoungDragons.belongs(end, all.get(0)), "it does not belong to the nest");
        } finally {
            if (young != null) young.discard();
            parent.discard();
            if (at != null) end.removeBlock(at, false);
            homes.forget(Homes.ragwing(w.key()));
        }
        h.succeed();
    }
}
