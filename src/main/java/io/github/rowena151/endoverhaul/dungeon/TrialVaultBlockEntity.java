package io.github.rowena151.endoverhaul.dungeon;

import io.github.rowena151.endoverhaul.anim.TrialPose;
import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.registry.ModDungeons;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The players a Trial Vault owes one opening each (handed over by its core on a clear) and what their run was: its
 * theme's loot table, the common one, the keyed one on top for a keyed run, and a player's first-ever clear's Threshold
 * Key ({@code dungeons.firstClearKey}). A free-standing arena's vault pays no Threshold Key at all
 * ({@code dungeons.wildPaysKeys}): the way to the dragon is earned past the satellites' gates.
 */
public class TrialVaultBlockEntity extends BlockEntity {
    /** @param until the game tick the player's wait at this dungeon ends @param prizes what it may pay them, to show */
    private record Owed(String theme, boolean keyed, boolean keys, boolean swift, long until, List<Item> prizes) {}

    private final Map<UUID, Owed> owed = new LinkedHashMap<>();
    /** Players who took their opening: the game tick their dungeon is no longer spent (the box stands empty for them until then). */
    private final Map<UUID, Long> paid = new LinkedHashMap<>();
    /** What it may hold, shown one after another ({@link TrialPrizes}; its core says what). */
    private List<Item> prizes = List.of();
    /** Client only: the doors', lamp's and lights' eased pose. */
    public final TrialPose.State drawn = new TrialPose.State();

