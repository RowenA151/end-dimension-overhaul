package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.KeeperCombatConfig;
import io.github.rowena151.endoverhaul.entity.KeeperVictors;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.loot.KeeperSurveyFunction;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure;
import io.github.rowena151.endoverhaul.structure.KeeperSurvey;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Keeper hunt and the Keeper's fight reading true (audit 2026-12-19): fixed melee spread, no blow skips a phase,
 * co-op health, a Trial Key per fighter, the vault's Rift Gate for fighters only, the Keeper's Survey, and Shellwards
 * that outlast Peaceful.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class KeeperHuntGameTests {
    private KeeperHuntGameTests() {}

    private static int risen() {
        return EndOverhaulConfig.keeperAwakenTicks() + 2;
    }

    private static Pig sandbag(GameTestHelper h, BlockPos at) {
        Pig pig = h.spawn(EntityType.PIG, at);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        pig.setHealth(1000);
        pig.setNoAi(true);
        pig.setPersistenceRequired();
        return pig;
    }

    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void meleeLandsInsideItsSpread(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setCrew(0); // or they run off into other tests
        k.setNoAi(true);
        Pig pig = sandbag(h, new BlockPos(3, 1, 2));
        double atk = k.getAttributeValue(Attributes.ATTACK_DAMAGE), s = KeeperCombatConfig.meleeSpread();
        float lo = Float.MAX_VALUE, hi = 0;
        for (int i = 0; i < 40; i++) {
            pig.invulnerableTime = 0;
            float before = pig.getHealth();
            k.doHurtTarget(pig);
            float d = before - pig.getHealth();
            lo = Math.min(lo, d);
            hi = Math.max(hi, d);
        }
        h.assertTrue(lo >= atk * (1 - s) - 1e-3 && hi <= atk * (1 + s) + 1e-3,
                "blows " + lo + ".." + hi + " outside " + atk * (1 - s) + ".." + atk * (1 + s));
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 120)
    public static void noBlowSkipsTheBaredEye(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setCrew(0); // or they run off into other tests
        k.setNoAi(true);
        k.awaken();
        h.runAfterDelay(risen(), () -> {
            k.hurt(k.damageSources().generic(), 10_000F);
            h.assertTrue(k.isAlive() && k.phase() == ThresholdKeeper.UNBOUND, "a huge guard blow: phase " + k.phase() + " health " + k.getHealth());
            h.assertTrue(k.getHealth() > k.getMaxHealth() * EndOverhaulConfig.keeperPhase3(), "guard blow left it in the last phase: " + k.getHealth());
        });
        h.runAfterDelay(risen() + EndOverhaulConfig.keeperShiftTicks() + 2, () -> {
            k.invulnerableTime = 0;
            k.hurt(k.damageSources().generic(), 10_000F);
            h.assertTrue(k.isAlive() && k.phase() == ThresholdKeeper.BARED, "a huge unbound blow: phase " + k.phase() + " alive " + k.isAlive());
            h.assertTrue(k.getHealth() >= k.getMaxHealth() * Math.min(KeeperCombatConfig.lastPhaseFloor(), EndOverhaulConfig.keeperPhase3()) - 1e-3,
                    "the Bared Eye starts at " + k.getHealth());
        });
        h.runAfterDelay(risen() + 2 * EndOverhaulConfig.keeperShiftTicks() + 4, () -> {
            k.invulnerableTime = 0;
            k.hurt(k.damageSources().generic(), 10_000F);
            h.assertFalse(k.isAlive(), "the Bared Eye survived a killing blow");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 120)
    @SuppressWarnings("deprecation")
    public static void healthGrowsWithFightersAndEachWinsAKey(GameTestHelper h) {
        ThresholdKeeper k = h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(2, 1, 2));
        k.setCrew(0); // or they run off into other tests
        k.setNoAi(true);
        k.setHome(k.blockPosition());
        k.awaken();
        ServerPlayer a = h.makeMockServerPlayerInLevel(), b = h.makeMockServerPlayerInLevel(), idle = h.makeMockServerPlayerInLevel();
        a.moveTo(h.absoluteVec(new Vec3(4.5, 1, 2.5)));
        b.moveTo(h.absoluteVec(new Vec3(0.5, 1, 2.5)));
        idle.moveTo(h.absoluteVec(new Vec3(2.5, 1, 4.5)));
        float base = (float) EndOverhaulConfig.keeperHealth();
        h.runAfterDelay(risen(), () -> {
            k.hurt(k.damageSources().playerAttack(a), 1.0F);
            k.invulnerableTime = 0;
            k.hurt(k.damageSources().playerAttack(b), 1.0F);
            double want = base * io.github.rowena151.endoverhaul.entity.KeeperRules.healthMultiplier(Math.max(2, k.fightersCounted()),
                    KeeperCombatConfig.healthPerFighter(), KeeperCombatConfig.maxFighters());
            h.assertTrue(k.fightersCounted() >= 2, "fighters counted " + k.fightersCounted());
            h.assertTrue(Math.abs(k.getMaxHealth() - want) < 0.01, "max health " + k.getMaxHealth() + ", want " + want);
            h.assertTrue(k.getHealth() > k.getMaxHealth() * 0.9F, "health kept its share: " + k.getHealth() + "/" + k.getMaxHealth());
            h.assertTrue(k.contributors().size() == 2, "contributors " + k.contributors().size());
            k.kill();
        });
        h.runAfterDelay(risen() + 5, () -> {
            List<ItemEntity> keys = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8),
                    e -> e.getItem().is(ModItems.TRIAL_KEY.get()));
            h.assertTrue(keys.size() == 2, keys.size() + " keys for two fighters");
            h.assertTrue(keys.stream().anyMatch(e -> a.getUUID().equals(e.getTarget())) && keys.stream().anyMatch(e -> b.getUUID().equals(e.getTarget())),
                    "each key is not its fighter's");
            KeeperVictors v = KeeperVictors.get(h.getLevel());
            h.assertTrue(v.fought(k.post(), 1, a.getUUID()) && v.fought(k.post(), 1, b.getUUID()), "the fighters were not recorded");
            h.assertFalse(v.fought(k.post(), 1, idle.getUUID()), "a bystander was recorded as a fighter");
            for (ServerPlayer p : List.of(a, b, idle)) h.getLevel().getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 400)
    @SuppressWarnings("deprecation")
    public static void vaultGivesItsGateOnlyToFighters(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer fighter = h.makeMockServerPlayerInLevel(), other = h.makeMockServerPlayerInLevel();
        BlockPos vault = h.absolutePos(new BlockPos(2, 1, 2));
        KeeperVictors.get(level).record(vault.offset(0, 0, -15), List.of(fighter.getUUID()));
        var table = level.getServer().reloadableRegistries().getLootTable(KeeperDungeonPiece.VAULT_LOOT);
        List<ItemStack> won = table.getRandomItems(params(level, vault, fighter));
        List<ItemStack> lost = table.getRandomItems(params(level, vault, other));
        h.assertTrue(won.stream().anyMatch(i -> i.is(ModItems.RIFT_GATE.get())), "the fighter got no Rift Gate: " + won);
        h.assertFalse(lost.stream().anyMatch(i -> i.is(ModItems.RIFT_GATE.get())), "a player who never fought got a Rift Gate: " + lost);
        for (List<ItemStack> got : List.of(won, lost)) {
            h.assertTrue(got.stream().anyMatch(i -> i.is(ModItems.TRIAL_KEY.get())), "the key did not come back: " + got);
            h.assertTrue(got.stream().anyMatch(i -> i.is(Items.FILLED_MAP)), "no survey or chart: " + got);
        }
        // the display roll (no player): no gate and no new map
        var display = table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(vault))
                .create(LootContextParamSets.VAULT));
        h.assertFalse(display.stream().anyMatch(i -> i.is(ModItems.RIFT_GATE.get())), "the display roll shows a gate");
        level.getServer().getPlayerList().remove(fighter);
        level.getServer().getPlayerList().remove(other);
        h.succeed();
    }

    private static LootParams params(ServerLevel level, BlockPos at, ServerPlayer p) {
        return new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(at)).withParameter(LootContextParams.THIS_ENTITY, p)
                .create(LootContextParamSets.VAULT);
    }

    /** The survey's search finds a real dungeon start, and the map is an End map centred on its hall with an X. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void surveyMarksARealDungeon(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "no End");
        var l = io.github.rowena151.endoverhaul.lattice.EndLattice.get(h.getLevel().getServer());
        var c = l.nearestCluster(0, 0);
        int e = l.settings().endScale();
        double fx = (c.centerX() + c.domainRadius()) * (double) e + EndOverhaulConfig.keeperDungeonDomainDistance(), fz = c.centerZ() * (double) e;
        var found = KeeperSurvey.nearest(end, fx, fz, 0);
        h.assertTrue(found.isPresent(), "no dungeon within " + KeeperCombatConfig.surveySearch() + " of " + fx + ", " + fz);
        BlockPos hall = found.get().hall();
        // The game-test world generates no structures, so the real start is checked by the smoke test; here: the hall
        // stands in the footprint of a site its placement chunk would try, past every domain.
        var cp = found.get().start();
        boolean inSite = io.github.rowena151.endoverhaul.worldgen.KeeperDungeonSites.candidates(l, cp.x, cp.z).stream()
                .anyMatch(site -> site.distance(hall.getX(), hall.getZ()) == 0);
        h.assertTrue(inSite, "the hall " + hall + " is not on a site chunk " + cp + " would try");
        h.assertTrue(KeeperDungeonStructure.farFromDomains(l, hall.getX(), hall.getZ()), "the survey marks a hall near a domain: " + hall);
        ItemStack map = KeeperSurveyFunction.survey(end, hall);
        var data = MapItem.getSavedData(map, end);
        h.assertTrue(data != null && data.dimension == Level.END && data.centerX == hall.getX() && data.centerZ == hall.getZ(), "not an End map on the hall");
        var marks = map.get(DataComponents.MAP_DECORATIONS);
        h.assertTrue(marks != null && marks.decorations().containsKey("keeper"), "no X on the hall");
        // the vault's survey leads elsewhere
        var next = KeeperSurvey.nearest(end, hall.getX(), hall.getZ(), KeeperCombatConfig.surveySkipOwn());
        h.assertTrue(next.isEmpty() || next.get().hall().distSqr(hall) > (double) KeeperCombatConfig.surveySkipOwn() * KeeperCombatConfig.surveySkipOwn(),
                "the next survey points back at the same dungeon");
        h.succeed();
    }

    /** Shellwards stand shut through Peaceful instead of vanishing, and pick no fights there. */
    @GameTest(template = "empty5", timeoutTicks = 40)
    public static void shellwardOutlastsPeaceful(GameTestHelper h) {
        Shellward w = h.spawn(io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.SHELLWARD.get(), new BlockPos(2, 1, 2));
        w.setPersistenceRequired();
        Pig pig = sandbag(h, new BlockPos(4, 1, 2));
        var server = h.getLevel().getServer();
        Difficulty was = server.getWorldData().getDifficulty();
        try {
            server.setDifficulty(Difficulty.PEACEFUL, true);
            w.checkDespawn();
            w.setTarget(pig);
            h.assertFalse(w.isRemoved(), "a Shellward vanished on Peaceful");
            h.assertTrue(w.getTarget() == null, "a Shellward picked a fight on Peaceful");
        } finally {
            server.setDifficulty(was, true);
        }
        h.succeed();
    }
}
