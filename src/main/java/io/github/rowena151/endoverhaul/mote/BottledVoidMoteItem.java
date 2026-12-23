package io.github.rowena151.endoverhaul.mote;

import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.item.TooltipItem;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sling.ThrownMote;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Bottled Void Mote. Use: throw it. Where the bottle breaks the mote flares, dazzling monsters that see it, and goes free
 * (by a First well, the First there are more receptive for a while). Crouch + use:
 * shake it, and its light leans toward the nearest Void Well. Use on the top of a block: set it down there as a small
 * light (T14: a caught mote becomes a light; breaking it gives the bottle back). It is also the low-efficiency End
 * Respawn Anchor fuel.
 */
public class BottledVoidMoteItem extends TooltipItem {
    public BottledVoidMoteItem(Properties props) {
        super(props);
    }

    /** On the top of a block (not crouching): sets the bottle down as a Mote Light. */
    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
        Player p = ctx.getPlayer();
        if (ctx.getClickedFace() != net.minecraft.core.Direction.UP || (p != null && p.isSecondaryUseActive())) return net.minecraft.world.InteractionResult.PASS;
        Level level = ctx.getLevel();
        BlockPos at = ctx.getClickedPos().above();
        var state = io.github.rowena151.endoverhaul.registry.ModWeather.MOTE_LIGHT.get().defaultBlockState();
        if (!level.getBlockState(at).canBeReplaced() || !state.canSurvive(level, at)) return net.minecraft.world.InteractionResult.PASS;
        if (level.isClientSide) return net.minecraft.world.InteractionResult.SUCCESS;
        level.setBlock(at, state, net.minecraft.world.level.block.Block.UPDATE_ALL);
        level.playSound(null, at, ModSounds.VOID_MOTE_RELEASE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        if (p == null || !p.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(stack);
        if (p.isSecondaryUseActive()) {
            shake(sl, p);
            p.getCooldowns().addCooldown(this, EndOverhaulConfig.moteShakeCooldown());
            return InteractionResultHolder.consume(stack);
        }
        ThrownMote mote = new ThrownMote(sl, stack.copyWithCount(1));
        mote.setOwner(p);
        mote.setPos(p.getX(), p.getEyeY() - 0.1, p.getZ());
        mote.shootFromRotation(p, p.getXRot(), p.getYRot(), -15.0F, (float) SlingConfig.moteThrowSpeed(), 1.0F);
        sl.addFreshEntity(mote);
        sl.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.VOID_MOTE_RELEASE.get(), SoundSource.PLAYERS, 0.6F, 0.7F);
        p.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
        stack.consume(1, p);
        return InteractionResultHolder.consume(stack);
    }

    /**
     * Frees the mote at {@code at}, where its bottle broke; a well within range makes its First receptive, and that one
     * can't be caught again (one mote could keep a well so for ever). Returns the mote.
     */
    @javax.annotation.Nullable
    public static VoidMote release(ServerLevel level, @javax.annotation.Nullable Entity by, Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        Optional<BlockPos> well = nearestWell(level, pos, EndOverhaulConfig.moteReleaseRange());
        VoidMote m = ModMotes.VOID_MOTE.get().create(level);
        if (m != null) {
            m.moveTo(at.x, at.y, at.z, 0, 0);
            m.setHome(pos);
            if (well.isPresent()) m.markReleased();
            m.rise();
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(m, level, level.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            if (!m.isSpawnCancelled()) level.addFreshEntity(m);
        }
        // A Hollow near whoever freed the mote steadies and follows them.
        if (by instanceof Player p) for (var h : level.getEntitiesOfClass(io.github.rowena151.endoverhaul.hollow.Hollow.class, p.getBoundingBox().inflate(EndOverhaulConfig.hollowSteadyRange())))
            h.steady(p, level.getGameTime());
        well.ifPresent(w -> {
            WellHeartBlockEntity heart = WellHeartBlockEntity.near(level, w);
            if (heart != null) {
                heart.moteReleased(level.getGameTime());
                if (m != null && m.isAddedToLevel()) io.github.rowena151.endoverhaul.first.FirstDays.moteFreed(level, heart, m);
            }
            level.sendParticles(ParticleTypes.SCULK_SOUL, w.getX() + 0.5, w.getY() + 1.2, w.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.01);
        });
        return m;
    }

    /** The mote's light leans toward the nearest Void Well: a short trail of particles only its holder sees. */
    public static Optional<BlockPos> shake(ServerLevel level, Player p) {
        Optional<BlockPos> well = nearestWell(level, p.blockPosition(), EndOverhaulConfig.moteSense());
        level.playSound(null, p.blockPosition(), ModSounds.VOID_MOTE_RELEASE.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
        if (well.isEmpty()) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.mote.still"), true);
            return well;
        }
        Vec3 from = p.getEyePosition().add(0, -0.3, 0);
        Vec3 dir = Vec3.atCenterOf(well.get()).subtract(from).normalize();
        if (p instanceof ServerPlayer sp)
            for (int i = 1; i <= 12; i++) {
                Vec3 q = from.add(dir.scale(i * 0.5));
                level.sendParticles(sp, ParticleTypes.END_ROD, true, q.x, q.y, q.z, 1, 0, 0, 0, 0);
            }
        return well;
    }

    /**
     * The nearest Void Well within {@code range} blocks, searching loaded chunks only: a wide search must not read
     * point-of-interest data from disk on the server thread.
     */
    public static Optional<BlockPos> nearestWell(ServerLevel level, BlockPos pos, int range) {
        return nearest(level, pos, range, h -> h.is(ModMotes.VOID_WELL_POI));
    }

    /** The nearest point of interest matching {@code type} within {@code range}, in loaded chunks only. */
    public static Optional<BlockPos> nearest(ServerLevel level, BlockPos pos, int range,
            java.util.function.Predicate<net.minecraft.core.Holder<net.minecraft.world.entity.ai.village.poi.PoiType>> type) {
        var poi = level.getPoiManager();
        var source = level.getChunkSource();
        int r = Math.floorDiv(range, 16) + 1;
        int cx0 = pos.getX() >> 4, cz0 = pos.getZ() >> 4;
        long rangeSq = (long) range * range;
        BlockPos best = null;
        long bestSq = Long.MAX_VALUE;
        for (int cx = cx0 - r; cx <= cx0 + r; cx++)
            for (int cz = cz0 - r; cz <= cz0 + r; cz++) {
                if (!source.hasChunk(cx, cz)) continue;
                var it = poi.getInChunk(type, new net.minecraft.world.level.ChunkPos(cx, cz), PoiManager.Occupancy.ANY).iterator();
                while (it.hasNext()) {
                    BlockPos w = it.next().getPos();
                    long d = (long) w.distSqr(pos);
                    if (d <= rangeSq && d < bestSq) {
                        bestSq = d;
                        best = w;
                    }
                }
            }
        return Optional.ofNullable(best);
    }
}
