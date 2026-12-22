package io.github.rowena151.endoverhaul.shellless;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.item.Items;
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
        // A cracked shell mostly breaks up: each shell it would drop is kept only at shellless.shellChance.
        // Last of all the listeners, so shells another mod adds to a shulker's drops are thinned too.
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (net.neoforged.neoforge.event.entity.living.LivingDropsEvent e) -> {
            if (!(e.getEntity() instanceof Shulker s) || !cracked(s)) return;
            double keep = EndOverhaulConfig.shelllessShellChance();
            e.getDrops().removeIf(drop -> {
                if (!drop.getItem().is(Items.SHULKER_SHELL)) return false;
                int kept = 0;
                for (int i = 0; i < drop.getItem().getCount(); i++) if (s.getRandom().nextDouble() < keep) kept++;
                if (kept > 0) drop.setItem(drop.getItem().copyWithCount(kept));
                return kept == 0;
            });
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
