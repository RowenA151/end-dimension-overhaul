package io.github.rowena151.endoverhaul.dragon;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Who is behind a dragon's hurt (audit 2b, ticket A). Vanilla's dragon only notices a player's own blow, so a bed, an
 * anchor or dispenser TNT could kill one in its sleep with no one to fight back at. Here any attack counts, and one no
 * player made is blamed on the nearest player, as vanilla blames a broken crystal.
 */
public final class DragonCombat {
    private DragonCombat() {}

    /**
     * Whether {@code source} is an attack on {@code victim} someone could be behind: a player's or a tamed pet's blow,
     * a blast (beds and respawn anchors included), fire or lava, or anything thrown or shot (a dispenser's arrow, TNT,
     * a potion). Not the void or /kill, not its own breath or fireball, not another dragon's, and not a wild mob that
     * hit it of its own accord.
     */
    public static boolean isAttack(DamageSource source, Entity victim) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Entity by = source.getEntity(), direct = source.getDirectEntity();
        if (by == victim || direct == victim) return false;
        if (by instanceof EnderDragon || direct instanceof EnderDragon) return false;
        if (by instanceof Player) return true;
        if (by instanceof OwnableEntity pet) return pet.getOwner() instanceof Player;
        if (by instanceof LivingEntity) return false;
        return direct != null || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.IS_PROJECTILE);
    }

    /**
     * The player to blame for {@code source}: the attacker or the pet's owner, else the nearest player within
     * {@code range} of where the blow came from (the blast, the TNT, the arrow), or of the victim's body when that is not
     * known (not a spectator, not in creative, not a machine's fake player). Null if there is no one.
     */
    @Nullable
    public static Player blame(DamageSource source, Entity victim, double range) {
        // a machine's fake player (or its pet) is no one to blame: its blow goes to the nearest real player, as a dispenser's does
        if (source.getEntity() instanceof Player p && !(p instanceof FakePlayer)) return p;
        if (source.getEntity() instanceof OwnableEntity pet && pet.getOwner() instanceof Player p && !(p instanceof FakePlayer)) return p;
        Vec3 from = source.getSourcePosition();
        Player best = null;
        double bestD = range * range;
        for (Player p : victim.level().players()) {
            if (!p.isAlive() || p.isSpectator() || p.getAbilities().instabuild || p instanceof FakePlayer)
                continue;
            // where the blow came from when it is known (a bed, a TNT, an arrow), else the victim's body
            double d = from != null ? p.distanceToSqr(from) : victim.getBoundingBox().distanceToSqr(p.position());
            if (d <= bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }
}
