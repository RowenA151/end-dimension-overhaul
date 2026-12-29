package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.home.BigHomes;
import io.github.rowena151.endoverhaul.home.BroodHeartBlock;
import io.github.rowena151.endoverhaul.home.HomeKind;
import io.github.rowena151.endoverhaul.home.HomeState;
import io.github.rowena151.endoverhaul.home.HomeTie;
import io.github.rowena151.endoverhaul.home.Homes;
import io.github.rowena151.endoverhaul.lattice.Domain;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModHomes;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Brood Hearts (Rowen 2026-12-23): what has a nest comes back to it, until a player destroys the heart in it. */
@GameTestHolder("endoverhaul")
@PrefixGameTestTemplate(false)
public class BroodHeartGameTests {
    private static BlockState heart(HomeKind kind) {
        return ModHomes.BROOD_HEART.get().defaultBlockState().setValue(BroodHeartBlock.KIND, kind);
    }

    /** A Ragwing's nest gets one heart; the domain comes back only while it is whole, and another heart starts the wait anew. */
    @GameTest(template = "empty5", timeoutTicks = 400, batch = "wildDragonHeart")
    public static void aRagwingComesBackOnlyWhileItsHeartIsWhole(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        var l = EndLattice.get(end.getServer());
        Domain w = WildDragonGameTests.someWildNest(l);
        Homes homes = Homes.get(end);
        homes.forget(Homes.ragwing(w.key()));
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        ClusterDragon d = WildDragonGameTests.raise(end, w, l.settings().endScale()), next = null;
        BlockPos at = null;
        try {
            h.assertTrue(d != null, "no wild dragon rose over the nest");
            d.setNoAi(true);
            Homes.Home home = homes.peek(Homes.ragwing(w.key()));
            h.assertTrue(home != null && home.heart() != null, "the nest has no heart");
            at = home.heart();
            BlockPos nest = home.nest();
            h.assertTrue(end.getBlockState(at).is(ModHomes.BROOD_HEART.get()) && end.getBlockState(at).getValue(BroodHeartBlock.KIND) == HomeKind.RAGWING, "there is " + end.getBlockState(at));
            double off = Math.hypot(at.getX() - nest.getX(), at.getZ() - nest.getZ());
            h.assertTrue(off > 3 && off < EndOverhaulConfig.wildNestRadius(), "the heart lies " + off + " from the middle, where the dragon does");
            h.assertTrue(homes.pulse(end, at).owner() == BroodHeartBlock.Owner.LIVING, "a living Ragwing's heart is not alive");
            d.remove(Entity.RemovalReason.KILLED);
            long now = end.getGameTime(), back = EndOverhaulConfig.wildReturnTicks();
            reg.setState(w, DomainState.ACTIVE, now);
            reg.setState(w, DomainState.SLAIN, now - back / 2);
            var pulse = homes.pulse(end, at);
            h.assertTrue(pulse.owner() == BroodHeartBlock.Owner.WAITING && Math.abs(pulse.near() - 0.5) < 0.01, "half way through the wait it says " + pulse);
            // broken: nobody, however long
            end.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(homes.ragwingEnded(w.key()), "a nest without its heart is not over");
            reg.setState(w, DomainState.ACTIVE, now);
            reg.setState(w, DomainState.SLAIN, now - back * 10);
            ClusterFights.tickReturns(end);
            h.assertTrue(reg.peek(w).state() == DomainState.SLAIN, "a Ragwing came back to a nest with no heart");
            // a heart of another kind does nothing; one of its own brings the nest back, after the whole wait
            h.assertTrue(homes.plant(HomeKind.VEILWING, at, 8, now) == null, "a Veilwing's heart took a Ragwing's nest");
            ModHomes.BROOD_HEART.get().setPlacedBy(end, at, heart(HomeKind.RAGWING), null, ItemStack.EMPTY);
            h.assertTrue(at.equals(home.heart()) && homes.pulse(end, at).owner() == BroodHeartBlock.Owner.WAITING && homes.pulse(end, at).near() < 0.01, "the new heart says " + homes.pulse(end, at));
            ClusterFights.tickReturns(end);
            h.assertTrue(reg.peek(w).state() == DomainState.SLAIN, "it came back at once to the new heart");
            home.state().restart(now - back - 1);
            ClusterFights.tickReturns(end);
            h.assertTrue(reg.peek(w).state() == DomainState.ACTIVE, "nobody came to the new heart after the wait");
            next = ClusterFights.ensureWild(end, w, false);
            h.assertTrue(next != null, "the nest raised no new dragon");
        } finally {
            reg.setState(w, DomainState.ACTIVE, end.getGameTime());
            if (d != null && !d.isRemoved()) d.discard();
            if (next != null && !next.isRemoved()) next.discard();
            if (at != null) end.removeBlock(at, false);
            homes.forget(Homes.ragwing(w.key()));
        }
        h.succeed();
    }

