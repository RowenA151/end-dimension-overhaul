package io.github.rowena151.endoverhaul.effect;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.travel.PositionalTravel;
import java.util.Optional;
import java.util.function.DoubleSupplier;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.InstantenousMobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Potion of Dimensional Phase: shifts the drinker one dimension up (×8) or, sneaking, down (÷8). No portal.
 * Each charge is its own effect (standard, half, double, triple) so the tooltip names the charge instead of showing a
 * potency numeral; the multiplier comes from config. Shifting up from the top of the hierarchy or down from the
 * bottom fizzles; the potion is spent either way.
 */
public class DimensionalPhaseEffect extends InstantenousMobEffect {
    private final DoubleSupplier charge;

    public DimensionalPhaseEffect(DoubleSupplier charge) {
        super(MobEffectCategory.NEUTRAL, 0x3A1466);
        this.charge = charge;
    }

    public double charge() {
        return charge.getAsDouble();
    }

    @Override
    public void applyInstantenousEffect(@Nullable Entity source, @Nullable Entity indirect, LivingEntity target, int amplifier, double health) {
        if (!(target.level() instanceof ServerLevel from)) return;
        // Your own potion moves you, and only you: drunk, or thrown or left lingering by you and caught by you. It can
        // never send another player or a mob across dimensions (the same rule as Ascent).
        if (indirect != target) return;
        shift(from, target, target.isShiftKeyDown() ? -1 : 1, charge());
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
        from.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getY() + 1, entity.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
        from.playSound(null, entity.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.7F);
        // The jump's residue can leave an Endermite behind (bestiary sphere 2).
        if (entity instanceof net.minecraft.world.entity.player.Player)
            io.github.rowena151.endoverhaul.mite.Endermites.residue(from, entity.blockPosition(), EndOverhaulConfig.mitePotionChance());
        // Change dimension after the current tick so the potion/bottle bookkeeping finishes in the old level first.
        server.tell(new TickTask(server.getTickCount(), () -> {
            Entity moved = entity.changeDimension(transition.get());
            if (moved != null && moved.level() instanceof ServerLevel l) {
                l.sendParticles(ParticleTypes.REVERSE_PORTAL, moved.getX(), moved.getY() + 1, moved.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
                l.playSound(null, moved.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.9F);
            }
        }));
        return true;
    }

    private static boolean fizzle(ServerLevel from, Entity entity) {
        from.playSound(null, entity.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6F, 1.6F);
        from.sendParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY() + 1, entity.getZ(), 12, 0.3, 0.5, 0.3, 0.01);
        return false;
    }

    public static boolean inLevel(Level level) {
        return level instanceof ServerLevel;
    }
}
