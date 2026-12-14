package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;

/**
 * The End Brewer (bestiary sphere 1): a living brewing stand the First keep by their wells, the End's answer to the
 * No-GUI rule. Fed one ingredient it brews at once, with no awkward base (the ingredient is mixed into an Awkward
 * Potion, or a Water Bottle if Awkward takes nothing from it); it bubbles in the potion's colour while it works, then
 * holds a few sticky clumps of the potion that an empty hand takes one at a time. A lead keeps and moves it; it is
 * saved like a pet. Killing one leaves Brewer Residue.
 */
public class EndBrewer extends PathfinderMob {
    public static final int IDLE = 0, BREWING = 1, READY = 2;
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(EndBrewer.class, EntityDataSerializers.INT);

    @Nullable
    private Holder<Potion> potion;
    private int brewTicks, clumps;

    public EndBrewer(EntityType<? extends EndBrewer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.MOVEMENT_SPEED, 0.15);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4) {
            @Override
            public boolean canUse() {
                return state() != BREWING && super.canUse(); // it keeps still while it brews
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6, 0.0F) {
            @Override
            public boolean canUse() {
                return state() == IDLE && super.canUse(); // it keeps still while it brews
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_STATE, IDLE);
        b.define(DATA_COLOR, 0x7FB8FF);
    }

    public int state() {
        return entityData.get(DATA_STATE);
    }

    /** The liquid's colour: the potion it brews or holds, or clear blue when empty. */
    public int liquidColor() {
        return entityData.get(DATA_COLOR);
    }

    @Nullable
    public Holder<Potion> potion() {
        return potion;
    }

    public int brewTicksLeft() {
        return brewTicks;
    }

    public int clumps() {
        return clumps;
    }

    /** Tests: finish the current brew within {@code ticks}. */
    public void hurry(int ticks) {
        brewTicks = Math.min(brewTicks, ticks);
    }

    /**
     * What one {@code ingredient} brews, with no awkward base: the ingredient mixed into an Awkward Potion, or failing
     * that into a Water Bottle; empty if neither takes it.
     */
    public static Optional<Holder<Potion>> brew(Level level, ItemStack ingredient) {
        var brewing = level.potionBrewing();
        for (Holder<Potion> base : java.util.List.of(Potions.AWKWARD, Potions.WATER)) {
            ItemStack in = PotionContents.createItemStack(Items.POTION, base);
            if (!brewing.hasMix(in, ingredient)) continue;
            ItemStack out = brewing.mix(ingredient, in);
            if (!out.is(Items.POTION)) continue;
            Optional<Holder<Potion>> p = out.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion();
            if (p.isPresent() && !p.get().is(base) && !p.get().is(Potions.AWKWARD) && !p.get().is(Potions.MUNDANE)
                    && !p.get().is(Potions.THICK)) return p;
        }
        return Optional.empty();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            // The client knows only the state (clumps aren't synced): it predicts a take whenever the Brewer is ready.
            if (level().isClientSide) return state() == READY ? InteractionResult.SUCCESS : super.mobInteract(player, hand);
            if (state() != READY || clumps <= 0 || potion == null) return super.mobInteract(player, hand);
            ItemStack clump = new ItemStack(ModBrewer.POTION_CLUMP.get());
            clump.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
            player.setItemInHand(hand, clump);
            level().playSound(null, blockPosition(), SoundEvents.HONEY_BLOCK_BREAK, SoundSource.NEUTRAL, 0.8F, 1.3F);
            if (--clumps <= 0) empty();
            return InteractionResult.SUCCESS;
        }
        if (state() != IDLE || held.is(Items.LEAD) || held.is(Items.NAME_TAG)) return super.mobInteract(player, hand);
        Optional<Holder<Potion>> out = brew(level(), held);
        if (out.isEmpty()) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        held.consume(1, player);
        potion = out.get();
        brewTicks = EndOverhaulConfig.brewerBrewTicks();
        entityData.set(DATA_STATE, BREWING);
        entityData.set(DATA_COLOR, new PotionContents(potion).getColor());
        level().playSound(null, blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.NEUTRAL, 1.0F, 0.8F);
        return InteractionResult.SUCCESS;
    }

    private void empty() {
        potion = null;
        clumps = 0;
        entityData.set(DATA_STATE, IDLE);
        entityData.set(DATA_COLOR, 0x7FB8FF);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Brewing runs on its own clock (a NoAI Brewer still brews).
        if (!(level() instanceof ServerLevel sl) || state() != BREWING) return;
        if (tickCount % 4 == 0) {
            // The living demonstration: it fizzes in the potion's own effect colour while it works.
            sl.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | liquidColor()), getX(), getY() + getBbHeight() * 0.6, getZ(), 2, 0.25, 0.3, 0.25, 1.0);
            sl.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + getBbHeight() * 0.8, getZ(), 1, 0.15, 0.05, 0.15, 0.0);
        }
        if (--brewTicks <= 0) {
            clumps = EndOverhaulConfig.brewerClumps();
            entityData.set(DATA_STATE, READY);
            sl.playSound(null, blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.NEUTRAL, 0.6F, 1.4F);
        }
    }

    // ---- kept: a domesticated creature, saved like a pet ----

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true; // kept like a pet, and out of the spawn cap's count of wild creatures
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BrewState", state());
        tag.putInt("BrewTicks", brewTicks);
        tag.putInt("Clumps", clumps);
        if (potion != null) potion.unwrapKey().ifPresent(k -> tag.putString("Potion", k.location().toString()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        brewTicks = tag.getInt("BrewTicks");
        clumps = tag.getInt("Clumps");
        potion = null;
        if (tag.contains("Potion")) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("Potion"));
            if (id != null) potion = BuiltInRegistries.POTION.getHolder(id).orElse(null);
        }
        int s = tag.getInt("BrewState");
        // A state it could never leave (no potion, an unknown state, ready with nothing to take) is an empty Brewer.
        if (potion == null || s <= IDLE || s > READY || (s == READY && clumps <= 0) || (s == BREWING && brewTicks <= 0 && clumps < 0)) empty();
        else {
            entityData.set(DATA_STATE, s);
            entityData.set(DATA_COLOR, new PotionContents(potion).getColor());
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return state() == BREWING ? SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GLASS_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }
}