    /** One Veilwing to a nest, the same one each time, as hurt as it was left; killed, its nest is empty until the wait is over. */
    @GameTest(template = "empty5", batch = "brood_veilwing")
    public static void aVeilwingIsTheSameOneEachTime(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Homes homes = Homes.get(level);
        String key = "test/veilwing";
        homes.forget(key);
        Homes.Home home = homes.of(key, HomeKind.VEILWING, 1);
        Vec3 up = h.absoluteVec(new Vec3(2.5, 60, 2.5));
        SkyDragon d = null;
        try {
            d = one(h, home, up);
            h.assertTrue(BigHomes.bring(level, home, ModSkyLife.SKY_DRAGON.get(), i -> up.add(0, 40, 0)).isEmpty(), "there are two of it");
            d.setHealth(41);
            second(d);
            d.discard();
            d = one(h, home, up);
            h.assertTrue(d.getHealth() == 41, "its wounds healed while nobody looked: " + d.getHealth());
            d.setHealth(0);
            d.die(level.damageSources().generic());
            d.discard();
            h.assertTrue(BigHomes.bring(level, home, ModSkyLife.SKY_DRAGON.get(), i -> up).isEmpty(), "another came at once");
            home.state().restart(level.getGameTime() - HomeKind.VEILWING.returnTicks());
            d = one(h, home, up);
            h.assertTrue(d.getHealth() == d.getMaxHealth(), "the next one came hurt");
            // named, it is the player's, and stays; its nest waits for another
            d.setCustomName(Component.literal("Kept"));
            second(d);
            h.assertFalse(home.state().lived(), "a named one still counts as the nest's");
        } finally {
            if (d != null) d.discard();
            homes.forget(key);
        }
        h.succeed();
    }

    private static SkyDragon one(GameTestHelper h, Homes.Home home, Vec3 at) {
        List<SkyDragon> got = BigHomes.bring(h.getLevel(), home, ModSkyLife.SKY_DRAGON.get(), i -> at);
        h.assertTrue(got.size() == 1, got.size() + " came from the nest of one");
        return got.get(0);
    }

    /** Ticks {@code d} up to its next whole second, when it tells its nest how it is. */
    private static void second(Entity d) {
        do {
            d.tickCount++;
            d.tick();
        } while (d.tickCount % 20 != 0);
    }

    /** Whoever breaks a living Veilwing's heart has it after them, even if it was away. */
    @GameTest(template = "empty5", batch = "brood_anger")
    public static void theOwnerComesForWhoeverBreaksItsHeart(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Homes homes = Homes.get(level);
        String key = "test/anger";
        homes.forget(key);
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        var thief = h.makeMockPlayer(GameType.SURVIVAL);
        thief.moveTo(at.getX() + 1.5, at.getY(), at.getZ() + 0.5);
        var peace = level.getDifficulty();
        level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        Homes.Home home = homes.of(key, HomeKind.VEILWING, 1);
        SkyDragon d = null;
        try {
            level.setBlock(at, heart(HomeKind.VEILWING), Block.UPDATE_ALL);
            homes.laid(home, at, at);
            d = one(h, home, h.absoluteVec(new Vec3(2.5, 60, 2.5)));
            h.assertFalse(d.isHunting(), "it hunts before anyone touched its nest");
            level.getBlockState(at).getBlock().playerWillDestroy(level, at, level.getBlockState(at), thief);
            level.removeBlock(at, false);
            h.assertTrue(d.isHunting(), "it lets them break its heart");
            h.assertTrue(home.state().ended() && home.state().lived(), "the nest is not over, or its owner died with the heart");
        } finally {
            level.getServer().setDifficulty(peace, true);
            if (d != null) d.discard();
            thief.discard();
            homes.forget(key);
        }
        h.succeed();
    }

