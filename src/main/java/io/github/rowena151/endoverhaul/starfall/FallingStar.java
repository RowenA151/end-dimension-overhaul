package io.github.rowena151.endoverhaul.starfall;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.alive.Minds;
import io.github.rowena151.endoverhaul.config.MobLifeConfig;
import io.github.rowena151.endoverhaul.config.StarfallConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.ground.Scorching;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.wick.WickGlowBlock;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A star of a {@link Starfall}: it falls in a straight line until something stops it, lies there and burns for a while,
 * and goes out. Whoever comes to it first has what it holds, better the farther down it lies and twice over if it is
 * caught before it lands. It harms nothing. Never saved.
 */
public class FallingStar extends Entity {
    /** The game time it landed at; -1 while it falls. */
    private static final EntityDataAccessor<Long> LANDED = SynchedEntityData.defineId(FallingStar.class, EntityDataSerializers.LONG);
    /** Ticks before its end that a fallen star begins to dim. */
    public static final int DIM = 200;

    /** The stars the client has, for the drawing of their trails (client/StarfallView). */
    public static final Set<FallingStar> SEEN = ConcurrentHashMap.newKeySet();

    /** Ticks its falling song lasts. */
    private static final int SONG = 68;

    /** The tick of its life at which it last began to sing. */
    private int sang = -SONG;
    /** Where it set out from, as far as this side knows. */
    @Nullable private Vec3 from;
    /** The way it fell. */
    private Vec3 way = new Vec3(0, -1, 0);
    @Nullable private BlockPos glow;

    public FallingStar(EntityType<? extends FallingStar> type, Level level) {
        super(type, level);
        noCulling = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(LANDED, -1L);
    }

    public boolean landed() {
        return entityData.get(LANDED) >= 0;
    }

    /** Ticks since it landed. */
    public int lain() {
        return landed() ? (int) (level().getGameTime() - entityData.get(LANDED)) : 0;
    }

    /** Where it was first seen falling. */
    public Vec3 from() {
        return from == null ? position() : from;
    }

    /** The unit direction it fell in. */
    public Vec3 way() {
        return way;
    }

    /** How brightly it burns, 1 to 0. */
    public float burning(float partial) {
        return landed() ? Math.clamp((StarfallConfig.burnTicks() - lain() - partial) / Math.min(DIM, StarfallConfig.burnTicks()), 0F, 1F) : 1;
    }

