package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.TrialPose;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.DungeonKeys;
import io.github.rowena151.endoverhaul.dungeon.DungeonThemes;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlock;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialRun;
import io.github.rowena151.endoverhaul.dungeon.TrialVaultBlockEntity;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The repeatable dungeons (change plan, Dec 21): their key, the Trial Core's timer, waves and cooldown, and the vault's pay. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class DungeonGameTests {
    private static final BlockPos CORE = new BlockPos(13, 1, 13), VAULT = new BlockPos(13, 1, 18), STAND = new BlockPos(13, 1, 10);

    @GameTest(template = "empty5")
    public static void theThresholdKeyOpensTheDragonPortal(GameTestHelper h) {
        ItemStack key = new ItemStack(ModItems.TRIAL_KEY.get());
        h.assertTrue(DungeonKeys.opensDragonPortal(key), "the Threshold Key is not in #endoverhaul:dragon_portal_keys");
        h.assertFalse(DungeonKeys.opensDragonPortal(new ItemStack(Items.TRIAL_KEY)), "vanilla's Trial Key opens the dragon portal");
        h.assertFalse(DungeonKeys.opensDragonPortal(ItemStack.EMPTY), "an empty hand opens the dragon portal");
        h.succeed();
    }

    /** Rowen, 2026-12-23: a trial must "not spawn mobs that are going to fight each other". Over all its waves, not only within one. */
    @GameTest(template = "empty5")
    public static void everyTrialIsOnOneSide(GameTestHelper h) {
        for (var t : DungeonThemes.all()) {
            var kinds = t.waves().stream().flatMap(java.util.List::stream).map(s -> net.minecraft.resources.ResourceLocation.parse(s.entity())).distinct()
                    .filter(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE::containsKey).map(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE::get).toList();
            h.assertTrue(!kinds.isEmpty(), t.id() + " brings nobody");
            for (var a : kinds)
                for (var b : kinds)
                    h.assertTrue(io.github.rowena151.endoverhaul.fray.Frays.kin(a, b), t.id() + " sets " + a.toShortString() + " beside " + b.toShortString() + ", who would fight each other");
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theThemeTableLoadsWithHooksForLaterBiomes(GameTestHelper h) {
        h.assertTrue(DungeonThemes.all().size() >= 26, "only " + DungeonThemes.all().size() + " dungeon themes loaded");
        for (String id : new String[] {"hollow_pith_alive", "hollow_pith_quiet", "shulker_hive_spire", "sunken_reliquary", "chain_forge_alive", "fallen_spire_quiet",
                "drowned_reliquary", "chime_warren", "wayfarer_ruin_quiet", "lantern_crypt_alive", "lantern_crypt_quiet", "upturned", "elder_aerie_alive", "elder_aerie_quiet", "starward_observatory"})
            h.assertTrue(DungeonThemes.byId("endoverhaul:" + id).isPresent(), "no theme " + id);
        for (var t : DungeonThemes.all()) {
            h.assertTrue(t.waves().size() == 3, t.id() + " has " + t.waves().size() + " waves");
            for (var w : t.waves())
                for (var s : w)
                    h.assertTrue(net.minecraft.world.entity.EntityType.byString(s.entity()).isPresent(), t.id() + " names no such creature " + s.entity());
            var loot = h.getLevel().getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.LOOT_TABLE, net.minecraft.resources.ResourceLocation.parse(t.loot())));
            h.assertTrue(loot != net.minecraft.world.level.storage.loot.LootTable.EMPTY, t.id() + " has no loot table " + t.loot());
        }
        h.succeed();
    }

    private static void arena(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.SMOOTH_STONE);
        h.setBlock(CORE, ModDungeons.TRIAL_CORE.get());
        h.setBlock(VAULT, ModDungeons.TRIAL_VAULT.get());
    }

    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(STAND));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        return p;
    }

    private static TrialCoreBlockEntity core(GameTestHelper h) {
        return (TrialCoreBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(CORE));
    }

    private static void killWave(TrialCoreBlockEntity core) {
        for (Entity e : core.liveMobs()) e.kill();
    }

    /** The blind Peeled of the shoals hear a player by a sleeping core, but not one who is fighting its trial. */
    @GameTest(template = "empty27", batch = "dungeon_hushed", timeoutTicks = 100)
    public static void aTrialsNoiseBringsNoHushedPeeledIn(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        java.util.function.BooleanSupplier hears = () -> {
            var peeled = h.spawn(io.github.rowena151.endoverhaul.registry.ModVariants.HUSHED_PEELED.get(), new BlockPos(2, 1, 2));
            peeled.setNoAi(true);
            h.getLevel().gameEvent(p, net.minecraft.world.level.gameevent.GameEvent.BLOCK_PLACE, p.position());
            boolean heard = peeled.heard() != null || peeled.getTarget() != null;
            peeled.discard();
            return heard;
        };
        h.assertTrue(hears.getAsBoolean(), "it hears nothing by a sleeping core");
        h.assertTrue(core(h).tryStart(p, ItemStack.EMPTY), "the trial did not start");
        h.assertFalse(hears.getAsBoolean(), "it heard the trial");
        h.succeed();
    }

    /** A vault shows the prizes its core's place pays now, the Threshold Key first; a free-standing one's never the key; a vault set in a broken one's place too. */
    @GameTest(template = "empty27", batch = "dungeon_prizes", timeoutTicks = 300)
    public static void aVaultShowsWhatItMayHold(GameTestHelper h) {
        arena(h);
        core(h).setGround("");
        BlockPos vaultAt = h.absolutePos(VAULT);
        java.util.function.Supplier<TrialVaultBlockEntity> vault = () -> (TrialVaultBlockEntity) h.getLevel().getBlockEntity(vaultAt);
        ServerPlayer p = TestPlayers.survivor(h, Vec3.atBottomCenterOf(STAND));
        h.runAfterDelay(100, () -> {
            var shown = vault.get().prizes(null);
            h.assertTrue(shown.size() > 2 && shown.get(0) == ModItems.TRIAL_KEY.get(), "the vault shows " + shown);
            h.assertTrue(shown.contains(net.minecraft.world.item.Items.GOLDEN_APPLE) && !shown.contains(net.minecraft.world.item.Items.ENDER_PEARL), "not the ruin's prizes: " + shown);
            var saved = vault.get().getUpdateTag(h.getLevel().registryAccess());
            var copy = new TrialVaultBlockEntity(vaultAt, vault.get().getBlockState());
            copy.loadWithComponents(saved, h.getLevel().registryAccess());
            h.assertTrue(copy.prizes(null).equals(shown), "a client is told " + copy.prizes(null));
            // who has won a keyed run sees what that one pays, whatever the core shows the rest
            vault.get().owe(java.util.List.of(p.getUUID()), "endoverhaul:chain_forge_alive", true, true, false);
            var won = vault.get().prizes(p.getUUID());
            h.assertTrue(won.stream().anyMatch(i -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).getPath().equals("pinstone")) && won.contains(net.minecraft.world.item.Items.DIAMOND) && !won.contains(net.minecraft.world.item.Items.GOLDEN_APPLE), "the winner is shown " + won);
            h.assertTrue(vault.get().prizes(null).equals(shown), "the winner's prizes are shown to all");
            h.setBlock(VAULT, Blocks.AIR);
            h.setBlock(VAULT, ModDungeons.TRIAL_VAULT.get());
        });
        h.runAfterDelay(150, () -> {
            h.assertTrue(vault.get().prizes(null).size() > 2, "a new vault in the old one's place shows " + vault.get().prizes(null));
            h.setBlock(VAULT, Blocks.AIR);
            h.setBlock(VAULT, ModDungeons.TRIAL_VAULT.get());
            h.setBlock(CORE, Blocks.AIR);
            h.setBlock(CORE, ModDungeons.TRIAL_CORE.get());
            core(h).setGround("");
            core(h).setWild();
        });
        h.runAfterDelay(250, () -> {
            var shown = vault.get().prizes(null);
            h.assertTrue(shown.size() > 1 && !shown.contains(ModItems.TRIAL_KEY.get()), "a free-standing dungeon's vault shows " + shown);
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "dungeon_run", timeoutTicks = 1200)
    public static void threeWavesClearTheRunPayOnceAndSpendTheDungeonForThatPlayer(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY), "the core did not start a run");
        core.arriveNow(h.getLevel());
        h.assertTrue(core.run().phase() == TrialRun.Phase.ACTIVE && core.run().waves() == 3, "no three-wave run: " + core.run().phase() + " " + core.run().waves());
        h.assertTrue(!core.liveMobs().isEmpty(), "the first wave brought nothing in");
        h.assertBlockProperty(CORE, TrialCoreBlock.STATE, TrialCoreBlock.CoreState.ACTIVE);
        h.assertFalse(core.tryStart(p, ItemStack.EMPTY), "a second run started over the first");
        int[] wavesSeen = {0};
        h.onEachTick(() -> {
            if (core.run().phase() != TrialRun.Phase.ACTIVE) return;
            if (!core.liveMobs().isEmpty()) {
                wavesSeen[0] = Math.max(wavesSeen[0], core.run().wave() + 1);
                killWave(core);
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(core.run().phase() == TrialRun.Phase.RESTING, "the run is " + core.run().phase() + " at wave " + (core.run().wave() + 1));
            h.assertTrue(wavesSeen[0] == 3, "fought " + wavesSeen[0] + " waves");
            long now = h.getLevel().getGameTime();
            h.assertTrue(core.run().onCooldown(p.getUUID(), now), "the clear did not spend the dungeon for its fighter");
            h.assertTrue(Math.abs(core.run().cooldownLeft(p.getUUID(), now) - DungeonConfig.cooldownTicks()) < 200, "the cooldown is " + core.run().cooldownLeft(p.getUUID(), now));
            long later = core.run().restsUntil();
            h.assertFalse(core.run().canStart(p.getUUID(), later), "the fighter could start the spent dungeon again");
            h.assertTrue(core.run().canStart(java.util.UUID.randomUUID(), later), "another player was held by the fighter's cooldown");
            TrialVaultBlockEntity vault = (TrialVaultBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(VAULT));
            h.assertTrue(vault.owes(p.getUUID()), "the vault does not owe the fighter");
            h.assertBlockProperty(CORE, TrialCoreBlock.STATE, TrialCoreBlock.CoreState.CLEARED);
            h.assertTrue(vault.look(p.getUUID(), now) == TrialPose.VaultLook.OWED, "the vault does not look open to the fighter it owes");
            p.setData(ModDungeons.FIRST_KEY_GIVEN.get(), Boolean.FALSE);
            h.assertTrue(vault.open(p), "the vault did not open for the fighter");
            AABB around = new AABB(h.absolutePos(VAULT)).inflate(3);
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, around);
            h.assertTrue(drops.stream().anyMatch(i -> i.getItem().is(ModItems.TRIAL_KEY.get())), "the first clear paid no Threshold Key: " + drops);
            h.assertTrue(p.getData(ModDungeons.FIRST_KEY_GIVEN.get()), "the first-clear key is not remembered");
            h.assertFalse(vault.open(p), "the vault opened twice for one clear");
            // Both blocks look done to the fighter, and to nobody else once the core has rested.
            h.assertTrue(core.look(p.getUUID(), later) == TrialPose.CoreLook.DONE && vault.look(p.getUUID(), later) == TrialPose.VaultLook.EMPTIED,
                    "the spent dungeon looks " + core.look(p.getUUID(), later) + " / " + vault.look(p.getUUID(), later) + " to its fighter");
            h.assertTrue(vault.look(java.util.UUID.randomUUID(), later) == TrialPose.VaultLook.LOCKED, "the vault looks emptied to a stranger");
            // What a client gets: the same look, without the wave's creatures.
            var sent = core.getUpdateTag(h.getLevel().registryAccess());
            TrialCoreBlockEntity client = new TrialCoreBlockEntity(core.getBlockPos(), core.getBlockState());
            client.loadWithComponents(sent, h.getLevel().registryAccess());
            h.assertTrue(client.look(p.getUUID(), later) == TrialPose.CoreLook.DONE && !sent.contains("mobs"), "a client is told " + sent);
            TrialVaultBlockEntity clientVault = new TrialVaultBlockEntity(vault.getBlockPos(), vault.getBlockState());
            clientVault.loadWithComponents(vault.getUpdateTag(h.getLevel().registryAccess()), h.getLevel().registryAccess());
            h.assertTrue(clientVault.look(p.getUUID(), later) == TrialPose.VaultLook.EMPTIED, "a client is not told the vault was emptied");
            for (ItemEntity i : drops) i.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = "empty27", batch = "dungeon_timer", timeoutTicks = 300)
    public static void theClockRunsOutAndTheRunFailsWithNobodyPaid(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY), "the core did not start a run");
        core.arriveNow(h.getLevel());
        long now = h.getLevel().getGameTime();
        TrialRun r = core.run();
        // Wind the clock to 1 second left.
        r.restore(r.phase(), r.wave(), r.waves(), now + 20, r.restsUntil(), r.keyed(), r.fighters(), r.cooldowns());
        var mobs = core.liveMobs();
        h.assertTrue(!mobs.isEmpty(), "the wave brought nothing in");
        h.runAfterDelay(40, () -> {
            h.assertTrue(core.run().phase() == TrialRun.Phase.RESTING, "the run is " + core.run().phase() + " after its clock ran out");
            h.assertBlockProperty(CORE, TrialCoreBlock.STATE, TrialCoreBlock.CoreState.COOLING);
            h.assertTrue(mobs.stream().noneMatch(Entity::isAlive), "the failed run's creatures stayed");
            h.assertFalse(core.run().onCooldown(p.getUUID(), h.getLevel().getGameTime()), "a failed run spent the dungeon");
            TrialVaultBlockEntity vault = (TrialVaultBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(VAULT));
            h.assertFalse(vault.owes(p.getUUID()), "a failed run is owed");
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    /** A wave creature shut away from the fighters is brought back to the core after a while; one that fights is left be. */
    @GameTest(template = "empty27", batch = "dungeon_stuck", timeoutTicks = 500)
    public static void aCreatureStuckBehindAWallIsFetched(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY), "the core did not start a run");
        core.arriveNow(h.getLevel());
        var mobs = core.liveMobs();
        for (int i = 1; i < mobs.size(); i++) mobs.get(i).kill();
        var stuck = (net.minecraft.world.entity.Mob) mobs.get(0);
        stuck.setNoAi(true);
        BlockPos cell = h.absolutePos(new BlockPos(2, 1, 2));
        for (BlockPos q : BlockPos.betweenClosed(cell.offset(-1, 0, -1), cell.offset(1, 3, 1)))
            if (q.getX() != cell.getX() || q.getZ() != cell.getZ() || q.getY() == cell.getY() + 3) h.getLevel().setBlockAndUpdate(q, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        stuck.teleportTo(cell.getX() + 0.5, cell.getY(), cell.getZ() + 0.5);
        h.runAfterDelay(DungeonConfig.stuckTicks() / 2, () -> h.assertTrue(stuck.blockPosition().closerThan(cell, 2), "fetched too soon"));
        h.succeedWhen(() -> {
            h.assertFalse(stuck.blockPosition().closerThan(cell, 2), "still stuck");
            h.assertTrue(stuck.blockPosition().closerThan(core.getBlockPos(), DungeonConfig.spawnRadiusMax() + 2), "fetched to " + stuck.blockPosition());
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    /** Broken mid-trial, the core takes the trial with it: its creatures go, nobody is paid, and nothing drops. */
    @GameTest(template = "empty27", batch = "dungeon_broken_core", timeoutTicks = 100)
    public static void aBrokenCoreEndsItsTrialUnwon(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY), "the core did not start a run");
        core.arriveNow(h.getLevel());
        var mobs = core.liveMobs();
        h.assertTrue(!mobs.isEmpty(), "the wave brought nothing in");
        h.getLevel().destroyBlock(h.absolutePos(CORE), true, p);
        h.assertTrue(h.getBlockState(CORE).isAir(), "the core is still there: " + h.getBlockState(CORE));
        h.assertTrue(mobs.stream().noneMatch(Entity::isAlive), "the broken core's creatures stayed");
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(CORE)).inflate(4)).isEmpty(), "the core dropped something");
        h.assertFalse(((TrialVaultBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(VAULT))).owes(p.getUUID()), "a broken core's trial is owed");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Broken with loot owed, the vault gives it up: each fighter's share for that fighter alone, those away included. */
    @GameTest(template = "empty27", batch = "dungeon_broken_vault", timeoutTicks = 100)
    public static void aBrokenVaultSpillsWhatItOwes(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        var away = java.util.UUID.randomUUID();
        TrialVaultBlockEntity vault = (TrialVaultBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(VAULT));
        vault.owe(java.util.List.of(p.getUUID(), away), "endoverhaul:fallen", false, true, false);
        h.getLevel().destroyBlock(h.absolutePos(VAULT), true, p);
        var spilt = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(VAULT)).inflate(4));
        for (var id : java.util.List.of(p.getUUID(), away))
            h.assertTrue(spilt.stream().anyMatch(i -> id.equals(i.getTarget())), "nothing spilt for " + (id == away ? "the one away" : "the one here"));
        h.assertTrue(spilt.stream().noneMatch(i -> i.getTarget() == null), "a share anyone can take: " + spilt);
        for (ItemEntity i : spilt) i.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "dungeon_keyed", timeoutTicks = 100)
    public static void aThresholdKeyWakesAKeyedRunAndIsUsedUp(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        ItemStack key = new ItemStack(ModItems.TRIAL_KEY.get(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, key);
        h.getLevel().getBlockState(h.absolutePos(CORE)).useItemOn(key, h.getLevel(), p, InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(h.absolutePos(CORE)), net.minecraft.core.Direction.UP, h.absolutePos(CORE), false));
        h.assertTrue(core.run().phase() == TrialRun.Phase.ACTIVE && core.run().keyed(), "the key did not wake a keyed run");
        core.arriveNow(h.getLevel());
        h.assertTrue(p.getMainHandItem().getCount() == 1, "the key was not used up: " + p.getMainHandItem());
        var theme = DungeonThemes.byId(core.theme()).orElseThrow();
        int asked = theme.waves().get(0).stream().mapToInt(DungeonGameTests::squad).sum();
        int came = core.liveMobs().size();
        h.assertTrue(came > asked || came == DungeonConfig.waveCap(), "a keyed first wave brought " + came + " for " + asked + " asked");
        LivingEntity first = (LivingEntity) core.liveMobs().get(0);
        h.assertTrue(first.getMaxHealth() > first.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH),
                "a keyed run's creature is no tougher");
        for (Entity e : core.liveMobs()) e.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Only players who hurt the waves fight: a bystander in the arena (an AFK player) is not owed, and gets no first-clear key. */
    @GameTest(template = "empty27", batch = "dungeon_fighters", timeoutTicks = 1200)
    public static void onlyPlayersWhoHurtTheWavesArePaid(GameTestHelper h) {
        arena(h);
        ServerPlayer starter = player(h), hitter = player(h), idle = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(starter, ItemStack.EMPTY), "the core did not start a run");
        core.arriveNow(h.getLevel());
        h.onEachTick(() -> {
            if (core.run().phase() != TrialRun.Phase.ACTIVE) return;
            for (Entity e : core.liveMobs()) {
                e.hurt(h.getLevel().damageSources().playerAttack(hitter), 1.0F);
                e.kill();
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(core.run().phase() == TrialRun.Phase.RESTING, "the run is " + core.run().phase());
            TrialVaultBlockEntity vault = (TrialVaultBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(VAULT));
            h.assertTrue(vault.owes(starter.getUUID()), "the starter is not owed");
            h.assertTrue(vault.owes(hitter.getUUID()), "the player who hurt the waves is not owed");
            h.assertFalse(vault.owes(idle.getUUID()), "a bystander who never hurt a creature is owed");
            h.assertFalse(core.run().onCooldown(idle.getUUID(), h.getLevel().getGameTime()), "a bystander's dungeon was spent");
            for (ServerPlayer q : new ServerPlayer[] {starter, hitter, idle}) h.getLevel().getServer().getPlayerList().remove(q);
        });
    }

    /** A wave creature its core no longer fights (its run failed while it was unloaded) is dropped when it loads back. */
    @GameTest(template = "empty27", batch = "dungeon_strays", timeoutTicks = 100)
    public static void aCreatureLeftBehindByItsRunIsDropped(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY), "the core did not start a run");
        core.arriveNow(h.getLevel());
        Entity mob = core.liveMobs().get(0);
        h.assertFalse(TrialCoreBlockEntity.strayCreature(mob), "a creature of the running wave counts as a stray");
        core.run().fail(h.getLevel().getGameTime(), DungeonConfig.rules());
        h.assertTrue(TrialCoreBlockEntity.strayCreature(mob), "a creature of a failed run is kept");
        for (Entity e : core.liveMobs()) e.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /**
     * Cave themes come up through the caves round a dungeon's island (every core stands on a surface island): the Chime
     * Warren for a Crystal Hollow (and it sends Chime Crawlers, never plain Seam Crawlers), the Lantern Crypt for a Lantern
     * Hollow, the Upturned for the Inverted Shelf, the Drowned Reliquary for a Deep Breach.
     */
    @GameTest(template = "empty27", batch = "dungeon_caves", timeoutTicks = 100)
    public static void caveThemesComeFromTheCavesRoundTheIsland(GameTestHelper h) {
        arena(h);
        TrialCoreBlockEntity core = core(h);
        var l = h.getLevel();
        h.assertTrue(core.caves(l) != null, "the cave search returned nothing at all");
        String[][] cases = {{"endoverhaul:crystal_hollow", "endoverhaul:chime_warren"}, {"endoverhaul:inverted_shelf", "endoverhaul:upturned"},
                {"endoverhaul:deep_breach", "endoverhaul:drowned_reliquary"}, {"endoverhaul:lantern_hollow", "endoverhaul:lantern_crypt_"}};
        for (String[] c : cases) {
            boolean seen = false;
            for (double u = 0; u < 1; u += 0.02) {
                var t = core.pickTheme(l, u, java.util.List.of(c[0]));
                h.assertTrue(t != null, "no theme at all with " + c[0] + " near");
                seen |= t.id().startsWith(c[1]);
            }
            h.assertTrue(seen, "a dungeon with " + c[0] + " near never takes " + c[1]);
        }
        var warren = DungeonThemes.byId("endoverhaul:chime_warren").orElseThrow();
        for (var w : warren.waves())
            for (var sp : w) h.assertFalse(sp.entity().equals("endoverhaul:seam_crawler"), "the Chime Warren still sends Seam Crawlers");
        ServerPlayer p = player(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, warren), "the core did not start a Chime Warren run");
        core.arriveNow(h.getLevel());
        h.assertTrue(core.liveMobs().stream().allMatch(e -> e instanceof io.github.rowena151.endoverhaul.under.ChimeCrawler),
                "the Chime Warren's first wave is " + core.liveMobs());
        for (Entity e : core.liveMobs()) e.discard();
        core.run().fail(l.getGameTime(), DungeonConfig.rules());
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A wave is laid out before it comes: marks on the floor first, squads where the theme puts them, the leader last wave's. */
    @GameTest(template = "empty27", batch = "dungeon_arrivals", timeoutTicks = 400)
    public static void aWavesCreaturesAreMarkedBeforeTheyStepOut(GameTestHelper h) {
        arena(h);
        // the core holds everyone back until the arena's chunks have their creatures, which takes them a while on a busy server: begin after that
        BlockPos at = h.absolutePos(CORE);
        int leash = DungeonConfig.leashRadius() + 2;
        h.startSequence().thenWaitUntil(() -> ChunkPos.rangeClosed(new ChunkPos(at.offset(-leash, 0, -leash)), new ChunkPos(at.offset(leash, 0, leash)))
                .forEach(c -> h.assertTrue(h.getLevel().areEntitiesLoaded(c.toLong()), "the creatures of " + c + " are not loaded"))).thenExecute(() -> markedThenStepOut(h));
    }

    private static void markedThenStepOut(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getAbilities().invulnerable = true;
        TrialCoreBlockEntity core = core(h);
        var forge = DungeonThemes.byId("endoverhaul:chain_forge_alive").orElseThrow();
        long began = h.getLevel().getGameTime();
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, forge), "no run");
        int asked = forge.waves().get(0).stream().mapToInt(DungeonGameTests::squad).sum();
        h.assertTrue(core.liveMobs().isEmpty() && core.arrivals().size() == asked, core.liveMobs().size() + " came unmarked, " + core.arrivals().size() + " of " + asked + " are marked");
        // the second squad comes from the far side: the vault's (the way in lies across the core from it)
        BlockPos c = h.absolutePos(CORE);
        for (var a : core.arrivals()) if (a.marked() - began >= 100) h.assertTrue(a.at().getZ() > c.getZ(), "the back squad comes in at " + a.at() + ", core " + c);
        var sent = core.getUpdateTag(h.getLevel().registryAccess());
        TrialCoreBlockEntity client = new TrialCoreBlockEntity(core.getBlockPos(), core.getBlockState());
        client.loadWithComponents(sent, h.getLevel().registryAccess());
        h.assertTrue(client.arrivals().equals(core.arrivals()), "a client is told of " + client.arrivals());
        int first = squad(forge.waves().get(0).get(0));
        h.runAfterDelay(DungeonConfig.arriveWarnTicks() + 12, () -> {
            h.assertTrue(core.liveMobs().size() == first, core.liveMobs().size() + " of the first squad's " + first + " stepped out");
            // with the first squad down, the next need not wait out its time
            killWave(core);
        });
        h.runAfterDelay(DungeonConfig.arriveWarnTicks() * 2 + 40, () -> {
            h.assertTrue(core.run().wave() == 0 && core.arrivals().isEmpty() && core.liveMobs().size() == asked - first,
                    "the second squad did not come early: " + core.arrivals() + ", " + core.liveMobs());
            endRun(h, core, p);
            h.succeed();
        });
    }

    /** Squads due while the arena was unloaded are marked afresh once it is back, never dropped in all at once. */
    @GameTest(template = "empty27", batch = "dungeon_overdue", timeoutTicks = 400)
    public static void squadsOverdueAfterAnUnloadAreMarkedAgain(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        p.getAbilities().invulnerable = true;
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, DungeonThemes.byId("endoverhaul:chain_forge_alive").orElseThrow()), "no run");
        int asked = core.arrivals().size();
        long mark = core.arrivals().stream().mapToLong(TrialCoreBlockEntity.Arrival::marked).min().orElseThrow();
        int first = (int) core.arrivals().stream().filter(a -> a.marked() < mark + 15).count();
        h.assertTrue(first < asked, "all of them come in one squad");
        var regs = h.getLevel().registryAccess();
        var saved = core.saveWithoutMetadata(regs);
        for (var e : saved.getList("arrivals", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var c = (net.minecraft.nbt.CompoundTag) e;
            c.putLong("marked", c.getLong("marked") - 1000);
            c.putLong("lands", c.getLong("lands") - 1000);
        }
        core.loadWithComponents(saved, regs);
        h.runAfterDelay(10, () -> h.assertTrue(core.liveMobs().isEmpty() && core.arrivals().size() == asked,
                core.liveMobs().size() + " dropped in unmarked, " + core.arrivals().size() + " of " + asked + " still to come"));
        // the core holds everyone back until the arena's chunks have their creatures, which takes them a while on a busy server
        h.startSequence().thenWaitUntil(() -> h.assertFalse(core.liveMobs().isEmpty(), "nobody came in")).thenIdle(15).thenExecute(() -> {
            h.assertTrue(core.liveMobs().size() == first && core.arrivals().size() == asked - first, "the first squad (" + first + ") alone should be in: " + core.liveMobs().size() + " in, " + core.arrivals().size() + " to come");
            endRun(h, core, p);
            h.succeed();
        });
    }

    /** Cubes of a wave join, but never with its leader: taken in, it would count as fallen. */
    @GameTest(template = "empty27", batch = "dungeon_cube_leader", timeoutTicks = 200)
    public static void aCubeThatLeadsIsNeverTakenIn(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        p.getAbilities().invulnerable = true;
        TrialCoreBlockEntity core = core(h);
        var one = java.util.List.of(new io.github.rowena151.endoverhaul.dungeon.ThemeTable.Spawn("endoverhaul:tear_cube", 3,
                io.github.rowena151.endoverhaul.dungeon.ThemeTable.From.RING, 0, true));
        var theme = new io.github.rowena151.endoverhaul.dungeon.ThemeTable.Theme("endoverhaul:chain_forge_quiet", java.util.List.of(),
                io.github.rowena151.endoverhaul.dungeon.ThemeTable.Life.ANY, 1, java.util.List.of(one), "");
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, theme), "no run");
        core.arriveNow(h.getLevel());
        var leads = core.liveMobs().stream().filter(e -> e.getTags().contains(TrialCoreBlockEntity.LEAD_TAG)).toList();
        h.assertTrue(leads.size() == 1, leads.size() + " leaders");
        io.github.rowena151.endoverhaul.pond.TearCube lead = (io.github.rowena151.endoverhaul.pond.TearCube) leads.get(0);
        for (Entity e : core.liveMobs())
            if (e != lead) h.assertFalse(lead.canJoin((io.github.rowena151.endoverhaul.pond.TearCube) e) || ((io.github.rowena151.endoverhaul.pond.TearCube) e).canJoin(lead), "the leader may join another cube");
        endRun(h, core, p);
        h.succeed();
    }

    /** The Elder Aerie's Wyrms: a calm Wyrm fights no one even with a target, so the core rouses each one it brings in. */
    @GameTest(template = "empty27", batch = "dungeon_wyrms", timeoutTicks = 200)
    public static void aWavesWyrmsComeInAngry(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        core.setGround("endoverhaul:high_roost");
        var theme = DungeonThemes.byId("endoverhaul:elder_aerie_alive").orElseThrow();
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, theme), "no run");
        core.arriveNow(h.getLevel());
        h.assertTrue(core.liveMobs().size() >= 3, core.liveMobs().size() + " Wyrms came");
        for (Entity e : core.liveMobs()) h.assertTrue(((io.github.rowena151.endoverhaul.entity.Wyrm) e).state() == io.github.rowena151.endoverhaul.entity.Wyrm.STATE_WARNING, "a Wyrm came in calm");
        endRun(h, core, p);
        h.succeed();
    }

    /** How many creatures a squad brings in an unkeyed run. */
    private static int squad(io.github.rowena151.endoverhaul.dungeon.ThemeTable.Spawn s) {
        return io.github.rowena151.endoverhaul.dungeon.ThemeTable.squadSize(s, DungeonConfig.mobFactor(), 1.0);
    }

    /** Waves are a danger in good armour: a wave creature's blow goes through part of it, and hits harder in a later wave. */
    @GameTest(template = "empty27", batch = "dungeon_strikes", timeoutTicks = 200)
    public static void waveCreaturesHitThroughArmourAndHarderLater(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(20);
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS).setBaseValue(8);
        var wild = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        var first = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(5, 1, 3));
        var third = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(7, 1, 3));
        first.getPersistentData().putInt(TrialCoreBlockEntity.WAVE_KEY, 0);
        third.getPersistentData().putInt(TrialCoreBlockEntity.WAVE_KEY, 2);
        // a burst cube's pieces strike as it did
        var cube = h.spawn(io.github.rowena151.endoverhaul.registry.ModTearPond.TEAR_CUBE.get(), new BlockPos(20, 1, 20));
        cube.setSize(4, true);
        cube.getPersistentData().putInt(TrialCoreBlockEntity.WAVE_KEY, 1);
        cube.kill();
        h.runAfterDelay(80, () -> {
            var pieces = h.getLevel().getEntitiesOfClass(cube.getClass(), new AABB(h.absolutePos(new BlockPos(20, 1, 20))).inflate(8));
            h.assertTrue(!pieces.isEmpty() && pieces.stream().allMatch(e -> e.getPersistentData().getInt(TrialCoreBlockEntity.WAVE_KEY) == 1), "a burst cube's pieces lost its strength: " + pieces);
            pieces.forEach(Entity::discard);
            float a = blow(p, wild), b = blow(p, first), c = blow(p, third);
            h.assertTrue(a > 0 && b > a * 1.5F && c > b * 1.2F, "a wild blow did " + a + ", a first-wave one " + b + ", a third-wave one " + c);
            h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    private static float blow(ServerPlayer p, LivingEntity by) {
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        p.hurt(by.damageSources().mobAttack(by), 6.0F);
        return p.getMaxHealth() - p.getHealth();
    }

    private static void endRun(GameTestHelper h, TrialCoreBlockEntity core, ServerPlayer... players) {
        for (Entity e : core.liveMobs()) e.discard();
        core.run().fail(h.getLevel().getGameTime(), DungeonConfig.rules());
        for (ServerPlayer q : players) h.getLevel().getServer().getPlayerList().remove(q);
    }

    /** A city undercroft's core: its waves come from the city's own themes and stand within its reach, the Stilled among them fight, and the vault pays. */
    @GameTest(template = "empty27", batch = "dungeon_undercroft", timeoutTicks = 1200)
    public static void aCityUndercroftsWavesFitItsHall(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        p.getAbilities().invulnerable = false; // the core sends its creatures at no one they can't hurt
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 2000, 4));
        TrialCoreBlockEntity core = core(h);
        int reach = io.github.rowena151.endoverhaul.dungeon.TrialHalls.Chamber.HALL.reach;
        core.setGround(io.github.rowena151.endoverhaul.structure.CityUndercroftPiece.GROUND);
        core.setReach(reach);
        core.setWild();
        TrialCoreBlockEntity again = new TrialCoreBlockEntity(core.getBlockPos(), core.getBlockState());
        again.loadWithComponents(core.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        h.assertTrue(again.saveWithoutMetadata(h.getLevel().registryAccess()).getInt("reach") == reach, "the core's reach is not saved");
        for (double u = 0.05; u < 1; u += 0.3) {
            String id = core.pickTheme(h.getLevel(), u).id();
            h.assertTrue(id.startsWith("endoverhaul:city_undercroft_"), "an undercroft's core picks " + id);
        }
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, DungeonThemes.byId("endoverhaul:city_undercroft_alive").orElseThrow()), "no run");
        int[] stilled = {0};
        java.util.Set<java.util.UUID> sought = new java.util.HashSet<>();
        h.onEachTick(() -> {
            if (core.run().phase() != TrialRun.Phase.ACTIVE) return;
            for (var a : core.arrivals()) {
                double d = Math.sqrt(a.at().distToCenterSqr(Vec3.atCenterOf(core.getBlockPos())));
                h.assertTrue(d <= reach + 1.5, a.entity() + " comes in " + d + " blocks from the core");
            }
            core.arriveNow(h.getLevel());
            for (Entity e : core.liveMobs())
                if (e instanceof io.github.rowena151.endoverhaul.stilled.Stilled s) {
                    stilled[0]++;
                    h.assertTrue(s.isFree(), "a trial's Stilled is still in irons");
                    if (s.getTarget() == p) sought.add(s.getUUID()); // it lets go again: a mock player always says it is creative
                    h.assertTrue(s.tickCount < 40 || sought.contains(s.getUUID()), "a trial's Stilled does not go for the fighter");
                    if (s.tickCount < 60) return; // let it be seen fighting first
                }
            killWave(core);
        });
        h.succeedWhen(() -> {
            h.assertTrue(core.run().phase() == TrialRun.Phase.RESTING, "the run is " + core.run().phase() + " at wave " + (core.run().wave() + 1));
            h.assertTrue(stilled[0] > 0, "no Stilled came");
            TrialVaultBlockEntity vault = (TrialVaultBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(VAULT));
            h.assertTrue(vault.owes(p.getUUID()), "the vault owes nothing");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    /** Every theme's last wave has one leader, tougher and bigger than its kind; when it falls the rest lose heart. */
    @GameTest(template = "empty27", batch = "dungeon_leader", timeoutTicks = 200)
    public static void theLastWavesLeaderHoldsTheRestTogether(GameTestHelper h) {
        for (var t : DungeonThemes.all()) {
            long leads = t.waves().stream().flatMap(java.util.List::stream).filter(s -> s.lead()).count();
            h.assertTrue(leads == 1 && t.waves().get(2).stream().anyMatch(s -> s.lead()), t.id() + " has " + leads + " leaders, or not in its last wave");
        }
        arena(h);
        ServerPlayer p = player(h);
        p.getAbilities().invulnerable = true;
        TrialCoreBlockEntity core = core(h);
        var one = java.util.List.of(new io.github.rowena151.endoverhaul.dungeon.ThemeTable.Spawn("endoverhaul:peeled", 3,
                io.github.rowena151.endoverhaul.dungeon.ThemeTable.From.RING, 0, true));
        var theme = new io.github.rowena151.endoverhaul.dungeon.ThemeTable.Theme("endoverhaul:chain_forge_quiet", java.util.List.of(),
                io.github.rowena151.endoverhaul.dungeon.ThemeTable.Life.ANY, 1, java.util.List.of(one), "");
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, theme), "no run");
        core.arriveNow(h.getLevel());
        LivingEntity lead = null;
        double least = Double.MAX_VALUE;
        for (Entity e : core.liveMobs()) {
            LivingEntity le = (LivingEntity) e;
            if (lead == null || le.getMaxHealth() > lead.getMaxHealth()) lead = le;
            least = Math.min(least, le.getMaxHealth());
        }
        h.assertTrue(lead.getMaxHealth() > least * 1.5 && lead.getScale() > 1.2, "the leader has " + lead.getMaxHealth() + " health to " + least + ", scale " + lead.getScale());
        int rest = core.liveMobs().size() - 1;
        lead.discard();
        h.succeedWhen(() -> {
            h.assertTrue(rest >= 2 && core.liveMobs().size() == rest, core.liveMobs().size() + " left");
            for (Entity e : core.liveMobs())
                h.assertTrue(((LivingEntity) e).hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "the rest fight on as before");
            endRun(h, core, p);
        });
    }

    /** A pulse catches whoever stands on the floor as it passes and not who has jumped it; a fall and a lift land on their marks only. */
    @GameTest(template = "empty27", batch = "dungeon_strikes", timeoutTicks = 200)
    public static void pulsesFallsAndLiftsHitWhereTheyAreMarked(GameTestHelper h) {
        arena(h);
        var l = h.getLevel();
        var hz = new io.github.rowena151.endoverhaul.dungeon.DungeonHazards();
        ServerPlayer on = player(h), up = player(h);
        for (ServerPlayer q : new ServerPlayer[] {on, up}) {
            q.getAbilities().invulnerable = false;
            q.invulnerableTime = 0;
        }
        BlockPos c = h.absolutePos(CORE);
        Vec3 mid = Vec3.atBottomCenterOf(c), spot = mid.add(4, 0, 0), high = mid.add(-4, 1.2, 0);
        var players = java.util.List.of(on, up);
        hz.lay(l, c, new io.github.rowena151.endoverhaul.dungeon.ThemeTable.Hazards(0, 0, 1, 1, 1, "minecraft:purpur_block"), () -> c.above());
        // a player who has just joined can't be hurt for three seconds
        h.runAfterDelay(70, () -> hz.mark(l, io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Kind.PULSE, mid, 2));
        int[] hurt = {0};
        float full = on.getHealth();
        h.onEachTick(() -> {
            if (hurt[0] > 0) return;
            on.teleportTo(spot.x, spot.y, spot.z);
            up.teleportTo(high.x, high.y, high.z);
            hz.tick(l, c, players, java.util.List.of(), (x, z) -> new BlockPos(x, c.getY(), z), false);
            if (on.getHealth() >= full) {
                h.assertTrue(up.getHealth() >= full, "a pulse caught a player in the air");
                return;
            }
            hurt[0]++;
        });
        h.runAfterDelay(130, () -> {
            h.assertTrue(hurt[0] == 1 && up.getHealth() >= full, "the pulse left them at " + on.getHealth() + " and " + up.getHealth() + " of " + full);
            hz.clear();
            hz.lay(l, c, new io.github.rowena151.endoverhaul.dungeon.ThemeTable.Hazards(0, 0, 0, 1, 1, "minecraft:purpur_block"), () -> c.above());
            on.teleportTo(spot.x, spot.y, spot.z);
            up.teleportTo(mid.x - 4, mid.y, mid.z);
            on.setDeltaMovement(Vec3.ZERO);
            up.setDeltaMovement(Vec3.ZERO);
            on.invulnerableTime = 0;
            on.setHealth(full);
            hz.mark(l, io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Kind.LIFT, spot, 0);
            hz.mark(l, io.github.rowena151.endoverhaul.dungeon.DungeonHazards.Kind.FALL, spot, 0);
            hz.tick(l, c, players, java.util.List.of(), (x, z) -> new BlockPos(x, c.getY(), z), false);
            h.assertTrue(on.getHealth() < full && on.getDeltaMovement().y > 0.5, "on both marks: health " + on.getHealth() + ", moving " + on.getDeltaMovement());
            h.assertTrue(up.getHealth() >= full && up.getDeltaMovement().y < 0.1, "off both marks: health " + up.getHealth() + ", moving " + up.getDeltaMovement());
            h.assertTrue(hz.strikes().isEmpty(), "strikes left over: " + hz.strikes());
            for (ServerPlayer q : players) l.getServer().getPlayerList().remove(q);
            h.succeed();
        });
    }

    /** The quiet Hollow Pith's floor hides blink traps: one stepped on throws its player away and goes dark a while. */
    @GameTest(template = "empty27", batch = "dungeon_blink", timeoutTicks = 200)
    public static void aQuietHollowPithsBlinkTrapThrowsItsPlayer(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        p.getAbilities().invulnerable = true;
        TrialCoreBlockEntity core = core(h);
        var pith = DungeonThemes.byId("endoverhaul:hollow_pith_quiet").orElseThrow();
        h.assertTrue(pith.hazards().blinkTraps() > 0 && pith.hazards().beams() > 0, "the quiet Hollow Pith has no traps: " + pith.hazards());
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, pith), "the core did not start a quiet Hollow Pith run");
        core.arriveNow(h.getLevel());
        for (Entity e : core.liveMobs()) e.discard();
        var traps = core.hazards().traps();
        h.assertTrue(!traps.isEmpty(), "the run laid no blink traps");
        var trap = traps.get(0);
        Vec3 on = Vec3.atBottomCenterOf(trap.at);
        p.teleportTo(on.x, on.y, on.z);
        // it winds up first (gallery finding 7): time to see it and step off, and the client is told
        h.startSequence().thenWaitUntil(() -> h.assertTrue(trap.blinkAt() > h.getLevel().getGameTime(), "the trap stepped on is not winding up")).thenExecute(() -> {
            h.assertTrue(p.position().distanceTo(on) < 1.5, "the trap blinked its player with no warning");
            var tag = core.getUpdateTag(h.getLevel().registryAccess());
            h.assertTrue(tag.contains("hazards"), "the client is not sent the traps: " + tag);
        });
        h.succeedWhen(() -> {
            h.assertTrue(p.position().distanceTo(on) > 1.5, "the player still stands on the trap at " + p.position());
            h.assertFalse(trap.armed(h.getLevel().getGameTime()), "the trap did not go dark after blinking");
            for (Entity e : core.liveMobs()) e.discard();
            core.run().fail(h.getLevel().getGameTime(), DungeonConfig.rules());
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    /** A pushing beam sweeps a player on its line the way it blows, toward the drop; one off its line stays put. */
    @GameTest(template = "empty27", batch = "dungeon_beam", timeoutTicks = 100)
    public static void aPushingBeamSweepsPlayersOnItsLineAlong(GameTestHelper h) {
        arena(h);
        ServerPlayer on = player(h), off = player(h);
        TrialCoreBlockEntity core = core(h);
        var l = h.getLevel();
        BlockPos c = h.absolutePos(CORE);
        // A beam along x three blocks north of the core; one player on it, one five blocks off it.
        on.teleportTo(c.getX() + 2.5, c.getY(), c.getZ() - 2.5);
        off.teleportTo(c.getX() + 2.5, c.getY(), c.getZ() + 3.5);
        on.setDeltaMovement(Vec3.ZERO);
        off.setDeltaMovement(Vec3.ZERO);
        var beam = core.hazards().aim(l, new Vec3(c.getX() - 8, c.getY(), c.getZ() - 2.5), new Vec3(c.getX() + 9, c.getY(), c.getZ() - 2.5), 0);
        int hit = io.github.rowena151.endoverhaul.dungeon.DungeonHazards.fire(l, beam, java.util.List.of(on, off));
        h.assertTrue(hit == 1, "the beam caught " + hit + " players");
        Vec3 v = on.getDeltaMovement();
        h.assertTrue(v.x > 0.5 && Math.abs(v.z) < 0.1 && v.y > 0, "the caught player was pushed " + v + ", not the way the beam blows");
        h.assertTrue(off.getDeltaMovement().lengthSqr() < 1.0e-6, "a player off the beam's line was pushed " + off.getDeltaMovement());
        // over its rolling breath, and past its end: not caught
        on.teleportTo(c.getX() + 2.5, c.getY() + DungeonConfig.beamHeight() + 0.2, c.getZ() - 2.5);
        off.teleportTo(c.getX() + 9.6, c.getY(), c.getZ() - 2.5);
        hit = io.github.rowena151.endoverhaul.dungeon.DungeonHazards.fire(l, beam, java.util.List.of(on, off));
        h.assertTrue(hit == 0, "the beam caught " + hit + " players outside its breath");
        for (ServerPlayer q : new ServerPlayer[] {on, off}) l.getServer().getPlayerList().remove(q);
        h.succeed();
    }

    /** The ceiling is no place to sit a wave out: a fighter who hangs head-down over the arena loses their hold after a while. */
    @GameTest(template = "empty27", batch = "dungeon_hang", timeoutTicks = 400)
    public static void aFighterHangingOverTheArenaLosesTheirHold(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        p.getAbilities().invulnerable = true;
        TrialCoreBlockEntity core = core(h);
        var l = h.getLevel();
        BlockPos roof = CORE.offset(5, 8, 0);
        h.setBlock(roof, Blocks.END_STONE);
        h.setBlock(roof.below(), io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.FACING, net.minecraft.core.Direction.DOWN)
                .setValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.SPAN, 2));
        Vec3 up = Vec3.atBottomCenterOf(h.absolutePos(roof.below(4)));
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, DungeonThemes.byId("endoverhaul:upturned").orElseThrow()), "no run");
        core.arriveNow(l);
        long[] hung = {-1};
        h.onEachTick(() -> {
            p.teleportTo(up.x, up.y, up.z);
            io.github.rowena151.endoverhaul.gravity.Upfall.update(l, p);
            if (hung[0] < 0 && io.github.rowena151.endoverhaul.gravity.Upfall.headDown(p)) hung[0] = l.getGameTime();
        });
        h.succeedWhen(() -> {
            h.assertTrue(hung[0] >= 0, "the beam never flipped the fighter");
            h.assertTrue(!io.github.rowena151.endoverhaul.gravity.Upfall.headDown(p), "the fighter still hangs there");
            long held = l.getGameTime() - hung[0];
            h.assertTrue(held >= DungeonConfig.hangTicks() - 5, "the fighter lost their hold after only " + held + " ticks");
            for (Entity e : core.liveMobs()) e.discard();
            core.run().fail(l.getGameTime(), DungeonConfig.rules());
            l.getServer().getPlayerList().remove(p);
        });
    }

    /** Two Shulkers would take turns to lift a fighter clean out of the arena: a wave has one, and the rest come without shells. */
    @GameTest(template = "empty27", batch = "dungeon_one_shulker", timeoutTicks = 100)
    public static void aWaveHasOneShulker(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, DungeonThemes.byId("endoverhaul:fallen_spire_alive").orElseThrow()), "no run");
        core.arriveNow(h.getLevel());
        long shelled = core.liveMobs().stream().filter(e -> e.getType() == net.minecraft.world.entity.EntityType.SHULKER).count();
        long bare = core.liveMobs().stream().filter(e -> net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath().equals("shellless_shulker")).count();
        core.liveMobs().forEach(Entity::discard);
        core.run().fail(h.getLevel().getGameTime(), DungeonConfig.rules());
        h.getLevel().getServer().getPlayerList().remove(p);
        h.assertTrue(shelled == DungeonConfig.shulkersPerWave() && bare > 0, shelled + " Shulkers and " + bare + " without shells came");
        h.succeed();
    }

    /** An open arena has no ceiling: Levitation carries a fighter only so high over it. */
    @GameTest(template = "empty27", batch = "dungeon_lift_top", timeoutTicks = 200)
    public static void levitationLetsGoOverAnArena(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        p.getAbilities().invulnerable = true;
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY), "no run");
        BlockPos at = core.getBlockPos();
        int top = DungeonConfig.levitationTop();
        var lift = net.minecraft.world.effect.MobEffects.LEVITATION;
        p.teleportTo(at.getX() + 3.5, at.getY() + top - 2, at.getZ() + 0.5);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(lift, 10_000));
        h.startSequence().thenIdle(8).thenExecute(() -> {
            h.assertTrue(p.hasEffect(lift), "it let go of the fighter low down");
        }).thenWaitUntil(() -> {
            // the core minds its arena only once the creatures of every chunk round it have loaded, which can take a moment
            p.teleportTo(at.getX() + 3.5, at.getY() + top + 0.5, at.getZ() + 0.5);
            h.assertFalse(p.hasEffect(lift), "Levitation still lifts a fighter " + top + " blocks over the core");
        }).thenExecute(() -> {
            core.liveMobs().forEach(Entity::discard);
            core.run().fail(h.getLevel().getGameTime(), DungeonConfig.rules());
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    /** Light keeps a Seam Crawler off, but not one that a Trial Core called: it would sit out its wave beyond the lamps. */
    @GameTest(template = "empty27", batch = "dungeon_crawler_light", timeoutTicks = 100)
    public static void aTrialsCrawlerMindsNoLight(GameTestHelper h) {
        BlockPos lamp = new BlockPos(5, 2, 5);
        h.setBlock(lamp, Blocks.GLOWSTONE);
        var c = new io.github.rowena151.endoverhaul.crawler.SeamCrawler(io.github.rowena151.endoverhaul.registry.ModCaves.SEAM_CRAWLER.get(), h.getLevel());
        h.startSequence().thenIdle(20).thenExecute(() -> {
            BlockPos lit = h.absolutePos(lamp.above());
            h.assertTrue(c.isBright(lit), "a wild Seam Crawler has lost its fear of light");
            c.addTag(TrialCoreBlockEntity.MOB_TAG);
            h.assertFalse(c.isBright(lit), "a trial's Seam Crawler shies from light");
        }).thenSucceed();
    }

    /** Only the themes that have traps lay them: an alive Hollow Pith run's floor is plain. */
    @GameTest(template = "empty27", batch = "dungeon_no_traps", timeoutTicks = 100)
    public static void aThemeWithoutHazardsLaysNoTraps(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, DungeonThemes.byId("endoverhaul:hollow_pith_alive").orElseThrow()), "no run");
        core.arriveNow(h.getLevel());
        h.assertTrue(core.hazards().traps().isEmpty() && !core.hazards().laid(), "an alive Hollow Pith laid traps");
        for (Entity e : core.liveMobs()) e.discard();
        core.run().fail(h.getLevel().getGameTime(), DungeonConfig.rules());
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** The Swingline is a rare find in the Trial Vault too: its common table (every theme rolls it) carries the roll. */
    @GameTest(template = "empty27", batch = "dungeon_swingline", timeoutTicks = 100)
    public static void theTrialVaultSometimesPaysASwingline(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        p.setData(ModDungeons.FIRST_KEY_GIVEN.get(), Boolean.TRUE);
        int lines = 0;
        for (int i = 0; i < 1500; i++)
            for (ItemStack s : TrialVaultBlockEntity.rewards(h.getLevel(), h.absolutePos(VAULT), p, "endoverhaul:fallen_spire_quiet", false, true))
                if (s.is(io.github.rowena151.endoverhaul.registry.ModSwingline.SWINGLINE.get())) lines++;
        double want = io.github.rowena151.endoverhaul.config.SwinglineConfig.vaultChance() * 1500;
        h.assertTrue(want <= 0 || (lines > 0 && lines < want * 3 + 5), "1500 Trial Vault openings paid " + lines + " Swinglines (about " + want + " expected)");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /**
     * An arena is set into its island, not stamped on it: built over ground six blocks below its floor, its rim steps down
     * in terraces to that ground (no sheer cut), its outline is ragged (not a circle), and its floor is worn in places.
     * One quarter of a radius-12 arena is built, clipped to the template (its gate and the rest fall outside).
     */
    @GameTest(template = "empty27", batch = "dungeon_arena", timeoutTicks = 60)
    public static void anArenaStepsDownIntoItsIslandWithARaggedRim(GameTestHelper h) {
        // Several seeds: the arena's shape is random, and every one must hold (the same six wherever the test runs).
        for (long seed = 20261221L; seed < 20261221L + 6; seed++) arenaOver(h, seed);
        h.succeed();
    }

    /** How far over the core's floor the ground to stand on at (dx, dz) lies, or MIN_VALUE where there is none with two blocks free over it. */
    static int floorAt(net.minecraft.server.level.ServerLevel l, BlockPos o, int dx, int dz) {
        for (int y = 4; y >= -4; y--)
            if (l.getBlockState(o.offset(dx, y, dz)).blocksMotion())
                return y < 4 && !l.getBlockState(o.offset(dx, y + 2, dz)).blocksMotion() ? y : Integer.MIN_VALUE;
        return Integer.MIN_VALUE;
    }

    /** Every look builds a core that keeps its ground, on an open fight ring that rises and sinks, and no two dress the arena alike. */
    @GameTest(template = "empty27", batch = "dungeon_looks", timeoutTicks = 100)
    public static void everyArenaLookBuildsItsOwnRing(GameTestHelper h) {
        var l = h.getLevel();
        var made = new java.util.HashMap<java.util.Set<net.minecraft.world.level.block.Block>, String>();
        for (var style : io.github.rowena151.endoverhaul.dungeon.ArenaStyle.values()) {
            if (style.ground().isEmpty()) continue;
            for (BlockPos q : BlockPos.betweenClosed(1, 1, 1, 25, 24, 25)) h.setBlock(q, q.getY() <= 3 ? Blocks.END_STONE : Blocks.AIR);
            BlockPos o = h.absolutePos(new BlockPos(13, 5, 13));
            int[] tops = new int[13 * 13];
            java.util.Arrays.fill(tops, o.getY() - 2);
            var piece = new io.github.rowena151.endoverhaul.structure.DungeonIslandPiece(o, 77L ^ o.asLong(), null, 12, 0, -10, false,
                    io.github.rowena151.endoverhaul.structure.DungeonIslandPiece.Palette.SLATE,
                    new io.github.rowena151.endoverhaul.structure.DungeonIslandPiece.Ground(24, 4, tops), style, true);
            BlockPos lo = h.absolutePos(new BlockPos(1, 1, 1)), hi = h.absolutePos(new BlockPos(25, 24, 25));
            piece.postProcess(l, l.structureManager(), l.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(1),
                    new net.minecraft.world.level.levelgen.structure.BoundingBox(lo.getX(), lo.getY(), lo.getZ(), hi.getX(), hi.getY(), hi.getZ()),
                    new net.minecraft.world.level.ChunkPos(o), o);
            h.assertTrue(l.getBlockEntity(o.above()) instanceof TrialCoreBlockEntity be && be.ground().equals(style.ground()), "no core with its ground in " + style);
            int shut = 0, moved = 0, ring = (int) DungeonConfig.spawnRadiusMax();
            var kinds = new java.util.HashSet<net.minecraft.world.level.block.Block>();
            for (int dx = -12; dx <= 12; dx++)
                for (int dz = -12; dz <= 12; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > 3 && d <= ring) {
                        // the look's own floor is at most a few steps up or down, with room to stand over it
                        int f = floorAt(l, o, dx, dz);
                        if (f == Integer.MIN_VALUE) shut++;
                        else if (f != 0) moved++;
                        h.assertTrue(l.getBlockState(o.offset(dx, 1, dz)).isAir() || !l.getBlockState(o.offset(dx, 0, dz)).isAir(), "something hangs over the sunk floor of " + style + " at " + dx + ", " + dz);
                    }
                    for (int y = 0; y <= 14; y++) kinds.add(l.getBlockState(o.offset(dx, y, dz)).getBlock());
                }
            h.assertTrue(shut <= 6, shut + " places in the fight ring of " + style + " have no floor to stand on");
            h.assertTrue(moved > 30, "the floor of " + style + " is all but flat: " + moved + " places rise or sink");
            String twin = made.put(kinds, style.name());
            h.assertTrue(twin == null, style + " is built of just what " + twin + " is");
        }
        h.succeed();
    }

    /** A free-standing arena pays its loot but never a Threshold Key, and leaves the first-clear key to be earned past a gate. */
    @GameTest(template = "empty27", batch = "dungeon_wild_keys", timeoutTicks = 100)
    public static void aFreeStandingArenaPaysNoThresholdKey(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        p.setData(ModDungeons.FIRST_KEY_GIVEN.get(), Boolean.FALSE);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.paysKeys(), "a gate dungeon's core pays no keys");
        core.setWild();
        var vault = (TrialVaultBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(VAULT));
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY), "the core did not start a run");
        core.arriveNow(h.getLevel());
        for (int wave = 0; wave < 3; wave++) core.waveDown(h.getLevel(), h.getLevel().getGameTime(), DungeonConfig.rules());
        h.assertTrue(vault.owes(p.getUUID()), "the free-standing arena's vault owes its fighter nothing");
        h.assertTrue(AdvancementGameTests.done(h, p, "three_waves"), "a cleared trial did not earn its fighter Three Waves");
        h.assertTrue(core.run().onCooldown(p.getUUID(), h.getLevel().getGameTime()), "the clear did not spend the arena for its fighter");
        h.assertTrue(vault.open(p), "the vault did not open");
        int paid = 0;
        for (int i = 0; i < 200; i++) // the loot tables' own chance keys too, keyed runs included
            for (ItemStack s : TrialVaultBlockEntity.rewards(h.getLevel(), h.absolutePos(VAULT), p, core.theme(), true, core.paysKeys())) {
                h.assertFalse(DungeonKeys.opensDragonPortal(s), "a free-standing arena paid " + s);
                paid++;
            }
        h.assertTrue(paid > 200, "the free-standing arena pays next to nothing: " + paid);
        h.assertFalse(p.getData(ModDungeons.FIRST_KEY_GIVEN.get()), "a free-standing arena used up the first-clear key");
        for (Entity e : h.getLevel().getEntitiesOfClass(Entity.class, new AABB(h.absolutePos(CORE)).inflate(16), x -> x instanceof ItemEntity || x.getTags().contains(TrialCoreBlockEntity.MOB_TAG))) e.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /**
     * A Trial Core outlives its chunk: saved, unloaded and read back from disk, both from a finished chunk and from one saved
     * half made (which hands its block entities over only as the chunk starts to tick), it keeps its ground, its cooldowns
     * and its arena's kind, and runs.
     */
    @GameTest(template = "empty5", batch = "dungeon_reload", timeoutTicks = 4000)
    public static void aTrialCoreKeepsAndRunsAfterItsChunkIsReloaded(GameTestHelper h) {
        var l = h.getLevel();
        var cs = l.getChunkSource();
        var o = new net.minecraft.world.level.ChunkPos(h.absolutePos(BlockPos.ZERO));
        // far from every test's chunks, and from each other
        var done = new net.minecraft.world.level.ChunkPos(o.x + 400, o.z + 400);
        var half = new net.minecraft.world.level.ChunkPos(o.x + 440, o.z + 400);
        java.util.UUID spent = java.util.UUID.randomUUID();
        int y = 100;
        BlockPos a = done.getBlockAt(8, y, 8), b = half.getBlockAt(8, y, 8);
        var core = ModDungeons.TRIAL_CORE.get().defaultBlockState();
        // the finished chunk
        l.getChunk(done.x, done.z);
        l.setBlock(a, core, 3);
        // the half-made one: the block and its entity as an arena's piece leaves them, before its chunk's features ran
        var proto = cs.getChunk(half.x, half.z, net.minecraft.world.level.chunk.status.ChunkStatus.CARVERS, true);
        h.assertTrue(proto instanceof net.minecraft.world.level.chunk.ProtoChunk, "no half-made chunk to save, but " + proto);
        proto.setBlockState(b, core, false);
        var fresh = new TrialCoreBlockEntity(b, core);
        proto.setBlockEntity(fresh);
        proto.setUnsaved(true);
        TrialCoreBlockEntity[] was = {(TrialCoreBlockEntity) l.getBlockEntity(a), fresh};
        for (TrialCoreBlockEntity be : was) {
            be.setGround("endoverhaul:end_wastes");
            be.setWild();
            be.run().restore(TrialRun.Phase.IDLE, 0, 0, 0, 0, false, java.util.Set.of(), java.util.Map.of(spent, l.getGameTime() + 1_000_000));
            be.setChanged();
        }
        BlockPos[] at = {a, b};
        h.startSequence().thenIdle(200).thenExecute(() -> {
            // read back but not ticking yet, as the smoke test's scans see a chunk
            var early = l.getChunk(half.x, half.z);
            EndOverhaul.LOGGER.info("half-made chunk read back, before it ticks: core in its block entities {}, waiting as saved data {}",
                    early.getBlockEntities().containsKey(b), early.getBlockEntityNbt(b) != null);
            for (BlockPos q : at) l.setChunkForced(q.getX() >> 4, q.getZ() >> 4, true);
            long deadline = System.nanoTime() + 60_000_000_000L;
            for (BlockPos q : at)
                while (!l.isPositionEntityTicking(q) && System.nanoTime() < deadline) if (!cs.pollTask()) java.util.concurrent.locks.LockSupport.parkNanos(100_000L);
        }).thenIdle(5).thenExecute(() -> {
            for (int i = 0; i < 2; i++) {
                String which = i == 0 ? "the finished chunk's core" : "the half-made chunk's core";
                h.assertTrue(l.getBlockState(at[i]).is(ModDungeons.TRIAL_CORE.get()), which + " is gone");
                // straight from the chunk's own list, which is what ticks and draws: nothing asks for it by place first
                var held = l.getChunkAt(at[i]).getBlockEntities().get(at[i]);
                h.assertTrue(held instanceof TrialCoreBlockEntity, which + " came back with no block entity: " + held);
                var be = (TrialCoreBlockEntity) held;
                h.assertTrue(be != was[i], which + " never left memory: nothing was reloaded");
                h.assertTrue("endoverhaul:end_wastes".equals(be.ground()) && !be.paysKeys(), which + " forgot its arena: " + be.ground());
                long now = l.getGameTime();
                h.assertTrue(be.run().onCooldown(spent, now) && !be.run().canStart(spent, now), which + " forgot who has spent it");
                ServerPlayer p = h.makeMockServerPlayerInLevel();
                p.setGameMode(GameType.SURVIVAL);
                p.moveTo(at[i].getX() + 0.5, at[i].getY() + 1, at[i].getZ() + 2.5, 0, 0);
                h.assertTrue(be.tryStart(p, ItemStack.EMPTY), which + " does not start a run");
                be.arriveNow(l);
                h.assertTrue(be.run().phase() == TrialRun.Phase.ACTIVE && !be.liveMobs().isEmpty() && be.theme().startsWith("endoverhaul:fallen_spire"),
                        which + " runs " + be.theme() + " with " + be.liveMobs().size() + " creatures");
                be.liveMobs().forEach(Entity::discard);
                l.getServer().getPlayerList().remove(p);
                l.removeBlock(at[i], false);
                l.setChunkForced(at[i].getX() >> 4, at[i].getZ() >> 4, false);
            }
        }).thenSucceed();
    }

    private static void arenaOver(GameTestHelper h, long seed) {
        var l = h.getLevel();
        int groundY = 3, floorY = 9;
        for (int x = 1; x < 26; x++)
            for (int z = 1; z < 26; z++)
                for (int y = 1; y <= 13; y++) h.setBlock(new BlockPos(x, y, z), y <= groundY ? Blocks.END_STONE : Blocks.AIR);
        BlockPos o = h.absolutePos(new BlockPos(3, floorY, 3));
        var lattice = io.github.rowena151.endoverhaul.lattice.EndLattice.get(l.getServer());
        var x = new io.github.rowena151.endoverhaul.rift.RiftExtras.Extra(lattice.nearestSatellite(0, 0), 9_999_001,
                io.github.rowena151.endoverhaul.rift.RiftExtras.Kind.DUNGEON, o.getX(), o.getZ() - 58, o.getX(), o.getZ() - 10);
        int r = 12;
        int[] tops = new int[13 * 13];
        java.util.Arrays.fill(tops, h.absolutePos(new BlockPos(0, groundY, 0)).getY());
        var ground = new io.github.rowena151.endoverhaul.structure.DungeonIslandPiece.Ground(24, 4, tops);
        // The piece's randomness mixes its seed with its position (BuildPiece.rand): undo the position so the same six
        // arenas are built wherever the test runs (2026-12-21: it failed now and then, by where its batch was placed).
        var piece = new io.github.rowena151.endoverhaul.structure.DungeonIslandPiece(o, seed ^ o.asLong(), x, r, 0, -10, false,
                io.github.rowena151.endoverhaul.structure.DungeonIslandPiece.Palette.SLATE, ground);
        BlockPos lo = h.absolutePos(new BlockPos(1, 1, 1)), hi = h.absolutePos(new BlockPos(25, 13, 25));
        var clip = new net.minecraft.world.level.levelgen.structure.BoundingBox(lo.getX(), lo.getY(), lo.getZ(), hi.getX(), hi.getY(), hi.getZ());
        piece.postProcess(l, l.structureManager(), l.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(1), clip,
                new net.minecraft.world.level.ChunkPos(o), o);
        // Each bearing across the quarter: where the floor ends, and the rim's tops beyond it (the ground's surface, under any
        // pillar or rubble standing on it).
        for (int px = 1; px <= 12; px++)
            for (int pz = 1; pz <= 12; pz++)
                h.assertTrue(h.getBlockState(new BlockPos(px, floorY + 1, pz)).isAir() || !h.getBlockState(new BlockPos(px, floorY, pz)).isAir(), "a pillar or its fallen top hangs in the air at " + px + ", " + pz);
        int terraced = 0, steps = 0;
        double minEdge = Double.MAX_VALUE, maxEdge = 0;
        for (int i = 1; i <= 8; i++) {
            double a = i * (Math.PI / 2) / 9;
            int last = floorY, edgeAt = -1;
            for (double d = 9.5; d <= 20; d += 0.5) { // inside it the floor itself rises and sinks
                int lx = 3 + (int) Math.round(Math.cos(a) * d), lz = 3 + (int) Math.round(Math.sin(a) * d);
                if (lx > 24 || lz > 24) break;
                int top = groundY;
                for (int y = floorY; y > groundY; y--) {
                    BlockPos q = new BlockPos(lx, y, lz);
                    var st = h.getBlockState(q);
                    if (st.isCollisionShapeFullBlock(l, h.absolutePos(q))) {
                        top = y;
                        break;
                    }
                }
                if (top == floorY && edgeAt < 0) continue;
                if (edgeAt < 0) {
                    edgeAt = (int) Math.round(d);
                    minEdge = Math.min(minEdge, d);
                    maxEdge = Math.max(maxEdge, d);
                }
                if (top > groundY && top < floorY) terraced++;
                // A dithered terrace may step back up once, and a loose rubble block may sit on it.
                h.assertTrue(top <= last + DungeonConfig.arenaTerraceStep() + 1, "the rim climbs back up at bearing " + i + ", " + d + " out: " + top + " after " + last + " (seed " + seed + ")");
                h.assertTrue(last - top <= 6, "a sheer cut of " + (last - top) + " at bearing " + i + ", " + d + " out (seed " + seed + ")");
                if (top < last) steps++;
                last = top;
            }
            h.assertTrue(edgeAt > 0, "the floor never ends at bearing " + i + " (seed " + seed + ")");
        }
        h.assertTrue(terraced >= 8, "only " + terraced + " rim columns stand between the floor and the ground (a stamped disc; seed " + seed + ")");
        h.assertTrue(steps >= 8, "only " + steps + " steps down across the rim (seed " + seed + ")");
        h.assertTrue(maxEdge - minEdge >= 1.0, "the floor's outline is a circle (" + minEdge + " to " + maxEdge + ", seed " + seed + ")");
        int worn = 0, floorBlocks = 0;
        var tile = io.github.rowena151.endoverhaul.registry.ModGround.VOID_SLATE_TILES.get();
        var polished = io.github.rowena151.endoverhaul.registry.ModGround.POLISHED_VOID_SLATE.get();
        for (int lx = 3; lx <= 3 + r + 3; lx++)
            for (int lz = 3; lz <= 3 + r + 3; lz++) {
                if (Math.hypot(lx - 3, lz - 3) < 4 || h.getBlockState(new BlockPos(lx, floorY + 1, lz)).isCollisionShapeFullBlock(l, h.absolutePos(new BlockPos(lx, floorY + 1, lz))))
                    continue; // round the dais, or under a pillar
                var st = h.getBlockState(new BlockPos(lx, floorY, lz));
                if (!st.isCollisionShapeFullBlock(l, h.absolutePos(new BlockPos(lx, floorY, lz)))) continue; // past the floor's edge
                floorBlocks++;
                if (!st.is(tile) && !st.is(polished)) worn++;
            }
        h.assertTrue(worn > 0 && worn < floorBlocks, worn + " of " + floorBlocks + " floor blocks worn (seed " + seed + ")");
        h.assertTrue(h.getBlockState(new BlockPos(3, floorY + 1, 3)).is(ModDungeons.TRIAL_CORE.get()), "no Trial Core on the dais (seed " + seed + ")");
    }
}
