package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.registry.ModEndStone;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * What a {@link FirstUrnBlock} holds: a decorated pot's contents and loot table, under its own type so vanilla's pot isn't
 * drawn over it. A pot has one slot and loses every other stack its loot table rolls; an urn keeps them under the first,
 * spills them all when it breaks and hands a hopper the next once the first is out.
 */
public class FirstUrnBlockEntity extends DecoratedPotBlockEntity {
    /** What its loot table rolled beyond the one stack in its slot, in order. */
    private final List<ItemStack> under = new ArrayList<>();

    public FirstUrnBlockEntity(BlockPos pos, BlockState s) {
        super(pos, s);
    }

    @Override
    public BlockEntityType<?> getType() {
        return ModEndStone.FIRST_URN_BLOCK_ENTITY.get();
    }

    @Override
    public void unpackLootTable(@Nullable Player player) {
        ResourceKey<LootTable> key = getLootTable();
        if (key == null || !(level instanceof ServerLevel sl)) return;
        setLootTable(null);
        LootParams.Builder b = new LootParams.Builder(sl).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition));
        if (player != null) b.withLuck(player.getLuck()).withParameter(LootContextParams.THIS_ENTITY, player);
        under.clear();
        // a seed of 0 rolls at random, as in vanilla
        for (ItemStack s : sl.getServer().reloadableRegistries().getLootTable(key).getRandomItems(b.create(LootContextParamSets.CHEST), getLootTableSeed()))
            if (!s.isEmpty()) under.add(s);
        next();
        setChanged();
    }

    /** Moves the next stack up into an empty slot. */
    private void next() {
        if (!under.isEmpty() && super.getTheItem().isEmpty()) super.setTheItem(under.remove(0));
    }

    @Override
    public ItemStack splitTheItem(int amount) {
        ItemStack out = super.splitTheItem(amount);
        next();
        return out;
    }

    @Override
    public void setTheItem(ItemStack item) {
        super.setTheItem(item);
        next(); // taken out by a mod's pipe, say
    }

    @Override
    public void clearContent() {
        setLootTable(null);
        under.clear();
        super.clearContent();
    }

    /** Takes out all that lies under the first stack, for the urn to spill. */
    List<ItemStack> takeUnder() {
        List<ItemStack> out = List.copyOf(under);
        under.clear();
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (under.isEmpty()) return;
        ListTag list = new ListTag();
        for (ItemStack s : under) list.add(s.save(registries));
        tag.put("under", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        under.clear();
        for (Tag t : tag.getList("under", Tag.TAG_COMPOUND)) ItemStack.parse(registries, t).ifPresent(under::add);
    }
}
