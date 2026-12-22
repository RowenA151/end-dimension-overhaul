package io.github.rowena151.endoverhaul.relay;

import io.github.rowena151.endoverhaul.block.EnderRelayBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The Ender Relay (docs/10): crouch + right-click puts the held stack in, right-click takes the most recent kind out,
 * no screen at the Relay. A Relay stores items by kind, not in slots ({@link RelayStore}). Inside a living domain every
 * Relay shares the domain's communal store; elsewhere a Relay is the player's own store, which their ender chest's
 * screen also shows in a Relay panel. When a domain falls its Relays turn personal and give back what was left in common.
 */
public final class EnderRelays {
    private EnderRelays() {}

    public enum Scope { PERSONAL, COMMUNAL, FALLEN }

    /** Which pool a Relay at {@code pos} uses: a living domain's (COMMUNAL), a fallen domain's (FALLEN), or the player's. */
    public record Target(Scope scope, CellPos cell) {
        public static final Target PERSONAL = new Target(Scope.PERSONAL, null);
    }

    public static Target scopeAt(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.END) return Target.PERSONAL;
        ClusterLattice l = EndLattice.get(level.getServer());
        int e = l.settings().endScale();
        double x = (pos.getX() + 0.5) / e, z = (pos.getZ() + 0.5) / e;
        Cluster c = l.nearestCluster(x, z);
        if (!c.inDomain(x, z)) return Target.PERSONAL;
        DomainRegistry.Entry entry = DomainRegistry.get(level.getServer()).peek(c.cell()); // a click never records a domain
        boolean alive = entry == null || entry.state() == DomainState.ACTIVE;
        // With communal pools switched off, a domain's Relays act as a fallen one's: personal, giving back what was left.
        return new Target(alive && EndOverhaulConfig.relayCommunal() ? Scope.COMMUNAL : Scope.FALLEN, c.cell());
    }

    /** Generated or crafted, both are Relays (the {@code endoverhaul:ender_relays} tag). */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> RELAYS =
            net.minecraft.tags.BlockTags.create(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("endoverhaul", "ender_relays"));

    public static boolean isRelay(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(RELAYS);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EnderRelays::onUse);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        if (p.isSpectator() || p instanceof net.neoforged.neoforge.common.util.FakePlayer || !isRelay(e.getLevel().getBlockState(e.getPos()))) return;
        // A crouched click with an Ender Bundle is the bundle's own deposit, never the bundle going into the Relay.
        if (p.isSecondaryUseActive() && p.getMainHandItem().is(ModRelay.ENDER_BUNDLE.get())) return;
        e.setCanceled(true);
        e.setCancellationResult(e.getHand() == InteractionHand.MAIN_HAND ? InteractionResult.sidedSuccess(e.getLevel().isClientSide) : InteractionResult.FAIL);
        if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getLevel() instanceof ServerLevel level)) return;
        ItemStack held = p.getMainHandItem();
        if (p.isSecondaryUseActive() && !held.isEmpty()) deposit(level, e.getPos(), p, held);
        else retrieve(level, e.getPos(), p);
    }

    /** The most items a Relay's store holds: a domain's shared one, or a player's own. */
    public static long cap(Target t) {
        return t.scope() == Scope.COMMUNAL ? EndOverhaulConfig.relayCommunalItems() : EndOverhaulConfig.relayPersonalItems();
    }

    /** A player's own Relay store (the Relay panel in their ender chest shows it), kept through death. */
    public static RelayStore personal(Player p) {
        return p.getData(ModRelay.PERSONAL_STORE);
    }

    private static RelayStore store(ServerLevel level, Player p, Target t) {
        return t.scope() == Scope.COMMUNAL ? CommunalRelays.get(level.getServer()).store(t.cell()) : personal(p);
    }

    private static void changed(ServerLevel level, BlockPos pos, Player p, Target t) {
        if (t.scope() == Scope.COMMUNAL) CommunalRelays.get(level.getServer()).setDirty();
        else RelayView.resend(p);
        show(level, pos);
    }

    /** The Relay at {@code pos} shows a changed shared store at once; the others there follow within a second. */
    private static void show(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof EnderRelayBlockEntity be) be.look(level);
    }

    /**
     * How full the store is that everybody shares at {@code pos} ({@link RelayFill}): a living domain's, or what a fallen
     * one left, which a click still hands out first. {@link EnderRelayBlockEntity#OWN} where each player has their own.
     */
    public static int sharedFill(ServerLevel level, BlockPos pos) {
        Target t = scopeAt(level, pos);
        if (t.scope() == Scope.PERSONAL) return EnderRelayBlockEntity.OWN;
        RelayStore s = CommunalRelays.get(level.getServer()).peek(t.cell());
        long total = s == null ? 0 : s.total();
        return t.scope() == Scope.FALLEN && total == 0 ? EnderRelayBlockEntity.OWN : RelayFill.of(total, EndOverhaulConfig.relayCommunalItems());
    }

    private static String whose(Target t) {
        return t.scope() == Scope.COMMUNAL ? "domain" : "own";
    }

    /** Puts what {@code stack} holds into the Relay at {@code pos}; shrinks it by what went in. Returns how many. */
    public static int deposit(ServerLevel level, BlockPos pos, Player p, ItemStack stack) {
        Target t = scopeAt(level, pos);
        if (t.scope() == Scope.FALLEN) t = Target.PERSONAL; // a fallen domain's Relays are personal
        RelayStore s = store(level, p, t);
        long cap = cap(t);
        int moved = s.deposit(stack, cap);
        String key = moved == 0 ? (RelayStore.accepts(stack) ? "full" : "refused") : stack.isEmpty() ? "in" : "partly";
        p.displayClientMessage(Component.translatable("message.endoverhaul.relay." + key + "." + whose(t), s.total(), cap), true);
        if (moved > 0) {
            changed(level, pos, p, t);
            io.github.rowena151.endoverhaul.ModAdvancements.moment(p, io.github.rowena151.endoverhaul.advancement.Moment.RELAY_DEPOSIT);
            level.playSound(null, pos, ModSounds.ENDER_RELAY_CLOSE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return moved;
    }

    /** Hands up to a stack of the most recent kind from the Relay at {@code pos} to the player. Returns how many items. */
    public static int retrieve(ServerLevel level, BlockPos pos, Player p) {
        Target t = scopeAt(level, pos);
        RelayStore s;
        long cap;
        String from;
        RelayStore left = t.scope() == Scope.FALLEN ? CommunalRelays.get(level.getServer()).peek(t.cell()) : null;
        boolean fallen = left != null && !left.isEmpty(); // what the fallen domain left in common comes out first
        if (fallen) {
            s = left;
            cap = EndOverhaulConfig.relayCommunalItems();
            from = "fallen";
        } else {
            if (t.scope() == Scope.FALLEN) t = Target.PERSONAL;
            s = store(level, p, t);
            cap = cap(t);
            from = whose(t);
        }
        if (s.isEmpty()) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.relay.empty." + from), true);
            return 0;
        }
        int given = handOver(p, s, s.entries().size() - 1, InteractionHand.MAIN_HAND);
        if (given == 0) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.relay.hands"), true);
            return 0;
        }
        if (fallen) {
            CommunalRelays.get(level.getServer()).setDirty();
            show(level, pos);
        } else changed(level, pos, p, t);
        p.displayClientMessage(Component.translatable("message.endoverhaul.relay.out." + from, s.total(), cap), true);
        level.playSound(null, pos, ModSounds.ENDER_RELAY_OPEN.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        return given;
    }

    /**
     * Hands up to a stack of the kind at {@code index} of {@code s} to the player: into {@code into} if that hand is
     * empty, else into the pack (a creative player only takes it into the empty hand). What doesn't fit stays stored.
     */
    public static int handOver(Player p, RelayStore s, int index, InteractionHand into) {
        if (!p.getItemInHand(into).isEmpty() && p.hasInfiniteMaterials()) return 0; // creative add() voids what does not fit
        ItemStack out = s.take(index);
        if (out.isEmpty()) return 0;
        int count = out.getCount();
        if (p.getItemInHand(into).isEmpty()) {
            p.setItemInHand(into, out);
            return count;
        }
        p.getInventory().add(out);
        s.giveBack(out);
        return count - out.getCount();
    }
}
