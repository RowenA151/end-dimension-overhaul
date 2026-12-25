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
 * no hand takes those. Feeding it another seed loses the old culture. With something in stock it pours by itself: an empty
 * Brewer near it comes when it is called and brews what is poured in, and a liquid goes into a cauldron or an open
 * Breathbloom near it, to be bottled ({@code brewer.ingestorPourRange}). Too big for a lead, it stays
 * where it grew. Out of a living domain (or a Heart's zone) for long, it shrinks back into a Brewer (the destabilised
 * fate "shrink").
 */
public class Ingestor extends EndBrewer {
    public static final TagKey<Item> SEEDS = TagKey.create(Registries.ITEM, EndOverhaul.id("ingestor_seeds"));
    private static final EntityDataAccessor<Integer> DATA_STOCK = SynchedEntityData.defineId(Ingestor.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_SEED = SynchedEntityData.defineId(Ingestor.class, EntityDataSerializers.ITEM_STACK);

    /** Where its stream lands, from its own feet (it stands still while it pours), or zero: the client draws the stream to it. */
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_POUR = SynchedEntityData.defineId(Ingestor.class, EntityDataSerializers.VECTOR3);
    private static final org.joml.Vector3f NO_POUR = new org.joml.Vector3f();

    /**
     * The pour, in ticks since {@code pour_into} was triggered (scripts/models/ingestor_anims.py): the stream leaves the lip,
     * is cut, and takes {@link #FALL} to land. The clip runs 3 s.
     */
    public static final int STREAM_FROM = BLEND + 18, STREAM_TO = BLEND + 42, FALL = 5, POUR_TICKS = BLEND + 60;
    /** The spout's place while it pours, and the open Brewer's: blocks above its feet and in front of its middle. */
    public static final double SPOUT_UP = 2.18, SPOUT_OUT = 2.41, FUNNEL_UP = 1.25, FUNNEL_OUT = 0.15;
    /** How far from its middle a thing must stand for the stream to fall right. */
    public static final double POUR_NEAR = 2.9, POUR_FAR = 5.0, POUR_SPOT = 3.6;
    /** Ticks they take to turn to each other first. */
    private static final int AIM = 30;

    /** The seed as it was fed (a potion, a bottled culture), spat back out when it is emptied. */
    private ItemStack fed = ItemStack.EMPTY;
    /** Game time the culture last grew (or was seeded). */
    private long grownAt;
    /** Server: ticks into a pour (from -AIM; POUR_TICKS and past, none), ticks until it looks for a Brewer again, calls left unanswered, and tries to back off from what it fills. */
    private int pourTicks = POUR_TICKS, pourWait, calls, backing;
    /** The Brewer it called last, and those that didn't come (forgotten every 30 s). */
    private int called, forget;
    private final it.unimi.dsi.fastutil.ints.IntSet silent = new it.unimi.dsi.fastutil.ints.IntOpenHashSet();
    /** Client: its own tick when the pour began. */
    private int pourBegan;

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
        b.define(DATA_POUR, NO_POUR);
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
    protected boolean canOverfill() {
        return false;
    }

    @Override
    protected String[] actionAnims() {
        return new String[] {"feed", "give", "pour", "pour_into", "hurt", "eat", "grow_one", "grown_full", "heave"};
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
        return "walk".equals(pose) ? 0.28 : 0;
    }

    @Override
    protected String[] idleVariants() {
        return new String[] {"idle_look", "idle_swirl", "idle_gulp", "idle_stamp", "idle_yawn", "idle_belch", "idle_nod", "idle_shuffle"};
    }

    @Override
    protected String[] basePoses() {
        return new String[] {"death", "walk", "cultivate"};
    }

    @Override
    protected String[] longPose() {
        return new String[] {"cultivate", "cult_turn", "cult_look", "cult_hum"};
    }

    /** Whether it has nothing to do that needs all of it: no pour. */
    boolean idleHands() {
        return pourTicks >= POUR_TICKS;
    }

    @Override
    protected String leaveAnim() {
        return "shrink_down";
    }

    @Override
    protected String arriveAnim() {
        return "grow_out";
    }

    @Override
    protected int leaveTicks() {
        return 60;
    }

    @Override
    protected int arriveTicks() {
        return 40;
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
        if (change() != STEADY) return InteractionResult.PASS;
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
            show().play("heave", 64);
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
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.endoverhaul.ingestor.refuses", seedNames()), false); // chat: the list is wider than any screen
                level().playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_REFUSE.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                if (pourTicks >= POUR_TICKS) io.github.rowena151.endoverhaul.alive.antic.Antics.play(this, "turn_down", 48);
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
        show().take(held, player, false);
        // A liquid's bottle goes down with it and comes back with the seed, so it is not handed back here.
        ItemStack remainder = Cultures.solid(culture) && !held.is(ModBrewer.BOTTLED_CULTURE.get()) ? held.getCraftingRemainingItem() : ItemStack.EMPTY;
        held.consume(1, player);
        if (!remainder.isEmpty() && !player.hasInfiniteMaterials() && !player.getInventory().add(remainder)) player.drop(remainder, false);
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
        int r = Math.min(EndOverhaulConfig.ingestorPourRange(), (int) POUR_FAR);
        return net.minecraft.core.BlockPos.findClosestMatch(blockPosition(), r, 1, p -> pourable(p) && CultureCauldronBlock.takes(level(), p, seed()))
                .or(() -> net.minecraft.core.BlockPos.findClosestMatch(blockPosition(), r, 1, p -> pourable(p) && CultureBloomBlock.takes(level(), p)
                        && !getBoundingBox().inflate(0.5).intersects(new net.minecraft.world.phys.AABB(p)))).orElse(null); // not one it stands on
    }

    private boolean pourable(net.minecraft.core.BlockPos p) {
        return opening(p).subtract(position()).horizontalDistance() <= POUR_FAR && opening(p).y < getY() + SPOUT_UP;
    }

    /** Tests: it may pour at once. */
    public void restDone() {
        pourWait = 0;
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
        if (level() instanceof ServerLevel sl && !isRemoved()) tickPour(sl);
        if (!(level() instanceof ServerLevel sl) || isRemoved() || seed().isEmpty() || tickCount % 20 != 0) return;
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
            if (idleHands() && !show().busy() && getDeltaMovement().horizontalDistanceSqr() < 1.0E-4) show().play(stock() >= cap ? "grown_full" : "grow_one", stock() >= cap ? 74 : 50); // and it is heard
            else sl.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_GROW.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    // ---- pouring into Brewers ----

    /** Where its stream lands, from its own feet, or null when it isn't pouring. */
    @javax.annotation.Nullable
    public net.minecraft.world.phys.Vec3 pourTo() {
        org.joml.Vector3f to = entityData.get(DATA_POUR);
        return to.equals(NO_POUR) ? null : new net.minecraft.world.phys.Vec3(to);
    }

    /** Client: ticks since the pour began. */
    public float pourAge(float partialTick) {
        return tickCount - pourBegan + partialTick;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_POUR.equals(key) && pourTo() != null) pourBegan = tickCount;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || pourTicks < POUR_TICKS;
    }

    /** The stream reaches past its own box. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return pourTo() == null ? super.getBoundingBoxForCulling() : super.getBoundingBoxForCulling().inflate(POUR_FAR);
    }

    /**
     * What it pours into. {@code at}: its opening, in the world. {@code still}: asked every tick until the stream is cut;
     * false calls the pour off, and nothing is spent. {@code begun}: the pour starts now. {@code landed}: the last of it has
     * landed, and spends the dose if it was taken.
     */
    private record Pour(net.minecraft.world.phys.Vec3 at, java.util.function.BooleanSupplier still, Runnable begun,
            Runnable landed, Runnable over) {}

    @javax.annotation.Nullable
    private Pour pour;

    /** Whether it could start a pour now: standing free, with something in stock. */
    public boolean canPour() {
        return isAlive() && change() == STEADY && pourTicks >= POUR_TICKS && stock() > 0 && !seed().isEmpty() && !isInWater();
    }

    /**
     * Turns to {@code at} (an opening at most {@link #POUR_FAR} from its middle, best past {@link #POUR_NEAR}, not above its lip) and pours one of
     * its stock in. {@code still} is asked every tick until the stream is cut (false calls it off); {@code landed} runs once
     * when it is all in, and spends the dose if it was taken. False if it can't pour there now.
     */
    public boolean pourInto(net.minecraft.world.phys.Vec3 at, java.util.function.BooleanSupplier still, Runnable landed) {
        return pourInto(at, still, () -> {}, landed, () -> {});
    }

    private boolean pourInto(net.minecraft.world.phys.Vec3 at, java.util.function.BooleanSupplier still, Runnable begun,
            Runnable landed, Runnable over) {
        double d = at.subtract(position()).horizontalDistance();
        if (level().isClientSide || !canPour() || d > POUR_FAR || at.y > getY() + SPOUT_UP) return false;
        pour = new Pour(at, still, begun, landed, over);
        pourTicks = -AIM;
        getNavigation().stop();
        return true;
    }

    private void tickPour(ServerLevel sl) {
        if (pourTicks < POUR_TICKS) {
            pour(sl);
            return;
        }
        if (pourWait > 0) {
            pourWait--;
            if (hailed != 0 && hailing) hail(sl);
            if (pourWait == 0) hailing = false;
            return;
        }
        int range = EndOverhaulConfig.ingestorPourRange();
        if (range <= 0 || tickCount % 20 != 0 || !canPour()) return;
        if (tickCount >= forget) {
            silent.clear();
            forget = tickCount + 600;
        }
        EndBrewer near = null;
        for (EndBrewer b : sl.getEntitiesOfClass(EndBrewer.class, getBoundingBox().inflate(range, 2, range), this::callable))
            if ((near == null || inReach(b) && !inReach(near) || inReach(b) == inReach(near) && distanceToSqr(b) < distanceToSqr(near)) && hasLineOfSight(b)) near = b;
        if (near == null || brew(sl, seed()).isEmpty()) {
            pourIntoCauldron(sl);
            return;
        }
        if (near.getId() != called) calls = 0;
        called = near.getId();
        double dx = near.getX() - getX(), dz = near.getZ() - getZ(), d = Math.sqrt(dx * dx + dz * dz);
        if (inReach(near)) {
            calls = hailed = 0;
            pourIntoBrewer(near, dx / d, dz / d);
            return;
        }
        // Too near or too far: the Brewer comes when it is called, to where the stream will fall. One that can't is left alone a while, and the others get their turn.
        if (d < 0.1) {
            dx = -Math.sin(Math.toRadians(yBodyRot));
            dz = Math.cos(Math.toRadians(yBodyRot));
            d = 1;
        }
        if (hailed != near.getId()) { // it calls, and is answered, before the Brewer sets out
            hailed = near.getId();
            near.called(HAIL + 100);
            near.getNavigation().stop();
            pourWait = HAIL;
            hailing = true;
            io.github.rowena151.endoverhaul.alive.antic.Antics.play(this, "call_over", 42);
            sl.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_AMBIENT.get(), SoundSource.NEUTRAL, 1.2F, 1.25F);
            return;
        }
        // Left alone once on its way: a path asked for again starts from the middle of its own block, so it would hardly move.
        var spot = net.minecraft.core.BlockPos.containing(getX() + dx / d * POUR_SPOT, near.getY() + 0.1, getZ() + dz / d * POUR_SPOT);
        var nav = near.getNavigation();
        if (++calls <= 12 && !nav.isDone() && nav.getTargetPos() != null && nav.getTargetPos().closerThan(spot, 1.5)) return;
        if (calls > 12 || !nav.moveTo(nav.createPath(spot, 0), 1.2)) { // to that very block: moveTo(x, y, z) stops one short, where it may stand already
            calls = 0;
            silent.add(near.getId());
            hailed = 0;
            pourIntoCauldron(sl);
        }
    }

