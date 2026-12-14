package io.github.rowena151.endoverhaul.mixin;

import java.util.Set;
import java.util.UUID;
import net.minecraft.world.level.block.entity.vault.VaultServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Who a vault has already rewarded, for the first-opener loot condition. */
@Mixin(VaultServerData.class)
public interface VaultServerDataInvoker {
    @Invoker("getRewardedPlayers")
    Set<UUID> endoverhaul$rewardedPlayers();
}
