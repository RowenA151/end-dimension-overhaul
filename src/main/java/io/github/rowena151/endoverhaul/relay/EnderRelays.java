package io.github.rowena151.endoverhaul.relay;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The Ender Relay (docs/10): crouch + right-click puts the held stack in, right-click takes the most recent out, no
 * screen. Inside a living domain every Relay shares the domain's communal pool; elsewhere a Relay is the player's own
 * (their ender chest's 27 slots). When a domain falls its Relays turn personal and give back what was left in common.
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

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EnderRelays::onUse);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        if (p.isSpectator() || p instanceof net.neoforged.neoforge.common.util.FakePlayer || !e.getLevel().getBlockState(e.getPos()).is(ModRelay.ENDER_RELAY.get())) return;
        // A crouched click with an Ender Bundle is the bundle's own deposit, never the bundle going into the Relay.
        if (p.isSecondaryUseActive() && p.getMainHandItem().is(ModRelay.ENDER_BUNDLE.get())) return;
        e.setCanceled(true);
        e.setCancellationResult(e.getHand() == InteractionHand.MAIN_HAND ? InteractionResult.sidedSuccess(e.getLevel().isClientSide) : InteractionResult.FAIL);
        if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getLevel() instanceof ServerLevel level)) return;
        ItemStack held = p.getMainHandItem();
        if (p.isSecondaryUseActive() && !held.isEmpty()) deposit(level, e.getPos(), p, held);
        else retrieve(level, e.getPos(), p);
    }

    private static int cap(Target t) {
        return t.scope() == Scope.COMMUNAL ? EndOverhaulConfig.relayCommunalStacks() : 27;
    }

    private static Container pool(ServerLevel level, Player p, Target t) {
        return t.scope() == Scope.COMMUNAL ? CommunalRelays.get(level.getServer()).pool(t.cell()) : p.getEnderChestInventory();
    }

    private static java.util.List<Integer> order(ServerLevel level, Player p, Target t) {
        return t.scope() == Scope.COMMUNAL ? CommunalRelays.get(level.getServer()).order(t.cell()) : p.getData(ModRelay.PERSONAL_ORDER);
    }

    private static String whose(Target t) {
        return t.scope() == Scope.COMMUNAL ? "domain" : "own";
    }

    /** Puts what {@code stack} holds into the Relay at {@code pos}; shrinks it by what went in. Returns how many. */
    public static int deposit(ServerLevel level, BlockPos pos, Player p, ItemStack stack) {
        Target t = scopeAt(level, pos);
        if (t.scope() == Scope.FALLEN) t = Target.PERSONAL; // a fallen domain's Relays are personal
        Container c = pool(level, p, t);
        int cap = cap(t), moved = RelayPool.deposit(c, stack, cap, order(level, p, t));
        String key = moved == 0 ? "full" : stack.isEmpty() ? "in" : "partly";
        p.displayClientMessage(Component.translatable("message.endoverhaul.relay." + key + "." + whose(t), RelayPool.used(c, cap), cap), true);
        if (moved > 0) level.playSound(null, pos, SoundEvents.ENDER_CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, 1.4F);
        return moved;
    }

    /** Hands the most recent stack from the Relay at {@code pos} to the player. Returns how many items. */
    public static int retrieve(ServerLevel level, BlockPos pos, Player p) {
        Target t = scopeAt(level, pos);
        Container c;
        java.util.List<Integer> order;
        int cap;
        String from;
        Container left = t.scope() == Scope.FALLEN ? CommunalRelays.get(level.getServer()).peek(t.cell()) : null;
        if (left != null && RelayPool.top(left, CommunalRelays.SLOTS) >= 0) { // what the fallen domain left in common
            c = left;
            order = CommunalRelays.get(level.getServer()).order(t.cell());
            cap = CommunalRelays.SLOTS;
            from = "fallen";
        } else {
            if (t.scope() == Scope.FALLEN) t = Target.PERSONAL;
            c = pool(level, p, t);
            order = order(level, p, t);
            cap = cap(t);
            from = whose(t);
        }
        int slot = RelayPool.latest(c, c.getContainerSize(), order); // a lowered cap limits deposits, never takes
        if (slot < 0) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.relay.empty." + from), true);
            return 0;
        }
        int given = handOver(p, c, slot, order, InteractionHand.MAIN_HAND);
        if (given == 0) {
            p.displayClientMessage(Component.translatable("message.endoverhaul.relay.hands"), true);
            return 0;
        }
        p.displayClientMessage(Component.translatable("message.endoverhaul.relay.out." + from, RelayPool.used(c, cap), cap), true);
        level.playSound(null, pos, SoundEvents.ENDER_CHEST_OPEN, SoundSource.BLOCKS, 0.5F, 1.4F);
        return given;
    }

    /**
     * Hands the stack in {@code slot} of {@code c} to the player: into {@code into} if that hand is empty, else into the
     * pack (a creative player only takes it into the empty hand). Shrinks the slot by what was given; returns how many.
     */
    public static int handOver(Player p, Container c, int slot, java.util.List<Integer> order, InteractionHand into) {
        ItemStack top = c.getItem(slot);
        int given;
        if (p.getItemInHand(into).isEmpty()) {
            p.setItemInHand(into, top.copy());
            given = top.getCount();
        } else if (p.hasInfiniteMaterials()) {
            given = 0; // creative add() voids what does not fit; hand over only into an empty hand
        } else {
            ItemStack s = top.copy();
            p.getInventory().add(s);
            given = top.getCount() - s.getCount();
        }
        if (given > 0) {
            c.setItem(slot, top.copyWithCount(top.getCount() - given));
            if (c.getItem(slot).isEmpty()) RelayPool.forget(order, slot);
            c.setChanged();
        }
        return given;
    }
}
