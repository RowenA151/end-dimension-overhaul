package io.github.rowena151.endoverhaul.mount;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModMounts;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.joml.Vector3f;

/**
 * The Chorus Saddle and ridden handling shared by the End's mounts (T17). A saddle is put on with a right-click and
 * taken off with shears; it drops when its mount dies. By default no mount needs one to be steered (Rowen's Vaulter
 * and the large Drifter were both made saddle-free); a saddled one is quicker and turns faster, and config
 * {@code mounts.saddleRequired} makes the saddle the thing that lets a rider steer.
 */
public final class Mounts {
    private Mounts() {}

    /** Creatures a Chorus Saddle fits (each also implements {@link ChorusSaddleable}). */
    public static final TagKey<EntityType<?>> CHORUS_SADDLEABLE = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("chorus_saddleable"));

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Mounts::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(io.github.rowena151.endoverhaul.entity.VoidDrifter::breathe);
    }

    /** The server's saddle handling, to sync into a mount's {@link ChorusSaddleable#mountHandling()}. */
    public static Vector3f handling() {
        return new Vector3f((float) EndOverhaulConfig.saddleSpeedMultiplier(), (float) EndOverhaulConfig.saddleTurnMultiplier(),
                EndOverhaulConfig.saddleRequired() ? 1.0F : 0.0F);
    }

    /** The server's ridden turning at {@code degrees} a tick and nose pitch share {@code pitch}, to sync into {@link ChorusSaddleable#mountTurning()}. */
    public static Vector3f turning(double degrees, double pitch) {
        return new Vector3f((float) degrees, (float) EndOverhaulConfig.mountTurnEase(), (float) pitch);
    }

    /** Whether its rider can steer it: always, unless the server requires a saddle and it has none. */
    public static boolean steers(ChorusSaddleable m) {
        return m.isChorusSaddled() || m.mountHandling().z < 0.5F;
    }

    /** Its ridden speed multiple: the saddle's when saddled. */
    public static float speed(ChorusSaddleable m) {
        return m.isChorusSaddled() ? m.mountHandling().x : 1.0F;
    }

    /** One tick of a ridden mount turning toward {@code target}, by its synced turning (faster saddled). */
    public static float turn(ChorusSaddleable m, float current, float target) {
        Vector3f t = m.mountTurning();
        float rate = t.x * (m.isChorusSaddled() ? m.mountHandling().y : 1.0F);
        return MountMath.turn(current, target, rate, t.y);
    }

    /**
     * A rider never carries a fall in with them: whatever they had fallen before they got on (or while it was in the
     * air) is gone, so getting off onto the ground never hurts. Called each tick by the mount on both sides.
     */
    public static void keepRidersSoft(Entity mount) {
        for (Entity e : mount.getPassengers()) e.resetFallDistance();
    }

    /**
     * Undoes the 2% a tick vanilla drags off everything a client drives (LivingEntity.aiStep), up and down too: a mount
     * with flight maths of its own would otherwise fly slower and lower than its config says, for riders only. Call it
     * once a tick on the side that moves it, before that maths.
     */
    public static void undoClientDrag(Mob mount) {
        if (mount.level().isClientSide) mount.setDeltaMovement(mount.getDeltaMovement().scale(1.0 / CLIENT_DRAG));
    }

    /** The share of its motion LivingEntity.aiStep leaves a creature whose rider is this client. */
    private static final double CLIENT_DRAG = 0.98;

    /** Drops its saddle where it stands (on death, or shorn). */
    public static void dropSaddle(Mob mount) {
        if (mount instanceof ChorusSaddleable s && s.isChorusSaddled()) {
            s.setChorusSaddled(false);
            if (!mount.level().isClientSide) mount.spawnAtLocation(new ItemStack(ModMounts.CHORUS_SADDLE.get()), mount.getBbHeight() * 0.5F);
        }
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract e) {
        Entity target = e.getTarget();
        if (!(target instanceof Mob mob) || !(target instanceof ChorusSaddleable s) || !target.getType().is(CHORUS_SADDLEABLE) || !mob.isAlive()) return;
        Player player = e.getEntity();
        ItemStack held = e.getItemStack();
        boolean client = e.getLevel().isClientSide;
        if (held.is(ModMounts.CHORUS_SADDLE.get()) && !s.isChorusSaddled() && s.canWearChorusSaddle()) {
            if (!client) {
                s.setChorusSaddled(true);
                mob.setPersistenceRequired(); // saddled by someone: kept, like a named or leashed creature
                held.consume(1, player);
                e.getLevel().playSound(null, mob, SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 0.8F, 0.9F);
                mob.gameEvent(GameEvent.EQUIP, player);
            }
            e.setCancellationResult(InteractionResult.sidedSuccess(client));
            e.setCanceled(true);
        } else if (held.is(Tags.Items.TOOLS_SHEAR) && s.isChorusSaddled()) {
            if (!client) {
                dropSaddle(mob);
                e.getLevel().playSound(null, mob, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);
                held.hurtAndBreak(1, player, LivingEntity.getSlotForHand(e.getHand()));
                mob.gameEvent(GameEvent.SHEAR, player);
            }
            e.setCancellationResult(InteractionResult.sidedSuccess(client));
            e.setCanceled(true);
        }
    }
}
