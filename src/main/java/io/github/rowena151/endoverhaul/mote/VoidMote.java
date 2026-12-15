package io.github.rowena151.endoverhaul.mote;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Void Mote (bestiary sphere 1): a tiny drifting light that marks First territory. It drifts slowly about where it
 * appeared, takes no notice of players and can't be hurt; a glass bottle catches it. Left alone it fades after a while.
 * The cheapest entity in the mod: no AI goals, a few lines of drift in {@link #aiStep()}.
 */
public class VoidMote extends AmbientCreature {
    private BlockPos home = BlockPos.ZERO;
    private Vec3 target;
    private int age;
    /** Set free from a bottle: it can't be caught again, so one bottle can't be reused to keep a well receptive. */
    private boolean released;

    public VoidMote(EntityType<? extends VoidMote> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1.0);
    }

    public void setHome(BlockPos pos) {
        home = pos.immutable();
    }

    public void markReleased() {
        released = true;
    }

    public boolean released() {
        return released;
    }

    /** Inside an island (End caves): under the top of its column with a roof close overhead; not on, over or under the island. */
    public static boolean inCave(Level level, BlockPos pos) {
        return io.github.rowena151.endoverhaul.crawler.SeamCrawlerSpawner.underRoof(level, pos, EndOverhaulConfig.crawlerSpawnDepth());
    }

    /** Open air a mote may sit in: no collision at the block. */
    public static boolean openAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    public BlockPos home() {
        return home;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource src) {
        return !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {}

    @Override
    public boolean isPickable() {
        return true; // so a bottle can be used on it
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (++age > EndOverhaulConfig.moteLifetime() && !isPersistenceRequired()) {
            discard(); // faded
            return;
        }
        if (home.equals(BlockPos.ZERO)) home = blockPosition();
        if (target == null || target.distanceToSqr(position()) < 0.25 || random.nextInt(200) == 0) {
            double r = EndOverhaulConfig.moteRoam();
            Vec3 next = Vec3.atCenterOf(home).add((random.nextDouble() * 2 - 1) * r, (random.nextDouble() * 2 - 1) * r * 0.4, (random.nextDouble() * 2 - 1) * r);
            // Motes avoid the End caves (never a lit path down): a mote whose home is out in the open never wanders under an island.
            BlockPos at = BlockPos.containing(next);
            boolean cave = !inCave(level(), home) && inCave(level(), at);
            if (openAt(level(), at) && !cave) target = next;
            else if (target == null) target = position();
        }
        Vec3 to = target.subtract(position());
        double speed = 0.02;
        setDeltaMovement(getDeltaMovement().scale(0.9).add(to.normalize().scale(speed * 0.2)));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.GLASS_BOTTLE) || released) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(ModMotes.BOTTLED_VOID_MOTE.get())));
        level().playSound(null, blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 0.6F, 1.6F);
        discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return !isPersistenceRequired();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("Home", home.asLong());
        tag.putInt("Age", age);
        tag.putBoolean("Released", released);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = BlockPos.of(tag.getLong("Home"));
        age = tag.getInt("Age");
        released = tag.getBoolean("Released");
    }

    @Override
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
        return true;
    }

    /** Client-side alpha: a mote fades in over its first second in view. */
    public float fade(float partial) {
        return Math.min(1F, (tickCount + partial) / 20F);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.VOID_MOTE_AMBIENT.get(); // a faint chime: it fades in with its sound, out the same way
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.VOID_MOTE_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.VOID_MOTE_DEATH.get();
    }
}
