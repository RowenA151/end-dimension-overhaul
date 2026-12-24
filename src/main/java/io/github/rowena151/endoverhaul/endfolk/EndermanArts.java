package io.github.rowena151.endoverhaul.endfolk;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.domain.EndermanCalm;
import io.github.rowena151.endoverhaul.endfolk.Gestures.Gesture;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What vanilla's Endermen do more in the End (Rowen 2026-12-23): they throw the ground at a foe they can't reach
 * ({@link HurlGoal}), take lowered eyes for a bow and give it back, swap the block they carry for the one you hold out,
 * and bend low under a dragon. The Peeled, the Aberrant, other mods' Endermen and those of a Trial are left as they are.
 */
public final class EndermanArts {
    private EndermanArts() {}

    /** Blocks an Enderman tears out of the ground to throw, or takes from a hand. */
    public static final TagKey<Block> TEARS = TagKey.create(Registries.BLOCK, EndOverhaul.id("enderman_tears"));
    /** What one that carries nothing has for you. */
    public static final ResourceKey<LootTable> OFFERING = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("gameplay/enderman_offering"));
    private static final String GIFT = "endoverhaul.offering_at";
    /** Ticks its bow lasts. */
    public static final int BOW_TICKS = 44;
    /** Ticks after its eyes left yours in which looking down still counts as a bow. */
    private static final int BOW_WITHIN = 40;

    /** Whom each Enderman has made its peace with, and until when. Server thread. */
    private static final Map<EnderMan, Map<UUID, Long>> PEACE = new WeakHashMap<>();
    /** Until when each stands bowed or giving, and to whom. */
    private static final Map<EnderMan, Courtesy> COURTESY = new WeakHashMap<>();
    /** The Enderman that last looked back at each player. */
    private static final Map<UUID, Notice> NOTICED = new HashMap<>();

    private record Courtesy(LivingEntity to, long until) {}

    private record Notice(UUID enderman, long at, int down) {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (!(e.getLevel() instanceof ServerLevel) || !(e.getEntity() instanceof EnderMan man) || !ours(man)
                    || man.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof HurlGoal)) return;
            HurlGoal.dropRubble(man);
            man.goalSelector.addGoal(0, new HurlGoal(man));
            man.goalSelector.addGoal(1, new CourtesyGoal(man));
            man.goalSelector.addGoal(1, new CowerGoal(man));
            EndermanCompany.join(man);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.level().dimension() == Level.END) eyes(p, p.level().getGameTime());
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> {
            if (!(e.getTarget() instanceof EnderMan man) || !offer(man, e.getEntity(), e.getItemStack())) return;
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            if (e.getEntity() instanceof EnderMan man && man.level() instanceof ServerLevel) HurlGoal.dropRubble(man);
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> { // a blow ends the peace
            if (e.getEntity() instanceof EnderMan man && e.getSource().getEntity() instanceof ServerPlayer p && PEACE.containsKey(man)) PEACE.get(man).remove(p.getUUID());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            NOTICED.remove(e.getEntity().getUUID());
            COURTESY.values().removeIf(c -> c.to() == e.getEntity());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            NOTICED.clear();
            PEACE.clear();
            COURTESY.clear();
        });
    }

    /** Vanilla's own Enderman, in the End, and not one of a Trial's. */
    public static boolean ours(EnderMan man) {
        return man.getType() == EntityType.ENDERMAN && EndFolk.inEnd(man) && !EndFolk.ofATrial(man);
    }

    // ---- peace ----

    /** Whether this Enderman takes no offence at this player's eyes for now. */
    public static boolean atPeace(EnderMan man, Player p) {
        Map<UUID, Long> with = PEACE.get(man);
        return with != null && with.getOrDefault(p.getUUID(), 0L) > man.level().getGameTime();
    }

    private static void peace(EnderMan man, Player p) {
        PEACE.computeIfAbsent(man, m -> new HashMap<>()).put(p.getUUID(), man.level().getGameTime() + EndFolkConfig.peaceTicks());
    }

    /**
     * One tick of a player's eyes: once an Enderman has stopped to look back at them, eyes that drop to the ground and stay
     * there are a bow. Runs beside {@link EndermanCalm}, which measures the stare. Public for tests.
     */
    public static void eyes(ServerPlayer p, long now) {
        if (EndFolkConfig.bowTicks() <= 0) return;
        EndermanCalm.Stare s = EndermanCalm.stareOf(p);
        if (s != null && s.last() >= now - 1 && s.last() - s.since() + 1 >= EndOverhaulConfig.stareNoticeTicks()) {
            NOTICED.put(p.getUUID(), new Notice(s.enderman(), now, 0));
            return;
        }
        Notice n = NOTICED.get(p.getUUID());
        if (n == null) return;
        if (p.getXRot() < EndFolkConfig.bowPitch()) {
            if (now - n.at() > BOW_WITHIN) NOTICED.remove(p.getUUID());
            else if (n.down() > 0) NOTICED.put(p.getUUID(), new Notice(n.enderman(), n.at(), 0));
            return;
        }
        if (n.down() + 1 < EndFolkConfig.bowTicks()) {
            NOTICED.put(p.getUUID(), new Notice(n.enderman(), n.at(), n.down() + 1));
            return;
        }
        NOTICED.remove(p.getUUID());
        if (p.serverLevel().getEntity(n.enderman()) instanceof EnderMan man && man.isAlive() && ours(man) && calmWith(man, p)) bow(man, p);
    }

    private static boolean calmWith(EnderMan man, Player p) {
        return man.getTarget() == null && !man.isAngryAt(p);
    }

    /** It bows to {@code p}, whose stare doesn't offend it for a while. */
    public static void bow(EnderMan man, Player p) {
        peace(man, p);
        COURTESY.put(man, new Courtesy(p, man.level().getGameTime() + BOW_TICKS));
        Gestures.play(man, Gesture.BOW, BOW_TICKS);
        man.playSound(SoundEvents.ENDERMAN_AMBIENT, 1.0F, 0.7F);
    }

    /** Whether it stands bowed or giving to a player. */
    public static boolean courteous(EnderMan man) {
        return COURTESY.containsKey(man);
    }

    // ---- a block for a block ----

    /** {@code p} holds {@code stack} out to it. True if it takes it (on the client: if it would, as far as can be seen). */
    public static boolean offer(EnderMan man, Player p, ItemStack stack) {
        if (!EndFolkConfig.swaps() || Charging.busy(man) || !ours(man) || !man.isAlive() || man.isCreepy() || p.isSpectator() || !(stack.getItem() instanceof BlockItem item)) return false;
        BlockState given = item.getBlock().defaultBlockState();
        if (!given.is(TEARS)) return false;
        BlockState had = man.getCarriedBlock();
        if (had != null && had.is(given.getBlock())) return false; // nothing to swap
        if (!(man.level() instanceof ServerLevel level)) return true;
        if (!calmWith(man, p)) return false;
        stack.consume(1, p);
        man.setCarriedBlock(given);
        peace(man, p);
        COURTESY.put(man, new Courtesy(p, level.getGameTime() + 26));
        Gestures.play(man, Gesture.GIVE, 26);
        level.playSound(null, man.getX(), man.getEyeY(), man.getZ(), given.getSoundType(level, man.blockPosition(), man).getHitSound(), SoundSource.HOSTILE, 0.8F, 0.8F);
        if (had != null) hand(man, p, new ItemStack(had.getBlock()));
        else {
            long now = level.getGameTime();
            var data = man.getPersistentData();
            if (data.contains(GIFT) && now - data.getLong(GIFT) < EndFolkConfig.offeringTicks()) return true;
            data.putLong(GIFT, now);
            var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, man.position()).withParameter(LootContextParams.THIS_ENTITY, man).create(LootContextParamSets.GIFT);
            level.getServer().reloadableRegistries().getLootTable(OFFERING).getRandomItems(params, i -> hand(man, p, i));
        }
        return true;
    }

    /** Out of its hands, to {@code p}'s feet. */
    private static void hand(EnderMan man, Player p, ItemStack what) {
        if (what.isEmpty()) return;
        Vec3 from = man.position().add(0, 1.4, 0), to = p.position().add(0, 0.5, 0).subtract(from);
        ItemEntity i = new ItemEntity(man.level(), from.x, from.y, from.z, what, to.x * 0.1, 0.12, to.z * 0.1);
        i.setDefaultPickUpDelay();
        man.level().addFreshEntity(i);
    }

    // ---- goals ----

    /** Bowed, or with a block in its hands for you, it stands and faces you. */
    private static final class CourtesyGoal extends Goal {
        private final EnderMan man;

        CourtesyGoal(EnderMan man) {
            this.man = man;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Nullable
        private LivingEntity to() {
            Courtesy c = COURTESY.get(man);
            return c == null || man.getTarget() != null || man.level().getGameTime() >= c.until() || !c.to().isAlive() ? null : c.to();
        }

        @Override
        public boolean canUse() {
            return to() != null;
        }

        @Override
        public void start() {
            man.getNavigation().stop();
        }

        @Override
        public void stop() {
            COURTESY.remove(man);
            if (man.getTarget() != null) Gestures.play(man, Gesture.NONE, 0);
        }

        @Override
        public void tick() {
            LivingEntity to = to();
            if (to != null) man.getLookControl().setLookAt(to, 30, 30);
        }
    }

    /** It bends to the ground and shivers until the dragon over it has gone. */
    private static final class CowerGoal extends Goal {
        private static final int STEP = 20, MOST = 240;
        private final EnderMan man;
        @Nullable private Entity dread;
        private int ticks, readyAt;

        CowerGoal(EnderMan man) {
            this.man = man;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!EndFolkConfig.cowers() || man.getTarget() != null || !man.onGround() || man.tickCount < readyAt || (man.tickCount + man.getId()) % 10 != 0) return false;
            dread = Minds.terrorOver(man);
            return dread != null;
        }

        @Override
        public boolean canContinueToUse() {
            return man.getTarget() == null && man.hurtTime == 0 && ticks < MOST && dread != null && Minds.over(man, dread, io.github.rowena151.endoverhaul.config.MobLifeConfig.dreadRange() + 8);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            man.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (ticks++ % STEP == 0) Gestures.play(man, Gesture.COWER, STEP + 12);
        }

        @Override
        public void stop() {
            readyAt = man.tickCount + (ticks >= MOST ? 1200 : 100);
            dread = null;
            if (man.getTarget() != null || man.hurtTime > 0) Gestures.play(man, Gesture.NONE, 0);
        }
    }
}
