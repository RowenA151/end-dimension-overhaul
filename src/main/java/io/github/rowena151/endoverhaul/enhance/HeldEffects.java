package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.gear.GearChain;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What enhancements do on a blade, a tool and a shield, and to the drops of whatever an enhanced weapon killed. */
public final class HeldEffects {
    private HeldEffects() {}

    /** A player's swing: whom it was at, how far it had recovered, and when the last one from rest began. Server thread only. */
    private static final class Swing {
        int at = -1; // its id: an entity kept here would keep its world
        boolean full;
        long hit = Long.MIN_VALUE / 2, from = Long.MIN_VALUE / 2;
        float rested;
    }

    private static final Map<Player, Swing> SWINGS = new WeakHashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HeldEffects::swings);
        NeoForge.EVENT_BUS.addListener(HeldEffects::ambush);
        NeoForge.EVENT_BUS.addListener(HeldEffects::strikes);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, HeldEffects::blocks);
        NeoForge.EVENT_BUS.addListener(HeldEffects::ticks);
        // Late, so other mods' drop changes come first and what is really dropped is carried.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, HeldEffects::blockDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, HeldEffects::mobDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, HeldEffects::mobXp);
    }

    private static Swing swing(Player p) {
        Swing s = SWINGS.remove(p); // keyed anew: a respawned player equals the old one, which is about to be forgotten
        if (s == null) s = new Swing();
        SWINGS.put(p, s);
        return s;
    }

    // ---- the swing

    private static void swings(AttackEntityEvent e) {
        if (e.isCanceled() || e.getEntity().level().isClientSide) return;
        Swing s = swing(e.getEntity());
        s.at = e.getTarget().getId();
        s.full = e.getEntity().getAttackStrengthScale(0.5F) >= EnhanceConfig.FULL_SWING.get();
        s.hit = e.getEntity().level().getGameTime();
    }

    /** Whether this blow is a whole swing at {@code hit} itself, not the edge of a sweep. A creature's blow always is. */
    private static boolean full(LivingEntity by, LivingEntity hit) {
        if (!(by instanceof Player p)) return true;
        Swing s = SWINGS.get(p);
        return s != null && s.full && s.at == hit.getId() && s.hit == p.level().getGameTime();
    }

    /** Ticks since {@code who} began a swing from rest; a very long time if the last one came too soon after another. */
    public static long sinceSwing(LivingEntity who) {
        Swing s = who instanceof Player p ? SWINGS.get(p) : null;
        return s == null ? Long.MAX_VALUE : who.level().getGameTime() - s.from;
    }

    private static void ticks(PlayerTickEvent.Post e) {
        Player p = e.getEntity();
        if (!(p.level() instanceof ServerLevel level)) return;
        if (Enhancements.level(p.getMainHandItem(), Enhancement.REBOUND, GearKind.MELEE) > 0) {
            Swing s = swing(p);
            float now = p.getAttackStrengthScale(0);
            if (p.swinging && now < s.rested) s.from = s.rested >= 0.95F ? level.getGameTime() : Long.MIN_VALUE / 2;
            s.rested = now;
        }
        if (p.isUsingItem() && Enhancements.level(p.getUseItem(), Enhancement.ANCHORED, GearKind.SHIELD) >= 2) draw(level, p);
    }

    /** Whether {@code source} is a blow struck with what is in the hand, and not a breath, a blast or thorns. */
    private static boolean struck(DamageSource source) {
        return !source.is(DamageTypes.DRAGON_BREATH) && !source.is(DamageTypes.THORNS) && !source.is(DamageTypeTags.IS_EXPLOSION);
    }

    /** What an unwary creature is hit for. */
    private static void ambush(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof LivingEntity by) || by.level().isClientSide || !(e.getEntity() instanceof Mob m) || !struck(e.getSource()) || !unaware(m)) return;
        int level = Enhancements.level(by.getMainHandItem(), Enhancement.HUSHED, GearKind.MELEE);
        if (level <= 0) return;
        e.setAmount((float) (e.getAmount() * EnhanceConfig.AMBUSH.at(level)));
        ((ServerLevel) m.level()).sendParticles(ModWeather.VOID_SPARK.get(), m.getX(), m.getY(0.6), m.getZ(), 8, m.getBbWidth() * 0.3, 0.2, m.getBbWidth() * 0.3, 0.05);
    }

    /** After nobody, and not hurt by anybody in the last five seconds. */
    private static boolean unaware(Mob m) {
        return m.getTarget() == null && (m.getLastHurtByMob() == null || m.tickCount - m.getLastHurtByMobTimestamp() > 100);
    }

    private static void strikes(LivingDamageEvent.Post e) {
        if (e.getNewDamage() <= 0 || !(e.getEntity().level() instanceof ServerLevel level) || !(e.getSource().getDirectEntity() instanceof LivingEntity by) || by == e.getEntity() || !struck(e.getSource())) return;
        ItemStack weapon = by.getMainHandItem();
        if (Enhancements.on(weapon).all().isEmpty() || e.getSource().getWeaponItem() != weapon && e.getSource().getWeaponItem() != null) return;
        LivingEntity hit = e.getEntity();
        int pin = Enhancements.level(weapon, Enhancement.PINNED, GearKind.MELEE);
        if (pin > 0) Blows.pin(hit, pin);
        if (!full(by, hit)) return;
        int up = Enhancements.level(weapon, Enhancement.UPFALL, GearKind.MELEE), chain = Enhancements.level(weapon, Enhancement.CHAINED, GearKind.MELEE),
                drift = Enhancements.level(weapon, Enhancement.DRIFT, GearKind.MELEE);
        if (chain > 0 && GearChain.holds(hit)) GearChain.stake(level, hit, EnhanceConfig.STAKE.ticks(chain));
        else if (up > 0) Blows.throwUp(level, hit, height(weapon), up);
        if (drift > 0) Blows.hang(level, hit, drift);
    }

    private static double height(ItemStack weapon) {
        return (weapon.getItem() instanceof MaceItem ? EnhanceConfig.THROW_MACE : weapon.getItem() instanceof AxeItem ? EnhanceConfig.THROW_AXE : EnhanceConfig.THROW).get();
    }

    // ---- the shield

    private static void blocks(LivingShieldBlockEvent e) {
        if (!e.getBlocked() || !(e.getEntity().level() instanceof ServerLevel level)) return;
        LivingEntity who = e.getEntity();
        ItemStack shield = who.getUseItem();
        if (Enhancements.on(shield).all().isEmpty()) return;
        Entity what = e.getDamageSource().getDirectEntity();
        if (what instanceof AbstractArrow arrow && !(arrow instanceof ThrownTrident) && who instanceof Player p && Enhancements.level(shield, Enhancement.ANCHORED, GearKind.SHIELD) > 0
                && arrow.pickup != AbstractArrow.Pickup.CREATIVE_ONLY)
            Blows.later(() -> {
                if (arrow.isRemoved()) return;
                give(p, arrow.getPickupItemStackOrigin().copy());
                arrow.discard();
            });
        int quiet = Enhancements.level(shield, Enhancement.HUSHED, GearKind.SHIELD);
        if (quiet > 0 && e.getDamageSource().getEntity() instanceof Mob m) {
            Unseen.lose(m, who, EnhanceConfig.UNSEEN_SHIELD.ticks(quiet));
            Vec3 at = who.getEyePosition().add(who.getLookAngle().scale(0.8));
            level.sendParticles(ModWeather.WIND_DUST.get(), at.x, at.y - 0.3, at.z, 24, 0.4, 0.4, 0.4, 0.04);
            level.playSound(null, who.getX(), who.getY(), who.getZ(), ModSounds.ENHANCE_HUSH.get(), who.getSoundSource(), 0.8F, 1.0F);
        }
        if (!(what instanceof LivingEntity by)) return; // the rest is for whoever stands before it
        int pin = Enhancements.level(shield, Enhancement.PINNED, GearKind.SHIELD), up = Enhancements.level(shield, Enhancement.UPFALL, GearKind.SHIELD),
                chain = Enhancements.level(shield, Enhancement.CHAINED, GearKind.SHIELD), drift = Enhancements.level(shield, Enhancement.DRIFT, GearKind.SHIELD);
        if (pin > 0) Blows.pin(by, pin);
        if (chain > 0 && GearChain.holds(by)) GearChain.stake(level, by, EnhanceConfig.STAKE.ticks(chain));
        else if (up > 0) Blows.throwUp(level, by, EnhanceConfig.THROW.get(), up);
        if (drift > 0) Blows.hang(level, by, drift);
    }

    private static void draw(ServerLevel level, Player p) {
        double r = EnhanceConfig.DRAW_RANGE.get();
        Vec3 to = p.getEyePosition().add(0, -0.6, 0);
        for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(r), i -> i.isAlive() && !i.hasPickUpDelay()
                && (i.getTarget() == null || i.getTarget().equals(p.getUUID())) /* no one else's share */)) {
            Vec3 way = to.subtract(i.position());
            if (way.lengthSqr() < r * r) i.setDeltaMovement(i.getDeltaMovement().scale(0.8).add(way.normalize().scale(0.09)));
        }
    }

    // ---- Anchored: drops

    /** Whether the drops of what {@code source} killed go to {@code p}, and at which level; 0 for no. */
    private static int carries(DamageSource source, Player p) {
        if (p instanceof FakePlayer) return 0; // a machine takes its drops from the ground
        Entity direct = source.getDirectEntity();
        if (direct == p) return !struck(source) ? 0 : Enhancements.level(p.getMainHandItem(), Enhancement.ANCHORED, GearKind.MELEE);
        return direct instanceof Projectile ? ShotEffects.of(direct).on().level(Enhancement.ANCHORED) : 0;
    }

    private static void blockDrops(BlockDropsEvent e) {
        if (e.isCanceled() || !(e.getBreaker() instanceof Player p) || p instanceof FakePlayer) return;
        int level = Enhancements.level(e.getTool(), Enhancement.ANCHORED, GearKind.MELEE);
        if (level <= 0) return;
        carry(p, e.getDrops().iterator());
        if (level < 2 || e.getDroppedExperience() <= 0) return;
        ExperienceOrb.award(e.getLevel(), p.position(), e.getDroppedExperience());
        e.setDroppedExperience(0);
    }

    private static void mobDrops(LivingDropsEvent e) {
        if (!e.isCanceled() && e.getSource().getEntity() instanceof Player p && !(e.getEntity() instanceof Player) && carries(e.getSource(), p) > 0) carry(p, e.getDrops().iterator());
    }

    private static void mobXp(LivingExperienceDropEvent e) {
        Player p = e.getAttackingPlayer();
        var last = e.getEntity().getLastDamageSource();
        if (e.isCanceled() || p == null || last == null || last.getEntity() != p || e.getDroppedExperience() <= 0 || carries(last, p) < 2) return;
        ExperienceOrb.award((ServerLevel) p.level(), p.position(), e.getDroppedExperience());
        e.setDroppedExperience(0);
    }

    /** Each drop into the player's inventory; what won't fit drops at their feet. */
    private static void carry(Player p, Iterator<ItemEntity> drops) {
        while (drops.hasNext()) {
            ItemEntity it = drops.next();
            ItemStack s = it.getItem().copy();
            p.getInventory().add(s);
            if (s.isEmpty()) drops.remove();
            else {
                it.setItem(s);
                it.setPos(p.getX(), p.getY(), p.getZ());
                it.setDeltaMovement(0, 0, 0);
                it.setNoPickUpDelay();
            }
        }
    }

    static void give(Player p, ItemStack s) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F, 1.6F);
        if (!p.getInventory().add(s) && !s.isEmpty()) p.drop(s, false);
    }
}
