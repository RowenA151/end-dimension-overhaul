package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * A Guarded Vault's state: sealed while its guards live. The guards are the city's shulkers (shellless ones count: a
 * shulker that sheds is still a guard) within {@code cities.vaultGuardRadius} of it. The first time all of them are
 * loaded it takes their names, and only those count from then on: one that drifts in from another room later is none of
 * its business. When the chains fall is {@link VaultGuards}' to say. One that slips or is led into the next room still
 * counts, out to {@code cities.vaultGuardStray}. A guard gone any other way, farther off, unloaded or despawned, simply isn't there any more, so a vault never stays sealed for good. Once open it stays open and gives
 * each player one roll, like a Cracked Vault.
 */
public class GuardedVaultBlockEntity extends CrackedVaultBlockEntity {
    public GuardedVaultBlockEntity(BlockPos pos, BlockState state) {
        this(ModEnchanting.GUARDED_VAULT_ENTITY.get(), pos, state);
        setLoot(io.github.rowena151.endoverhaul.city.EndCities.DOMAIN_VAULT_LOOT);
    }

    protected GuardedVaultBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The guards it was given, taken down once; null until all of its area was loaded. */
    @javax.annotation.Nullable
    private java.util.Set<java.util.UUID> roster;

    /** Whether {@code e} is of the kind that keeps this vault. */
    protected boolean keeps(LivingEntity e) {
        return isGuard(e);
    }

    /** This vault's guards that are still there, or -1 if part of its area isn't loaded. */
    public int guardCount(ServerLevel level) {
        AABB area = guardArea(worldPosition), stray = area.inflate(EndOverhaulConfig.vaultGuardStray());
        if (!loaded(level, stray)) return -1;
        if (roster == null) {
            var found = new java.util.LinkedHashSet<java.util.UUID>();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, this::keeps)) {
                found.add(e.getUUID());
                watch(e, worldPosition);
            }
            roster = found;
            setChanged();
        }
        int left = 0;
        for (java.util.UUID id : roster)
            if (level.getEntity(id) instanceof LivingEntity e && keeps(e) && stray.intersects(e.getBoundingBox())) left++;
        return left;
    }

    /** How many guards it was given; 0 until it has taken them down. */
    public int guardsAtMost() {
        return roster == null ? 0 : roster.size();
    }

    /** Whether the chains hold with {@code left} guards there ({@link #guardCount}). */
    protected boolean holds(int left) {
        return left < 0 || !EndOverhaulConfig.vaultGuards().opens(guardsAtMost(), left);
    }

    private static final String WATCHED = EndOverhaul.MODID + ":vaults_kept";

    /** Notes on a guard which vaults have its name, so that they learn of it when it becomes another creature. */
    private static void watch(LivingEntity e, BlockPos vault) {
        long[] kept = e.getPersistentData().getLongArray(WATCHED);
        for (long k : kept) if (k == vault.asLong()) return;
        kept = java.util.Arrays.copyOf(kept, kept.length + 1);
        kept[kept.length - 1] = vault.asLong();
        e.getPersistentData().putLongArray(WATCHED, kept);
    }

    /** A guard sheds its shell or finds a new one: the same guard under another name. */
    public static void onConvert(net.neoforged.neoforge.event.entity.living.LivingConversionEvent.Post event) {
        LivingEntity was = event.getEntity(), is = event.getOutcome();
        if (!(was.level() instanceof ServerLevel level)) return;
        for (long at : was.getPersistentData().getLongArray(WATCHED)) {
            BlockPos pos = BlockPos.of(at);
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof GuardedVaultBlockEntity v && v.roster != null && v.roster.remove(was.getUUID())) {
                v.roster.add(is.getUUID());
                watch(is, pos);
                v.setChanged();
            }
        }
    }

    /** What a player who tries it while it is chained is told: how many more must fall. */
    public net.minecraft.network.chat.Component sealedMessage(ServerLevel level) {
        int left = guardCount(level);
        int n = left < 0 ? 1 : EndOverhaulConfig.vaultGuards().toFall(guardsAtMost(), left);
        return n > 1 ? net.minecraft.network.chat.Component.translatable("message.endoverhaul.guarded_vault.sealed", n)
                : net.minecraft.network.chat.Component.translatable("message.endoverhaul.guarded_vault.sealed_one");
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (roster == null) return;
        var list = new net.minecraft.nbt.ListTag();
        for (java.util.UUID id : roster) list.add(net.minecraft.nbt.NbtUtils.createUUID(id));
        tag.put("guards", list);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        roster = null;
        if (!tag.contains("guards", net.minecraft.nbt.Tag.TAG_LIST)) return;
        roster = new java.util.LinkedHashSet<>();
        for (net.minecraft.nbt.Tag id : tag.getList("guards", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) roster.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
    }

    /** The area a vault's guards keep to. */
    public static AABB guardArea(BlockPos pos) {
        double r = EndOverhaulConfig.vaultGuardRadius();
        return new AABB(pos).inflate(r, Math.max(4, r * 0.75), r);
    }

    /** Living guards around {@code pos}, or -1 if part of the area's entities are not loaded (nothing can be told). */
    public static int guards(ServerLevel level, BlockPos pos) {
        AABB area = guardArea(pos);
        return loaded(level, area.inflate(EndOverhaulConfig.vaultGuardStray())) ? level.getEntitiesOfClass(LivingEntity.class, area, GuardedVaultBlockEntity::isGuard).size() : -1;
    }

    /** Whether the creatures of all of {@code area} are loaded. */
    protected static boolean loaded(ServerLevel level, AABB area) {
        for (int cx = ((int) Math.floor(area.minX)) >> 4; cx <= ((int) Math.floor(area.maxX)) >> 4; cx++)
            for (int cz = ((int) Math.floor(area.minZ)) >> 4; cz <= ((int) Math.floor(area.maxZ)) >> 4; cz++)
                if (!level.areEntitiesLoaded(ChunkPos.asLong(cx, cz))) return false;
        return true;
    }

    public static boolean isGuard(LivingEntity e) {
        return e.isAlive() && (e instanceof Shulker || e instanceof io.github.rowena151.endoverhaul.shellless.ShelllessShulker);
    }

    /** Checks the guards: with enough of them gone (and the area loaded), the chains fall. Returns whether it is still sealed. */
    public boolean check(ServerLevel level) {
        BlockState state = getBlockState();
        if (!state.getValue(GuardedVaultBlock.SEALED)) return false;
        if (holds(guardCount(level))) return true;
        level.setBlock(worldPosition, state.setValue(GuardedVaultBlock.SEALED, false), Block.UPDATE_ALL);
        level.playSound(null, worldPosition, ModSounds.CHAIN_SNAP.get(), SoundSource.BLOCKS, 1.2F, 1.0F);
        level.playSound(null, worldPosition, ModSounds.VAULT_OPEN.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 24, 0.4, 0.4, 0.4, 0.05);
        return false;
    }

    static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, GuardedVaultBlockEntity v) {
        if (level instanceof ServerLevel sl && state.getValue(GuardedVaultBlock.SEALED) && (sl.getGameTime() + pos.asLong()) % 20 == 0) v.check(sl);
    }
}
