package io.github.rowena151.endoverhaul.entity;

import net.minecraft.world.entity.Entity;

/**
 * The Threshold Keeper and its companions (the Chainbound Crawler and the Shellward): allies, so none of them targets
 * another (vanilla's targeting skips {@code isAlliedTo}), the Keeper's sweep and slam pass over them, and a stray blow
 * between them rallies no one.
 */
public interface KeeperAlly {
    static boolean allied(Entity a, Entity b) {
        return a instanceof KeeperAlly && b instanceof KeeperAlly;
    }
}
