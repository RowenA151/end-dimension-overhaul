package io.github.rowena151.endoverhaul.guide;

import io.github.rowena151.endoverhaul.config.GuideConfig;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Hands each player the guide once, the first time they join a world (config {@code guide.giveOnFirstJoin}). The mark
 * sits in the player's persisted data, so it survives death and is kept per world.
 */
public final class GuideGift {
    private GuideGift() {}

    static final String MARK = "endoverhaul_guide_given";

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            // Not game tests' mock players (their connection is an embedded channel): tests count on an empty hand.
            if (e.getEntity() instanceof ServerPlayer p && !(p.connection.getConnection().channel() instanceof io.netty.channel.embedded.EmbeddedChannel)) give(p);
        });
    }

    /** Gives the guide if this player never had it from the gift; true if it did. */
    public static boolean give(ServerPlayer p) {
        if (!GuideConfig.giveOnFirstJoin()) return false;
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(MARK)) return false;
        persisted.putBoolean(MARK, true);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        ItemStack book = new ItemStack(ModItems.END_GUIDE.get());
        if (!p.getInventory().add(book)) p.drop(book, false);
        return true;
    }
}