    public TrialVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModDungeons.TRIAL_VAULT_ENTITY.get(), pos, state);
    }

    /** What this vault means to {@code viewer} at {@code now} (null: to anyone). */
    public TrialPose.VaultLook look(UUID viewer, long now) {
        return TrialPose.vault(viewer != null && owed.containsKey(viewer), viewer != null && paid.getOrDefault(viewer, 0L) > now);
    }

    public boolean owes(UUID player) {
        return owed.containsKey(player);
    }

    /** What to show {@code viewer} (null: anyone): what their own run may pay while it owes them, else what one here could. */
    public List<Item> prizes(@Nullable UUID viewer) {
        if (DungeonConfig.prizesShown() == 0) return List.of();
        Owed o = viewer == null ? null : owed.get(viewer);
        return o != null && !o.prizes().isEmpty() ? o.prizes() : prizes;
    }

    /** What a run at its core could pay out of here. */
    public void show(List<Item> prizes) {
        if (prizes.equals(this.prizes)) return;
        this.prizes = List.copyOf(prizes);
        sync();
    }

    /** The vault owes each of {@code players} one opening for a run of {@code theme} (keyed or not); {@code keys}: Threshold Keys may be in it; {@code swift}: cleared with much of the clock left. */
    public void owe(Collection<UUID> players, String theme, boolean keyed, boolean keys, boolean swift) {
        long until = (level == null ? 0 : level.getGameTime()) + DungeonConfig.cooldownTicks();
        List<Item> won = level instanceof ServerLevel sl ? TrialPrizes.ofRun(sl, theme, keyed, keys) : List.of();
        for (UUID p : players) {
            owed.put(p, new Owed(theme, keyed, keys, swift, until, won));
            paid.remove(p);
        }
        update();
    }

    /** {@code player} right-clicks the vault: pays them once if it owes them, else says how to earn it. True if it paid. */
    public boolean open(ServerPlayer player) {
        if (!(level instanceof ServerLevel sl)) return false;
        Owed o = owed.remove(player.getUUID());
        if (o == null) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.dungeon.vault.empty"), true);
            sl.playSound(null, worldPosition, ModSounds.VAULT_REFUSE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            return false;
        }
        paid.values().removeIf(until -> until <= sl.getGameTime());
        paid.put(player.getUUID(), o.until());
        Direction face = getBlockState().hasProperty(TrialVaultBlock.FACING) ? getBlockState().getValue(TrialVaultBlock.FACING) : Direction.NORTH;
        eject(sl, worldPosition, face, rewards(sl, worldPosition, player, o.theme(), o.keyed(), o.keys(), o.swift()));
        sl.playSound(null, worldPosition, ModSounds.VAULT_OPEN.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        update();
        return true;
    }

    /** The vault was broken: whatever it still owes spills out, each fighter's share for that fighter alone to pick up, and waits for them. */
    void broken(ServerLevel sl) {
        owed.forEach((id, o) -> {
            ServerPlayer player = sl.getServer().getPlayerList().getPlayer(id);
            for (ItemEntity e : eject(sl, worldPosition, Direction.UP, rewards(sl, worldPosition, player, o.theme(), o.keyed(), o.keys(), o.swift()))) {
                e.setTarget(id);
                e.setUnlimitedLifetime();
                e.setInvulnerable(true);
            }
        });
        owed.clear();
    }

    /** What one opening pays {@code player} (null: someone who is not here, whose first-clear key waits for their next clear): the theme's table, the common one, the keyed one for a keyed run, a first-clear key; without {@code keys}, no Threshold Key from any of them. */
    public static List<ItemStack> rewards(ServerLevel sl, BlockPos at, @Nullable ServerPlayer player, String theme, boolean keyed, boolean keys) {
        return rewards(sl, at, player, theme, keyed, keys, false);
    }

    /** As above; {@code swift}: the theme's table is rolled once more. */
    public static List<ItemStack> rewards(ServerLevel sl, BlockPos at, @Nullable ServerPlayer player, String theme, boolean keyed, boolean keys, boolean swift) {
        List<ItemStack> out = new ArrayList<>();
        LootParams.Builder with = new LootParams.Builder(sl).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(at));
        if (player != null) with.withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck());
        LootParams params = with.create(LootContextParamSets.VAULT);
        String themeLoot = DungeonThemes.byId(theme).map(ThemeTable.Theme::loot).orElse("");
        for (String table : new String[] {themeLoot, swift ? themeLoot : "", DungeonConfig.commonLoot(), keyed ? DungeonConfig.keyedLoot() : ""}) {
            ResourceLocation id = table.isEmpty() ? null : ResourceLocation.tryParse(table);
            if (id == null) continue;
            LootTable lt = sl.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
            out.addAll(lt.getRandomItems(params));
        }
        if (!keys) {
            out.removeIf(DungeonKeys::opensDragonPortal);
            return out;
        }
        if (player != null && DungeonConfig.firstClearKey() && !player.getData(ModDungeons.FIRST_KEY_GIVEN.get())) {
            player.setData(ModDungeons.FIRST_KEY_GIVEN.get(), Boolean.TRUE);
            out.add(new ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.TRIAL_KEY.get()));
        }
        return out;
    }

    /** Pops {@code items} out of the block at {@code at} through its {@code face}, like a vault; returns them as they fly. */
    public static List<ItemEntity> eject(ServerLevel sl, BlockPos at, Direction face, List<ItemStack> items) {
        List<ItemEntity> popped = new ArrayList<>();
        Vec3 out = Vec3.atCenterOf(at).add(face.getStepX() * 0.7, face == Direction.UP ? 0.7 : 0.0, face.getStepZ() * 0.7);
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            ItemEntity e = new ItemEntity(sl, out.x, out.y, out.z, s);
            e.setDeltaMovement(face.getStepX() * 0.1 + (sl.random.nextDouble() - 0.5) * 0.05, 0.15, face.getStepZ() * 0.1 + (sl.random.nextDouble() - 0.5) * 0.05);
            e.setDefaultPickUpDelay();
            sl.addFreshEntity(e);
            popped.add(e);
        }
        sl.playSound(null, at, ModSounds.VAULT_GIVE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        return popped;
    }

    private void update() {
        if (level instanceof ServerLevel sl) {
            BlockState s = getBlockState();
            boolean ready = !owed.isEmpty();
            if (s.hasProperty(TrialVaultBlock.READY) && s.getValue(TrialVaultBlock.READY) != ready)
                sl.setBlock(worldPosition, s.setValue(TrialVaultBlock.READY, ready), 3);
        }
        sync();
    }

    /** Tells the clients round the block: what they draw follows this data ({@code client.TrialVaultRenderer}). */
    private void sync() {
        setChanged();
        if (level instanceof ServerLevel sl) sl.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        owed.forEach((id, o) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("player", id);
            e.putString("theme", o.theme());
            e.putBoolean("keyed", o.keyed());
            e.putLong("until", o.until());
            e.putBoolean("keys", o.keys());
            e.putBoolean("swift", o.swift());
            e.put("prizes", ids(o.prizes()));
            list.add(e);
        });
        tag.put("owed", list);
        ListTag done = new ListTag();
        paid.forEach((id, until) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("player", id);
            e.putLong("until", until);
            done.add(e);
        });
        tag.put("paid", done);
        tag.put("prizes", ids(prizes));
    }

    private static ListTag ids(List<Item> items) {
        ListTag out = new ListTag();
        for (Item i : items) out.add(StringTag.valueOf(BuiltInRegistries.ITEM.getKey(i).toString()));
        return out;
    }

    private static List<Item> items(ListTag ids) {
        return ids.stream().map(t -> ResourceLocation.tryParse(t.getAsString())).filter(i -> i != null && BuiltInRegistries.ITEM.containsKey(i)).<Item>map(BuiltInRegistries.ITEM::get).toList();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owed.clear();
        for (Tag t : tag.getList("owed", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            if (e.hasUUID("player")) owed.put(e.getUUID("player"), new Owed(e.getString("theme"), e.getBoolean("keyed"), e.getBoolean("keys"), e.getBoolean("swift"), e.getLong("until"), items(e.getList("prizes", Tag.TAG_STRING))));
        }
        prizes = items(tag.getList("prizes", Tag.TAG_STRING));
        paid.clear();
        for (Tag t : tag.getList("paid", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            if (e.hasUUID("player")) paid.put(e.getUUID("player"), e.getLong("until"));
        }
    }
}
