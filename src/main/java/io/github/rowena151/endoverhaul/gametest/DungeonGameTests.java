package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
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

    @GameTest(template = "empty5")
    public static void theThemeTableLoadsWithHooksForLaterBiomes(GameTestHelper h) {
        h.assertTrue(DungeonThemes.all().size() >= 19, "only " + DungeonThemes.all().size() + " dungeon themes loaded");
        for (String id : new String[] {"hollow_pith_alive", "hollow_pith_quiet", "shulker_hive_spire", "sunken_reliquary", "chain_forge_alive", "fallen_spire_quiet",
                "drowned_reliquary", "chime_warren", "wayfarer_ruin_quiet"})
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

    @GameTest(template = "empty27", batch = "dungeon_run", timeoutTicks = 1200)
    public static void threeWavesClearTheRunPayOnceAndSpendTheDungeonForThatPlayer(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY), "the core did not start a run");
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
            p.setData(ModDungeons.FIRST_KEY_GIVEN.get(), Boolean.FALSE);
            h.assertTrue(vault.open(p), "the vault did not open for the fighter");
            AABB around = new AABB(h.absolutePos(VAULT)).inflate(3);
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, around);
            h.assertTrue(drops.stream().anyMatch(i -> i.getItem().is(ModItems.TRIAL_KEY.get())), "the first clear paid no Threshold Key: " + drops);
            h.assertTrue(p.getData(ModDungeons.FIRST_KEY_GIVEN.get()), "the first-clear key is not remembered");
            h.assertFalse(vault.open(p), "the vault opened twice for one clear");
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
        h.assertTrue(p.getMainHandItem().getCount() == 1, "the key was not used up: " + p.getMainHandItem());
        var theme = DungeonThemes.byId(core.theme()).orElseThrow();
        int asked = theme.waves().get(0).stream().mapToInt(s -> s.count()).sum();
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
        Entity mob = core.liveMobs().get(0);
        h.assertFalse(TrialCoreBlockEntity.strayCreature(mob), "a creature of the running wave counts as a stray");
        core.run().fail(h.getLevel().getGameTime(), DungeonConfig.rules());
        h.assertTrue(TrialCoreBlockEntity.strayCreature(mob), "a creature of a failed run is kept");
        for (Entity e : core.liveMobs()) e.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
