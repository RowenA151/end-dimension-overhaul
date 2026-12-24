package io.github.rowena151.endoverhaul.effect;

import io.github.rowena151.endoverhaul.item.StabilisedChorusFruitItem;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModGear;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.InstantenousMobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Shifting: the chorus fruit in the bottle. It moves whoever drinks it, or is splashed by it, a few blocks: to a random
 * spot as the fruit does, or ({@code ahead}, from Stabilised Chorus Fruit) straight ahead. Both are also the start of the
 * Dimensional Phase brews. Pinning and Pinstone stop it like any chorus blink.
 */
public class ShiftingEffect extends InstantenousMobEffect {
    private static final double REACH = 16.0; // a chorus fruit's
    private final boolean ahead;

    public ShiftingEffect(boolean ahead) {
        super(MobEffectCategory.NEUTRAL, 0x86518F);
        this.ahead = ahead;
    }

    @Override
    public void applyInstantenousEffect(@Nullable Entity source, @Nullable Entity indirect, LivingEntity target, int amplifier, double health) {
        if (target.level() instanceof ServerLevel level) blink(level, target);
    }

    /** An arrow gives its effect this way. */
    @Override
    public boolean applyEffectTick(LivingEntity target, int amplifier) {
        if (target.level() instanceof ServerLevel level) blink(level, target);
        return true;
    }

    /** What a splash can't move: bosses and other giants, what hangs in the air by itself (it would be put on the ground), a Brewer in its cage. */
    private static boolean stays(ServerLevel level, LivingEntity e) {
        return !(e instanceof Player) && (e.getType().is(ModGear.SHRUGS_OFF_CHAINS) || e.isNoGravity() || level.getBlockState(e.blockPosition()).is(ModBrewer.BREWER_CAGE.get()));
    }

    /** Moves {@code e}; false if there was nowhere to go or something held it. */
    public boolean blink(ServerLevel level, LivingEntity e) {
        if (stays(level, e)) return false;
        Vec3 from = e.position();
        boolean moved = false;
        for (int i = 0; i < (ahead ? 1 : 16) && !moved; i++) {
            Vec3 to = ahead ? StabilisedChorusFruitItem.target(level, e) : somewhere(level, e);
            if (to == null) return false;
            var event = EventHooks.onChorusFruitTeleport(e, to.x, to.y, to.z);
            if (event.isCanceled()) return false;
            if (e.isPassenger()) e.stopRiding();
            if (ahead) {
                e.teleportTo(event.getTargetX(), event.getTargetY(), event.getTargetZ());
                moved = true;
            } else moved = e.randomTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ(), true);
        }
        if (!moved) return false;
        e.resetFallDistance();
        if (e instanceof Player p) p.resetCurrentImpulseContext();
        level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(e));
        level.playSound(null, from.x, from.y, from.z, ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
        level.playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
        return true;
    }

    private static Vec3 somewhere(ServerLevel level, LivingEntity e) {
        var r = e.getRandom();
        return new Vec3(e.getX() + (r.nextDouble() - 0.5) * REACH,
                Mth.clamp(e.getY() + r.nextInt(16) - 8, level.getMinBuildHeight(), level.getMinBuildHeight() + level.getLogicalHeight() - 1),
                e.getZ() + (r.nextDouble() - 0.5) * REACH);
    }
}
