package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.home.HomeTie;
import io.github.rowena151.endoverhaul.home.SkyHomes;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The sky layer's runtime rules (docs/22), all on the server tick of players in the End:
 * <ul>
 *   <li><b>Veil catch</b>: a fall through the Starveil ({@code veilY}) faster than {@code veilCatchSpeed} is held to
 *       {@code veilCatchFall} and lands with no fall damage. No effect is given; it is the veil, not a biome.</li>
 *   <li><b>The sky chain</b> (the journey guideline: the dragon's death opens the sky): a player who has not yet slain a
 *       cluster dragon, or fought in its last fight ({@code minecraft:end/kill_dragon}), is chained down when they glide or ride a thermal above
 *       {@code chainFloor}, the same chain Chain Posts use. The Dragonwing Elytra, Elder Wyrm riders and Lift Pads are not
 *       held.</li>
 *   <li><b>Breath Thermals</b>: 3 x 3 columns beside the Roost's crags that lift anyone in them from the storm deck to
 *       over the crag while the domain's dragon lives: vanilla Levitation, then Slow Falling until they land. While it
 *       fights they lift nobody: whoever is in one comes down on Slow Falling. Gliders and mounts, which Levitation
 *       can't move, are pushed up or down instead.</li>
 *   <li><b>The Elder Perch's offering</b>: {@code nestScales} Dragon Scales used on the nest call an Elder Wyrm that
 *       carries the offerer for {@code nestRideTicks}, then goes its own way.</li>
 * </ul>
 */
public final class SkyRuntime {
    private SkyRuntime() {}

    private static final class State {
        double lastY = Double.NaN;
        long catchUntil;
        boolean soft;
        long chainedAt;
        /** In a thermal that lifts them (we gave Levitation); coming down from one; and until when our Slow Falling lasts (0: none given). */
        boolean lifted, falling;
        long slowUntil, gustAt;
        /** When the nest last took, or refused, what they held out. */
        long offeredAt = Long.MIN_VALUE / 2;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    /** When each cluster dragon was last seen hurt (game time). */
    private static final Map<UUID, Long> HURT = new HashMap<>();
    /** The persistent tag on a called Elder Wyrm: the game time its lending ends. */
    public static final String LENT_TAG = "endoverhaul_lent_until";
    private static final ResourceLocation KILL_DRAGON = ResourceLocation.withDefaultNamespace("end/kill_dragon");

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) tick(p);
        });
        NeoForge.EVENT_BUS.addListener((LivingFallEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            State s = STATES.get(p.getUUID());
            if (s != null && s.soft) {
                e.setCanceled(true);
                s.soft = false;
                s.catchUntil = 0;
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent e) -> {
            // The one thing a first dragon's death changes for good, and nothing on the screen shows it.
            if (e.getAdvancement().id().equals(KILL_DRAGON) && SkyConfig.skyChain() && e.getEntity() instanceof ServerPlayer p)
                p.sendSystemMessage(Component.translatable("message.endoverhaul.sky.opened").withStyle(ChatFormatting.LIGHT_PURPLE));
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> STATES.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            STATES.clear();
            HURT.clear();
        });
        NeoForge.EVENT_BUS.addListener(SkyRuntime::onUseBlock);
        NeoForge.EVENT_BUS.addListener(SkyRuntime::onUseItem);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel l && l.dimension() == Level.END && l.getGameTime() % 100 == 0) returnLent(l);
        });
    }

    private static void tick(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        if (level.dimension() != Level.END) {
            STATES.remove(p.getUUID());
            return;
        }
        State s = STATES.computeIfAbsent(p.getUUID(), k -> adopt(p));
        double y = p.getY();
        Vec3 v = p.getDeltaMovement();
        long now = level.getGameTime();
        if (p.isSpectator() || p.getAbilities().flying) {
            s.lastY = y;
            s.catchUntil = 0;
            s.soft = false;
            stopLift(p, s);
            landed(p, s, now);
            return;
        }
        // the veil catch
        if (SkyConfig.veilCatch()) {
            int veil = SkyConfig.veilY();
            if (!Double.isNaN(s.lastY) && s.lastY >= veil && y < veil && v.y < -SkyConfig.veilCatchSpeed() && !p.isFallFlying()) catchFall(p, s, now);
            if (s.catchUntil > now) {
                if (p.onGround() || p.isInWater() || p.isPassenger() || p.isFallFlying()) s.catchUntil = 0;
                else {
                    double max = SkyConfig.veilCatchFall();
                    if (p.getDeltaMovement().y < -max) {
                        p.setDeltaMovement(v.x, -max, v.z);
                        p.hurtMarked = true;
                    }
                    p.resetFallDistance();
                }
            } else if (s.soft && (p.onGround() || p.isInWater())) s.soft = false;
        }
        s.lastY = y;
        if (p.getAbilities().instabuild) {
            stopLift(p, s);
            landed(p, s, now);
            return;
        }

        // Breath Thermals (and whether they may carry this player)
        boolean opened = unchained(p);
        boolean lift = SkyConfig.thermals() && y >= SkyConfig.thermalBottom() - 8 && y <= 440 && thermals(p, s, level, opened, now);
        if (!lift) stopLift(p, s);
        landed(p, s, now);

        // the sky chain
        if (SkyConfig.skyChain() && !opened && y > SkyConfig.chainFloor() && p.isFallFlying() && now - s.chainedAt > 40) {
            s.chainedAt = now;
            chain(p, s, now);
        }
    }

    private static void catchFall(ServerPlayer p, State s, long now) {
        s.catchUntil = now + SkyConfig.veilCatchTicks();
        s.soft = true;
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 24, 0.8, 0.4, 0.8, 0.02);
        p.serverLevel().playSound(null, p.blockPosition(), ModSounds.SKY_CATCH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        p.displayClientMessage(Component.translatable("message.endoverhaul.sky.veil_catch").withStyle(ChatFormatting.DARK_AQUA), true);
    }

    /**
     * Whether the sky chain leaves {@code p} alone: the sky is open to them, or they wear the dragon's own wing, which its
     * chains don't hold. In a shared world only some have the kill, and a Dragonwing may be a friend's gift.
     */
    public static boolean unchained(ServerPlayer p) {
        return skyOpen(p) || io.github.rowena151.endoverhaul.dragonwing.DragonwingElytraItem.wornBy(p);
    }

    /** One server tick of the sky's rules for {@code p}, whose level must be the End, as if no chain had caught them lately. For tests. */
    public static void tickForTests(ServerPlayer p) {
        State s = new State();
        s.chainedAt = Long.MIN_VALUE / 2;
        STATES.put(p.getUUID(), s);
        tick(p);
    }

    /** Whether the sky is open to {@code p}: they have slain a cluster dragon or helped to (or the sky chain is off). */
    public static boolean skyOpen(ServerPlayer p) {
        if (!SkyConfig.skyChain()) return true;
        var adv = p.server.getAdvancements().get(KILL_DRAGON);
        return adv == null || p.getAdvancements().getOrStartProgress(adv).isDone();
    }

    /** The dragon's chain pulls {@code p} back under the veil: elytra folded, drawn down, no fall damage. */
    static void chain(ServerPlayer p, State s, long now) {
        io.github.rowena151.endoverhaul.domain.Grounding.chainGround(p, null, io.github.rowena151.endoverhaul.config.ChainConfig.elytraFoldTicks(),
                io.github.rowena151.endoverhaul.sound.DragonVoice.at(p.serverLevel(), p.getX(), p.getZ(), io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_GROWL.get()));
        if (p.isFallFlying()) {
            // over the void the post chain lets go (it would drop them in): the sky's chain only folds them down to the veil's catch
            p.stopFallFlying();
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x * 0.3, Math.min(v.y, -0.8), v.z * 0.3);
            p.hurtMarked = true;
        }
        s.soft = true;
        s.catchUntil = now + SkyConfig.veilCatchTicks();
        ServerLevel l = p.serverLevel();
        for (int i = 0; i < 24; i++) l.sendParticles(new io.github.rowena151.endoverhaul.dragon.MarkParticle(io.github.rowena151.endoverhaul.chain.ChainWard.GOLD, 0.8F), p.getX(), p.getY() - i * 1.5, p.getZ(), 2, 0.05, 0.05, 0.05, 0.0);
        l.playSound(null, p.blockPosition(), ModSounds.DOMAIN_GROUNDED.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        p.displayClientMessage(Component.translatable("message.endoverhaul.sky.chained").withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    // ---- Breath Thermals ----

    /** The Roost round End (x, z), or null. */
    static SkyLayout.Roost roostNear(ServerLevel level, double x, double z) {
        ClusterLattice l = EndLattice.get(level.getServer());
        if (!SkyLayout.nearRoost(l, SkyConfig.layout(), x, z, 8)) return null;
        int e = l.settings().endScale();
        return SkyLayout.roost(l, SkyConfig.layout(), l.nearestCluster(x / e, z / e));
    }

    /** Whether the cluster dragon whose Eyrie is at the Roost fights now (hurt lately): its thermals turn to downdrafts. */
    static boolean fighting(ServerLevel level, Cluster c) {
        ClusterDragon d = ClusterFights.find(level, c.cell());
        if (d == null || !d.isAlive()) return false;
        // Kept here, not read from the dragon's own hurt stamp: that one is saved, but counts ticks since it was loaded.
        long now = level.getGameTime();
        if (d.getLastHurtByMob() != null) HURT.put(d.getUUID(), now);
        Long at = HURT.get(d.getUUID());
        return at != null && now - at < Math.max(1, SkyConfig.thermalFightTicks());
    }

    /** Carries {@code p} if a thermal has them; returns whether one lifts them by Levitation this tick. */
    private static boolean thermals(ServerPlayer p, State s, ServerLevel level, boolean opened, long now) {
        SkyLayout.Roost r = roostNear(level, p.getX(), p.getZ());
        if (r == null || r.thermals().isEmpty()) return false;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(r.x() / (double) e, r.z() / (double) e);
        if (!Domains.living(level, c.main())) return false;
        boolean fight = fighting(level, c);
        for (int[] t : r.thermals()) {
            if (!SkyLayout.inThermal(t, p.getX(), p.getZ()) || p.getY() < SkyConfig.thermalBottom() - 8 || p.getY() > t[2]) continue;
            Entity mover = p.getRootVehicle();
            Vec3 v = mover.getDeltaMovement();
            boolean pushed = p.isPassenger() || p.isFallFlying() || p.hasEffect(io.github.rowena151.endoverhaul.registry.ModMaterials.FLOATING);
            double want;
            if (fight) {
                if (!pushed) return ride(p, s, false, now);
                want = -SkyConfig.thermalDowndraft();
            } else if (!opened && !p.isPassenger() && p.getY() > SkyConfig.chainFloor() - 2) {
                // (a rider is not held: an Elder Wyrm or a Drifter flight is earned, so the thermal carries them on up)
                // the chain holds them under the veil: the thermal only buoys them there
                want = 0;
                if (now % 40 == 0) p.displayClientMessage(Component.translatable("message.endoverhaul.sky.chained").withStyle(ChatFormatting.DARK_PURPLE), true);
                if (!pushed) return ride(p, s, false, now);
            } else {
                if (!pushed) return ride(p, s, true, now);
                want = SkyConfig.thermalRise();
            }
            double vy = v.y + Math.max(-0.12, Math.min(0.12, want - v.y));
            mover.setDeltaMovement(v.x, vy, v.z);
            mover.hurtMarked = true;
            mover.resetFallDistance();
            p.resetFallDistance();
            return false;
        }
        return false;
    }

    /** One tick in a thermal for someone on their own feet: Levitation if it lifts ({@code up}), and Slow Falling for when it lets go. */
    private static boolean ride(ServerPlayer p, State s, boolean up, long now) {
        p.resetFallDistance();
        soften(p, s, now);
        if (!up) return false;
        int amplifier = liftAmplifier();
        MobEffectInstance has = p.getEffect(MobEffects.LEVITATION);
        if (has == null || ourLift(has) && has.getDuration() <= LIFT_TICKS / 2)
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, LIFT_TICKS, amplifier, true, false, true));
        if (!s.lifted && now - s.gustAt > 100) {
            s.gustAt = now;
            p.serverLevel().sendParticles(ParticleTypes.SMALL_GUST, p.getX(), p.getY() + 0.3, p.getZ(), 4, 0.5, 0.1, 0.5, 0.0);
            p.serverLevel().playSound(null, p.blockPosition(), ModSounds.SKY_GUST.get(), SoundSource.AMBIENT, 1.0F, 1.0F);
        }
        s.lifted = true;
        return true;
    }

    /** How long one dose of a thermal's Levitation lasts: renewed while in the column, taken away on leaving it. */
    private static final int LIFT_TICKS = 20;

    /** The Levitation that climbs at {@code thermalRise}: each level settles at 0.0454 blocks a tick (0.05 less drag). */
    private static int liftAmplifier() {
        return Math.max(0, Math.min(126, (int) Math.round(SkyConfig.thermalRise() / 0.0454) - 1));
    }

    /** Whether a Levitation is a thermal's, not a shulker's or a potion's. */
    private static boolean ourLift(MobEffectInstance e) {
        return e.isAmbient() && !e.isVisible() && e.getAmplifier() == liftAmplifier() && e.getDuration() <= LIFT_TICKS;
    }

    private static void stopLift(ServerPlayer p, State s) {
        if (!s.lifted) return;
        s.lifted = false;
        MobEffectInstance has = p.getEffect(MobEffects.LEVITATION);
        if (has != null && ourLift(has)) p.removeEffect(MobEffects.LEVITATION);
    }

    /** Keeps {@code p} on Slow Falling, topped up once a second; one of their own is left alone until it is nearly spent. */
    private static void soften(ServerPlayer p, State s, long now) {
        int ticks = SkyConfig.thermalSoftTicks();
        if (ticks <= 0) return;
        s.falling = true;
        MobEffectInstance has = p.getEffect(MobEffects.SLOW_FALLING);
        if (has != null && (has.isInfiniteDuration() || has.getDuration() > (ourFall(s, has, now) ? ticks - 20 : Math.min(100, ticks - 20)))) return;
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0, true, false, true));
        s.slowUntil = now + ticks;
    }

    private static boolean ourFall(State s, MobEffectInstance e, long now) {
        return s.slowUntil > 0 && e.isAmbient() && !e.isVisible() && !e.isInfiniteDuration() && now + e.getDuration() <= s.slowUntil + 5;
    }

    /** A player's fresh state: back from a relog in mid-air, our Slow Falling (ambient, no particles) is still ours. */
    private static State adopt(ServerPlayer p) {
        State s = new State();
        MobEffectInstance has = p.getEffect(MobEffects.SLOW_FALLING);
        if (has != null && has.isAmbient() && !has.isVisible() && !has.isInfiniteDuration()) {
            s.falling = true;
            s.slowUntil = p.serverLevel().getGameTime() + has.getDuration();
        }
        return s;
    }

    /** Keeps the fall slow all the way down; once down (or gliding) what is left of our Slow Falling goes, so nobody walks off floating. */
    private static void landed(ServerPlayer p, State s, long now) {
        if (!s.falling || s.lifted) return;
        MobEffectInstance has = p.getEffect(MobEffects.SLOW_FALLING);
        if (has != null && !(p.onGround() || p.isInWater() || p.isPassenger() || p.isFallFlying() || p.getAbilities().flying)) {
            soften(p, s, now);
            return;
        }
        // (none left in the air: milk took it, and that is theirs to choose)
        if (has != null && ourFall(s, has, now)) p.removeEffect(MobEffects.SLOW_FALLING);
        s.falling = false;
        s.slowUntil = 0;
    }

    /** One tick of a thermal for {@code p} as the server tick would give it: in it or not, lifting or not. For tests. */
    public static void thermalForTests(ServerPlayer p, boolean in, boolean up) {
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        long now = p.serverLevel().getGameTime();
        if (!in || !ride(p, s, up, now)) stopLift(p, s);
        landed(p, s, now);
    }

    // ---- the Elder Perch's offering ----

    /** Whether the nest had their offering this very moment: their client doesn't know of it and tries the other hand too. That one stays out of it, and the client is told what it still holds. */
    private static boolean justOffered(ServerPlayer p, State s) {
        if (s == null || p.level().getGameTime() - s.offeredAt > 1) return false;
        p.containerMenu.sendAllDataToRemote();
        return true;
    }

    /** An offering doesn't throw the other hand's pearl, nor eat its food. */
    private static void onUseItem(PlayerInteractEvent.RightClickItem e) {
        if (e.getHand() != InteractionHand.OFF_HAND || !(e.getEntity() instanceof ServerPlayer p) || !justOffered(p, STATES.get(p.getUUID()))) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME);
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.isSpectator() || !SkyConfig.nestOffering()) return;
        ServerLevel level = p.serverLevel();
        if (level.dimension() != Level.END) return;
        State s = STATES.get(p.getUUID());
        if (e.getHand() == InteractionHand.OFF_HAND && justOffered(p, s)) {
            e.setCanceled(true);
            e.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME);
            return;
        }
        ItemStack held = p.getItemInHand(e.getHand());
        if (!held.is(ModItems.DRAGON_SCALE.get())) return;
        BlockPos pos = e.getPos();
        SkyLayout.Roost r = roostNear(level, pos.getX(), pos.getZ());
        if (r == null) return;
        int[] n = r.nest();
        double dx = pos.getX() + 0.5 - n[0], dz = pos.getZ() + 0.5 - n[2];
        int reach = SkyConfig.nestReach();
        if (dx * dx + dz * dz > reach * reach || Math.abs(pos.getY() - n[1]) > 3) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME);
        if (s != null) s.offeredAt = level.getGameTime();
        int need = SkyConfig.nestScales();
        if (!p.getAbilities().instabuild && held.getCount() < need) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.sky.nest_more", need).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        ElderWyrm w = offer(level, p, new BlockPos(n[0], n[1], n[2]));
        if (w == null) return;
        if (!p.getAbilities().instabuild) held.shrink(need);
    }

    /** The nest at {@code nest} takes {@code p}'s offering: the Elder Wyrm that lives there comes and is theirs for a while; null if none does. Public for tests. */
    public static ElderWyrm offer(ServerLevel level, ServerPlayer p, BlockPos nest) {
        ElderWyrm w = level.getEntitiesOfClass(ElderWyrm.class, new net.minecraft.world.phys.AABB(nest).inflate(64),
                x -> x.isAlive() && !x.isTame() && (!x.isVehicle() || x.hasPassenger(p))) // never from under another rider
                .stream().min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(nest.getCenter()))).orElse(null);
        if (w == null) w = SkyHomes.answer(level, net.minecraft.world.phys.Vec3.atBottomCenterOf(nest.above(2)));
        if (w == null) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.sky.nest_empty").withStyle(ChatFormatting.GRAY), true);
            return null;
        }
        w.tame(p);
        w.setOrderedToSit(false);
        HomeTie.lend(w, level.getGameTime() + SkyConfig.nestRideTicks());
        level.sendParticles(ParticleTypes.END_ROD, nest.getX() + 0.5, nest.getY() + 1.5, nest.getZ() + 0.5, 30, 1.2, 0.8, 1.2, 0.03);
        level.playSound(null, nest, ModSounds.ELDER_WYRM_TAME.get(), SoundSource.NEUTRAL, 1.2F, 1.0F);
        p.displayClientMessage(Component.translatable("message.endoverhaul.sky.nest_taken").withStyle(ChatFormatting.AQUA), true);
        return w;
    }

    /** Test hook for {@link #returnLent}. */
    public static void returnLentForTests(ServerLevel level) {
        returnLent(level);
    }

    /** Elder Wyrms whose lending is over go their own way (untamed); one with no rider is kept no longer. */
    static void returnLent(ServerLevel level) {
        long now = level.getGameTime();
        for (ElderWyrm w : level.getEntities(ModElderWyrms.ELDER_WYRM.get(), x -> x.getPersistentData().contains(LENT_TAG))) {
            if (w.getPersistentData().getLong(LENT_TAG) > now) continue;
            w.getPersistentData().remove(LENT_TAG);
            w.setTame(false, true);
            w.setOwnerUUID(null);
            w.setOrderedToSit(false);
        }
    }
}
