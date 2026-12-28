package io.github.rowena151.endoverhaul.boss;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.domain.Grounding;
import io.github.rowena151.endoverhaul.dragonwing.DragonwingElytraItem;
import io.github.rowena151.endoverhaul.skylayer.SkyRuntime;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.NotNull;

/**
 * The Wyrm Star, the last light of the True Wyrm: whoever is near it can fly, as in Creative. Whoever flies out of its
 * reach comes down softly.
 */
public class WyrmStarBlock extends BossBlock {
    public static final MapCodec<WyrmStarBlock> CODEC = simpleCodec(WyrmStarBlock::new);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 14, 13);
    /** Ticks between two rounds, and after which nobody has said anything and a player can't fly any more. */
    static final int EVERY = 10, LASTS = 25;
    private static final ResourceLocation FLIES = EndOverhaul.id("wyrm_star");
    /** Who can fly because of one, and since which tick nobody has said so. */
    private static final Map<UUID, Integer> LIFTED = new HashMap<>();
    /** How long its Slow Falling is, in ticks: about 195 blocks. From higher up it starts over at half its time. */
    private static final int SLOW = 400;
    /** Kept with a player who left the game up there. */
    private static final String FELL = "endoverhaul:wyrm_star_fall";
    /** Who comes down from a star's reach and hasn't landed yet. */
    private static final Set<UUID> FALLING = new HashSet<>();

    public WyrmStarBlock(Properties properties) {
        super(properties);
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            int now = e.getServer().getTickCount();
            if (now % 5 != 0) return;
            FALLING.removeIf(id -> {
                ServerPlayer p = e.getServer().getPlayerList().getPlayer(id);
                return p == null || !keepSlow(p);
            });
            LIFTED.entrySet().removeIf(l -> {
                if (now - l.getValue() <= LASTS && now >= l.getValue()) return false;
                ServerPlayer p = e.getServer().getPlayerList().getPlayer(l.getKey());
                if (p != null) drop(p);
                return true;
            });
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) leaves(p);
            LIFTED.remove(e.getEntity().getUUID());
            FALLING.remove(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) returns(p);
        });
        // a server that stops saves everybody before it sends them away
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> e.getServer().getPlayerList().getPlayers().forEach(WyrmStarBlock::leaves));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            LIFTED.clear();
            FALLING.clear();
        });
    }

    @Override
    protected @NotNull MapCodec<WyrmStarBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape shape() {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        if (level.isClientSide || type != ModBosses.WYRM_STAR_BE.get()) return null;
        return (l, p, s, e) -> {
            if ((l.getGameTime() + p.hashCode()) % EVERY == 0) lift((ServerLevel) l, p);
        };
    }

    /** One round: everybody in range can fly until some time after the next. Public for tests. */
    public static int lift(ServerLevel level, BlockPos pos) {
        int range = crowned(level, pos) ? BossConfig.starBeaconRange() : BossConfig.starRange(), n = 0;
        Vec3 at = pos.getCenter();
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !p.isAlive() || p.distanceToSqr(at) > (double) range * range || chained(level, p)) continue;
            n++;
            var flight = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
            if (flight == null) continue;
            if (!flight.hasModifier(FLIES)) {
                flight.addTransientModifier(new AttributeModifier(FLIES, 1, AttributeModifier.Operation.ADD_VALUE));
                level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.WYRM_STAR_LIFT.get(), SoundSource.BLOCKS, 0.5F, 1.1F);
                level.sendParticles(ModWeather.VOID_SPARK.get(), p.getX(), p.getY() + 0.2, p.getZ(), 14, 0.4, 0.1, 0.4, 0.03);
            }
            LIFTED.put(p.getUUID(), level.getServer().getTickCount());
        }
        return n;
    }

    /** The dragons' chains hold whoever flies, on wings or by a star: in a living domain, and in a sky still shut to them. */
    private static boolean chained(ServerLevel level, ServerPlayer p) {
        if (level.dimension() != Level.END || p.isCreative()) return false;
        if (SkyConfig.skyChain() && p.getY() > SkyConfig.chainFloor() && !SkyRuntime.unchained(p)) return true;
        return !DragonwingElytraItem.wornBy(p) && Grounding.holdingPost(level, p.position()).isPresent();
    }

    /** Out of its reach: not a fall. Public for tests. */
    public static void drop(ServerPlayer p) {
        var flight = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight == null || !flight.removeModifier(FLIES) || p.isCreative() || p.isSpectator()) return;
        boolean flew = p.getAbilities().flying;
        if (!p.mayFly()) {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        }
        if (!flew || p.getAbilities().flying) return;
        slow(p);
        FALLING.add(p.getUUID());
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.WYRM_STAR_LEAVE.get(), SoundSource.BLOCKS, 0.6F, 1);
    }

    /**
     * Leaves the game while it lifts them, or on the way down: they come back in mid-air and not flying. The Slow Falling
     * is saved with them, and that it is to last until they land. Public for tests.
     */
    public static void leaves(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || !(lifts(p) && p.getAbilities().flying) && (p.onGround() || !FALLING.contains(p.getUUID()))) return;
        slow(p);
        p.getPersistentData().putBoolean(FELL, true);
    }

    /** Back in the game. Public for tests. */
    public static void returns(ServerPlayer p) {
        if (!p.getPersistentData().getBoolean(FELL)) return;
        p.getPersistentData().remove(FELL);
        FALLING.add(p.getUUID());
    }

    private static void slow(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW, 0, false, false, true));
    }

    /** Still on the way down: the Slow Falling lasts until they land, however high they were. False once it is over. */
    private static boolean keepSlow(ServerPlayer p) {
        var left = p.getEffect(MobEffects.SLOW_FALLING);
        if (left == null || !p.isAlive() || p.onGround() || p.isInWater() || p.isPassenger() || p.isFallFlying() || p.getAbilities().flying) return false;
        if (left.endsWithin(SLOW / 2)) slow(p);
        return true;
    }

    /** Whether {@code p} flies by a star's leave. */
    public static boolean lifts(Player p) {
        var flight = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        return flight != null && flight.hasModifier(FLIES);
    }

    @Override
    public void animateTick(@NotNull BlockState state, Level level, BlockPos pos, @NotNull RandomSource random) {
        if (random.nextInt(3) == 0) level.addParticle(ModWeather.VOID_SPARK.get(), pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.4, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.03, 0);
        if (random.nextInt(60) == 0) level.playLocalSound(pos, ModSounds.WYRM_STAR_HUM.get(), SoundSource.BLOCKS, 0.4F, 0.9F + random.nextFloat() * 0.2F, false);
    }

    /** Only there to be ticked. */
    public static class Entity extends BlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(ModBosses.WYRM_STAR_BE.get(), pos, state);
        }
    }
}
