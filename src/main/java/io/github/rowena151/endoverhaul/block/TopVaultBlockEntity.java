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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;

/**
 * The top vault's state. A Domain City's top vault is kept by its Custodian (docs/19): it remembers which one, and
 * stays chained until that Custodian is recorded dead ({@link io.github.rowena151.endoverhaul.custodian.CustodianRecord}),
 * wherever it died, so luring it away opens nothing. A top vault with no Custodian (one placed by hand, or with
 * {@code custodian.enabled} off) waits instead on the living creatures of the {@code endoverhaul:top_vault_guards}
 * entity tag within the guard area: the city's shulkers, as for every Guarded Vault.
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
        return loaded(level, area.inflate(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardStray())) ? level.getEntitiesOfClass(LivingEntity.class, area, TopVaultBlockEntity::isTopGuard).size() : -1;
    }

    /** The Custodian that keeps this vault; null if it is guarded the old way, by the creatures round it. */
    @javax.annotation.Nullable
    private java.util.UUID custodian;

    /** Binds this vault to its Custodian (world gen, when the city places it). */
    public void bindCustodian(java.util.UUID id) {
        custodian = id;
        setChanged();
    }

    @javax.annotation.Nullable
    public java.util.UUID custodian() {
        return custodian;
    }

    @Override
    public int guardCount(ServerLevel level) {
        if (custodian != null) return io.github.rowena151.endoverhaul.custodian.CustodianRecord.get(level.getServer()).slain(custodian) ? 0 : 1;
        return super.guardCount(level);
    }

    @Override
    protected boolean keeps(LivingEntity e) {
        return isTopGuard(e);
    }

    /** Its Custodian alone holds it, to the death. */
    @Override
    protected boolean holds(int left) {
        return custodian != null ? left != 0 : super.holds(left);
    }

    @Override
    public net.minecraft.network.chat.Component sealedMessage(ServerLevel level) {
        return custodian != null ? net.minecraft.network.chat.Component.translatable("message.endoverhaul.top_vault.custodian") : super.sealedMessage(level);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (custodian != null) tag.putUUID("custodian", custodian);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        custodian = tag.hasUUID("custodian") ? tag.getUUID("custodian") : null;
    }
}
