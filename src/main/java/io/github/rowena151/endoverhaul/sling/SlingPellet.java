package io.github.rowena151.endoverhaul.sling;

import io.github.rowena151.endoverhaul.combat.LeapGoal;
import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.effect.Grounding;
import io.github.rowena151.endoverhaul.peeled.Peeled;
import io.github.rowena151.endoverhaul.prey.MothDustItem;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModSling;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Something slung that nobody could throw by hand. Flint bites, and knocks a mob out of the air in mid-leap; a Potion Clump
 * sticks to the one creature it hits and works on that one alone, at full strength (missed, it can be picked up again);
 * chorus fruit sends what it hits off as if it had eaten it; Moth Dust grows the chorus flower it hits, however high up.
 */
public class SlingPellet extends ThrowableItemProjectile {
    private float draw = 1.0F;

    public SlingPellet(EntityType<? extends SlingPellet> type, Level level) {
        super(type, level);
    }

    public SlingPellet(Level level, ItemStack one, float draw) {
        super(ModSling.PELLET.get(), level);
        setItem(one);
        this.draw = draw;
    }

    @Override
    protected Item getDefaultItem() {
        return Items.FLINT;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(level() instanceof ServerLevel level)) return;
        Entity e = hit.getEntity();
        ItemStack ball = getItem();
        LivingEntity target = e instanceof LivingEntity l ? l : null;
        if (ball.is(ModBrewer.POTION_CLUMP.get())) {
            if (target == null || dodged(target) || !splat(level, target, ball)) drop(ball);
        } else if (target != null && !ball.is(Items.FLINT) && ball.has(DataComponents.FOOD)) {
            // it eats what hit it; a boss spits it out
            if (Grounding.boss(target) || dodged(target)) drop(ball);
            else if (ball.is(Items.CHORUS_FRUIT) && target instanceof EndBrewer b && b.fruited()) playSound(ModSounds.SPORE_CLUMP_SQUASH.get(), 0.8F, 1.2F);
            else {
                blame(target);
                ball.copy().finishUsingItem(level, target); // which eats the stack it is given
            }
        } else if (ball.is(ModPrey.MOTH_DUST.get())) drop(ball);
        else flint(e, target);
    }

    /** Flint breaks what an arrow breaks (chorus flowers, pots); the soft ones don't, or Moth Dust would fell the flower it is there to grow. */
    @Override
    public boolean mayBreak(Level level) {
        return getItem().is(Items.FLINT) && super.mayBreak(level);
    }

    private void flint(Entity e, LivingEntity target) {
        double damage = SlingConfig.flintDamage() * draw;
        Mob flyer = target instanceof Mob m && SlingConfig.swatFall() > 0 && Grounding.aloft(m) ? m : null;
        if (flyer != null) damage *= SlingConfig.swatDamage();
        if (!e.hurt(damageSources().thrown(this, getOwner()), (float) damage) || target == null) return;
        Vec3 way = getDeltaMovement().multiply(1, 0, 1).normalize();
        target.knockback(SlingConfig.flintKnockback() * draw, -way.x, -way.z);
        if (flyer != null) swat(flyer, way);
        playSound(ModSounds.SLINGSHOT_HIT.get(), 0.8F, flyer != null ? 0.75F : 1.0F);
    }

    /** Out of the air with it: a leap ends there, a flyer drops. */
    private static void swat(Mob m, Vec3 way) {
        m.goalSelector.getAvailableGoals().forEach(g -> {
            if (g.isRunning() && g.getGoal() instanceof LeapGoal leap) leap.knockedDown();
        });
        m.setDeltaMovement(way.x * 0.12, -SlingConfig.swatFall(), way.z * 0.12);
        m.hasImpulse = true;
    }

    /** The clump's whole potion, on {@code target} alone. False if there is nothing in it. */
    private boolean splat(ServerLevel level, LivingEntity target, ItemStack ball) {
        PotionContents potion = ball.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        if (!potion.hasEffects()) return false;
        Entity by = getEffectSource();
        boolean harm = false;
        for (MobEffectInstance i : potion.getAllEffects()) {
            var effect = i.getEffect().value();
            harm |= effect.getCategory() == MobEffectCategory.HARMFUL;
            if (effect.isInstantenous()) effect.applyInstantenousEffect(this, getOwner(), target, i.getAmplifier(), 1.0);
            else target.addEffect(new MobEffectInstance(i), by);
        }
        if (harm) blame(target);
        level.playSound(null, getX(), getY(), getZ(), ModSounds.SPORE_CLUMP_SQUASH.get(), getSoundSource(), 0.9F, 1.0F);
        level.sendParticles(net.minecraft.core.particles.ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | potion.getColor()),
                getX(), getY(), getZ(), 14, 0.25, 0.25, 0.25, 1.0);
        return true;
    }

    /** It knows who did that. */
    private void blame(LivingEntity target) {
        if (getOwner() instanceof LivingEntity by && by != target) {
            target.setLastHurtByMob(by);
            Clinging.credit(target, by);
        }
    }

    /** An Enderman steps out of the way of anything that flies, unless something keeps it from teleporting. */
    private boolean dodged(LivingEntity target) {
        if (!(target instanceof EnderMan) || target instanceof Peeled) return false;
        Vec3 was = target.position();
        target.hurt(damageSources().thrown(this, getOwner()), 0.0F);
        return target.position().distanceToSqr(was) > 1.0;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit); // bells ring, amethyst chimes, chorus flowers and pots break
        if (!(level() instanceof ServerLevel level)) return;
        ItemStack ball = getItem();
        if (ball.is(ModPrey.MOTH_DUST.get()) && mayInteract(level, hit.getBlockPos()) && MothDustItem.apply(level, hit.getBlockPos(), level.random)) {
            level.levelEvent(1505, hit.getBlockPos(), 15);
            return;
        }
        if (ball.is(Items.FLINT)) playSound(ModSounds.SLINGSHOT_HIT.get(), 0.5F, 1.2F);
        if (!ball.is(Items.FLINT) || random.nextDouble() < SlingConfig.flintKept()) {
            setPos(hit.getLocation().subtract(getDeltaMovement().normalize().scale(0.2)));
            drop(ball);
        }
    }

    private void drop(ItemStack ball) {
        if (getOwner() instanceof net.minecraft.world.entity.player.Player p && p.getAbilities().instabuild) return;
        ItemEntity i = new ItemEntity(level(), getX(), getY(), getZ(), ball.copy(), 0, 0.1, 0);
        i.setDefaultPickUpDelay();
        level().addFreshEntity(i);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(), 6, 0.05, 0.05, 0.05, 0.08);
            discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Draw", draw);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Draw")) draw = tag.getFloat("Draw");
    }
}
