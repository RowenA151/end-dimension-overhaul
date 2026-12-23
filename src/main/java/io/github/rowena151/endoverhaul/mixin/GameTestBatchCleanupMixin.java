package io.github.rowena151.endoverhaul.mixin;

import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On the game-test server only: every batch starts with no creature, item, cloud or other entity left over from the
 * batches before it. The runner never clears earlier batches' areas and lays the next batch out in the very next rows,
 * so a mote, a breath cloud or a wandering mob a finished test left behind (or one that drifted out of its test's
 * bounds) could reach into a later test; a test given a batch of its own to keep it apart from such neighbours got no
 * isolation from them. Players stay: tests own their mock players.
 *
 * <p>Every batch also starts at noon, with the clock stopped, in dry weather: the server starts at sunrise with the clock
 * running, and creatures that stop to watch the sun or look up at the rain don't do what a test waits for. A test that
 * needs another hour, a running clock or rain sets it itself.
 */
@Mixin(GameTestRunner.class)
public abstract class GameTestBatchCleanupMixin {
    @Shadow @Final ServerLevel level;

    @Inject(method = "runBatch", at = @At("HEAD"))
    private void endoverhaul$clearLeftovers(int index, CallbackInfo ci) {
        if (!(level.getServer() instanceof GameTestServer)) return; // never a real world (/test in a save)
        java.util.List<Entity> left = new java.util.ArrayList<>();
        for (Entity e : level.getAllEntities()) if (e != null && !(e instanceof Player)) left.add(e);
        for (Entity e : left) if (!e.isRemoved()) e.discard();
        level.setDayTime(6000);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0);
        level.setThunderLevel(0);
    }
}
