package io.github.rowena151.endoverhaul.skylayer;

import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.elder.ElderWyrm;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModElderWyrms;
import io.github.rowena151.endoverhaul.registry.ModItems;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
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
 *       cluster dragon ({@code minecraft:end/kill_dragon}) is chained down when they glide or ride a thermal above
 *       {@code chainFloor}, the same chain Chain Posts use. Elder Wyrm riders and Lift Pads are not held.</li>
 *   <li><b>Breath Thermals</b>: 3 x 3 columns beside the Roost's crags that lift anyone in them from the storm deck to
 *       over the crag while the domain's dragon lives, and drag them down while it fights.</li>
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
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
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
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> STATES.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> STATES.clear());
        NeoForge.EVENT_BUS.addListener(SkyRuntime::onUseBlock);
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
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        double y = p.getY();
        Vec3 v = p.getDeltaMovement();
        long now = level.getGameTime();
        if (p.isSpectator() || p.getAbilities().flying) {
            s.lastY = y;
            s.catchUntil = 0;
            s.soft = false;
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
        if (p.getAbilities().instabuild) return;

        // Breath Thermals (and whether they may carry this player)
        boolean opened = skyOpen(p);
        if (SkyConfig.thermals() && y >= SkyConfig.thermalBottom() - 8 && y <= 440) thermals(p, level, opened, now);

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
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.6F);
        p.displayClientMessage(Component.translatable("message.endoverhaul.sky.veil_catch").withStyle(ChatFormatting.DARK_AQUA), true);
    }

    /** Whether the sky is open to {@code p}: they have slain a cluster dragon (or the sky chain is off). */
    public static boolean skyOpen(ServerPlayer p) {
        if (!SkyConfig.skyChain()) return true;
        var adv = p.server.getAdvancements().get(KILL_DRAGON);
        return adv == null || p.getAdvancements().getOrStartProgress(adv).isDone();
    }

    /** The dragon's chain pulls {@code p} back under the veil: elytra folded, drawn down, no fall damage. */
    static void chain(ServerPlayer p, State s, long now) {
        io.github.rowena151.endoverhaul.domain.Grounding.chainGround(p, null, io.github.rowena151.endoverhaul.config.ChainConfig.elytraFoldTicks());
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
        for (int i = 0; i < 24; i++) l.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() - i * 1.5, p.getZ(), 2, 0.05, 0.05, 0.05, 0.0);
        l.playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 1.5F, 0.6F);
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
        int stamp = d.getLastHurtByMobTimestamp();
        return d.getLastHurtByMob() != null || (stamp > 0 && d.tickCount - stamp < SkyConfig.thermalFightTicks());
    }

    private static void thermals(ServerPlayer p, ServerLevel level, boolean opened, long now) {
        SkyLayout.Roost r = roostNear(level, p.getX(), p.getZ());
        if (r == null || r.thermals().isEmpty()) return;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(r.x() / (double) e, r.z() / (double) e);
        if (!Domains.living(level, c.main())) return;
        boolean fight = fighting(level, c);
        for (int[] t : r.thermals()) {
            double dx = p.getX() - (t[0] + 0.5), dz = p.getZ() - (t[1] + 0.5);
            // the column shows to whoever is near it
            if (now % 10 == 0 && dx * dx + dz * dz < 48 * 48) {
                for (int k = 0; k < 4; k++) {
                    double py = p.getY() - 12 + level.random.nextDouble() * 24;
                    if (py < SkyConfig.thermalBottom() || py > t[2]) continue;
                    level.sendParticles(p, fight ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.END_ROD, true, t[0] + level.random.nextDouble() * 3 - 1,
                            py, t[1] + level.random.nextDouble() * 3 - 1, 1, 0, fight ? -0.2 : 0.2, 0, 0.05);
                }
            }
            if (!SkyLayout.inThermal(t, p.getX(), p.getZ()) || p.getY() < SkyConfig.thermalBottom() - 8 || p.getY() > t[2]) continue;
            Entity mover = p.getRootVehicle();
            Vec3 v = mover.getDeltaMovement();
            double want;
            if (fight) want = -SkyConfig.thermalDowndraft();
            else if (!opened && !p.isPassenger() && p.getY() > SkyConfig.chainFloor() - 2) {
                // (a rider is not held: an Elder Wyrm or a Drifter flight is earned, so the thermal carries them on up)
                // the chain holds them under the veil: the thermal only buoys them there
                want = 0;
                if (now % 40 == 0) p.displayClientMessage(Component.translatable("message.endoverhaul.sky.chained").withStyle(ChatFormatting.DARK_PURPLE), true);
            } else want = SkyConfig.thermalRise();
            double vy = v.y + Math.max(-0.12, Math.min(0.12, want - v.y));
            mover.setDeltaMovement(v.x, vy, v.z);
            mover.hurtMarked = true;
            mover.resetFallDistance();
            p.resetFallDistance();
            return;
        }
    }

    // ---- the Elder Perch's offering ----

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !SkyConfig.nestOffering()) return;
        ServerLevel level = p.serverLevel();
        if (level.dimension() != Level.END) return;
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
        int need = SkyConfig.nestScales();
        if (!p.getAbilities().instabuild && held.getCount() < need) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.sky.nest_more", need).withStyle(ChatFormatting.GRAY), true);
            return;
        }
        ElderWyrm w = offer(level, p, new BlockPos(n[0], n[1], n[2]));
        if (w == null) return;
        if (!p.getAbilities().instabuild) held.shrink(need);
    }

    /** The nest at {@code nest} takes {@code p}'s offering: an Elder Wyrm comes and is theirs for a while. Public for tests. */
    public static ElderWyrm offer(ServerLevel level, ServerPlayer p, BlockPos nest) {
        ElderWyrm w = level.getEntitiesOfClass(ElderWyrm.class, new net.minecraft.world.phys.AABB(nest).inflate(64),
                x -> x.isAlive() && !x.isTame()).stream().findFirst().orElse(null);
        if (w == null) {
            w = ModElderWyrms.ELDER_WYRM.get().create(level);
            if (w == null) return null;
            w.moveTo(nest.getX() + 0.5, nest.getY() + 2, nest.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            w.finalizeSpawn(level, level.getCurrentDifficultyAt(nest), MobSpawnType.EVENT, null);
            level.addFreshEntity(w);
        }
        w.tame(p);
        w.setOrderedToSit(false);
        w.setPersistenceRequired();
        w.getPersistentData().putLong(LENT_TAG, level.getGameTime() + SkyConfig.nestRideTicks());
        level.sendParticles(ParticleTypes.END_ROD, nest.getX() + 0.5, nest.getY() + 1.5, nest.getZ() + 0.5, 30, 1.2, 0.8, 1.2, 0.03);
        level.playSound(null, nest, SoundEvents.ENDER_DRAGON_AMBIENT, SoundSource.NEUTRAL, 1.2F, 1.4F);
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
