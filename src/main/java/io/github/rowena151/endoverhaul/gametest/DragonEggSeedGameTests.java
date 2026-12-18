package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainSeeding;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A Dragon Egg on a placed Dragon Heart in a slain domain seeds its life back (docs/04), with no dragon. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class DragonEggSeedGameTests {
    @GameTest(template = "empty5", batch = "egg_seed")
    public static void anEggOnAHeartSeedsASlainDomainsLifeBack(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        // A domain far from every other test's.
        Cluster c = l.nearestCluster(130_000.0 / e, -130_000.0 / e);
        BlockPos heart = new BlockPos(c.centerX() * e, 240, c.centerZ() * e);
        end.getChunk(heart);
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        long key = c.cell().key();
        long now = end.getGameTime(), full = EndOverhaulConfig.lifeSeedTicks();
        try {
            h.assertTrue(Domains.at(end, heart.getX() + 0.5, heart.getZ() + 0.5) != null
                    && Domains.at(end, heart.getX() + 0.5, heart.getZ() + 0.5).key() == key, "the cluster's centre is not in its own domain");
            reg.touch(c.cell(), now);
            reg.setState(c.cell(), DomainState.SLAIN, now - EndOverhaulConfig.lifeFadeTicks() - 1); // long dead: its life has faded
            h.assertTrue(Domains.strength(reg.peek(c.cell()), now) < 0.001, "the long-slain domain still has life");

            end.setBlock(heart, ModDomain.DRAGON_HEART.get().defaultBlockState(), Block.UPDATE_ALL);
            // A Heart alone does nothing to the domain's life.
            DomainSeeding.tick(end, full / 4);
            h.assertTrue(reg.peek(c.cell()).seed() == 0, "a Heart without an egg seeded the domain");

            end.setBlock(heart.above(), Blocks.DRAGON_EGG.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(end.getBlockState(heart).is(ModDomain.DRAGON_HEART.get()) && end.getBlockState(heart.above()).is(Blocks.DRAGON_EGG),
                    "the Heart and egg were not set at " + heart);
            h.assertTrue(DomainSeeding.seeding(end, heart) != null, "the egg on the Heart is not seeding");
            h.assertTrue(DomainSeeding.tick(end, full / 4) >= 1, "no domain was seeded");
            double quarter = reg.peek(c.cell()).seed();
            h.assertTrue(Math.abs(quarter - 0.25) < 0.01, "a quarter of the seeding time brought back " + quarter);
            DomainSeeding.tick(end, full / 4);
            double half = Domains.strength(reg.peek(c.cell()), now);
            h.assertTrue(Math.abs(half - 0.5) < 0.01, "half the seeding time gives the domain strength " + half);
            h.assertTrue(Domains.sources(end, heart.getX() + 0.5, heart.getZ() + 0.5).stream()
                    .anyMatch(s -> s.x() == c.centerX() * (double) e && s.strength() > 0.49), "the seeded life is not among the life sources");
            h.assertFalse(Domains.isActive(end, heart.getX() + 0.5, heart.getZ() + 0.5), "seeding woke the domain as if its dragon lived");

            // Taking the egg away stops it and keeps the progress.
            end.setBlock(heart.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            DomainSeeding.tick(end, full);
            h.assertTrue(Math.abs(reg.peek(c.cell()).seed() - half) < 1e-9, "progress changed with the egg gone");

            // Back on, it carries on to full and stops there.
            end.setBlock(heart.above(), Blocks.DRAGON_EGG.defaultBlockState(), Block.UPDATE_ALL);
            DomainSeeding.tick(end, full);
            h.assertTrue(reg.peek(c.cell()).seed() == 1.0, "a full seeding did not bring the life all the way back");

            // A resummoned (living) domain is not seeded, and its old seeding is cleared.
            reg.setState(c.cell(), DomainState.ACTIVE, now);
            h.assertTrue(reg.peek(c.cell()).seed() == 0 && DomainSeeding.seeding(end, heart) == null, "a living domain is still seeded");
            h.succeed();
        } finally {
            end.setBlock(heart.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            end.setBlock(heart, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            reg.setState(c.cell(), DomainState.ACTIVE, end.getGameTime());
        }
    }
}
