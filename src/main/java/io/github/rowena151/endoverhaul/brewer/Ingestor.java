package io.github.rowena151.endoverhaul.brewer;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Ingestor (bestiary sphere 3): a Brewer grown huge on dragon's breath. It no longer brews; it cultivates one
 * ingredient. Fed a seed (right-click it holding one of {@code #endoverhaul:ingestor_seeds}, any brewing ingredient or a
 * potion; anything else it turns down, saying what it takes) it grows another of it every
 * {@code brewer.ingestorGrowTicks}, up to {@code brewer.ingestorStock}; an empty hand takes them, sneaking with an empty
 * hand pours out its stock and its seed. Ingredients and potions outside the tag it grows as a liquid ({@link Cultures}):
 * no hand takes those, it pours them into a cauldron or an open Breathbloom near it, to be bottled. Feeding it another seed loses the old culture. Too big for a lead, it stays
 * where it grew. Out of a living domain (or a Heart's zone) for long, it shrinks back into a Brewer (the destabilised
 * fate "shrink").
 */
public class Ingestor extends EndBrewer {
    public static final TagKey<Item> SEEDS = TagKey.create(Registries.ITEM, EndOverhaul.id("ingestor_seeds"));
    private static final EntityDataAccessor<Integer> DATA_STOCK = SynchedEntityData.defineId(Ingestor.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_SEED = SynchedEntityData.defineId(Ingestor.class, EntityDataSerializers.ITEM_STACK);

    /** The seed as it was fed (a potion, a bottled culture), spat back out when it is emptied. */
    private ItemStack fed = ItemStack.EMPTY;
    /** Game time the culture last grew (or was seeded). */
    private long grownAt;

    public Ingestor(EntityType<? extends Ingestor> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.MOVEMENT_SPEED, 0.06)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_STOCK, 0);
        b.define(DATA_SEED, ItemStack.EMPTY);
    }

    public int stock() {
        return entityData.get(DATA_STOCK);
    }

    public ItemStack seed() {
        return entityData.get(DATA_SEED);
    }

    @Override
    public float renderScale() {
        return 1.0F; // its own model is drawn full size
    }

    @Override
    protected String modelName() {
        return "ingestor";
    }

    @Override
    protected String[] actionAnims() {
        return new String[] {"feed", "give", "pour", "hurt"};
    }

    @Override
    protected int deathTicks() {
        return 59;
    }

    @Override
    protected boolean untouched() {
        return seed().isEmpty() && stock() == 0;
    }

    /** Blocks a second its lumber's feet are planted at (scripts/models/ingestor_anims.py: step / (duty * cycle)). */
    @Override
    protected double gaitSpeed(String pose) {
        return "walk".equals(pose) ? 0.17 : 0;
    }

    @Override
    protected String[] idleVariants() {
        return new String[] {"idle_look", "idle_swirl", "idle_gulp", "idle_stamp", "idle_yawn"};
    }

    @Override
    protected String[] basePoses() {
        return new String[] {"death", "walk", "cultivate"};
    }

    /** Dead, lumbering, churning a culture, or standing. */
    @Override
    protected String basePose(boolean moving) {
        if (isDeadOrDying()) return "death";
        String tour = io.github.rowena151.endoverhaul.anim.Anims.tourPose(this); // dev only: null outside the tour
        if (tour != null) return tour;
        if (moving) return "walk";
        return seed().isEmpty() ? "idle" : "cultivate";
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isBaby() {
        return false;
    }

    @Override
    public void setBaby(boolean baby) {}

    /** Seeds and the stock: what its sac holds. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() && player.isSecondaryUseActive()) {
            if (seed().isEmpty() && stock() == 0) return InteractionResult.PASS;
            if (level().isClientSide) return InteractionResult.SUCCESS;
            pourOut();
            playAction("pour");
            level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_POUR.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            return InteractionResult.SUCCESS;
        }
        if (held.isEmpty() && !seed().isEmpty() && !Cultures.solid(seed())) {
            // A liquid: no hand can take it. It says how it is taken.
            if (!level().isClientSide && hand == InteractionHand.MAIN_HAND)
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.ingestor.liquid", seed().getHoverName()), true);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.isEmpty()) {
            if (stock() <= 0) return InteractionResult.PASS;
            if (level().isClientSide) return InteractionResult.SUCCESS;
            ItemStack out = seed().copyWithCount(stock());
            entityData.set(DATA_STOCK, 0);
            playAction("give");
            player.setItemInHand(hand, out.split(Math.min(out.getCount(), out.getMaxStackSize())));
            if (!out.isEmpty() && !player.getInventory().add(out)) player.drop(out, false);
            level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_GIVE.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            return InteractionResult.SUCCESS;
        }
        ItemStack culture = Cultures.of(level(), held);
        if (culture.isEmpty()) {
            // Playtest: anything but a seed was ignored without a word, so it seemed to accept nothing. It turns it down and says what it takes.
            // (Not when the seed is in the other hand: that hand is tried next and feeds it. Only the main hand turns things
            // down, so one click is refused once: the off hand is tried after it, or after an empty main hand, which offered nothing.)
            if (!level().isClientSide && hand == InteractionHand.MAIN_HAND && !(held.getItem() instanceof net.minecraft.world.item.SpawnEggItem)
                    && Cultures.of(level(), player.getOffhandItem()).isEmpty()) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.ingestor.refuses", seedNames()), true);
                level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_REFUSE.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            return InteractionResult.PASS;
        }
        // The seed it already grows: nothing to do (checking on it never wipes the stock). It still takes the click, or a
        // real client would go on to use the item: eat the Chorus Fruit it offered, drink the Void Tears.
        if (ItemStack.isSameItemSameComponents(culture, seed())) {
            if (!level().isClientSide)
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(Cultures.solid(seed()) ? "message.endoverhaul.ingestor.already" : "message.endoverhaul.ingestor.liquid", seed().getHoverName()), true);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (level().isClientSide) return InteractionResult.SUCCESS;
        // A new seed: the old culture is lost, but what it grew and the old seed spill out, never vanish.
        pourOut();
        entityData.set(DATA_SEED, culture);
        fed = held.copyWithCount(1);
        entityData.set(DATA_STOCK, 0);
        grownAt = level().getGameTime();
        setLiquidColor(Cultures.color(level(), culture));
        playAction("feed");
        // A liquid's bottle goes down with it and comes back with the seed, so it is not handed back here.
        ItemStack remainder = Cultures.solid(culture) && !held.is(ModBrewer.BOTTLED_CULTURE.get()) ? held.getCraftingRemainingItem() : ItemStack.EMPTY;
        held.consume(1, player);
        if (!remainder.isEmpty() && !player.hasInfiniteMaterials() && !player.getInventory().add(remainder)) player.drop(remainder, false);
        level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_GULP.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    /** The names of everything it cultivates (the seeds tag, so a datapack's additions show), for the refusal and the Jade hint. */
    public static net.minecraft.network.chat.MutableComponent seedNames() {
        net.minecraft.network.chat.MutableComponent out = net.minecraft.network.chat.Component.empty();
        boolean first = true;
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(SEEDS)) {
            if (!first) out.append(", ");
            out.append(item.value().getDescription());
            first = false;
        }
        return out;
    }

    /** Tests: as if the culture had been growing {@code ticks} longer. */
    public void ageCulture(long ticks) {
        grownAt -= ticks;
    }

    /** Its liquid takes the culture's colour. */
    static int seedColor(ItemStack s) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (id.contains("phantom")) return 0xC8D8E8;
        if (id.contains("coral")) return 0xE07AC0;
        if (id.contains("chorus")) return 0xB57AD0;
        if (id.contains("tears")) return 0x5A2E8C;
        if (id.contains("shelf")) return 0x9FE8E0;
        if (id.contains("moth")) return 0xD9C7F0;
        if (id.contains("wyrm")) return 0x3E8C8C;
        if (id.contains("gel")) return 0xE89BF0;
        if (id.contains("tendril")) return 0x7A4FA0;
        if (id.contains("driftberr")) return 0x7FB8E8;
        if (id.contains("husk")) return 0x8C7A5A;
        return 0x9A6BD0;
    }

    /** The nearest cauldron within {@code brewer.ingestorPourRange} that takes a dose of what it holds, else the nearest open Breathbloom; null with nothing to pour or nowhere to. */
    @javax.annotation.Nullable
    public net.minecraft.core.BlockPos cauldronToFill() {
        if (stock() <= 0 || Cultures.solid(seed()) || !Cultures.brewable(level(), seed())) return null;
        int r = EndOverhaulConfig.ingestorPourRange();
        return net.minecraft.core.BlockPos.findClosestMatch(blockPosition(), r, 1, p -> CultureCauldronBlock.takes(level(), p, seed()))
                .or(() -> net.minecraft.core.BlockPos.findClosestMatch(blockPosition(), r, 1, p -> CultureBloomBlock.takes(level(), p)
                        && !getBoundingBox().inflate(0.5).intersects(new net.minecraft.world.phys.AABB(p)))).orElse(null); // not one it stands on
    }

    /** Ticks into a pour that the liquid leaves its mouth, and that the dose is in the cauldron. */
    private static final int POUR_STARTS = 11, POUR_LANDS = 27;
    /** The cauldron or bloom it is pouring into, and how far into the pour it is. */
    @javax.annotation.Nullable
    private net.minecraft.core.BlockPos pouringAt;
    private int pourTicks, pourRest;

    /** Tests: it may pour at once. */
    public void restDone() {
        pourRest = 0;
    }

    /** Rested, with a dose grown and a cauldron or an open Breathbloom near, it turns to it and pours the dose in. */
    private void tickPour(ServerLevel sl) {
        if (pouringAt == null) {
            if (pourRest > 0) pourRest--;
            else if (tickCount % 20 == 0 && !isDeadOrDying() && (pouringAt = cauldronToFill()) != null) {
                pourTicks = 0;
                pourRest = EndOverhaulConfig.ingestorPourInterval();
                playAction("pour");
                sl.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_POUR.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            return;
        }
        if (isDeadOrDying() || stock() <= 0 || !CultureCauldronBlock.takes(sl, pouringAt, seed()) && !CultureBloomBlock.takes(sl, pouringAt)) {
            pouringAt = null; // taken away, filled or emptied meanwhile: it keeps the dose
            return;
        }
        getNavigation().stop();
        var to = net.minecraft.world.phys.Vec3.atLowerCornerWithOffset(pouringAt, 0.5, CultureBloomBlock.takes(sl, pouringAt) ? 0.7 : 0.9, 0.5);
        float yaw = (float) (net.minecraft.util.Mth.atan2(to.z - getZ(), to.x - getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90;
        setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), yaw, 12));
        yBodyRot = getYRot();
        getLookControl().setLookAt(to);
        if (++pourTicks >= POUR_STARTS && pourTicks <= POUR_LANDS) pourStream(sl, to);
        if (pourTicks < POUR_LANDS) return;
        fillCauldron(sl, pouringAt);
        pouringAt = null;
    }

    /** The liquid falling in an arc from its mouth to {@code to}, in the culture's colour. */
    private void pourStream(ServerLevel sl, net.minecraft.world.phys.Vec3 to) {
        double yaw = Math.toRadians(getYRot());
        var from = position().add(-Math.sin(yaw) * getBbWidth() * 0.5, getBbHeight() * 0.65, Math.cos(yaw) * getBbWidth() * 0.5);
        var drop = new net.minecraft.core.particles.DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(liquidColor()).toVector3f(), 1.2F);
        int n = 14;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            sl.sendParticles(drop, net.minecraft.util.Mth.lerp(t, from.x, to.x), net.minecraft.util.Mth.lerp(t * t, from.y, to.y), net.minecraft.util.Mth.lerp(t, from.z, to.z), 1, 0.04, 0.04, 0.04, 0);
        }
        sl.sendParticles(drop, to.x, to.y + 0.15, to.z, 3, 0.15, 0.05, 0.15, 0); // splashing in the pot
    }

    /** A dose of its culture lands in the cauldron or bloom at {@code pos}; if that no longer takes it, it keeps the dose. */
    public boolean fillCauldron(ServerLevel sl, net.minecraft.core.BlockPos pos) {
        if (stock() <= 0 || Cultures.solid(seed()) || !Cultures.brewable(sl, seed()) || !CultureCauldronBlock.pourInto(sl, pos, seed()) && !CultureBloomBlock.pourInto(sl, pos, seed())) return false;
        entityData.set(DATA_STOCK, stock() - 1);
        sl.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | liquidColor()), pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 1.0);
        return true;
    }

    /** Drops its stock and its seed, ready for a new culture. A liquid stock is lost: only what fed it comes back. */
    public void pourOut() {
        ItemStack seed = seed();
        if (!seed.isEmpty()) {
            int n = Cultures.solid(seed) ? stock() : 0;
            while (n > 0) {
                int k = Math.min(n, seed.getMaxStackSize());
                spawnAtLocation(seed.copyWithCount(k), 1.0F);
                n -= k;
            }
            spawnAtLocation(fed.isEmpty() ? seed.copyWithCount(1) : fed.copyWithCount(1), 1.0F);
        }
        entityData.set(DATA_STOCK, 0);
        entityData.set(DATA_SEED, ItemStack.EMPTY);
        fed = ItemStack.EMPTY;
        setLiquidColor(BUD_COLOR);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel server) tickPour(server);
        if (!(level() instanceof ServerLevel sl) || seed().isEmpty() || tickCount % 20 != 0) return;
        long now = sl.getGameTime(), period = Math.max(1, EndOverhaulConfig.ingestorGrowTicks());
        int cap = EndOverhaulConfig.ingestorStock();
        if (stock() >= cap) {
            grownAt = now; // a full sac waits; the next one starts from when room is made
            return;
        }
        int grown = 0;
        while (now - grownAt >= period && stock() + grown < cap) {
            grownAt += period;
            grown++;
        }
        if (grown > 0) {
            entityData.set(DATA_STOCK, stock() + grown);
            sl.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | liquidColor()), getX(), getY() + getBbHeight() * 0.7, getZ(), 12, 0.6, 0.5, 0.6, 1.0);
            sl.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_GROW.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    /** The domain's fate (destabilised "shrink"): back to an ordinary Brewer; its stock and seed spill out. */
    public void shrink() {
        if (!(level() instanceof ServerLevel)) return;
        pourOut();
        EndBrewer b = convertTo(ModBrewer.END_BREWER.get(), false);
        if (b != null) {
            b.setPersistenceRequired();
            level().playSound(null, b.blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_SHRINK.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    /** What its sac holds is not loot: it spills on death whatever the loot rules. */
    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        pourOut();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Stock", stock());
        tag.putLong("GrownAt", grownAt);
        if (!seed().isEmpty()) tag.put("Seed", seed().save(registryAccess()));
        if (!fed.isEmpty()) tag.put("Fed", fed.save(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        grownAt = tag.getLong("GrownAt");
        ItemStack seed = tag.contains("Seed") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Seed")) : ItemStack.EMPTY;
        entityData.set(DATA_SEED, seed.isEmpty() ? ItemStack.EMPTY : seed.copyWithCount(1));
        entityData.set(DATA_STOCK, seed.isEmpty() ? 0 : Math.max(0, Math.min(EndOverhaulConfig.ingestorStock(), tag.getInt("Stock"))));
        fed = tag.contains("Fed") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Fed")) : ItemStack.EMPTY;
        setLiquidColor(seed.isEmpty() ? BUD_COLOR : Cultures.color(level(), seed));
    }

    // Its own voice (T19): a deep churn, a gel's hurt, glass shattering; heavy, sticky steps. It had the Brewer's.
    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_DEATH.get();
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        playSound(io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_STEP.get(), 0.4F, 1.0F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 80;
    }
}
