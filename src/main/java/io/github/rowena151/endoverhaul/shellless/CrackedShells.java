package io.github.rowena151.endoverhaul.shellless;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Shulker;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Cracked shells: a Decaying City's shulkers carry {@link ModShellless#CRACKED}, and each player who starts seeing one
 * is told, so the client draws the cracks over its shell.
 */
public final class CrackedShells {
    private CrackedShells() {}

    /** Server to client: the shulker with this entity id has a cracked shell. */
    public record Cracked(int entity) implements CustomPacketPayload {
        public static final Type<Cracked> TYPE = new Type<>(EndOverhaul.id("cracked_shell"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cracked> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Cracked::entity, Cracked::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** How far a split shulker lands from its parent at most (vanilla teleports it within 8 blocks). */
    private static final double SPLIT_RANGE = 9.0;

    public static boolean cracked(Shulker s) {
        return s.getData(ModShellless.CRACKED);
    }

    public static void crack(Shulker s) {
        s.setData(ModShellless.CRACKED, true);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Cracked.TYPE, Cracked.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                    var level = ctx.player().level();
                    if (level.getEntity(payload.entity()) instanceof Shulker s) crack(s);
                })));
        // A cracked shell drops as a Cracked Shulker Shell, not a whole one (whole shells key a Domain City's vaults).
        // Last of all the listeners, so shells another mod adds to a shulker's drops are swapped too.
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (net.neoforged.neoforge.event.entity.living.LivingDropsEvent e) -> {
            if (!(e.getEntity() instanceof Shulker s) || !cracked(s)) return;
            for (var drop : e.getDrops())
                if (drop.getItem().is(net.minecraft.world.item.Items.SHULKER_SHELL))
                    drop.setItem(new net.minecraft.world.item.ItemStack(ModShellless.CRACKED_SHELL.get(), drop.getItem().getCount()));
        });
        // A cracked shulker hit by its own kind's bullet splits like any other: the new one's shell is cracked too.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> {
            if (e.getLevel().isClientSide() || e.loadedFromDisk() || !(e.getEntity() instanceof Shulker born) || cracked(born)) return;
            for (Shulker near : e.getLevel().getEntitiesOfClass(Shulker.class, born.getBoundingBox().inflate(SPLIT_RANGE), o -> o != born && cracked(o)))
                if (near.getLastDamageSource() != null && near.getLastDamageSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.ShulkerBullet) {
                    crack(born);
                    return;
                }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof Shulker s && cracked(s) && e.getEntity() instanceof ServerPlayer p
                    && p.connection != null && p.connection.hasChannel(Cracked.TYPE))
                PacketDistributor.sendToPlayer(p, new Cracked(s.getId()));
        });
    }
}
