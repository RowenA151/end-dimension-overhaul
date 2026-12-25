package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.FamilyConfig;
import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.entity.WyrmEggBlock;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import io.github.rowena151.endoverhaul.registry.ModYoungDragons;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import io.github.rowena151.endoverhaul.young.YoungDragons;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * Young ones for the dragons that have a nest (Rowen 2026-12-25). Raw meat or fish laid on the Brood Heart of a living owner
 * brings its nest a young one after a while: a Ragwing or a Veilwing an Eyas of its own blood, an Elder Wyrm a Wyrm's egg. A
 * nest keeps one Eyas at a time. The Eyas lives round its heart, its parent comes for whoever hurts it, and it leaves when
 * the parent dies or the heart is gone. The Eyrie Sovereign has no such heart: its young is the dragon's egg.
 */
public final class BroodGifts {
    private BroodGifts() {}

    /** Whether {@code h} would take another piece now. */
    private static boolean takes(ServerLevel level, Homes.Home h, BlockPos heart) {
        return FamilyConfig.heartFood() > 0 && h.due == 0 && level.getGameTime() >= h.restUntil && h.young == null
                && Homes.get(level).pulse(level, heart).owner() == BroodHeartBlock.Owner.LIVING;
    }

    /** One piece of {@code food} is laid on the heart at {@code pos}. Returns whether it was taken. */
    public static boolean offer(ServerLevel level, BlockPos pos, ItemStack food, @Nullable Player by) {
        Homes homes = Homes.get(level);
        Homes.Home h = homes.byHeart(pos);
        if (h == null || !takes(level, h, pos)) {
            level.playSound(null, pos, ModSounds.BROOD_HEART_BEAT.get(), SoundSource.BLOCKS, 0.5F, 0.7F);
            Says why = says(level, pos);
            if (by != null) by.displayClientMessage(why == null ? Component.translatable("message.endoverhaul.brood_heart.nobody")
                    : Component.translatable("jade.endoverhaul.brood_heart." + why.key(), why.a(), why.b()), true);
            return false;
        }
        Vec3 at = Vec3.atCenterOf(pos).add(0, 0.35, 0);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food.copyWithCount(1)), at.x, at.y, at.z, 10, 0.2, 0.1, 0.2, 0.04);
        food.consume(1, by);
        h.fed++;
        double full = Math.min(1, h.fed / (double) FamilyConfig.heartFood());
        level.playSound(null, pos, ModSounds.BROOD_HEART_BEAT.get(), SoundSource.BLOCKS, 1.2F, (float) (0.9 + 0.5 * full));
        level.sendParticles(ModWeather.VOID_SPARK.get(), at.x, at.y, at.z, 4 + (int) (12 * full), 0.35, 0.25, 0.35, 0.03);
        if (h.fed >= FamilyConfig.heartFood()) {
            h.fed = 0;
            h.due = level.getGameTime() + FamilyConfig.heartTicks();
            level.sendParticles(ParticleTypes.HEART, at.x, at.y + 0.3, at.z, 7, 0.5, 0.3, 0.5, 0.02);
        }
        homes.setDirty();
        return true;
    }

    /** Whether the heart at {@code pos} brings a young one, for its quicker beat. */
    static boolean carries(ServerLevel level, BlockPos pos) {
        Homes.Home h = Homes.get(level).byHeart(pos);
        return h != null && h.due > 0;
    }

    /** At each beat of a living heart: its young one comes once it is due. */
    static void beat(ServerLevel level, BlockPos pos) {
        Homes.Home h = Homes.get(level).byHeart(pos);
        if (h == null) return;
        if (h.young != null) {
            // taken away or lost some other way than by dying: after as long as one takes to come, its nest may raise another
            h.missed = level.getEntity(h.young) == null ? h.missed + 1 : 0;
            if (h.missed > Math.max(20, FamilyConfig.heartTicks() / HomesConfig.beatLiving())) free(level, h);
        }
        if (h.due == 0 || h.due > 1 && level.getGameTime() < h.due) return;
        if (!bring(level, h, pos)) return; // no room just now: at a later beat
        h.due = 0;
        h.restUntil = level.getGameTime() + FamilyConfig.heartRest();
        Homes.get(level).setDirty();
        Vec3 at = Vec3.atCenterOf(pos);
        level.playSound(null, pos, ModSounds.BROOD_HEART_BEAT.get(), SoundSource.BLOCKS, 1.5F, 1.5F);
        level.sendParticles(ModWeather.VOID_SPARK.get(), at.x, at.y + 0.4, at.z, 40, 0.6, 0.5, 0.6, 0.06);
    }

    /** The young one that is due comes at the next beat. Public for tests and films. */
    public static void hasten(ServerLevel level, BlockPos pos) {
        Homes.Home h = Homes.get(level).byHeart(pos);
        if (h != null && h.due > 0) h.due = 1;
    }

    private static boolean bring(ServerLevel level, Homes.Home h, BlockPos pos) {
        BlockPos spot = beside(level, pos);
        if (h.kind == HomeKind.ELDER_WYRM) {
            if (spot == null) return false;
            // tended: its parent gives it away, and nobody comes for whoever takes it
            level.setBlock(spot, ModWyrms.WYRM_EGG.get().defaultBlockState().setValue(WyrmEggBlock.TENDED, true), Block.UPDATE_ALL);
            level.playSound(null, spot, ModSounds.WYRM_LAY.get(), SoundSource.NEUTRAL, 1.0F, 0.8F);
            return true;
        }
        YoungDragon d = ModYoungDragons.YOUNG_DRAGON.get().create(level);
        if (d == null) return false;
        Vec3 at = Vec3.atBottomCenterOf(spot == null ? pos.above() : spot);
        d.setBreed(h.kind);
        d.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
        d.raise(pos);
        if (!level.addFreshEntity(d)) return false;
        h.young = d.getUUID();
        EndOverhaul.LOGGER.debug("The nest {} has an Eyas", h.key);
        return true;
    }

    /** Open ground by the heart, the nearest first; null for none. */
    @Nullable
    private static BlockPos beside(ServerLevel level, BlockPos heart) {
        for (BlockPos p : BlockPos.withinManhattan(heart, 3, 2, 3))
            if (!p.equals(heart) && BigHomes.room(level, p) && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) return p.immutable();
        return null;
    }

    // ---- an Eyas of a nest ----

    /** Whether {@code d}, raised at the heart it knows, still has a nest and a parent there. */
    public static boolean belongs(ServerLevel level, YoungDragon d) {
        Homes homes = Homes.get(level);
        Homes.Home h = homes.byHeart(d.heart());
        return h != null && d.getUUID().equals(h.young) && homes.pulse(level, d.heart()).owner() == BroodHeartBlock.Owner.LIVING;
    }

    /** Where its parent lay, if the nest is still there: what it calls to before it leaves. */
    @Nullable
    public static Vec3 mourns(ServerLevel level, YoungDragon d) {
        Homes.Home h = Homes.get(level).byHeart(d.heart());
        return h == null || h.nest == null ? null : Vec3.atCenterOf(h.nest);
    }

    /** {@code by} hurt it: its parent comes for them. */
    public static void hurt(ServerLevel level, YoungDragon d, Player by) {
        if (by.isCreative() || by.isSpectator() || level.getDifficulty() == Difficulty.PEACEFUL || !belongs(level, d)) return;
        Homes.Home h = Homes.get(level).byHeart(d.heart());
        if (h.kind == HomeKind.RAGWING) {
            ClusterDragon parent = ClusterFights.find(level, Homes.domainOf(h));
            if (parent != null && parent.isAlive()) YoungDragons.call(level, parent, by, d.blockPosition());
        } else BigHomes.comeFor(level, h, d.heart(), by);
    }

    /** It was killed or has left: its nest may raise another. */
    public static void gone(ServerLevel level, YoungDragon d) {
        for (ServerLevel l : level.getServer().getAllLevels())
            for (Homes.Home h : Homes.get(l).all())
                if (d.getUUID().equals(h.young)) free(l, h);
    }

    private static void free(ServerLevel level, Homes.Home h) {
        h.young = null;
        h.missed = 0;
        Homes.get(level).setDirty();
    }

    // ---- what Jade shows ----

    /** What the heart at {@code pos} says of a young one: null for nothing, else a key of {@code jade.endoverhaul.brood_heart.*} with its numbers. */
    @Nullable
    public static Says says(ServerLevel level, BlockPos pos) {
        Homes.Home h = Homes.get(level).byHeart(pos);
        if (h == null || FamilyConfig.heartFood() <= 0 || Homes.get(level).pulse(level, pos).owner() != BroodHeartBlock.Owner.LIVING) return null;
        if (h.due > 0) return new Says("due", minutes(h.due - level.getGameTime()), 0);
        if (h.young != null) return new Says("raises", 0, 0);
        if (level.getGameTime() < h.restUntil) return new Says("rests", minutes(h.restUntil - level.getGameTime()), 0);
        return new Says("fed", h.fed, FamilyConfig.heartFood());
    }

    public record Says(String key, int a, int b) {}

    private static int minutes(long ticks) {
        return (int) Math.max(1, (ticks + 1199) / 1200);
    }
}
