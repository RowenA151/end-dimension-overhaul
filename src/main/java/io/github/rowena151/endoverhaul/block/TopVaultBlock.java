package io.github.rowena151.endoverhaul.block;

import com.mojang.serialization.MapCodec;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Domain City's top vault (ecosystem v2, the Custodian): a Guarded Vault in the top room of the city's tallest tower,
 * with the city's best table and a guaranteed Void Enchantment. It is chained while its guards live (see
 * {@link TopVaultBlockEntity#isTopGuard}); then it opens by hand, once for each player. A dead city cracks it open.
 */
public class TopVaultBlock extends GuardedVaultBlock {
    public static final MapCodec<TopVaultBlock> CODEC = simpleCodec(TopVaultBlock::new);

    public TopVaultBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TopVaultBlockEntity(pos, state);
    }

    @Override
    protected BlockEntityType<? extends GuardedVaultBlockEntity> entityType() {
        return ModEnchanting.TOP_VAULT_ENTITY.get();
    }
}