    /** Ticks from its call until the Brewer comes, and when in them that answers. */
    private static final int HAIL = 50, ANSWER = 28;
    /** The Brewer it called over last, until it has poured. */
    private int hailed;
    private boolean hailing;

    /** While it calls, they turn to each other; the Brewer jumps at it. */
    private void hail(ServerLevel sl) {
        if (!(sl.getEntity(hailed) instanceof EndBrewer b) || !b.takesPour() || b.isNoAi()) return;
        turn(this, b.position());
        if (pourWait > HAIL - 8) return;
        turn(b, position());
        if (pourWait != ANSWER) return;
        io.github.rowena151.endoverhaul.alive.antic.Antics.play(b, "answer_call", ANSWER);
        sl.playSound(null, b.blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.END_BREWER_AMBIENT.get(), SoundSource.NEUTRAL, 1.0F, 1.4F);
    }

    /** A Brewer it could fill where it stands or call over: free, not above its lip, and not one that didn't come when called. */
    private boolean callable(EndBrewer b) {
        double up = b.getY() - getY();
        return b.takesPour() && !b.catching() && !io.github.rowena151.endoverhaul.alive.Encounters.busy(b) && io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(b) == null && (b.onGround() || b.isNoAi()) && up > -1.5 && up <= SPOUT_UP - FUNNEL_UP && !silent.contains(b.getId());
    }

