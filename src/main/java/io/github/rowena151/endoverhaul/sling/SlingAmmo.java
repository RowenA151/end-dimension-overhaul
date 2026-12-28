package io.github.rowena151.endoverhaul.sling;

import io.github.rowena151.endoverhaul.brewer.PotionClumpItem;
import io.github.rowena151.endoverhaul.config.ShellConfig;
import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModShells;
import io.github.rowena151.endoverhaul.registry.ModSling;
import io.github.rowena151.endoverhaul.shell.SeekingBullet;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.phys.Vec3;

/**
 * What a slingshot shoots, and as what. A thing that can be thrown flies as itself, so whatever it does by hand (a pearl
 * carries you, a potion splashes) it does twice as far off: this holds for other mods' throwables too, as long as a dispenser
 * could shoot them. Things nobody throws (flint, Potion Clumps, chorus fruit, Moth Dust) fly as a {@link SlingPellet}; a Shulker Bullet finds its own way ({@link SeekingBullet}).
 */
public final class SlingAmmo {
    private SlingAmmo() {}

    public static boolean shoots(ItemStack s) {
        if (s.isEmpty() || s.is(ModSling.NOT_AMMO) || s.isDamageableItem()) return false; // a Trident would come back unworn, shot after shot
        return s.is(ModSling.PELLETS) || s.is(ModShells.SHULKER_BULLET.get()) || s.is(Items.ENDER_PEARL) || s.is(ModMotes.BOTTLED_VOID_MOTE.get()) || s.getItem() instanceof ProjectileItem;
    }

    /** Full-draw speed, blocks a tick: bottles are heavy. */
    public static double speed(ItemStack s) {
        if (s.is(ModShells.SHULKER_BULLET.get())) return ShellConfig.bulletSpeed();
        return s.getItem() instanceof ThrowablePotionItem || s.getItem() instanceof ExperienceBottleItem || s.is(ModMotes.BOTTLED_VOID_MOTE.get())
                || PotionClumpItem.splash(s) ? SlingConfig.bottleSpeed() : SlingConfig.speed();
    }

    /** The shot for {@code one}, at the player's eye and theirs, not yet aimed. */
    @Nullable
    static Projectile load(ServerLevel level, Player p, ItemStack one, float draw) {
        Vec3 at = new Vec3(p.getX(), p.getEyeY() - 0.1, p.getZ());
        Projectile shot;
        if (PotionClumpItem.splash(one)) { // bursts as it does thrown by hand
            var potion = new ThrownPotion(level, p);
            potion.setItem(one);
            shot = potion;
        } else if (one.is(ModSling.PELLETS)) shot = new SlingPellet(level, one, draw);
        else if (one.is(ModShells.SHULKER_BULLET.get())) shot = new SeekingBullet(level, draw);
        else if (one.is(Items.ENDER_PEARL)) {
            var pearl = new ThrownEnderpearl(level, p);
            pearl.setItem(one);
            shot = pearl;
        } else if (one.is(ModMotes.BOTTLED_VOID_MOTE.get())) shot = new ThrownMote(level, one);
        else if (one.is(Items.WIND_CHARGE)) shot = new WindCharge(p, level, at.x, at.y, at.z); // the player's own, which lifts them as a thrown one does
        else if (one.getItem() instanceof ProjectileItem i) shot = i.asProjectile(level, at, one, Direction.UP);
        else return null;
        shot.setOwner(p);
        shot.setPos(at);
        return shot;
    }

    /** A fireball drives itself along: only the way it was aimed counts, so it can't be made to hang in the air by a short draw. */
    static void afterAim(Projectile shot) {
        if (shot instanceof AbstractHurtingProjectile h && h.accelerationPower > 0) h.setDeltaMovement(h.getDeltaMovement().normalize().scale(h.accelerationPower));
    }

    /** The wait vanilla puts on a thing thrown by hand holds for one shot too. */
    static void rest(Player p, ItemStack one) {
        if (one.is(Items.ENDER_PEARL)) p.getCooldowns().addCooldown(one.getItem(), 20);
        else if (one.is(Items.WIND_CHARGE)) p.getCooldowns().addCooldown(one.getItem(), 10);
    }

    /** The colour of the ball in the pouch. */
    public static int colour(ItemStack s) {
        var potion = s.get(DataComponents.POTION_CONTENTS);
        if (potion != null) return potion.getColor();
        if (s.is(Items.FLINT)) return 0x4A4A4A;
        if (s.is(Items.SNOWBALL)) return 0xF4FBFF;
        if (s.is(Items.EGG)) return 0xDFCE9B;
        if (s.is(Items.ENDER_PEARL)) return 0x2CA08A;
        if (s.is(Items.WIND_CHARGE)) return 0xBDC9FF;
        if (s.is(Items.FIRE_CHARGE)) return 0x5C3A22;
        if (s.is(Items.EXPERIENCE_BOTTLE)) return 0xBFE36B;
        if (s.is(ModMotes.BOTTLED_VOID_MOTE.get())) return 0x3FE6D2;
        if (s.is(ModShells.SHULKER_BULLET.get())) return 0xD9B8F0;
        if (s.is(ModBrewer.POTION_CLUMP.get())) return 0x9FD8FF;
        return 0xA77FA7; // chorus fruit, Moth Dust, and whatever else
    }
}
