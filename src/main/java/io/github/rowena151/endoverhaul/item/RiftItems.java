package io.github.rowena151.endoverhaul.item;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftHalfData;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftNetwork.Refusal;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The Rift Gate items: a fresh pair, a loose half (Tether), a broken half, a severed Tether and the Tuning Fork. */
public final class RiftItems {
    private RiftItems() {}

    private static void say(Player p, String key) {
        p.displayClientMessage(Component.translatable("message.endoverhaul.rift." + key), true);
    }

    @Nullable
    private static BlockPos placeAt(UseOnContext ctx) {
        BlockPlaceContext place = new BlockPlaceContext(ctx);
        if (!place.canPlace()) return null;
        BlockPos pos = place.getClickedPos();
        Player p = ctx.getPlayer();
        if (p != null && !p.mayUseItemAt(pos, ctx.getClickedFace(), ctx.getItemInHand())) return null;
        return pos;
    }

    private static void wearLines(RiftHalfData d, List<Component> lines) {
        if (d == null) return;
        int stage = RiftNetwork.crackStage(d.moves(), EndOverhaulConfig.riftMoveLimit());
        if (stage > 0) lines.add(Component.translatable("tooltip.endoverhaul.rift.cracks." + stage).withStyle(ChatFormatting.DARK_GRAY));
        if (!RiftNetwork.END.equals(d.tuning()))
            lines.add(Component.translatable("tooltip.endoverhaul.rift.tuned", RiftGates.tuningName(d.tuning())).withStyle(ChatFormatting.GRAY));
    }

    /** A fresh pair, as found or crafted. Placing it puts the Anchor down and hands you its Tether. */
    public static class RiftGate extends TooltipItem {
        public RiftGate(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            BlockPos pos = placeAt(ctx);
            if (pos == null) return InteractionResult.FAIL;
            if (ctx.getLevel() instanceof ServerLevel level) {
                UUID id = UUID.randomUUID();
                RiftNetwork.Loose tether = RiftRegistry.edit(level.getServer(), n -> n.create(id, RiftRegistry.place(level, pos)));
                RiftGates.setHalf(level, pos, id, 0, 0, false);
                level.playSound(null, pos, ModSounds.RIFT_PLACE.get(), SoundSource.BLOCKS, 1.0F, 1.2F);
                Player p = ctx.getPlayer();
                ItemStack t = RiftGates.looseStack(tether, RiftNetwork.END);
                if (p != null) {
                    if (!p.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
                    if (!p.getInventory().add(t)) p.drop(t, false);
                } else {
                    ctx.getItemInHand().shrink(1);
                    net.minecraft.world.level.block.Block.popResource(level, pos.above(), t);
                }
            }
            return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
        }
    }

    /** A loose half bound to its pair. Place it to complete the link; it goes inert (Severed) if its Anchor recalls. */
    public static class Tether extends TooltipItem {
        public Tether(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            RiftHalfData d = ctx.getItemInHand().get(ModRift.RIFT_HALF.get());
            BlockPos pos = placeAt(ctx);
            if (d == null || pos == null) return InteractionResult.FAIL;
            if (ctx.getLevel() instanceof ServerLevel level) {
                var r = RiftRegistry.edit(level.getServer(), n -> n.place(d.loose(), RiftRegistry.place(level, pos)));
                if (!r.ok()) {
                    if (ctx.getPlayer() != null) say(ctx.getPlayer(), "refused." + r.refusal().name().toLowerCase(java.util.Locale.ROOT));
                    return InteractionResult.FAIL;
                }
                RiftGates.setHalf(level, pos, d.pair(), d.side(), r.value().half(d.side()).moves(), r.value().chained());
                level.playSound(null, pos, ModSounds.RIFT_PLACE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                ctx.getItemInHand().shrink(1); // a Tether is unique, even in creative
            }
            return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
            if (!(level instanceof ServerLevel sl) || level.getGameTime() % 20 != slot % 20) return;
            RiftHalfData d = stack.get(ModRift.RIFT_HALF.get());
            if (d == null || !(holder instanceof Player p)) return;
            Refusal r = RiftRegistry.network(sl.getServer()).check(d.loose());
            if (r == Refusal.SEVERED || r == Refusal.NO_SUCH_PAIR || r == Refusal.ALREADY_PLACED) {
                ItemStack severed = new ItemStack(ModItems.SEVERED_TETHER.get());
                RiftNetwork.Pair pair = RiftRegistry.network(sl.getServer()).pair(d.pair()).orElse(null);
                RiftNetwork.Place anchor = pair == null ? null : pair.half(1 - d.side()).placed();
                severed.set(ModRift.SEVERED_BY.get(), anchor == null ? "" : anchor.x() + " " + anchor.y() + " " + anchor.z());
                p.getInventory().setItem(slot, severed);
                sl.playSound(null, p.blockPosition(), ModSounds.RIFT_SEVER.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
            }
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, ctx, lines, flag);
            wearLines(stack.get(ModRift.RIFT_HALF.get()), lines);
        }
    }