    private boolean inReach(EndBrewer b) {
        double d = b.position().subtract(position()).horizontalDistance();
        return d >= POUR_NEAR && d <= POUR_FAR;
    }

    /** Where the stream goes in: a cauldron's rim, or a Breathbloom's cup. */
    private net.minecraft.world.phys.Vec3 opening(net.minecraft.core.BlockPos pot) {
        return net.minecraft.world.phys.Vec3.atBottomCenterOf(pot).add(0, CultureBloomBlock.takes(level(), pot) ? 0.7 : 0.95, 0);
    }

    /** Fills the nearest cauldron or bloom, backing off first from one under its chin (cornered, it pours all the same). */
    private void pourIntoCauldron(ServerLevel sl) {
        var pot = cauldronToFill();
        if (pot == null) return;
        var at = opening(pot);
        var away = position().subtract(at).multiply(1, 0, 1);
        if (away.length() < POUR_NEAR - 0.2 && !isNoAi() && ++backing <= 5) {
            var way = away.length() < 0.1 ? net.minecraft.world.phys.Vec3.directionFromRotation(0, yBodyRot).reverse() : away.normalize();
            var spot = at.add(way.scale(POUR_SPOT));
            if (!getNavigation().isDone() || getNavigation().moveTo(getNavigation().createPath(net.minecraft.core.BlockPos.containing(spot.x, getY() + 0.1, spot.z), 0), 1.0)) return;
        }
        backing = 0;
        pourInto(at, () -> CultureCauldronBlock.takes(sl, pot, seed()) || CultureBloomBlock.takes(sl, pot), () -> fillCauldron(sl, pot));
    }

