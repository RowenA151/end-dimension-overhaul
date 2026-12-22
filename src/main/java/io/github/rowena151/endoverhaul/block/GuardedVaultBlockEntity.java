package io.github.rowena151.endoverhaul.block;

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
 * A Guarded Vault's state: sealed while its guards live. The guards are the city's shulkers (shellless ones count:
 * a shulker that sheds is still a guard) within {@code cities.vaultGuardRadius} of it. A guard gone any other way,
 * unloaded or despawned, simply isn't there any more, so a vault never stays sealed for good. Once open it stays open
 * and gives each player one roll, like a Cracked Vault.
 */
public class GuardedVaultBlockEntity extends CrackedVaultBlockEntity {
    public GuardedVaultBlockEntity(BlockPos pos, BlockState state) {
        this(ModEnchanting.GUARDED_VAULT_ENTITY.get(), pos, state);
        setLoot(io.github.rowena151.endoverhaul.city.EndCities.DOMAIN_VAULT_LOOT);
    }

    protected GuardedVaultBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** This vault's living guards, or -1 if part of its area isn't loaded. The top vault counts its own kind of guard. */
    public int guardCount(ServerLevel level) {
        return guards(level, worldPosition);
    }

    /** What a player who tries it while it is chained is told. */
    public net.minecraft.network.chat.Component sealedMessage(ServerLevel level) {
        int n = guardCount(level);
        return n > 1 ? net.minecraft.network.chat.Component.translatable("message.endoverhaul.guarded_vault.sealed", n)
                : net.minecraft.network.chat.Component.translatable("message.endoverhaul.guarded_vault.sealed_one");
    }

    /** The area a vault's guards keep to. */
    public static AABB guardArea(BlockPos pos) {
        double r = EndOverhaulConfig.vaultGuardRadius();
        return new AABB(pos).inflate(r, Math.max(4, r * 0.75), r);
    }

    /** Living guards around {@code pos}, or -1 if part of the area's entities are not loaded (nothing can be told). */
    public static int guards(ServerLevel level, BlockPos pos) {
        AABB area = guardArea(pos);
        for (int cx = ((int) Math.floor(area.minX)) >> 4; cx <= ((int) Math.floor(area.maxX)) >> 4; cx++)
            for (int cz = ((int) Math.floor(area.minZ)) >> 4; cz <= ((int) Math.floor(area.maxZ)) >> 4; cz++)
                if (!level.areEntitiesLoaded(ChunkPos.asLong(cx, cz))) return -1;
        return level.getEntitiesOfClass(LivingEntity.class, area, GuardedVaultBlockEntity::isGuard).size();
    }

    public static boolean isGuard(LivingEntity e) {
        return e.isAlive() && (e instanceof Shulker || e instanceof io.github.rowena151.endoverhaul.shellless.ShelllessShulker);
    }

    /** Checks the guards: with none left (and the area loaded), the chains fall. Returns whether it is still sealed. */
    public boolean check(ServerLevel level) {
        BlockState state = getBlockState();
        if (!state.getValue(GuardedVaultBlock.SEALED)) return false;
        if (guardCount(level) != 0) return true;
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
