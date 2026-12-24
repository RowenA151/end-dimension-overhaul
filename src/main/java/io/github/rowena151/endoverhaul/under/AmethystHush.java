package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.MobUsesConfig;
import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.dungeon.WarrenTune;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The hush (plan Dec 21, Crystal Hollow; Rowen: from the amethyst itself, not the Tuning Fork): right-click an Amethyst
 * Block or cluster, with anything in hand, to ring it. Every Chime Crawler within {@code hushRange} freezes for
 * {@code hushTicks}, and that block goes dull and silent for {@code dullTicks}, so you keep moving to fresh crystal. An
 * Amethyst Block in a column at least {@code choirTrunkMin} tall (the Choir Tree's trunk) rings out to
 * {@code choirHushRange}, but only once per {@code choirHushCooldown} for the whole trunk. An arrow or anything else thrown
 * rings it as a hand does. A Crystal Hollow's giant crystal rings as one ({@link CrystalChoir}). A bar or a chime
 * ({@link CrystalBars}) has a note of its own, which a blow rings too, and never goes silent: dull, it only hushes nobody.
 */
public final class AmethystHush {
    private AmethystHush() {}

    private static final Map<Level, Map<Long, Long>> DULL = new WeakHashMap<>();

    private static Map<Long, Long> dull(Level level) {
        synchronized (DULL) {
            return DULL.computeIfAbsent(level, k -> new ConcurrentHashMap<>());
        }
    }

    public static boolean rings(BlockState s) {
        return s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.AMETHYST_CLUSTER);
    }

    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel level) || e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (rings(level.getBlockState(e.getPos()))) ring(level, e.getPos());
    }

    /** A blow rings what has a note. */
    public static void onStrike(PlayerInteractEvent.LeftClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel level) || e.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        if (rings(level.getBlockState(e.getPos())) && CrystalBars.at(level, e.getPos()) != null) ring(level, e.getPos());
    }

    public static void onHit(ProjectileImpactEvent e) {
        if (e.getRayTraceResult() instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && e.getProjectile().level() instanceof ServerLevel level
                && rings(level.getBlockState(hit.getBlockPos()))) ring(level, hit.getBlockPos(), false, e.getProjectile().getOwner() instanceof net.minecraft.world.entity.player.Player);
    }

    /** Rings the amethyst at {@code pos}: returns the crawlers hushed, or -1 when the block (or trunk) is still dull. Public for tests. */
    public static int ring(ServerLevel level, BlockPos pos) {
        return ring(level, pos, true, true);
    }

    /** {@code knock}: whether dull amethyst answers with a knock (a rocket held against it hits it every tick). {@code calls}: whether tuned crawlers come (a player rang it, not a Skeleton's stray arrow). */
    private static int ring(ServerLevel level, BlockPos pos, boolean knock, boolean calls) {
        BlockState s = level.getBlockState(pos);
        if (!rings(s)) return -1;
        Map<Long, Long> m = dull(level);
        if (m.size() > 4096) m.entrySet().removeIf(en -> en.getValue() < level.getGameTime());
        BlockPos key = pos;
        int range = UnderConfig.hushRange(), dullFor = UnderConfig.dullTicks();
        CrystalChoir.Voice voice = CrystalChoir.voice(level, pos);
        if (voice != null) key = voice.key();
        else if (s.is(Blocks.AMETHYST_BLOCK)) {
            BlockPos lo = pos, hi = pos;
            while (level.getBlockState(lo.below()).is(Blocks.AMETHYST_BLOCK)) lo = lo.below();
            while (level.getBlockState(hi.above()).is(Blocks.AMETHYST_BLOCK)) hi = hi.above();
            if (hi.getY() - lo.getY() + 1 >= UnderConfig.choirTrunkMin()) {
                key = lo;
                range = UnderConfig.choirHushRange();
                dullFor = UnderConfig.choirHushCooldown();
            }
        }
        boolean voiced = false;
        CrystalBars.Bar bar = null;
        if (voice == null && WarrenTune.touch(level, pos)) voiced = true;
        else if (voice == null && (bar = CrystalBars.at(level, pos)) != null) {
            voiced = true;
            key = bar.foot();
            if (CrystalBars.ring(level, bar, pos)) WarrenTune.play(level, bar.foot(), bar.length());
        }
        long now = level.getGameTime();
        Long until = m.get(key.asLong());
        if (until != null && until > now) {
            if (knock && !voiced) level.playSound(null, pos, ModSounds.CRYSTAL_RING.get(), SoundSource.BLOCKS, 0.4F, 0.6F);
            return -1;
        }
        m.put(key.asLong(), now + dullFor);
        if (voice != null) CrystalChoir.ring(level, voice, pos);
        else if (!voiced) level.playSound(null, pos, ModSounds.CRYSTAL_HUM.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 3, 0.4, 0.2, 0.4, 0.5);
        if (calls) {
            double call = MobUsesConfig.tunedCall(); // its own ear for it: the hush carries no farther than it strays
            for (ChimeCrawler c : level.getEntitiesOfClass(ChimeCrawler.class, new AABB(pos).inflate(call), c -> c.isAlive() && c.isTuned() && c.distanceToSqr(pos.getCenter()) <= call * call)) c.comeTo(pos);
        }
        int n = 0;
        double r2 = (double) range * range + 1;
        for (ChimeCrawler c : level.getEntitiesOfClass(ChimeCrawler.class, new AABB(pos).inflate(range), c -> c.isAlive() && !c.isTuned() && c.distanceToSqr(pos.getCenter()) <= r2)) {
            c.hush(UnderConfig.hushTicks());
            n++;
        }
        return n;
    }

    /** Whether the block (or its trunk) at {@code pos} is dull now. */
    public static boolean isDull(ServerLevel level, BlockPos pos) {
        Long until = dull(level).get(pos.asLong());
        return until != null && until > level.getGameTime();
    }
}