    /** A half that ran out of moves. It cannot be placed until the XP Altar repairs it; it is never destroyed. */
    public static class Broken extends TooltipItem {
        public Broken(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            if (ctx.getPlayer() != null && !ctx.getLevel().isClientSide) say(ctx.getPlayer(), "refused.broken");
            return InteractionResult.FAIL;
        }
    }

    /** An old Tether whose Anchor recalled a fresh one. Inert; the tooltip names the Anchor that reclaimed it. */
    public static class Severed extends TooltipItem {
        public Severed(Properties props) {
            super(props);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, ctx, lines, flag);
            String by = stack.get(ModRift.SEVERED_BY.get());
            if (by != null && !by.isEmpty())
                lines.add(Component.translatable("tooltip.endoverhaul.severed_tether.by", by).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /**
     * Tuning Fork. Strike a placed half with a tuning material in the other hand to tune its pair to that material's
     * dimension (the material is spent; retuning overwrites). Strike a half with nothing in the other hand to fuse it
     * with an orphaned half beside it into a new pair; with no orphan beside it, the fork reads the half instead and
     * says on the action bar what it still lacks (or that it is complete). Its tooltip lists the tuning materials.
     */
    public static class TuningFork extends TooltipItem {
        public TuningFork(Properties props) {
            super(props);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("tooltip.endoverhaul.tuning_fork", materials()).withStyle(ChatFormatting.GRAY));
        }

        /** The tuning materials as one list: "Diamond (the Overworld), Ancient Debris (the Nether), ...", from config. */
        public static Component materials() {
            net.minecraft.network.chat.MutableComponent out = Component.empty();
            boolean first = true;
            for (var e : EndOverhaulConfig.riftTuning().entrySet()) {
                var item = BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.tryParse(e.getKey()));
                if (item.isEmpty()) continue;
                if (!first) out.append(", ");
                first = false;
                out.append(Component.translatable("tooltip.endoverhaul.tuning_fork.material", item.get().getDescription(),
                        Component.translatable("tuning.endoverhaul." + e.getValue().replace(':', '.'))));
            }
            return out;
        }

        /** The first tuning material (by config) for {@code dimension}, or null if none tunes to it. */
        @Nullable
        public static net.minecraft.world.item.Item materialFor(String dimension) {
            for (var e : EndOverhaulConfig.riftTuning().entrySet())
                if (e.getValue().equals(dimension)) {
                    var item = BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.tryParse(e.getKey()));
                    if (item.isPresent()) return item.get();
                }
            return null;
        }

