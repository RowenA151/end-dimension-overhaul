package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.KeeperCombatConfig;
import io.github.rowena151.endoverhaul.entity.KeeperCrew;
import io.github.rowena151.endoverhaul.entity.Shellward;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.registry.ModEntities;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.shellless.ShelllessShulker;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Shellless that work the Threshold Keeper (Rowen 2026-12-23): who gets out when, and where they go. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class KeeperCrewGameTests {
    private KeeperCrewGameTests() {}

    private static ThresholdKeeper keeper(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        return h.spawn(ModEntities.THRESHOLD_KEEPER.get(), new BlockPos(13, 1, 13));
    }

    private static List<ShelllessShulker> out(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ShelllessShulker.class, h.getBounds(), ShelllessShulker::isAlive);
    }

    private static void wound(ThresholdKeeper k, double share) {
        k.setHealth((float) (k.getMaxHealth() * share) + 1);
        k.invulnerableTime = 0;
        k.hurt(k.damageSources().generic(), 8);
    }

    private static int shift() {
        return EndOverhaulConfig.keeperShiftTicks() + 3;
    }

    /** One out at each new phase with that arm slack and the Keeper open for a moment, the last two out of the rubble. */
    @GameTest(template = "empty27", batch = "keeper_crew", timeoutTicks = 400)
    public static void theKeepersCrewGetsOutOneByOne(GameTestHelper h) {
        ThresholdKeeper k = keeper(h);
        k.awaken();
        h.onEachTick(() -> out(h).forEach(ShelllessShulker::setPersistenceRequired)); // the only players may be far off, at other tests
        var at = k.position();
        int risen = EndOverhaulConfig.keeperAwakenTicks() + 3;
        h.startSequence().thenIdle(risen).thenExecute(() -> {
            h.assertTrue(k.crew() == KeeperCrew.ABOARD && !k.isVulnerable() && out(h).isEmpty(), "rising, it lost one already");
            wound(k, EndOverhaulConfig.keeperPhase2());
        }).thenIdle(shift()).thenExecute(() -> {
            h.assertTrue(k.phase() == ThresholdKeeper.UNBOUND && k.crew() == 3 && out(h).size() == 1, "unbound: aboard " + k.crew() + ", out " + out(h).size());
            h.assertTrue(k.isVulnerable() && k.slackArm() == KeeperCrew.FREE_ARM, "its arm isn't slack");
        }).thenIdle(KeeperCombatConfig.crewOpening() + 2).thenExecute(() -> {
            h.assertTrue(!k.isVulnerable() && k.slackArm() == KeeperCrew.NONE, "the others never took its arm over");
            wound(k, EndOverhaulConfig.keeperPhase3());
        }).thenIdle(shift()).thenExecute(() -> {
            h.assertTrue(k.position().distanceTo(at) < 0.1, "they shoved it " + k.position().distanceTo(at) + " along");
            h.assertTrue(k.crew() == 2 && out(h).size() == 2 && k.slackArm() == KeeperCrew.CHAIN_ARM, "bared: aboard " + k.crew() + ", out " + out(h).size());
            k.kill();
        }).thenIdle(ThresholdKeeper.DEATH_TICKS + 5).thenExecute(() -> {
            h.assertTrue(out(h).size() == 4 && out(h).stream().allMatch(ShelllessShulker::ofCrew), "out of the rubble: " + out(h).size());
            h.assertTrue(k.isRemoved(), "its body is still there");
        }).thenSucceed();
    }

    /** It fights nobody, not even who strikes it; and that outlasts a save. */
    @GameTest(template = "empty27", batch = "keeper_crew2", timeoutTicks = 200)
    public static void oneOfTheCrewFightsNobody(GameTestHelper h) {
        ThresholdKeeper k = keeper(h);
        k.discard();
        ShelllessShulker s = h.spawn(ModShellless.SHELLLESS.get(), new BlockPos(13, 1, 13));
        s.joinCrew();
        s.setPersistenceRequired();
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(15, 1, 13));
        pig.setNoAi(true);
        s.hurt(s.damageSources().mobAttack(pig), 2);
        s.setTarget(pig);
        CompoundTag tag = new CompoundTag();
        s.saveWithoutId(tag);
        ShelllessShulker again = ModShellless.SHELLLESS.get().create(h.getLevel());
        again.load(tag);
        h.assertTrue(again.ofCrew(), "it forgot where it came from");
        h.onEachTick(() -> h.assertTrue(s.getTarget() == null && pig.getHealth() == pig.getMaxHealth(), "it went for somebody"));
        h.runAfterDelay(120, h::succeed);
    }

    /** In with a Shulker it stays: it isn't let out for being well, only when the Shulker dies. */
    @GameTest(template = "empty27", batch = "keeper_crew4", timeoutTicks = 500)
    public static void theCrewStaysWithAShulker(GameTestHelper h) {
        keeper(h).discard();
        var host = h.spawn(EntityType.SHULKER, new BlockPos(18, 1, 13));
        host.setPersistenceRequired();
        host.addTag(io.github.rowena151.endoverhaul.endfolk.EndFolk.AS_IN_END);
        ShelllessShulker s = h.spawn(ModShellless.SHELLLESS.get(), new BlockPos(12, 1, 13));
        s.joinCrew();
        s.setPersistenceRequired();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(out(h).isEmpty(), "it never got in"))
                .thenExecuteFor(100, () -> h.assertTrue(out(h).isEmpty(), "it was put out again"))
                .thenExecute(host::kill)
                .thenWaitUntil(() -> h.assertTrue(out(h).size() == 1 && out(h).getFirst().ofCrew(), "it went with its host")).thenSucceed();
    }

    /** It makes for a Shellward and squeezes in; when that box breaks it comes out again, no more and no fewer. */
    @GameTest(template = "empty27", batch = "keeper_crew3", timeoutTicks = 400)
    public static void theCrewSqueezesInWithAShellward(GameTestHelper h) {
        ThresholdKeeper k = keeper(h);
        k.discard();
        Shellward box = h.spawn(ModKeeperCompanions.SHELLWARD.get(), new BlockPos(20, 1, 13));
        ShelllessShulker s = h.spawn(ModShellless.SHELLLESS.get(), new BlockPos(10, 1, 13));
        s.joinCrew();
        s.setPersistenceRequired();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(box.guests() == 1 && out(h).isEmpty(), "it never got into the box")).thenExecute(() -> {
            CompoundTag tag = new CompoundTag();
            box.saveWithoutId(tag);
            Shellward again = ModKeeperCompanions.SHELLWARD.get().create(h.getLevel());
            again.load(tag);
            h.assertTrue(again.guests() == 1, "the box forgot who is in it");
            box.kill();
            h.assertTrue(out(h).stream().filter(ShelllessShulker::ofCrew).count() == 1, "out of the broken box: " + out(h).size());
        }).thenSucceed();
    }
}
