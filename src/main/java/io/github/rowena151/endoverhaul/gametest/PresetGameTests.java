package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class PresetGameTests {
    /** One test flips the preset for both cases, so no other test sees PUBLIC. */
    @GameTest(template = "empty5", batch = "presets")
    public static void aPublicServerKeepsLatticeGateFramesWhole(GameTestHelper h) {
        BlockPos frame = new BlockPos(1, 1, 2), portal = new BlockPos(2, 1, 2);
        h.setBlock(frame, Blocks.CRYING_OBSIDIAN);
        h.setBlock(portal, ModLattice.LATTICE_PORTAL.get());
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        var was = EndOverhaulConfig.serverPreset();
        try {
            EndOverhaulConfig.presetForTests(EndOverhaulConfig.Preset.PUBLIC);
            h.assertFalse(EndOverhaulConfig.relayCommunal() || EndOverhaulConfig.riftRecallFromOthers() || EndOverhaulConfig.latticeGatesDestructible(),
                    "the public preset left a private setting on");
            h.assertTrue(EndOverhaulConfig.heartKillerOnly(), "the public preset lets anyone take a Heart");
            p.gameMode.destroyBlock(h.absolutePos(frame));
            h.assertBlockPresent(Blocks.CRYING_OBSIDIAN, frame);
            h.assertBlockPresent(ModLattice.LATTICE_PORTAL.get(), portal);
            EndOverhaulConfig.presetForTests(EndOverhaulConfig.Preset.PRIVATE);
            h.assertTrue(EndOverhaulConfig.relayCommunal() && EndOverhaulConfig.latticeGatesDestructible() && !EndOverhaulConfig.heartKillerOnly(),
                    "the private preset is not the default behaviour");
            p.gameMode.destroyBlock(h.absolutePos(frame));
            h.assertBlockNotPresent(Blocks.CRYING_OBSIDIAN, frame);
            h.assertBlockNotPresent(ModLattice.LATTICE_PORTAL.get(), portal);
        } finally {
            EndOverhaulConfig.presetForTests(was);
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aDragonRemembersWhoStruckTheKillingBlow(GameTestHelper h) {
        var d = io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
        h.assertTrue(d != null, "no dragon");
        d.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2, 3, 2)));
        var p = h.makeMockServerPlayerInLevel();
        try {
            d.die(h.getLevel().damageSources().playerAttack(p));
            h.assertTrue(p.getUUID().equals(d.slayer()), "the dragon forgot its slayer: " + d.slayer());
            var bot = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "turret"));
            var d2 = io.github.rowena151.endoverhaul.registry.ModDragon.CLUSTER_DRAGON.get().create(h.getLevel());
            d2.die(h.getLevel().damageSources().playerAttack(bot));
            h.assertTrue(d2.slayer() == null, "a machine was recorded as the slayer");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }
}