        /**
         * What the fork reads from the placed half at {@code pos}: "Still missing: ..." with each thing the link lacks, in
         * the order to fix them, or that it is complete. Null if it is not a half of a known pair.
         */
        @Nullable
        public static Component reading(ServerLevel sl, BlockPos pos) {
            var ref = RiftGates.resolve(sl, pos);
            if (ref.isEmpty()) return null;
            RiftNetwork n = RiftRegistry.network(sl.getServer());
            if (n.pair(ref.get().pair()).isEmpty()) return null;
            var missing = n.missing(ref.get().pair(), ref.get().side());
            if (missing.isEmpty()) return Component.translatable("message.endoverhaul.rift.fork_complete");
            net.minecraft.network.chat.MutableComponent list = Component.empty();
            for (int i = 0; i < missing.size(); i++) {
                if (i > 0) list.append(", ");
                var m = missing.get(i);
                String key = "message.endoverhaul.rift.need." + m.need().name().toLowerCase(java.util.Locale.ROOT);
                if (m.need() == RiftNetwork.Need.TUNING) {
                    var item = materialFor(m.dimension());
                    list.append(item == null ? Component.translatable(key + ".none", RiftGates.tuningName(m.dimension()))
                            : Component.translatable(key, RiftGates.tuningName(m.dimension()), item.getDescription()));
                } else list.append(Component.translatable(key));
            }
            return Component.translatable("message.endoverhaul.rift.fork_missing", list);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            BlockPos pos = ctx.getClickedPos();
            Player p = ctx.getPlayer();
            if (!level.getBlockState(pos).is(ModRift.RIFT_GATE.get()) || p == null) return InteractionResult.PASS;
            if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
            var ref = RiftGates.resolve(sl, pos);
            if (ref.isEmpty()) return InteractionResult.FAIL;
            InteractionHand other = ctx.getHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack material = p.getItemInHand(other);
            if (!material.isEmpty()) {
                String dim = EndOverhaulConfig.riftTuning().get(BuiltInRegistries.ITEM.getKey(material.getItem()).toString());
                if (dim == null) {
                    say(p, "not_a_tuning_material");
                    return InteractionResult.FAIL;
                }
                // Only a player's own pair makes a pocket; a lattice link keeps to the lattice.
                if (io.github.rowena151.endoverhaul.deadlattice.DeadLattice.DIM.equals(dim)
                        && RiftRegistry.network(sl.getServer()).pair(ref.get().pair()).map(x -> x.generated()).orElse(true)) {
                    say(p, "no_pocket");
                    return InteractionResult.FAIL;
                }
                RiftRegistry.edit(sl.getServer(), n -> n.tune(ref.get().pair(), dim));
                if (!p.getAbilities().instabuild) material.shrink(1);
                sl.playSound(null, pos, ModSounds.RIFT_TUNE.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
                p.displayClientMessage(Component.translatable("message.endoverhaul.rift.tuned", RiftGates.tuningName(dim)), true);
                return InteractionResult.SUCCESS;
            }
            for (var d : net.minecraft.core.Direction.values()) {
                BlockPos o = pos.relative(d);
                if (!sl.getBlockState(o).is(ModRift.RIFT_GATE.get())) continue;
                var oref = RiftGates.resolve(sl, o);
                if (oref.isEmpty()) continue;
                UUID id = UUID.randomUUID();
                var r = RiftRegistry.edit(sl.getServer(), n -> n.rePair(ref.get().pair(), ref.get().side(), oref.get().pair(), oref.get().side(), id));
                if (!r.ok()) continue;
                // A pocket goes with the half that was struck (else the other's): the new pair keeps that room and its tuning.
                RiftRegistry.edit(sl.getServer(), n -> {
                    var pk = io.github.rowena151.endoverhaul.deadlattice.DeadLattice.pockets(sl.getServer());
                    if (pk.move(ref.get().pair(), id) || pk.move(oref.get().pair(), id)) n.tune(id, io.github.rowena151.endoverhaul.deadlattice.DeadLattice.DIM);
                    return null;
                });
                RiftGates.setHalf(sl, pos, id, 0, r.value().half(0).moves(), false);
                RiftGates.setHalf(sl, o, id, 1, r.value().half(1).moves(), false);
                sl.playSound(null, pos, ModSounds.RIFT_WAKE.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
                say(p, "repaired_pair");
                return InteractionResult.SUCCESS;
            }
            // No orphan to fuse with: read the half instead.
            Component read = reading(sl, pos);
            if (read == null) {
                say(p, "fork_nothing");
                return InteractionResult.FAIL;
            }
            sl.playSound(null, pos, ModSounds.RIFT_TUNE.get(), SoundSource.BLOCKS, 0.7F, 1.3F);
            // What is missing can be a list wider than the screen: that goes to chat, where it wraps and can be read again.
            p.displayClientMessage(read, read.equals(Component.translatable("message.endoverhaul.rift.fork_complete")));
            return InteractionResult.SUCCESS;
        }
    }

    /** Give a loose half to a player or drop it. */
    public static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) p.drop(s, false);
    }
}
