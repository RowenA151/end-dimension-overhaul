package io.github.rowena151.endoverhaul.rift;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.WellRoute;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.rift.RiftNetwork.Refusal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/** The Rift Gate rules applied to the world: blocks, items and ender pearls call in here; the rules live in RiftNetwork. */
public final class RiftGates {
    private RiftGates() {}

    public record Ref(UUID pair, int side) {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ProjectileImpactEvent e) -> {
            if (!(e.getProjectile() instanceof ThrownEnderpearl pearl) || !(e.getRayTraceResult() instanceof BlockHitResult hit)) return;
            if (!(pearl.level() instanceof ServerLevel level) || !(pearl.getOwner() instanceof ServerPlayer player)) return;
            if (!level.getBlockState(hit.getBlockPos()).is(ModRift.RIFT_GATE.get())) return;
            boolean asleep = level.getBlockState(hit.getBlockPos()).getValue(io.github.rowena151.endoverhaul.block.RiftGateBlock.ASLEEP);
            if (travel(level, hit.getBlockPos(), player)) {
                e.setCanceled(true);
                pearl.discard();
            } else if (asleep) { // it sleeps: the pearl comes back
                e.setCanceled(true);
                if (!player.hasInfiniteMaterials() && !player.getInventory().add(pearl.getItem().copyWithCount(1)))
                    net.minecraft.world.level.block.Block.popResource(level, hit.getBlockPos().relative(hit.getDirection()), pearl.getItem().copyWithCount(1));
                pearl.discard();
            }
        });
    }

    private static void say(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.endoverhaul.rift." + key, args), true);
    }

    // ---- identity ----

    /** The pair and side of the half at {@code pos}, registering a pre-placed lattice pair the first time it is seen. */
    public static Optional<Ref> resolve(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof RiftGateBlockEntity be) || be.pair() == null) return Optional.empty();
        Ref ref = new Ref(be.pair(), be.side());
        if (be.lattice() != null) {
            RiftRegistry.edit(level.getServer(), n -> {
                n.ensureLattice(ref.pair(), be.lattice());
                n.notePlaced(ref.pair(), ref.side(), RiftRegistry.place(level, pos));
                return null;
            });
            // A link lit (a dragon kill) or re-chained (a resummon) while this half was unloaded shows it the first
            // time it is touched.
            syncChains(level, pos, ref.pair());
        } else if (be.extra() != null) {
            // A satellite's extra gate, asleep until somebody wakes it from its far end (RiftExtras).
            RiftRegistry.edit(level.getServer(), n -> {
                n.ensureExtra(ref.pair(), be.extra(), io.github.rowena151.endoverhaul.config.TravelConfig.onlyKnown());
                if (!io.github.rowena151.endoverhaul.config.TravelConfig.onlyKnown()) n.wake(ref.pair()); // the rule was turned off since
                n.notePlaced(ref.pair(), ref.side(), RiftRegistry.place(level, pos));
                return null;
            });
            syncChains(level, pos, ref.pair()); // woken while this half was unloaded
        }
        return Optional.of(ref);
    }

    /**
     * Makes the half at {@code pos} show its pair's state, chained or asleep; returns whether it changed. Only the side the chains
     * hold shows them ({@link RiftNetwork.Pair#lockedFrom}: a chained lattice link's Eyrie half); both halves are bound
     * (mined, they drop nothing) while the pair is chained.
     */
    public static boolean syncChains(ServerLevel level, BlockPos pos, UUID pair) {
        BlockState st = level.getBlockState(pos);
        if (!st.is(ModRift.RIFT_GATE.get()) || !(level.getBlockEntity(pos) instanceof RiftGateBlockEntity be)) return false;
        RiftNetwork.Pair p = RiftRegistry.network(level.getServer()).pair(pair).orElse(null);
        if (p == null) return false;
        boolean chained = shut(p, be.side()), bound = p.chained(), was = st.getValue(RiftGateBlock.CHAINED);
        if (was == chained && st.getValue(RiftGateBlock.BOUND) == bound && st.getValue(RiftGateBlock.ASLEEP) == p.asleep()) return false;
        level.setBlock(pos, st.setValue(RiftGateBlock.CHAINED, chained).setValue(RiftGateBlock.BOUND, bound).setValue(RiftGateBlock.ASLEEP, p.asleep()), Block.UPDATE_ALL);
        if (chained && !was) hangChains(level, pos);
        else if (!chained && was) dropChains(level, pos);
        return true;
    }

    /** Whether the half at {@code pos} shows what its pair says (its chains and its binding); false if it is no gate or pair. */
    public static boolean showsChains(BlockState st, RiftNetwork.Pair p, int side) {
        return st.is(ModRift.RIFT_GATE.get()) && st.getValue(RiftGateBlock.CHAINED) == shut(p, side)
                && st.getValue(RiftGateBlock.BOUND) == p.chained() && st.getValue(RiftGateBlock.ASLEEP) == p.asleep();
    }

    /**
     * Whether the arrival room's lock holds this half (change plan 2026-12-20): a chained lattice link's satellite half,
     * the way out to the dragon, until a dragon portal key opens it. Off with {@code dragonPortal.lock}.
     */
    public static boolean sealed(RiftNetwork.Pair p, int side) {
        return io.github.rowena151.endoverhaul.config.DragonPortalConfig.lock() && p.sealedOut(side);
    }

    /** Whether the half on {@code side} shows chains: held by its link's chains, or sealed by the arrival room's lock. */
    public static boolean shut(RiftNetwork.Pair p, int side) {
        return p.lockedFrom(side) || sealed(p, side);
    }

    /** Height of the chain column over a chained lattice half (as world generation hangs it). */
    public static final int CHAIN_COLUMN = 3;

    /** Re-hangs the chain column over a half a resummon re-chains, wherever the space above is still open. */
    public static void hangChains(ServerLevel level, BlockPos pos) {
        BlockState chain = net.minecraft.world.level.block.Blocks.CHAIN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChainBlock.AXIS, net.minecraft.core.Direction.Axis.Y);
        for (int i = 1; i <= CHAIN_COLUMN; i++) {
            BlockPos up = pos.above(i);
            if (!level.getBlockState(up).isAir()) break;
            level.setBlock(up, chain, Block.UPDATE_ALL);
        }
    }

    /** The chain column hung over a lattice half goes when it is lit, so it no longer looks bound or catches pearls. */
    public static void dropChains(ServerLevel level, BlockPos pos) {
        for (int i = 1; i <= CHAIN_COLUMN; i++) {
            BlockPos up = pos.above(i);
            if (!level.getBlockState(up).is(net.minecraft.world.level.block.Blocks.CHAIN)) break;
            level.setBlock(up, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    public static ServerLevel level(MinecraftServer server, String dimension) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimension)));
    }

    /** Where the half on {@code side} of {@code pair} stands: from the registry, or found from the lattice. */
    public static Optional<BlockPos> halfPos(MinecraftServer server, RiftNetwork.Pair pair, int side, ServerLevel[] levelOut) {
        RiftNetwork.Place at = pair.half(side).placed();
        if (at == null && pair.lattice() != null) {
            ServerLevel end = server.getLevel(Level.END);
            ClusterLattice l = EndLattice.get(server);
            Satellite s = RiftLattice.fromRef(l, pair.lattice());
            int e = l.settings().endScale();
            int[] xz = side == 0 ? RiftLattice.satelliteHalf(s, e) : RiftLattice.eyrieHalf(l.cluster(s.cell()), s, e);
            BlockPos found = scanColumn(end, xz[0], xz[1], pair.id());
            if (found != null) {
                RiftRegistry.edit(server, n -> {
                    n.notePlaced(pair.id(), side, RiftRegistry.place(end, found));
                    return null;
                });
                at = RiftRegistry.place(end, found);
            }
        }
        if (at == null && pair.extra() != null) {
            Optional<BlockPos> found = RiftExtraGates.find(server, pair, side);
            if (found.isPresent()) at = RiftRegistry.place(server.getLevel(Level.END), found.get());
        }
        if (at == null) return Optional.empty();
        ServerLevel l = level(server, at.dimension());
        if (l == null) return Optional.empty();
        levelOut[0] = l;
        return Optional.of(new BlockPos(at.x(), at.y(), at.z()));
    }

    static BlockPos scanColumn(ServerLevel level, int x, int z, UUID pair) {
        level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
            p.set(x, y, z);
            if (level.getBlockEntity(p) instanceof RiftGateBlockEntity be && pair.equals(be.pair())) return p.immutable();
        }
        return null;
    }

    // ---- items ----

    public static ItemStack looseStack(RiftNetwork.Loose l, String tuning) {
        ItemStack s = new ItemStack(l.broken() ? ModItems.BROKEN_RIFT_GATE.get() : ModItems.RIFT_TETHER.get());
        s.set(ModRift.RIFT_HALF.get(), RiftHalfData.of(l, tuning));
        return s;
    }

    /**
     * Put a half into the world at {@code pos} (already air or replaceable), writing block, block entity and registry.
     * {@code chained}: the pair is chained (bound); the half shows chains only on a side they hold.
     */
    public static void setHalf(ServerLevel level, BlockPos pos, UUID pair, int side, int moves, boolean chained) {
        boolean locked = chained && RiftRegistry.network(level.getServer()).pair(pair).map(p -> shut(p, side)).orElse(true);
        BlockState state = ModRift.RIFT_GATE.get().defaultBlockState()
                .setValue(RiftGateBlock.CRACKS, RiftNetwork.crackStage(moves, EndOverhaulConfig.riftMoveLimit()))
                .setValue(RiftGateBlock.CHAINED, locked).setValue(RiftGateBlock.BOUND, chained);
        level.setBlock(pos, state, Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof RiftGateBlockEntity be) be.set(pair, side, null);
    }

    // ---- block events ----

    public static void mined(ServerLevel level, BlockPos pos, Player player) {
        Optional<Ref> ref = resolve(level, pos);
        if (ref.isEmpty()) return;
        var r = RiftRegistry.edit(level.getServer(), n -> n.mine(ref.get().pair(), ref.get().side()));
        if (!r.ok()) return;
        syncOther(level.getServer(), ref.get()); // taking a sleeping gate's far half wakes the pair
        String tuning = RiftRegistry.network(level.getServer()).pair(ref.get().pair()).map(RiftNetwork.Pair::tuning).orElse(RiftNetwork.END);
        ItemStack drop = looseStack(r.value(), tuning);
        if (!player.getInventory().add(drop)) Block.popResource(level, pos, drop);
        if (r.value().broken()) {
            level.playSound(null, pos, ModSounds.RIFT_CRACK.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            say(player, "broke");
        }
    }

    /** Has the other half of {@code ref}'s pair show its state now, if it stands in a loaded chunk (else it does once its chunk loads). */
    private static void syncOther(MinecraftServer server, Ref ref) {
        RiftNetwork.Place at = RiftRegistry.network(server).pair(ref.pair()).map(p -> p.half(1 - ref.side()).placed()).orElse(null);
        ServerLevel l = at == null ? null : level(server, at.dimension());
        BlockPos p = at == null ? null : new BlockPos(at.x(), at.y(), at.z());
        if (at == null) { // never touched: where world generation put it
            RiftNetwork.Pair pair = RiftRegistry.network(server).pair(ref.pair()).orElse(null);
            var x = pair == null || pair.extra() == null || pair.half(1 - ref.side()).moved() ? null : RiftExtraGates.fromRef(EndLattice.get(server), pair.extra());
            l = server.getLevel(Level.END);
            if (x == null || l == null || ref.side() == 0 && x.kind().setOnUse()) return;
            int[] xz = x.half(1 - ref.side());
            if (!l.isLoaded(new BlockPos(xz[0], 64, xz[1]))) return;
            p = scanColumn(l, xz[0], xz[1], ref.pair());
        }
        if (l != null && p != null && l.isLoaded(p)) syncChains(l, p, ref.pair());
    }

    public static void removed(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof RiftGateBlockEntity be) || be.pair() == null) return;
        RiftNetwork n = RiftRegistry.network(level.getServer());
        n.pair(be.pair()).ifPresent(p -> {
            RiftNetwork.Place at = p.half(be.side()).placed();
            if (at != null && at.equals(RiftRegistry.place(level, pos))) RiftRegistry.edit(level.getServer(), net -> {
                net.forget(be.pair(), be.side());
                return null;
            });
        });
    }

    public static void recall(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Optional<Ref> ref = resolve(level, pos);
        if (ref.isEmpty()) return;
        RiftNetwork n = RiftRegistry.network(level.getServer());
        if (!EndOverhaulConfig.riftRecallFromOthers() && heldByAnother(level.getServer(), ref.get(), player)) {
            say(player, "recall_refused");
            return;
        }
        var r = RiftRegistry.edit(level.getServer(), net -> net.recall(ref.get().pair(), ref.get().side()));
        if (!r.ok()) {
            say(player, "refused." + r.refusal().name().toLowerCase(java.util.Locale.ROOT));
            return;
        }
        syncChains(level, pos, ref.get().pair());
        String tuning = n.pair(ref.get().pair()).map(RiftNetwork.Pair::tuning).orElse(RiftNetwork.END);
        ItemStack t = looseStack(r.value(), tuning);
        if (!player.getInventory().add(t)) Block.popResource(level, pos.above(), t);
        level.playSound(null, pos, ModSounds.RIFT_RECALL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 30, 0.3, 0.4, 0.3, 0.05);
        say(player, "recalled");
    }

    private static boolean heldByAnother(MinecraftServer server, Ref ref, ServerPlayer self) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p == self) continue;
            for (ItemStack s : p.getInventory().items) {
                RiftHalfData d = s.get(ModRift.RIFT_HALF.get());
                if (d != null && d.pair().equals(ref.pair())) return true;
            }
        }
        return false;
    }

    public static void describe(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Optional<Ref> ref = resolve(level, pos);
        if (ref.isEmpty()) return;
        RiftNetwork.Pair pair = RiftRegistry.network(level.getServer()).pair(ref.get().pair()).orElse(null);
        if (pair != null && sealed(pair, ref.get().side())) {
            say(player, "sealed");
            return;
        }
        if (pair != null && pair.asleep()) {
            var x = ref.get().side() == 1 || pair.extra() == null ? null : RiftExtraGates.fromRef(EndLattice.get(level.getServer()), pair.extra());
            int[] to = x == null || level.dimension() != Level.END ? null : RiftExtraGates.leadsTo(level, x, true);
            String kind = leads(level.getServer(), ref.get());
            if (to == null || kind == null) {
                say(player, ref.get().side() == 1 ? "asleep.far" : "asleep");
                return;
            }
            double dx = to[0] - pos.getX(), dz = to[1] - pos.getZ();
            Component way = Component.translatable("message.endoverhaul.well_entry.dir." + WellRoute.COMPASS[WellRoute.compass(dx, dz)]);
            String far = String.format(java.util.Locale.ROOT, "%,d", Math.round(Math.hypot(dx, dz) / 10) * 10);
            Component name = dungeon(level.getServer(), ref.get());
            if (name != null) say(player, "asleep.dungeon_named", far, way, name);
            else say(player, "asleep." + kind, far, way);
            return;
        }
        Refusal r = RiftRegistry.network(level.getServer()).canTravel(ref.get().pair(), ref.get().side());
        if (r == Refusal.PARTNER_MISSING && RiftRegistry.network(level.getServer()).pair(ref.get().pair()).map(RiftNetwork.Pair::generated).orElse(false)) {
            ServerLevel[] out = new ServerLevel[1];
            halfPos(level.getServer(), RiftRegistry.network(level.getServer()).pair(ref.get().pair()).get(), 1 - ref.get().side(), out);
            r = RiftRegistry.network(level.getServer()).canTravel(ref.get().pair(), ref.get().side());
        }
        String key = linkedKey(level.getServer(), ref.get());
        var dungeon = r == Refusal.NONE && key.equals("linked.dungeon") ? dungeon(level.getServer(), ref.get()) : null;
        if (dungeon != null) say(player, "linked.dungeon_named", dungeon);
        else say(player, r == Refusal.NONE ? key : "refused." + r.name().toLowerCase(java.util.Locale.ROOT));
    }

    /**
     * What an open half says it is: a Keeper's waystone says where it leads (a Threshold Keeper's hall), and that hall's
     * half says it leads back; every other open half says only that it is open.
     */
    static String linkedKey(MinecraftServer server, Ref ref) {
        RiftNetwork.Pair p = RiftRegistry.network(server).pair(ref.pair()).orElse(null);
        // A chained lattice link's satellite half: open out to the Eyrie, the way back still chained there.
        if (p != null && p.chained() && p.lattice() != null) return "linked.eyrie_one_way";
        String kind = leads(server, ref);
        return kind == null ? "linked" : "linked." + kind;
    }

    /**
     * Where an extra gate's half leads, for its Jade line and right-click: "keeper" (a Keeper's waystone), "keeper_back"
     * (its far half, at the Keeper's hall), "well" (a Well gate's waystone), "well_back" (its far half, on a First well's
     * rim), "shrine" or "crypt" (a waystone's), "back" (a shrine's or crypt's half); null
     * for any half that is not one of a satellite's extra gates, or whose pair a player has moved (it no longer leads
     * where world gen set it).
     */
    public static String leads(MinecraftServer server, Ref ref) {
        RiftNetwork.Pair p = RiftRegistry.network(server).pair(ref.pair()).orElse(null);
        if (p == null || p.half(0).moved() || p.half(1).moved()) return null;
        return leads(server, p.extra(), ref.side());
    }

    /** The name of the dungeon behind a satellite's dungeon gate, as its Trial Core will say it; null for any other half. */
    @org.jetbrains.annotations.Nullable
    public static Component dungeon(MinecraftServer server, Ref ref) {
        return "dungeon".equals(leads(server, ref)) ? dungeon(server, RiftRegistry.network(server).pair(ref.pair()).orElseThrow().extra()) : null;
    }

    /** As {@link #dungeon(MinecraftServer, Ref)}, from a dungeon gate's ref. */
    @org.jetbrains.annotations.Nullable
    public static Component dungeon(MinecraftServer server, String extra) {
        RiftExtras.Extra x = RiftExtraGates.fromRef(EndLattice.get(server), extra);
        ServerLevel end = server.getLevel(Level.END);
        if (x == null || end == null) return null;
        var theme = io.github.rowena151.endoverhaul.dungeon.ThemeTable.pickFor(io.github.rowena151.endoverhaul.dungeon.DungeonThemes.all(),
                io.github.rowena151.endoverhaul.structure.DungeonIslandPlan.beyond(end, x).ground(),
                io.github.rowena151.endoverhaul.domain.Domains.life(end, x.farX() + 0.5, x.farZ() + 0.5) >= io.github.rowena151.endoverhaul.config.DungeonConfig.aliveLife(), 0.5);
        return theme == null ? null : io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity.themeName(theme.id());
    }

    /** As {@link #leads(MinecraftServer, Ref)}, from an extra gate's ref and a side (a half's block entity has both). */
    public static String leads(MinecraftServer server, @org.jetbrains.annotations.Nullable String extra, int side) {
        if (extra == null) return null;
        RiftExtras.Extra x = RiftExtraGates.fromRef(EndLattice.get(server), extra);
        if (x == null) return null;
        if (x.kind() == RiftExtras.Kind.TARGET) return side == 0 ? "keeper" : "keeper_back";
        if (x.kind() == RiftExtras.Kind.WELL) return side == 0 ? "well" : "well_back";
        return side == 0 ? x.kind().name().toLowerCase(java.util.Locale.ROOT) : "back";
    }

    /**
     * A dragon portal key ({@code #endoverhaul:dragon_portal_keys}) used on the arrival room's sealed gate to the dragon:
     * opens it out to the Eyrie (the way back stays chained, as ever) and spends the key. Returns whether it opened.
     */
    public static boolean openDragonPortal(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack key) {
        Optional<Ref> ref = resolve(level, pos);
        if (ref.isEmpty()) return false;
        MinecraftServer server = level.getServer();
        RiftNetwork.Pair p = RiftRegistry.network(server).pair(ref.get().pair()).orElse(null);
        if (p == null || !sealed(p, ref.get().side())) {
            say(player, "not_sealed");
            return false;
        }
        RiftRegistry.edit(server, n -> n.openWithPortalKey(ref.get().pair()));
        key.consume(1, player);
        syncChains(level, pos, ref.get().pair());
        level.playSound(null, pos, ModSounds.RIFT_UNCHAIN.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
        level.playSound(null, pos, ModSounds.RIFT_WAKE.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 30, 0.4, 0.4, 0.4, 0.05);
        say(player, "dragon_opened");
        io.github.rowena151.endoverhaul.ModAdvancements.moment(player, io.github.rowena151.endoverhaul.advancement.Moment.GATE_UNCHAINED);
        return true;
    }

    public static void unlock(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack key) {
        Optional<Ref> ref = resolve(level, pos);
        if (ref.isEmpty()) return;
        MinecraftServer server = level.getServer();
        String bound = key.get(ModRift.KEY_SATELLITE.get());
        if (bound != null && !bound.equals(RiftRegistry.network(server).pair(ref.get().pair()).map(RiftNetwork.Pair::lattice).orElse(null))) {
            // A key for another satellite still breaks the arrival room's seal on the way to the dragon, if it is a dragon
            // portal key (the dungeons tag theirs): it is the key the lock asks for, wherever it was won.
            if (key.is(io.github.rowena151.endoverhaul.dungeon.DungeonKeys.DRAGON_PORTAL_KEYS)
                    && RiftRegistry.network(server).pair(ref.get().pair()).map(p -> sealed(p, ref.get().side())).orElse(false)) {
                openDragonPortal(level, pos, player, key);
                return;
            }
            say(player, "wrong_key");
            return;
        }
        if (!RiftRegistry.edit(server, n -> n.unlockWithKey(ref.get().pair()))) {
            say(player, "not_chained");
            return;
        }
        key.consume(1, player);
        syncChains(level, pos, ref.get().pair());
        level.playSound(null, pos, ModSounds.RIFT_UNCHAIN.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
        level.playSound(null, pos, ModSounds.RIFT_WAKE.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
        ServerLevel[] out = new ServerLevel[1];
        RiftNetwork.Pair p = RiftRegistry.network(server).pair(ref.get().pair()).orElseThrow();
        halfPos(server, p, 1 - ref.get().side(), out).ifPresent(other -> syncChains(out[0], other, ref.get().pair()));
        say(player, "unlocked");
        io.github.rowena151.endoverhaul.ModAdvancements.moment(player, io.github.rowena151.endoverhaul.advancement.Moment.GATE_UNCHAINED);
    }

    // ---- travel ----

    /**
     * A mob that steps onto a lit half walks through to its partner, free (docs/06: animals and mobs pass). Players
     * still need a pearl; leashed mobs go with their player; bosses never pass; nothing walks through a chained link,
     * even outward, so no stray wanders one way into a living Eyrie. Returns whether it crossed.
     */
    public static boolean carryMob(ServerLevel level, BlockPos pos, Mob mob) {
        if (mob.isOnPortalCooldown() || mob.isLeashed() || mob.isPassenger() || mob.isVehicle()
                || mob.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES)) return false;
        switch (EndOverhaulConfig.riftMobsPass()) {
            case NONE -> { return false; }
            case PASSIVE -> { if (mob instanceof net.minecraft.world.entity.monster.Enemy) return false; }
            default -> {}
        }
        Optional<Ref> ref = resolve(level, pos);
        if (ref.isEmpty()) return false;
        MinecraftServer server = level.getServer();
        RiftNetwork n = RiftRegistry.network(server);
        RiftNetwork.Pair pair = n.pair(ref.get().pair()).orElse(null);
        if (pair == null || pair.chained() || pair.asleep() || n.canTravel(ref.get().pair(), ref.get().side()) != Refusal.NONE
                || io.github.rowena151.endoverhaul.deadlattice.DeadLattice.DIM.equals(pair.tuning())) return false;
        if (RiftExtraGates.farTargetUnset(server, pair, 1 - ref.get().side())) {
            mob.setPortalCooldown(EndOverhaulConfig.riftMobCooldown()); // a target gate's far half waits for a player
            return false;
        }
        ServerLevel[] out = new ServerLevel[1];
        Optional<BlockPos> other = halfPos(server, pair, 1 - ref.get().side(), out);
        if (other.isEmpty()) {
            mob.setPortalCooldown(20); // don't look the partner up again every tick
            return false;
        }
        ServerLevel dest = out[0];
        Vec3 arrive = besideGate(dest, other.get());
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), mob.getX(), mob.getY() + 0.5, mob.getZ(), 20, 0.3, 0.5, 0.3, 0.05);
        mob.setPortalCooldown(EndOverhaulConfig.riftMobCooldown());
        Entity moved = mob.level() == dest ? mob : mob.changeDimension(new DimensionTransition(dest, arrive, Vec3.ZERO, mob.getYRot(), mob.getXRot(),
                DimensionTransition.DO_NOTHING));
        if (moved == null) {
            mob.setPortalCooldown(20);
            return false;
        }
        if (moved == mob) mob.teleportTo(arrive.x, arrive.y, arrive.z);
        moved.setPortalCooldown(EndOverhaulConfig.riftMobCooldown());
        dest.playSound(null, other.get(), ModSounds.VOID_SLIP.get(), SoundSource.NEUTRAL, 0.6F, 1.2F);
        return true;
    }

    /** Carry {@code player} (and their leashed mobs, a pearl each) from the half at {@code pos} to its partner. */
    public static boolean travel(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Optional<Ref> ref = resolve(level, pos);
        if (ref.isEmpty()) return false;
        MinecraftServer server = level.getServer();
        RiftNetwork n = RiftRegistry.network(server);
        RiftNetwork.Pair pair = n.pair(ref.get().pair()).orElse(null);
        if (pair == null) return false;
        // Tuned with an Echo Shard: the pair's own pocket of the Dead Lattice, not its partner.
        if (io.github.rowena151.endoverhaul.deadlattice.DeadLattice.DIM.equals(pair.tuning()))
            return io.github.rowena151.endoverhaul.deadlattice.DeadLattice.enter(level, pos, player, pair, ref.get().side());
        if (sealed(pair, ref.get().side())) {
            say(player, "sealed");
            return false;
        }
        // Asleep: nothing goes from the arrival room until somebody has been at its far end (docs/06).
        if (pair.asleep() && ref.get().side() == RiftNetwork.SATELLITE_SIDE) {
            describe(level, pos, player);
            level.playSound(null, pos, ModSounds.VOID_FIZZLE.get(), SoundSource.BLOCKS, 0.6F, 0.8F);
            return false;
        }
        ServerLevel[] out = new ServerLevel[1];
        Optional<BlockPos> other = halfPos(server, pair, 1 - ref.get().side(), out);
        Refusal r = n.canTravel(ref.get().pair(), ref.get().side());
        if (r != Refusal.NONE || other.isEmpty()) {
            say(player, "refused." + (r == Refusal.NONE ? "partner_missing" : r.name().toLowerCase(java.util.Locale.ROOT)));
            return false;
        }
        ServerLevel dest = out[0];
        boolean woke = RiftRegistry.edit(server, net -> net.wake(ref.get().pair()));
        if (woke) {
            syncChains(level, pos, ref.get().pair());
            syncChains(dest, other.get(), ref.get().pair());
            level.playSound(null, pos, ModSounds.RIFT_WAKE.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
            dest.playSound(null, other.get(), ModSounds.RIFT_WAKE.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
        }
        Vec3 arrive = standNear(dest, other.get());
        // No mob crosses a chained link, not even on a lead: a pet led out to a living Eyrie could not come back with
        // its player through the Eyrie's portal.
        List<Mob> leashed = level.getEntitiesOfClass(Mob.class, new AABB(player.blockPosition()).inflate(EndOverhaulConfig.riftLeashRadius()),
                m -> m.getLeashHolder() == player);
        if (pair.chained() && !leashed.isEmpty()) {
            say(player, "leash_left");
            leashed = List.of();
        }

        level.playSound(null, pos, ModSounds.RIFT_TRAVEL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
        // The crossing's residue can leave an Endermite at the half left behind, more often the more it is cracked.
        io.github.rowena151.endoverhaul.mite.Endermites.residue(level, player.blockPosition(),
                io.github.rowena151.endoverhaul.mite.Endermites.gateChance(n.crackStage(pair.half(ref.get().side()).moves())));
        var view = ArrivalView.yaw(dest, other.get(), arrive, pair, 1 - ref.get().side());
        player.teleportTo(dest, arrive.x, arrive.y, arrive.z, (float) view.orElse(player.getYRot()), view.isPresent() ? 0 : player.getXRot());
        player.resetFallDistance();
        io.github.rowena151.endoverhaul.ModAdvancements.moment(player, io.github.rowena151.endoverhaul.advancement.Moment.RIFT_TRAVEL);
        for (Mob m : leashed) {
            if (!player.getAbilities().instabuild) {
                int slot = player.getInventory().findSlotMatchingItem(new ItemStack(Items.ENDER_PEARL));
                if (slot < 0) {
                    m.dropLeash(true, true);
                    continue;
                }
                player.getInventory().removeItem(slot, 1);
            }
            Entity moved = m.level() == dest ? m : m.changeDimension(new DimensionTransition(dest, arrive, Vec3.ZERO, m.getYRot(), m.getXRot(),
                    DimensionTransition.DO_NOTHING));
            if (moved == null) continue;
            if (moved == m) m.teleportTo(arrive.x, arrive.y, arrive.z);
            if (moved instanceof Leashable lm) lm.setLeashedTo(player, true);
        }
        dest.playSound(null, other.get(), ModSounds.RIFT_ARRIVE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        dest.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), arrive.x, arrive.y + 1, arrive.z, 40, 0.4, 0.8, 0.4, 0.05);
        RiftRegistry.edit(server, net -> {
            net.noteTravel(ref.get().pair(), ref.get().side());
            return null;
        });
        EndOverhaul.LOGGER.debug("Rift travel {} -> {} {}", pos, dest.dimension().location(), other.get());
        return true;
    }

    /** A standing spot on or beside the half at {@code gate}. */
    public static Vec3 standNear(ServerLevel level, BlockPos gate) {
        level.getChunk(gate.getX() >> 4, gate.getZ() >> 4, ChunkStatus.FULL, true);
        if (clear(level, gate.above())) return Vec3.atBottomCenterOf(gate.above());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = gate.relative(d);
            if (clear(level, p) && !level.getBlockState(p.below()).isAir()) return Vec3.atBottomCenterOf(p);
        }
        // A floating half under its chain column (a chained link's Eyrie half, reached keyless from its satellite):
        // step down beside it onto the shrine's floor rather than into the chains.
        for (int down = 1; down <= 2; down++)
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos p = gate.relative(d).below(down);
                if (clear(level, p) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return Vec3.atBottomCenterOf(p);
            }
        return Vec3.atBottomCenterOf(gate.above());
    }

    /** Where a walking mob steps out: beside the partner, not on top of it, so it doesn't walk straight back. */
    private static Vec3 besideGate(ServerLevel level, BlockPos gate) {
        level.getChunk(gate.getX() >> 4, gate.getZ() >> 4, ChunkStatus.FULL, true);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = gate.relative(d);
            if (clear(level, p) && !level.getBlockState(p.below()).isAir() && !level.getBlockState(p.below()).is(ModRift.RIFT_GATE.get()))
                return Vec3.atBottomCenterOf(p);
        }
        return standNear(level, gate);
    }

    private static boolean clear(ServerLevel level, BlockPos feet) {
        return level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    public static Component tuningName(String dimension) {
        return Component.translatable("tuning.endoverhaul." + dimension.replace(':', '.')).withStyle(ChatFormatting.DARK_PURPLE);
    }
}
