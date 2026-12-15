package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;

/**
 * The top vault's state. Its guards are the living creatures of the {@code endoverhaul:top_vault_guards} entity tag
 * within the guard area: today the city's shulkers (shelled or not), as for every Guarded Vault. This tag is the hook
 * for the Custodian: put it in the tag (and take the shulkers out) and the top vault waits on the Custodian alone.
 */
public class TopVaultBlockEntity extends GuardedVaultBlockEntity {
    public static final TagKey<EntityType<?>> TOP_VAULT_GUARDS = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("top_vault_guards"));
    public static final ResourceKey<LootTable> TOP_VAULT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/end_city_top"));

    public TopVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModEnchanting.TOP_VAULT_ENTITY.get(), pos, state);
        setLoot(TOP_VAULT_LOOT);
    }

    /** Whether {@code e} keeps a top vault shut: alive and of the guard tag. */
    public static boolean isTopGuard(LivingEntity e) {
        return e.isAlive() && e.getType().is(TOP_VAULT_GUARDS);
    }

    /** Living top-vault guards around {@code pos}, or -1 if part of the area's entities are not loaded. */
    public static int topGuards(ServerLevel level, BlockPos pos) {
        AABB area = guardArea(pos);
        for (int cx = ((int) Math.floor(area.minX)) >> 4; cx <= ((int) Math.floor(area.maxX)) >> 4; cx++)
            for (int cz = ((int) Math.floor(area.minZ)) >> 4; cz <= ((int) Math.floor(area.maxZ)) >> 4; cz++)
                if (!level.areEntitiesLoaded(ChunkPos.asLong(cx, cz))) return -1;
        return level.getEntitiesOfClass(LivingEntity.class, area, TopVaultBlockEntity::isTopGuard).size();
    }

    @Override
    public int guardCount(ServerLevel level) {
        return topGuards(level, worldPosition);
    }
}
