package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.relay.EnderRelays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a Relay shows, never what it holds: the fill of the store everybody shares here (a living domain's, or what a fallen
 * one left), or that each viewer sees their own, which the client knows already ({@code RelayView.Fill}).
 */
public class EnderRelayBlockEntity extends BlockEntity {
    /** No shared store here: every viewer sees their own. */
    public static final int OWN = -1;
    /** Ticks between looks at the shared store, which players fill and empty at other Relays. */
    private static final int EVERY = 20;
    private int shared = OWN;
    private boolean looked;
    /** Client side: the drawing's own state. */
    public final Drawn drawn = new Drawn();

    /** The fill as drawn (it eases to the real one) and when it was drawn last. */
    public static final class Drawn {
        public float fill = -1F, time;
    }

    public EnderRelayBlockEntity(BlockPos pos, BlockState state) {
        super(ModRelay.ENDER_RELAY_BE.get(), pos, state);
    }

    /** The shared store's fill in thousandths ({@code RelayFill}), or {@link #OWN}. */
    public int shared() {
        return shared;
    }

    static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, EnderRelayBlockEntity be) {
        if (!be.looked || (level.getGameTime() + pos.hashCode()) % EVERY == 0) be.look((ServerLevel) level);
    }

    /** Looks at the shared store again and tells the clients if it changed. */
    public void look(ServerLevel level) {
        looked = true;
        int now = EnderRelays.sharedFill(level, worldPosition);
        if (now == shared) return;
        shared = now;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt("shared", shared);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shared = tag.contains("shared") ? tag.getInt("shared") : OWN; // only ever in an update from the server, never saved
    }
}