    /**
     * An Elder Wyrm stays its nest's while somebody only rides it, borrows it or carries it through a save. Tamed, it is
     * lost to the nest at once. Where the nest sent it out anew while it was away, one of the two goes.
     */
    @GameTest(template = "empty5", batch = "brood_tie")
    public static void anElderWyrmIsItsNestsUntilItIsTamed(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Homes homes = Homes.get(level);
        String key = "test/tie";
        homes.forget(key);
        Homes.Home home = homes.of(key, HomeKind.ELDER_WYRM, 1);
        var type = ModElderWyrms.ELDER_WYRM.get();
        Vec3 up = h.absoluteVec(new Vec3(2.5, 30, 2.5));
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        List<Entity> all = new java.util.ArrayList<>(List.of(p));
        try {
            var w = BigHomes.bring(level, home, type, i -> up).get(0);
            all.add(w);
            p.moveTo(up);
            w.mobInteract(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            h.assertTrue(p.getVehicle() == w && HomeTie.keep(w) && home.state().lived(), "ridden, it is lost to its nest");
            p.stopRiding();
            h.assertTrue(HomeTie.keep(w) && home.state().lived() && !w.shouldBeSaved(), "a wild one that was ridden is lost to its nest, or kept for good");

            // half tamed, it is gone when the player leaves: the one its nest sends next still knows
            w.setTrust(2);
            h.assertTrue(HomeTie.keep(w), "it is gone");
            var reg = level.registryAccess();
            var twice = Homes.load(homes.save(new net.minecraft.nbt.CompoundTag(), reg), reg).save(new net.minecraft.nbt.CompoundTag(), reg);
            h.assertTrue(twice.getList("homes", net.minecraft.nbt.Tag.TAG_COMPOUND).stream().map(t -> (net.minecraft.nbt.CompoundTag) t)
                    .anyMatch(t -> t.getString("key").equals(key) && t.getIntArray("trust")[0] == 2), "what it was fed is not saved with its nest");
            w.discard();
            w = BigHomes.bring(level, home, type, i -> up).get(0);
            all.add(w);
            h.assertTrue(w.trust() == 2, "its nest forgot the Coral Dust it was fed: " + w.trust());

            // borrowed: nobody else comes, also when it can't be found
            w.tame(p);
            HomeTie.lend(w, level.getGameTime() + 1000);
            h.assertTrue(HomeTie.keep(w) && home.state().lived(), "a lent one is lost to its nest");
            var saved = w.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            w.discard();
            h.assertTrue(BigHomes.bring(level, home, type, i -> up).isEmpty(), "another came while it is lent");
            HomeTie.lend(w, 0); // the time is up while it is in unloaded land
            var second = BigHomes.bring(level, home, type, i -> up);
            h.assertTrue(second.size() == 1, "nobody came after the lending");
            all.add(second.get(0));

            // the first one is loaded again, its lending over: there are two, and it goes
            var back = type.create(level);
            back.load(saved);
            back.getPersistentData().remove(io.github.rowena151.endoverhaul.skylayer.SkyRuntime.LENT_TAG);
            back.setTame(false, true);
            all.add(back);
            h.assertTrue(HomeTie.home(back) == home, "its nest was not saved with it");
            h.assertTrue(!HomeTie.keep(back) && back.isRemoved() && home.state().lived(), "one nest has two of the same");

            // tamed: lost to the nest from then on, wherever it goes
            var mine = second.get(0);
            mine.tame(p);
            mine.setPersistenceRequired();
            h.assertTrue(HomeTie.keep(mine) && !mine.isRemoved() && !home.state().lived() && HomeTie.home(mine) == null, "a tamed one still counts as its nest's");
            h.assertTrue(BigHomes.bring(level, home, type, i -> up).isEmpty(), "another came at once");
            // one that was away in its rider's save the while is no reason for the next to know anybody
            var late = type.create(level);
            late.load(saved);
            late.getPersistentData().remove(io.github.rowena151.endoverhaul.skylayer.SkyRuntime.LENT_TAG);
            late.setTame(false, true);
            all.add(late);
            p.moveTo(up);
            late.moveTo(up.x, up.y, up.z);
            p.startRiding(late, true);
            h.assertTrue(late.trust() == 2 && HomeTie.keep(late), "it lost its rider's trust, or left under them");
            p.stopRiding();
            home.state().restart(level.getGameTime() - HomeKind.ELDER_WYRM.returnTicks());
            var next = BigHomes.bring(level, home, type, i -> up.add(0, 20, 0));
            all.addAll(next);
            h.assertTrue(next.size() == 1, "with a tamed one about, no other ever comes");
            h.assertTrue(next.get(0).trust() == 0, "a new one knows somebody already");
        } finally {
            p.stopRiding();
            all.forEach(Entity::discard);
            homes.forget(key);
        }
        h.succeed();
    }

    /** Only Silk Touch takes a heart whole, and it stays the heart of its kind. No blast breaks one. */
    @GameTest(template = "empty5")
    public static void onlySilkTouchMovesAHeart(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        for (HomeKind kind : HomeKind.values()) {
            BlockState s = heart(kind);
            h.assertTrue(Block.getDrops(s, level, at, null, null, new ItemStack(Items.DIAMOND_PICKAXE)).isEmpty(), "a plain pickaxe takes a heart");
            List<ItemStack> got = Block.getDrops(s, level, at, null, null, silk);
            h.assertTrue(got.size() == 1 && ItemStack.isSameItemSameComponents(got.get(0), BroodHeartBlock.of(ModHomes.BROOD_HEART_ITEM.get(), kind)), "Silk Touch on a " + kind + "'s heart gave " + got);
        }
        level.setBlock(at, heart(HomeKind.ELDER_WYRM), Block.UPDATE_ALL);
        level.explode(null, at.getX() + 1.5, at.getY() + 0.5, at.getZ() + 0.5, 4, Level.ExplosionInteraction.TNT);
        h.assertTrue(level.getBlockState(at).is(ModHomes.BROOD_HEART.get()), "a blast broke a heart");
        h.runAfterDelay(30, () -> {
            h.assertTrue(level.getBlockState(at).getValue(BroodHeartBlock.OWNER) == BroodHeartBlock.Owner.NONE, "a heart away from any nest beats");
            level.removeBlock(at, false);
            h.succeed();
        });
    }

    /** A living owner's heart beats on by itself. */
    @GameTest(template = "empty5", timeoutTicks = 260)
    public static void aLivingHeartBeats(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        Homes homes = Homes.get(level);
        homes.forget("test/beat");
        level.setBlock(at, heart(HomeKind.VEILWING), Block.UPDATE_ALL);
        homes.laid(homes.of("test/beat", HomeKind.VEILWING, 1), at, at);
        int[] beats = {0};
        boolean[] was = {false};
        h.onEachTick(() -> {
            BlockState s = level.getBlockState(at);
            boolean lit = s.is(ModHomes.BROOD_HEART.get()) && s.getValue(BroodHeartBlock.BEAT);
            if (lit && !was[0]) beats[0]++;
            was[0] = lit;
        });
        h.runAfterDelay(200, () -> {
            homes.forget("test/beat");
            h.assertTrue(beats[0] >= 2 && beats[0] <= 4, beats[0] + " beats in ten seconds");
            h.succeed();
        });
    }

    /** What the homes are is saved with the world. */
    @GameTest(template = "empty5")
    public static void homesAreSaved(GameTestHelper h) {
        Homes a = new Homes();
        Homes.Home home = a.of("x", HomeKind.ELDER_WYRM, 2);
        a.laid(home, new BlockPos(1, 2, 3), new BlockPos(4, 5, 6));
        home.state().wound(0, 7);
        home.state().lose(1, 99);
        a.of("over", HomeKind.VEILWING, 1).state().end();
        Homes b = Homes.load(a.save(new net.minecraft.nbt.CompoundTag(), h.getLevel().registryAccess()), h.getLevel().registryAccess());
        Homes.Home got = b.byHeart(new BlockPos(4, 5, 6));
        h.assertTrue(got != null && got.key.equals("x") && got.kind == HomeKind.ELDER_WYRM && got.nest().equals(new BlockPos(1, 2, 3)), "the home was not saved");
        h.assertTrue(got.state().health(0) == 7 && !got.state().alive(1) && new HomeState(1).lived(), "its owners were not saved");
        h.assertTrue(b.peek("over").state().ended(), "a nest without its heart is not over once the world is loaded again");
        h.succeed();
    }
}