    /** Where a star's loot at height {@code y} comes from. */
    public static ResourceKey<LootTable> loot(double y) {
        return ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("gameplay/fallen_star_" + Starfall.Layer.at(y).name().toLowerCase(Locale.ROOT)));
    }

    /** Where {@link WickGlowBlock} finds the light this star lies in. */
    @Nullable
    public BlockPos glowAt() {
        return glow;
    }

    @Override
    public void tick() {
        super.tick();
        if (landed()) lie();
        else fall();
    }

    private void fall() {
        if (from == null) from = position();
        Vec3 d = getDeltaMovement();
        if (d.lengthSqr() < 1.0E-6) {
            if (!level().isClientSide) discard();
            return;
        }
        way = d.normalize();
        Vec3 at = position(), to = at.add(d);
        HitResult hit = level().clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        boolean stopped = hit.getType() != HitResult.Type.MISS;
        if (stopped) to = hit.getLocation();
        if (level() instanceof ServerLevel server) {
            Player by = reached(server, new AABB(at, to), at, to);
            if (by != null) {
                setPos(to);
                give(server, (ServerPlayer) by, true);
                return;
            }
        }
        setPos(to);
        if (level() instanceof ServerLevel server) {
            if (stopped) land(server);
            else if (getY() < server.getMinBuildHeight()) discard();
            else sing(server);
        } else if (stopped) setDeltaMovement(way.scale(1.0E-2)); // it waits there for the server's word
    }

    /** Sings as it comes within a song's fall of a player, so that the song ends about when it passes them; again for one farther down. */
    private void sing(ServerLevel server) {
        double reach = StarfallConfig.speed() * SONG;
        if (tickCount - sang < SONG) return;
        for (ServerPlayer p : server.players()) {
            double above = getY() - p.getY();
            if (above < 0 || above > reach || distanceToSqr(p) > 256 * StarfallConfig.songVolume() * StarfallConfig.songVolume()) continue;
            sang = tickCount;
            server.playSound(null, this, ModSounds.STARFALL_FALL.get(), SoundSource.WEATHER, StarfallConfig.songVolume(), 0.9F + random.nextFloat() * 0.2F);
            return;
        }
    }

    /** The player nearest its way who is within reach of it. */
    @Nullable
    private Player reached(ServerLevel server, AABB way, Vec3 a, Vec3 b) {
        double reach = StarfallConfig.reach();
        Player best = null;
        double near = Double.MAX_VALUE;
        for (ServerPlayer p : server.getEntitiesOfClass(ServerPlayer.class, way.inflate(reach + 2), p -> p.isAlive() && !p.isSpectator())) {
            AABB body = p.getBoundingBox().inflate(reach);
            if (!body.contains(a) && !body.contains(b) && body.clip(a, b).isEmpty()) continue;
            double d = p.getBoundingBox().getCenter().distanceToSqr(b);
            if (d < near) {
                near = d;
                best = p;
            }
        }
        return best;
    }

    private void land(ServerLevel server) {
        BlockPos in = BlockPos.containing(position().add(way.scale(0.05)));
        if (!server.getFluidState(in).isEmpty()) { // the sea has it
            server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 16, 0.5, 0.2, 0.5, 0.03);
            server.playSound(null, getX(), getY(), getZ(), ModSounds.STARFALL_DROWN.get(), SoundSource.WEATHER, 3.0F, 0.9F + random.nextFloat() * 0.2F);
            discard();
            return;
        }
        entityData.set(LANDED, server.getGameTime());
        setDeltaMovement(Vec3.ZERO);
        Stir.burst(server, position(), 0, 2.5, 0.8);
        Stir.blow(server, position(), 4, 0.8);
        server.playSound(null, getX(), getY(), getZ(), ModSounds.STARFALL_LAND.get(), SoundSource.WEATHER, 5.0F, 0.9F + random.nextFloat() * 0.2F);
        server.gameEvent(this, GameEvent.HIT_GROUND, position());
        if (MobLifeConfig.enabled() && StarfallConfig.heardRange() > 0) Minds.hear(server, position(), StarfallConfig.heardRange());
        if (net.neoforged.neoforge.event.EventHooks.canEntityGrief(server, this)) Scorching.scorch(server, position().subtract(0, 0.5, 0), StarfallConfig.scorch());
        shine(server);
    }

    /** Lays its light in the air it lies in. */
    private void shine(ServerLevel server) {
        if (StarfallConfig.light() <= 0) return;
        BlockPos at = BlockPos.containing(position().subtract(way.scale(0.3)));
        for (BlockPos p : new BlockPos[] {at, at.above()}) {
            if (!server.getBlockState(p).isAir()) continue;
            glow = p.immutable();
            server.setBlock(p, ModCityFolk.WICK_GLOW.get().defaultBlockState().setValue(WickGlowBlock.LEVEL, StarfallConfig.light()), Block.UPDATE_CLIENTS);
            return;
        }
    }

    private void lie() {
        int lain = lain();
        if (level() instanceof ServerLevel server) {
            Player by = reached(server, getBoundingBox(), position(), position().add(0, 0.25, 0));
            if (by != null) {
                give(server, (ServerPlayer) by, false);
                return;
            }
            if (lain % 50 == 25 && lain < StarfallConfig.burnTicks() - DIM)
                server.playSound(null, getX(), getY(), getZ(), ModSounds.STARFALL_BURN.get(), SoundSource.WEATHER, 2.5F, 0.9F + random.nextFloat() * 0.2F);
            if (lain >= StarfallConfig.burnTicks() || lain % 10 == 0 && !supported(server)) discard();
        } else if (random.nextInt(3) == 0 && burning(0) > 0.2F)
            level().addParticle(ParticleTypes.END_ROD, true, getX() + (random.nextDouble() - 0.5) * 0.5, getY() + 0.3, getZ() + (random.nextDouble() - 0.5) * 0.5, 0, 0.06 + random.nextDouble() * 0.12, 0);
    }

    /** Whether what it lies on is still there. */
    private boolean supported(ServerLevel server) {
        BlockState s = server.getBlockState(BlockPos.containing(position().add(way.scale(0.1))));
        return !s.isAir();
    }

    /** {@code p} has it: what it holds goes to them, not to the ground, which may be a long way down. */
    public void give(ServerLevel server, ServerPlayer p, boolean caught) {
        LootTable table = server.getServer().reloadableRegistries().getLootTable(loot(getY()));
        LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, position()).withParameter(LootContextParams.THIS_ENTITY, p)
                .withLuck(p.getLuck()).create(LootContextParamSets.GIFT);
        for (int i = 0; i < (caught ? StarfallConfig.caughtRolls() : 1); i++) table.getRandomItems(params).forEach(p.getInventory()::placeItemBackInInventory);
        p.giveExperiencePoints(StarfallConfig.xp());
        server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 24, 0.2, 0.2, 0.2, 0.12);
        server.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.STARFALL_TAKE.get(), SoundSource.PLAYERS, 1.0F, caught ? 1.2F : 1.0F);
        if (caught) ModAdvancements.moment(p, Moment.STAR_CAUGHT);
        discard();
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level().isClientSide) SEEN.add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (level().isClientSide) SEEN.remove(this);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (glow != null && level() instanceof ServerLevel server && server.isLoaded(glow) && server.getBlockState(glow).is(ModCityFolk.WICK_GLOW.get())) server.removeBlock(glow, false);
        glow = null;
        super.remove(reason);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
