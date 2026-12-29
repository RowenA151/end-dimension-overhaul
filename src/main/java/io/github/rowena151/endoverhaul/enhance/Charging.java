package io.github.rowena151.endoverhaul.enhance;

import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.crawler.ChainboundCrawler;
import io.github.rowena151.endoverhaul.dragon.Roost;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import io.github.rowena151.endoverhaul.registry.ModPinstone;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.variant.HushedScutter;
import io.github.rowena151.endoverhaul.variant.StormShardmole;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import software.bernie.geckolib.animatable.GeoEntity;

/**
 * Seven creatures that charge a material (Rowen, 2026-12-23: "make sure these creatures can actually briefly interact").
 * Hand it over; for a few seconds the creature does with it what it does best, in plain sight, and throws it back charged:
 * <ul>
 * <li>a freed Stilled turns a Dragon Scale over in its hands,</li>
 * <li>a Moonfish takes a Drift Crystal into its bubble, and those near swim round it,</li>
 * <li>a Storm Shardmole calls the lightning down on an Upfall Shard,</li>
 * <li>a Chainbound Crawler bites into a Chain held out to it, and not into you,</li>
 * <li>an Enderman takes a Pinstone and can't teleport away with it, try as it may,</li>
 * <li>a Knucklebone tries a Shulker Shell on for a house, and knocks on it from inside,</li>
 * <li>a Hushed Scutter rolls in Moth Dust.</li>
 * </ul>
 * One that dies halfway drops what it was given, and none despawns with it.
 */
public final class Charging {
    private Charging() {}

    /** On a Chainbound Crawler: until when it wants no other chain. */
    private static final String REST = "endoverhaul:charge_rest";

    static void register() {
        NeoForge.EVENT_BUS.addListener(Charging::joins);
        NeoForge.EVENT_BUS.addListener(Charging::given);
        NeoForge.EVENT_BUS.addListener(Charging::bitten);
        NeoForge.EVENT_BUS.addListener(Charging::works);
        NeoForge.EVENT_BUS.addListener(Charging::dies);
        NeoForge.EVENT_BUS.addListener((MobDespawnEvent e) -> {
            if (busy(e.getEntity())) e.setResult(MobDespawnEvent.Result.DENY); // it has somebody's material
        });
    }

    /** What {@code e} is at work on; {@link Charge#NONE} for nothing. Known to clients. */
    public static Charge of(Entity e) {
        return e.getExistingData(ModEnhance.CHARGE).orElse(Charge.NONE);
    }

    public static boolean busy(Entity e) {
        return !of(e).of().isEmpty();
    }

    /** Which material {@code e} charges, as it is now; null for none. */
    @Nullable
    public static Enhancement charges(Entity e) {
        if (!(e instanceof Mob m) || !m.isAlive() || m.isBaby()) return null;
        if (m instanceof Stilled s) return s.isFree() && !s.isCarrying() ? Enhancement.ANCHORED : null;
        if (m instanceof Skyfish f) return f.species() == Skyfish.Species.MOONFISH ? Enhancement.DRIFT : null;
        if (m instanceof StormShardmole s) return s.burrowed() || s.hanging() ? null : Enhancement.UPFALL;
        if (m instanceof ChainboundCrawler) return Enhancement.CHAINED;
        if (m.getType() == EntityType.ENDERMAN) return ((EnderMan) m).getCarriedBlock() == null ? Enhancement.PINNED : null;
        if (m instanceof Knucklebone k) return k.moving() || k.company().trading() ? null : Enhancement.REBOUND;
        return m instanceof HushedScutter ? Enhancement.HUSHED : null;
    }

    /** Whether {@code m} would charge {@code s} as it is. It comes to a hand that holds it out, and doesn't shy from it. */
    public static boolean wants(Mob m, ItemStack s) {
        return !s.isEmpty() && !Charged.is(s) && !busy(m) && charges(m) != null && Enhancement.of(s) == charges(m);
    }

    /** Whether {@code m} has no fear of {@code p} now: they hold out what it wants, or it has its hands full. */
    public static boolean trusts(Mob m, LivingEntity p) {
        return busy(m) || p.isHolding(s -> wants(m, s));
    }

