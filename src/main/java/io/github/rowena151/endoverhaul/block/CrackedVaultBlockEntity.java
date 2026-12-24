package io.github.rowena151.endoverhaul.block;

import io.github.rowena151.endoverhaul.dungeon.Tune;
import io.github.rowena151.endoverhaul.dungeon.WarrenTune;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** The players a cracked vault has already opened for, and the loot it holds. */
public class CrackedVaultBlockEntity extends BlockEntity {
    public static final ResourceKey<LootTable> DEFAULT_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            io.github.rowena151.endoverhaul.EndOverhaul.id("vault/decaying_city"));

    private final Set<UUID> opened = new HashSet<>();
    private ResourceKey<LootTable> loot = DEFAULT_LOOT;
    /** What must be played before it opens for anyone; null for a vault that waits for nothing. */
    private WarrenTune tune;

    public CrackedVaultBlockEntity(BlockPos pos, BlockState state) {
        this(ModEnchanting.CRACKED_VAULT_ENTITY.get(), pos, state);
    }

    protected CrackedVaultBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Players this vault already opened for (a decayed Guarded Vault hands its list to the Cracked Vault left in its place). */
    public Set<UUID> openedFor() {
        return Set.copyOf(opened);
    }

    public void addOpened(java.util.Collection<UUID> players) {
        opened.addAll(players);
        setChanged();
    }

    public void setLoot(ResourceKey<LootTable> loot) {
        this.loot = loot;
        setChanged();
    }

    /** The loot table it rolls. */
    public ResourceKey<LootTable> loot() {
        return loot;
    }

    public WarrenTune tune() {
        return tune;
    }

    public void setTune(WarrenTune tune) {
        this.tune = tune;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrackedVaultBlockEntity v) {
        if (v.tune != null && level instanceof ServerLevel sl) v.tune.tick(sl, pos, state.getValue(CrackedVaultBlock.FACING), v);
    }

    public boolean hasOpenedFor(UUID player) {
        return opened.contains(player);
    }

    /** Opens once for {@code player}: rolls the loot and ejects it out of the front. */
    public void open(ServerLevel level, ServerPlayer player, Direction facing) {
        if (tune != null) {
            tune.refuse(level, worldPosition);
            player.displayClientMessage(Component.translatable("message.endoverhaul.cracked_vault.tune"), true);
            return;
        }
        if (!opened.add(player.getUUID())) {
            level.playSound(null, worldPosition, ModSounds.VAULT_REFUSE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            player.displayClientMessage(Component.translatable("message.endoverhaul.cracked_vault.empty"), true);
            return;
        }
        setChanged();
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                .withLuck(player.getLuck()).withParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.VAULT);
        var items = level.getServer().reloadableRegistries().getLootTable(loot).getRandomItems(params);
        Vec3 out = Vec3.atCenterOf(worldPosition).relative(facing, 0.7);
        for (ItemStack stack : items) {
            ItemEntity e = new ItemEntity(level, out.x, out.y, out.z, stack);
            e.setDeltaMovement(facing.getStepX() * 0.12, 0.2, facing.getStepZ() * 0.12);
            e.setDefaultPickUpDelay();
            level.addFreshEntity(e);
        }
        level.playSound(null, worldPosition, ModSounds.VAULT_OPEN.get(), SoundSource.BLOCKS, 1.0F, 0.9F);
        level.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), out.x, out.y, out.z, 16, 0.2, 0.2, 0.2, 0.03);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (UUID id : opened) list.add(NbtUtils.createUUID(id));
        tag.put("opened", list);
        tag.putString("loot", loot.location().toString());
        if (tune != null) {
            tag.putIntArray("tune", tune.notes());
            tag.putBoolean("played", tune.played());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        opened.clear();
        for (Tag t : tag.getList("opened", Tag.TAG_INT_ARRAY)) opened.add(NbtUtils.loadUUID(t));
        int[] notes = tag.getIntArray("tune");
        tune = notes.length == Tune.NOTES ? new WarrenTune(notes, tag.getBoolean("played")) : null;
        if (tag.contains("loot")) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("loot"));
            if (id != null) loot = ResourceKey.create(Registries.LOOT_TABLE, id);
        }
    }
}
