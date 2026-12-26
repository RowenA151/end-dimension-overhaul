package io.github.rowena151.endoverhaul.effect;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.travel.PositionalTravel;
import java.util.Optional;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.InstantenousMobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Potion of Dimensional Phase: shifts the drinker one dimension up (×8) or, sneaking, down (÷8). No portal. Shifting
 * up from the top of the hierarchy or down from the bottom fizzles; the potion is spent either way.
 * <p>
 * Aimed (Rowen, 2026-12-18; replaces the half, double and triple charges): drunk in the Overworld, not sneaking, by a
 * player with a star locked through a First-sight spyglass ({@link io.github.rowena151.endoverhaul.sky.StarLock}), it
 * lands them in the End at that star's place (the nearest island surface within {@code endLandingSearchRadius}, else
 * a small platform) and spends the lock. From the End or the Nether, or with no star locked, it shifts as always.
 */
public class DimensionalPhaseEffect extends InstantenousMobEffect {
    public DimensionalPhaseEffect() {
        super(MobEffectCategory.NEUTRAL, 0x3A1466);
    }

    @Override
    public void applyInstantenousEffect(@Nullable Entity source, @Nullable Entity indirect, LivingEntity target, int amplifier, double health) {
        if (!(target.level() instanceof ServerLevel from)) return;
        // Your own potion moves you, and only you: drunk, or thrown or left lingering by you and caught by you. It can
        // never send another player or a mob across dimensions (the same rule as Ascent).
        if (indirect != target) return;
        if (target instanceof net.minecraft.server.level.ServerPlayer p && from.dimension() == Level.OVERWORLD && !p.isShiftKeyDown()) {
            var lock = io.github.rowena151.endoverhaul.sky.StarLock.of(p);
            if (lock.isPresent() && toStar(from, p, lock.get())) return;
        }
        shift(from, target, target.isShiftKeyDown() ? -1 : 1, 1.0);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        return false;
    }

    /** Shift {@code entity} one step in {@code direction}; returns false if it fizzled. */
    public static boolean shift(ServerLevel from, Entity entity, int direction, double charge) {
        MinecraftServer server = from.getServer();
        // The Dead Lattice is End-tier with no place of its own: a pocket shifts from where its traveller came in.
        ServerLevel basis = from;
        Vec3 at = entity.position();
        if (io.github.rowena151.endoverhaul.deadlattice.DeadLattice.isDead(from)) {
            var o = entity instanceof net.minecraft.server.level.ServerPlayer sp
                    ? io.github.rowena151.endoverhaul.deadlattice.DeadLattice.cameFrom(server, sp) : Optional.<io.github.rowena151.endoverhaul.deadlattice.DeadLattice.Origin>empty();
            if (o.isEmpty() || direction > 0) return fizzle(from, entity);
            // End-tier: measured as if from the End above where they came in (an Ancient City's room lands by its city).
            basis = server.getLevel(Level.END);
            if (basis == null) return fizzle(from, entity);
            String came = o.get().level().dimension().location().toString();
            var f = EndOverhaulConfig.scale().factor(came, Level.END.location().toString());
            if (f.isEmpty()) return fizzle(from, entity);
            at = new Vec3(o.get().pos().x * f.get(), o.get().pos().y, o.get().pos().z * f.get());
        }
        Optional<String> next = EndOverhaulConfig.scale().neighbour(basis.dimension().location().toString(), direction);
        ServerLevel to = next.map(id -> server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(id)))).orElse(null);
        if (to == null) return fizzle(from, entity);
        var transition = PositionalTravel.to(basis, to, entity, at, charge);
        if (transition.isEmpty()) return false;
        from.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), entity.getX(), entity.getY() + 1, entity.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
        from.playSound(null, entity.blockPosition(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 0.7F);
        // The jump's residue can leave an Endermite behind (bestiary sphere 2).
        if (entity instanceof net.minecraft.world.entity.player.Player)
            io.github.rowena151.endoverhaul.mite.Endermites.residue(from, entity.blockPosition(), EndOverhaulConfig.mitePotionChance());
        // Change dimension after the current tick so the potion/bottle bookkeeping finishes in the old level first.
        server.tell(new TickTask(server.getTickCount(), () -> {
            if (entity.isPassenger()) entity.stopRiding(); // the mount stays behind
            Entity moved = entity.changeDimension(transition.get());
            if (moved != null && moved.level() instanceof ServerLevel l) {
                l.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), moved.getX(), moved.getY() + 1, moved.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
                l.playSound(null, moved.blockPosition(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 0.9F);
            }
        }));
        return true;
    }

    /** {@code p} to the End at its locked star's place; false if there is no End. Spends the lock. */
    public static boolean toStar(ServerLevel from, net.minecraft.server.level.ServerPlayer p, io.github.rowena151.endoverhaul.sky.StarLock lock) {
        MinecraftServer server = from.getServer();
        ServerLevel end = server.getLevel(Level.END);
        if (end == null) return false;
        int[] at = lock.endBlock(end.getWorldBorder());
        int x = at[0], z = at[1];
        io.github.rowena151.endoverhaul.sky.StarLock.clear(p);
        net.minecraft.core.BlockPos land = PositionalTravel.endLanding(end, x, z);
        // Facing the star's gate from where they stand.
        float yaw = (float) Math.toDegrees(Math.atan2(-(x + 0.5 - (land.getX() + 0.5)), z + 0.5 - (land.getZ() + 0.5)));
        var transition = new net.minecraft.world.level.portal.DimensionTransition(end, Vec3.atBottomCenterOf(land), Vec3.ZERO,
                land.getX() == x && land.getZ() == z ? p.getYRot() : yaw, p.getXRot(), net.minecraft.world.level.portal.DimensionTransition.PLACE_PORTAL_TICKET.then(Entity::resetFallDistance));
        from.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), p.getX(), p.getY() + 1, p.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
        from.playSound(null, p.blockPosition(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 0.7F);
        io.github.rowena151.endoverhaul.mite.Endermites.residue(from, p.blockPosition(), EndOverhaulConfig.mitePotionChance());
        server.tell(new TickTask(server.getTickCount(), () -> {
            if (p.isPassenger()) p.stopRiding();
            Entity moved = p.changeDimension(transition);
            if (moved != null && moved.level() instanceof ServerLevel l) {
                l.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), moved.getX(), moved.getY() + 1, moved.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
                l.playSound(null, moved.blockPosition(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
            }
        }));
        return true;
    }

    private static boolean fizzle(ServerLevel from, Entity entity) {
        from.playSound(null, entity.blockPosition(), ModSounds.VOID_FIZZLE.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        from.sendParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY() + 1, entity.getZ(), 12, 0.3, 0.5, 0.3, 0.01);
        return false;
    }

    public static boolean inLevel(Level level) {
        return level instanceof ServerLevel;
    }
}