    private static void joins(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide) return;
        if (e.getEntity() instanceof PathfinderMob m && (m instanceof Stilled || m instanceof StormShardmole || m instanceof Knucklebone || m instanceof HushedScutter))
            m.goalSelector.addGoal(2, new TemptGoal(m, 1.1, s -> wants(m, s), false));
    }

    private static int ticks(Enhancement e) {
        return (switch (e) {
            case ANCHORED -> EnhanceConfig.STILLED;
            case DRIFT -> EnhanceConfig.MOONFISH;
            case UPFALL -> EnhanceConfig.SHARDMOLE;
            case CHAINED -> EnhanceConfig.CHAINBOUND;
            case PINNED -> EnhanceConfig.ENDERMAN;
            case REBOUND -> EnhanceConfig.KNUCKLEBONE;
            case HUSHED -> EnhanceConfig.SCUTTER;
        }).i();
    }

    // ---- handing it over

    private static void given(PlayerInteractEvent.EntityInteract e) {
        ItemStack held = e.getItemStack();
        Enhancement what = held.isEmpty() || Charged.is(held) ? null : Enhancement.of(held);
        if (what == null || what == Enhancement.CHAINED || charges(e.getTarget()) != what) return; // a chain has to be bitten
        Mob m = (Mob) e.getTarget();
        if (busy(m) || m.getTarget() == e.getEntity()) return;
        if (e.getLevel() instanceof ServerLevel) {
            begin(m, held.copyWithCount(1), e.getEntity());
            held.consume(1, e.getEntity());
            if (e.getHand() == InteractionHand.MAIN_HAND) e.getEntity().swing(e.getHand(), true);
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
    }

    /** A Chainbound Crawler that goes for somebody with a chain in hand gets the chain. */
    private static void bitten(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof ChainboundCrawler c) || !(c.level() instanceof ServerLevel level) || busy(c)) return;
        LivingEntity who = e.getEntity();
        ItemStack chain = holds(who.getMainHandItem()) ? who.getMainHandItem() : who.getOffhandItem();
        if (!holds(chain) || level.getGameTime() < c.getPersistentData().getLong(REST)) return;
        e.setCanceled(true);
        begin(c, chain.copyWithCount(1), who);
        chain.consume(1, who);
    }

    private static boolean holds(ItemStack s) {
        return !Charged.is(s) && Enhancement.of(s) == Enhancement.CHAINED;
    }

    /** {@code m} sets to work on {@code material}. Public for tests and films. */
    public static void begin(Mob m, ItemStack material, @Nullable LivingEntity giver) {
        Enhancement what = Enhancement.of(material);
        if (what == null || !(m.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        m.setData(ModEnhance.CHARGE, new Charge(material, Optional.ofNullable(giver).map(Entity::getUUID), now, now + ticks(what)));
        m.getNavigation().stop();
        m.setTarget(null);
        if (m instanceof EnderMan man) man.setCarriedBlock(ModPinstone.PINSTONE.get().defaultBlockState());
        if (m instanceof StormShardmole s) s.setBurrowed(false);
        if (m instanceof Knucklebone k) k.hide(ticks(what));
        if (m instanceof HushedScutter s) s.curl(ticks(what) - 30);
        if (m instanceof ChainboundCrawler) act(m, "bite", ModSounds.CHAINBOUND_BITE.get());
        else if (m instanceof Stilled) act(m, "free_hands", ModSounds.STILLED_LIFT.get());
        else if (m instanceof Skyfish) mood(m, "greet", ModSounds.MOONFISH_CARRY.get());
        else if (m instanceof StormShardmole) mood(m, "perk", ModSounds.STORM_SHARDMOLE_AMBIENT.get());
        else sound(m, ModSounds.ENHANCE_TAKE.get(), 1);
    }

    private static void act(Mob m, String clip, @Nullable SoundEvent sound) {
        if (m instanceof GeoEntity g) g.triggerAnim(Anims.ACTION, clip);
        if (sound != null) sound(m, sound, 1);
    }

    private static void mood(Mob m, String clip, @Nullable SoundEvent sound) {
        if (m instanceof GeoEntity g) g.triggerAnim(Anims.MOOD, clip);
        if (sound != null) sound(m, sound, 1);
    }

    private static void sound(Mob m, SoundEvent s, float pitch) {
        m.level().playSound(null, m.getX(), m.getY(), m.getZ(), s, m.getSoundSource(), 1.0F, pitch);
    }

    // ---- at it

    private static void works(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof Mob m) || !m.hasData(ModEnhance.CHARGE) || !(m.level() instanceof ServerLevel level) || !m.isAlive()) return;
        Charge c = of(m);
        Enhancement what = Enhancement.of(c.of());
        if (what == null) {
            m.removeData(ModEnhance.CHARGE);
            return;
        }
        int at = (int) (level.getGameTime() - c.from()), all = (int) (c.until() - c.from());
        m.setTarget(null);
        m.getNavigation().stop();
        Vec3 v = m.getDeltaMovement();
        m.setDeltaMovement(v.x * 0.2, m.isNoGravity() ? v.y * 0.2 : v.y, v.z * 0.2);
        Player giver = c.giver().map(level::getPlayerByUUID).orElse(null);
        if (giver != null && giver.distanceTo(m) < 16 && !(m instanceof Skyfish)) {
            m.getLookControl().setLookAt(giver, 20, 20);
            Vec3 to = giver.position().subtract(m.position());
            m.setYRot(Mth.approachDegrees(m.getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90, 12)); // it shows what it does
            m.yBodyRot = m.getYRot();
        }
        switch (what) {
            case ANCHORED -> stilled(level, m, at);
            case DRIFT -> moonfish(level, m, at);
            case UPFALL -> shardmole(level, (StormShardmole) m, at, all);
            case CHAINED -> chainbound(level, m, c, at);
            case PINNED -> enderman(level, (EnderMan) m, at, all);
            case REBOUND -> knucklebone(level, m, at);
            case HUSHED -> scutter(level, m, c, at, all);
        }
        if (at >= all) done(level, m, c, giver);
    }

    /** Where it has the thing: in its hands, before its mouth. Clients draw it there ({@code client/ChargeRenderer}). */
    public static Vec3 at(Mob m, float partial) {
        double yaw = Math.toRadians(Mth.rotLerp(partial, m.yBodyRotO, m.yBodyRot)), out, up;
        if (m instanceof Stilled) {
            out = 0.55;
            up = 1.5;
        } else if (m instanceof Skyfish) {
            out = 0;
            up = m.getBbHeight() * 0.5;
        } else if (m instanceof ChainboundCrawler) {
            out = 0.95;
            up = 0.4;
        } else if (m instanceof Knucklebone) {
            out = -0.1;
            up = 0.42;
        } else {
            out = m.getBbWidth() * 0.5 + 0.2;
            up = 0.25;
        }
        return m.getPosition(partial).add(-Math.sin(yaw) * out * m.getScale(), up * m.getScale(), Math.cos(yaw) * out * m.getScale());
    }

    private static void motes(ServerLevel level, Mob m, int n, double spread, double speed) {
        Vec3 p = at(m, 1);
        level.sendParticles(ModWeather.VOID_SPARK.get(), p.x, p.y, p.z, n, spread, spread, spread, speed);
    }

    private static void stilled(ServerLevel level, Mob m, int at) {
        if (at % 6 == 0) motes(level, m, 1 + at / 40, 0.12, 0.01);
        if (at % 40 == 20) sound(m, ModSounds.ENHANCE_WORK.get(), 0.7F + at / 400F);
    }

    /** Those near come and swim round the one that has it. */
    private static void moonfish(ServerLevel level, Mob m, int at) {
        m.setYRot(m.getYRot() + 6);
        if (at % 5 == 0) motes(level, m, 1, 0.25, 0.01);
        if (at % 50 == 25) mood(m, "play", ModSounds.MOONFISH_CARRY.get());
        var near = level.getEntitiesOfClass(Skyfish.class, m.getBoundingBox().inflate(14), f -> f != m && f.species() == Skyfish.Species.MOONFISH && f.isAlive() && !busy(f) && !f.isPassenger());
        for (int i = 0; i < near.size(); i++) {
            Skyfish f = near.get(i);
            double turn = at * 0.09 + i * Math.PI * 2 / near.size();
            Vec3 to = m.position().add(Math.cos(turn) * 2.2, Math.sin(at * 0.05 + i) * 0.5, Math.sin(turn) * 2.2).subtract(f.position());
            Vec3 v = to.scale(0.18);
            f.setDeltaMovement(v.length() > 0.45 ? v.normalize().scale(0.45) : v);
        }
    }

    private static void shardmole(ServerLevel level, StormShardmole m, int at, int all) {
        if (at < all / 2) {
            if (at % 4 == 0) {
                Vec3 p = at(m, 1);
                level.sendParticles(ModWeather.STORM_SPARK.get(), p.x, p.y + 0.3, p.z, 1 + at / 12, 0.15, 0.2, 0.15, 0.05 + at * 0.002);
            }
        } else if (at == all / 2) {
            Roost.strike(level, m.blockPosition(), ModWeather.DRAGON_LIGHTNING.get());
            m.struck(level);
        } else if (at == all / 2 + 12) act(m, "idle_shake", null);
    }

    private static void chainbound(ServerLevel level, Mob m, Charge c, int at) {
        if (at == 0 || at % 18 != 0) return;
        act(m, "attack", ModSounds.CHAIN_RATTLE.get());
        Vec3 p = at(m, 1);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, c.of()), p.x, p.y, p.z, 5, 0.1, 0.05, 0.1, 0.08);
        motes(level, m, 4, 0.15, 0.04);
    }

    /** Three times it gathers itself to be gone, and three times it is still there. */
    private static void enderman(ServerLevel level, EnderMan m, int at, int all) {
        int each = Math.max(1, all / 3), in = at % each;
        if (at >= each * 3) return;
        if (in > each / 3) {
            double shake = 0.02 + 0.05 * in / each;
            m.setPos(m.getX() + (in % 2 == 0 ? shake : -shake), m.getY(), m.getZ());
            level.sendParticles(ModWeather.PINNED_SPARK.get(), m.getX(), m.getY(0.5), m.getZ(), 2, 0.35, 0.8, 0.35, 0.02);
        }
        if (in == each - 1) {
            sound(m, ModSounds.ENHANCE_PINNED.get(), 0.9F + 0.1F * (at / each));
            level.sendParticles(ModWeather.VOID_SPARK.get(), m.getX(), m.getY(0.5), m.getZ(), 26, 0.4, 0.9, 0.4, 0.06);
        }
    }

    private static void knucklebone(ServerLevel level, Mob m, int at) {
        int knock = at % 34;
        if (at < 24 || knock != 0 && knock != 5 && knock != 10) return;
        sound(m, ModSounds.ENHANCE_KNOCK.get(), 0.9F + knock * 0.02F);
        Vec3 p = at(m, 1);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(net.minecraft.world.item.Items.SHULKER_SHELL)), p.x, p.y + 0.3, p.z, 3, 0.2, 0.1, 0.2, 0.05);
    }

    private static void scutter(ServerLevel level, Mob m, Charge c, int at, int all) {
        if (at < all - 30) {
            double turn = at * 0.5;
            if (at % 2 == 0) level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, c.of()), m.getX() + Math.cos(turn) * 0.3, m.getY() + 0.12, m.getZ() + Math.sin(turn) * 0.3, 1, 0.05, 0.02, 0.05, 0.02);
            if (at % 12 == 0) {
                level.sendParticles(ModWeather.WIND_DUST.get(), m.getX(), m.getY() + 0.1, m.getZ(), 5, 0.3, 0.05, 0.3, 0.01);
                sound(m, ModSounds.HUSHED_SCUTTER_DIG.get(), 0.9F);
            }
        } else if (at == all - 18) {
            mood(m, "play", null);
            level.sendParticles(ModWeather.WIND_DUST.get(), m.getX(), m.getY() + 0.3, m.getZ(), 20, 0.3, 0.2, 0.3, 0.05);
        }
    }

    // ---- and done

    private static void done(ServerLevel level, Mob m, Charge c, @Nullable Player giver) {
        motes(level, m, 18, 0.15, 0.08);
        sound(m, ModSounds.ENHANCE_CHARGED.get(), 1);
        if (m instanceof ChainboundCrawler) m.getPersistentData().putLong(REST, level.getGameTime() + EnhanceConfig.CHAINBOUND_REST.i());
        letGo(level, m, Charged.charge(c.of()), giver);
    }

    private static void letGo(ServerLevel level, Mob m, ItemStack what, @Nullable Player to) {
        if (m instanceof EnderMan man) man.setCarriedBlock(null);
        m.removeData(ModEnhance.CHARGE);
        Vec3 from = m instanceof EnderMan ? m.position().add(0, 1.2, 0)
                : m instanceof Knucklebone ? m.position().add(0, m.getBbHeight(), 0) // shut in it is solid: a thing inside would be pushed out on any side
                : at(m, 1);
        ItemEntity item = new ItemEntity(level, from.x, from.y, from.z, what);
        Vec3 way = to == null || to.distanceTo(m) > 12 ? new Vec3(0, 0.25, 0) : to.position().add(0, 0.5, 0).subtract(from).scale(0.09).add(0, 0.22, 0);
        item.setDeltaMovement(way);
        item.setPickUpDelay(10);
        item.setExtendedLifetime();
        level.addFreshEntity(item);
    }

    private static void dies(LivingDeathEvent e) {
        if (e.getEntity() instanceof Mob m && m.hasData(ModEnhance.CHARGE) && m.level() instanceof ServerLevel level && busy(m)) letGo(level, m, of(m).of(), null);
    }
}
