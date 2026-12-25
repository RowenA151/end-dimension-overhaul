package io.github.rowena151.endoverhaul.mixin;

import io.github.rowena151.endoverhaul.first.VillageSculk;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.SculkCatalystBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Sculk Catalyst by a First well (T19) does not take the dying's XP, as vanilla's would: those orbs are the
 * Gatherers' to carry and the players' to keep. It feeds on what the First pour into the well instead (VillageSculk).
 * Nor does any catalyst take the XP of a player an Onlooker sees die: that is set into a stone (docs/19). Nor of
 * one whose Gathered Heart keeps it, nor that of a boss somebody called: that is theirs (docs/25).
 */
@Mixin(SculkCatalystBlockEntity.CatalystListener.class)
public abstract class SculkCatalystWellMixin {
    @Shadow
    @Final
    private PositionSource positionSource;

    @Inject(method = "handleGameEvent", at = @At("HEAD"), cancellable = true)
    private void endoverhaul$wellCatalyst(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 pos,
            CallbackInfoReturnable<Boolean> cir) {
        if (!event.is(GameEvent.ENTITY_DIE)) return;
        if (context.sourceEntity() instanceof net.minecraft.server.level.ServerPlayer p && (io.github.rowena151.endoverhaul.onlooker.KeptXp.witness(level, p) != null || io.github.rowena151.endoverhaul.boss.HeartKeep.keeps(p))
                || context.sourceEntity() instanceof io.github.rowena151.endoverhaul.boss.SummonedBoss) {
            cir.setReturnValue(false);
            return;
        }
        positionSource.getPosition(level).ifPresent(p -> {
            if (VillageSculk.byWell(level, net.minecraft.core.BlockPos.containing(p))) cir.setReturnValue(false);
        });
    }
}