    /** Its opening is a little toward the Ingestor once it has turned to it ({@code dx, dz}: the way to it). */
    private void pourIntoBrewer(EndBrewer b, double dx, double dz) {
        var at = b.position().add(-dx * FUNNEL_OUT, FUNNEL_UP, -dz * FUNNEL_OUT);
        if (!pourInto(at, () -> {
            if (!b.takesPour() || b.distanceToSqr(at.x, b.getY(), at.z) > 0.4) return false;
            if (pourTicks <= 0) turn(b, position());
            return true;
        }, () -> b.playAction("catch_pour"), () -> {
            if (b.catchPour(seed())) entityData.set(DATA_STOCK, stock() - 1);
        }, () -> b.standToCatch(0))) return;
        b.standToCatch(AIM + POUR_TICKS);
    }

    /** One tick of the pour: turning to it, the clip, the stream's splash and gulps, and what lands. */
    private void pour(ServerLevel sl) {
        Pour p = pour;
        pourTicks++;
        if (p == null || !isAlive() || change() != STEADY || pourTicks < STREAM_TO && (stock() <= 0 || !p.still.getAsBoolean())) {
            stopPour();
            return;
        }
        if (pourTicks <= 0) turn(this, p.at);
        if (pourTicks == 0) {
            entityData.set(DATA_POUR, p.at.subtract(position()).toVector3f());
            playAction("pour_into");
            p.begun.run();
        }
        if (pourTicks == STREAM_FROM)
            sl.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_POUR.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (pourTicks >= STREAM_FROM + FALL && pourTicks < STREAM_TO + FALL) {
            if (pourTicks % 2 == 0)
                sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(net.minecraft.world.phys.Vec3.fromRGB24(liquidColor()).toVector3f(), 0.8F),
                        p.at.x, p.at.y + 0.1, p.at.z, 3, 0.16, 0.06, 0.16, 0.0);
            int gulp = pourTicks - STREAM_FROM - FALL;
            if (gulp % 9 == 0)
                sl.playSound(null, p.at.x, p.at.y, p.at.z, io.github.rowena151.endoverhaul.registry.ModSounds.END_BREWER_DRINK.get(), SoundSource.NEUTRAL, 0.7F, 1.0F + 0.007F * gulp);
        }
        if (pourTicks == STREAM_TO + FALL && stock() > 0) p.landed.run();
        if (pourTicks >= POUR_TICKS) stopPour();
    }

    private void stopPour() {
        hailed = 0;
        hailing = false;
        if (pour != null) pour.over.run();
        pour = null;
        pourTicks = POUR_TICKS;
        pourWait = EndOverhaulConfig.ingestorPourInterval();
        entityData.set(DATA_POUR, NO_POUR);
    }

    /** Turns {@code who} a step toward {@code at}, head and body together. */
    private static void turn(EndBrewer who, net.minecraft.world.phys.Vec3 at) {
        float to = (float) Math.toDegrees(Math.atan2(at.z - who.getZ(), at.x - who.getX())) - 90F;
        float yaw = net.minecraft.util.Mth.approachDegrees(who.yBodyRot, to, 12F);
        who.setYRot(yaw);
        who.setYHeadRot(yaw);
        who.setYBodyRot(yaw);
        who.setXRot(0);
    }

    // ---- shrinking back ----

    /**
     * The domain's fate (destabilised "shrink"): the breath goes out of it in three heaves, its stock and seed with the
     * first, it caves in, and an ordinary Brewer pops out of what is left.
     */
    public void shrink() {
        if (level().isClientSide || change() != STEADY || !isAlive()) return;
        if (pourTicks < POUR_TICKS) stopPour();
        getNavigation().stop();
        setChange(LEAVING);
    }

    /** Ticks into {@code shrink_down} of its three heaves. */
    private static final int[] HEAVES = {12, 20, 28};

    @Override
    public float changeLit(float partialTick) {
        return switch (change()) {
            case LEAVING -> ChangeGlow.shrinkLit(changeTime(partialTick));
            case ARRIVING -> ChangeGlow.grownLit(changeTime(partialTick));
            default -> 0;
        };
    }

    @Override
    protected void changing(ServerLevel sl, int tick) {
        if (change() != LEAVING) return;
        for (int i = 0; i < HEAVES.length; i++) {
            if (tick != HEAVES[i] + BLEND) continue;
            if (i == 0) pourOut();
            sl.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getY() + 2.5 - 0.5 * i, getZ(), 30, 0.35, 0.1, 0.35, 0.06);
            sl.playSound(null, blockPosition(), io.github.rowena151.endoverhaul.registry.ModSounds.INGESTOR_GULP.get(), SoundSource.NEUTRAL, 1.0F, 0.75F + 0.15F * i);
        }
    }

    @Override
    protected void changed(ServerLevel sl) {
        boolean wild = looseWild();
        pourOut();
        EndBrewer b = become(ModBrewer.END_BREWER.get(), wild);
        if (b != null) {
            io.github.rowena151.endoverhaul.alive.Minds.watch(b);
            sl.sendParticles(ParticleTypes.DRAGON_BREATH, b.getX(), b.getY() + 0.5, b.getZ(), 24, 0.3, 0.3, 0.3, 0.05);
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
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {} // its steps sound as its feet come down: sound/MotionSounds

    @Override
    public int getAmbientSoundInterval() {
        return 80;
    }
}
