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
        h.assertTrue(DungeonThemes.all().size() >= 23, "only " + DungeonThemes.all().size() + " dungeon themes loaded");
        for (String id : new String[] {"hollow_pith_alive", "hollow_pith_quiet", "shulker_hive_spire", "sunken_reliquary", "chain_forge_alive", "fallen_spire_quiet",
                "drowned_reliquary", "chime_warren", "wayfarer_ruin_quiet", "lantern_crypt_alive", "lantern_crypt_quiet", "upturned"})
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
        h.assertTrue(core.liveMobs().stream().allMatch(e -> e instanceof io.github.rowena151.endoverhaul.under.ChimeCrawler),
                "the Chime Warren's first wave is " + core.liveMobs());
        for (Entity e : core.liveMobs()) e.discard();
        core.run().fail(l.getGameTime(), DungeonConfig.rules());
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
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
        for (Entity e : core.liveMobs()) e.discard();
        var traps = core.hazards().traps();
        h.assertTrue(!traps.isEmpty(), "the run laid no blink traps");
        var trap = traps.get(0);
        Vec3 on = Vec3.atBottomCenterOf(trap.at);
        p.teleportTo(on.x, on.y, on.z);
        // it winds up first (gallery finding 7): time to see it and step off, and the client is told
        h.runAfterDelay(4, () -> {
            h.assertTrue(p.position().distanceTo(on) < 1.5, "the trap blinked its player with no warning");
            h.assertTrue(trap.blinkAt() > h.getLevel().getGameTime(), "the trap stepped on is not winding up");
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

    /** A pushing beam shoves a player on its line away from the core, toward the drop; one off its line stays put. */
    @GameTest(template = "empty27", batch = "dungeon_beam", timeoutTicks = 100)
    public static void aPushingBeamShovesPlayersOnItsLineAwayFromTheCore(GameTestHelper h) {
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
        int hit = io.github.rowena151.endoverhaul.dungeon.DungeonHazards.fire(l, c, beam, java.util.List.of(on, off));
        h.assertTrue(hit == 1, "the beam caught " + hit + " players");
        Vec3 v = on.getDeltaMovement();
        h.assertTrue(v.z < -0.5 && v.y > 0, "the caught player was pushed " + v + ", not away from the core");
        h.assertTrue(off.getDeltaMovement().lengthSqr() < 1.0e-6, "a player off the beam's line was pushed " + off.getDeltaMovement());
        for (ServerPlayer q : new ServerPlayer[] {on, off}) l.getServer().getPlayerList().remove(q);
        h.succeed();
    }

    /** Only the themes that have traps lay them: an alive Hollow Pith run's floor is plain. */
    @GameTest(template = "empty27", batch = "dungeon_no_traps", timeoutTicks = 100)
    public static void aThemeWithoutHazardsLaysNoTraps(GameTestHelper h) {
        arena(h);
        ServerPlayer p = player(h);
        TrialCoreBlockEntity core = core(h);
        h.assertTrue(core.tryStart(p, ItemStack.EMPTY, DungeonThemes.byId("endoverhaul:hollow_pith_alive").orElseThrow()), "no run");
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
            for (ItemStack s : TrialVaultBlockEntity.rewards(h.getLevel(), h.absolutePos(VAULT), p, "endoverhaul:fallen_spire_quiet", false))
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

    /** Every look builds a core that keeps its ground, on an open fight ring, and no two dress the arena alike. */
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
            int shut = 0, ring = (int) DungeonConfig.spawnRadiusMax();
            var kinds = new java.util.HashSet<net.minecraft.world.level.block.Block>();
            for (int dx = -12; dx <= 12; dx++)
                for (int dz = -12; dz <= 12; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > 3 && d <= ring && l.getBlockState(o.offset(dx, 2, dz)).blocksMotion()) shut++;
                    for (int y = 0; y <= 14; y++) kinds.add(l.getBlockState(o.offset(dx, y, dz)).getBlock());
                }
            h.assertTrue(shut <= 6, shut + " blocks stand in the fight ring of " + style);
            String twin = made.put(kinds, style.name());
            h.assertTrue(twin == null, style + " is built of just what " + twin + " is");
        }
        h.succeed();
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
        int terraced = 0, steps = 0;
        double minEdge = Double.MAX_VALUE, maxEdge = 0;
        for (int i = 1; i <= 8; i++) {
            double a = i * (Math.PI / 2) / 9;
            int last = floorY, edgeAt = -1;
            for (double d = 2; d <= 20; d += 0.5) {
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
