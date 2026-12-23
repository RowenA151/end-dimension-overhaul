package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Chorus harvest (Rowen, 2026-12-16): right-clicking a ripe chorus bud (a flower at its last age, of any type,
 * vanilla's included) pops its fruit and sets it back to a young bud, which ripens again. Done through the
 * right-click event, so vanilla's chorus growth is untouched; a hand holding a block still places it.
 */
public final class ChorusHarvest {
    private ChorusHarvest() {}

    public static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        if (e.getHand() != InteractionHand.MAIN_HAND || e.getEntity().isSecondaryUseActive() || e.getEntity().isSpectator()) return;
        if (!e.getEntity().mayBuild() || !e.getLevel().mayInteract(e.getEntity(), e.getPos())) return;
        if (e.getItemStack().getItem() instanceof BlockItem) return;
        Level level = e.getLevel();
        BlockPos pos = e.getPos();
        BlockState s = level.getBlockState(pos);
        if (!ripe(s)) return;
        if (!level.isClientSide) harvest(level, pos, s, e.getFace());
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    /** Whether {@code s} is a ripe bud of any chorus type. */
    public static boolean ripe(BlockState s) {
        return s.getBlock() instanceof ChorusFlowerBlock && ChorusType.of(s) != null && s.getValue(ChorusFlowerBlock.AGE) >= ChorusFlowerBlock.DEAD_AGE;
    }

    /** The fruit a bud gives: its type's, charged if Crawlers charged it, except an uncharged Crawler-tended stabilised bud, which gives plain fruit. */
    public static ItemStack fruit(BlockState s, int count) {
        ChorusType t = ChorusType.of(s);
        if (t == null) return ItemStack.EMPTY;
        if (ChargedChorus.charged(s)) return new ItemStack(ChargedChorus.fruit(t), count);
        if (t == ChorusType.STABLE && s.hasProperty(StabilisedChorusFlowerBlock.TENDED) && s.getValue(StabilisedChorusFlowerBlock.TENDED))
            return new ItemStack(Items.CHORUS_FRUIT, count);
        return new ItemStack(t.fruit(), count);
    }

    /** Pops the fruit of the ripe bud at {@code pos} and resets it; returns whether it did. Public for tests. */
    public static boolean harvest(Level level, BlockPos pos, BlockState s, net.minecraft.core.Direction face) {
        if (!ripe(s)) return false;
        int min = EndOverhaulConfig.harvestFruitMin(), max = Math.max(min, EndOverhaulConfig.harvestFruitMax());
        int n = min + level.random.nextInt(max - min + 1);
        if (n > 0) Block.popResourceFromFace(level, pos, face == null ? net.minecraft.core.Direction.UP : face, fruit(s, n));
        BlockState reset = s.setValue(ChorusFlowerBlock.AGE, Math.min(ChorusFlowerBlock.DEAD_AGE - 1, EndOverhaulConfig.harvestResetAge()));
        if (reset.hasProperty(ChargedChorus.CHARGED)) reset = reset.setValue(ChargedChorus.CHARGED, false);
        level.setBlock(pos, reset, Block.UPDATE_ALL);
        level.playSound(null, pos, ModSounds.CHORUS_PICK.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.playSound(null, pos, ModSounds.CHORUS_GROW.get(), SoundSource.BLOCKS, 0.6F, 1.4F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(reset));
        return true;
    }
}
