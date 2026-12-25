package io.github.rowena151.endoverhaul.boss;

import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import org.jetbrains.annotations.NotNull;

/** Where each player's {@link GatheredHeartBlock} stands, and what sends their things there as they die. */
public final class HeartKeep extends SavedData {
    private static final String NAME = "endoverhaul_gathered_hearts";
    private final Map<UUID, GlobalPos> hearts = new HashMap<>();

    public static HeartKeep get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(HeartKeep::new, HeartKeep::load, null), NAME);
    }

    static void register() {
        // last: whatever another mod adds to the drops comes along, and whoever keeps them itself has already done so
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HeartKeep::onDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HeartKeep::onExperience);
    }

    public void put(UUID owner, ServerLevel level, BlockPos pos) {
        hearts.put(owner, GlobalPos.of(level.dimension(), pos.immutable()));
        setDirty();
    }

    void forget(UUID owner, ServerLevel level, BlockPos pos) {
        if (isAt(owner, level, pos)) {
            hearts.remove(owner);
            setDirty();
        }
    }

    /** Whether {@code owner}'s things would go to {@code pos}. */
    public boolean isAt(UUID owner, ServerLevel level, BlockPos pos) {
        return GlobalPos.of(level.dimension(), pos).equals(hearts.get(owner));
    }

    /** The heart {@code player}'s things go to, if it still stands. It loads the place it is in. */
    @Nullable
    private static GatheredHeartBlock.Entity of(ServerPlayer player) {
        if (!BossConfig.heartKeeps() || player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return null;
        HeartKeep all = get(player.server);
        GlobalPos at = all.hearts.get(player.getUUID());
        if (at == null) return null;
        ServerLevel level = player.server.getLevel(at.dimension());
        if (level != null && level.getBlockEntity(at.pos()) instanceof GatheredHeartBlock.Entity e && player.getUUID().equals(e.owner())) return e;
        all.hearts.remove(player.getUUID()); // it went without a word: a world edited, a dimension gone
        all.setDirty();
        return null;
    }

    /** Whether what {@code player} drops in death goes to a heart of theirs. */
    public static boolean keeps(ServerPlayer player) {
        return of(player) != null;
    }

    private static void onDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getDrops().isEmpty()) return;
        GatheredHeartBlock.Entity heart = of(p);
        if (heart == null || !(heart.getLevel() instanceof ServerLevel there)) return;
        heart.take(List.copyOf(e.getDrops()).stream().map(ItemEntity::getItem).toList(), 0);
        e.getDrops().clear();
        BlockPos at = heart.getBlockPos();
        there.playSound(null, at, ModSounds.GATHERED_HEART_TAKE.get(), SoundSource.BLOCKS, 1.2F, 1);
        p.serverLevel().playSound(null, p.blockPosition(), ModSounds.GATHERED_HEART_TAKE.get(), SoundSource.PLAYERS, 0.8F, 1.1F);
        p.serverLevel().sendParticles(ModWeather.VOID_SPARK.get(), p.getX(), p.getY(0.5), p.getZ(), 24, 0.3, 0.6, 0.3, 0.04);
        p.sendSystemMessage(Component.translatable("message.endoverhaul.gathered_heart.kept", at.getX(), at.getY(), at.getZ()));
    }

    private static void onExperience(LivingExperienceDropEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        GatheredHeartBlock.Entity heart = of(p);
        if (heart == null || heart.getLevel() == null) return;
        int points = GatheredRules.kept(GatheredRules.points(p.experienceLevel, p.experienceProgress), BossBlock.crowned(heart.getLevel(), heart.getBlockPos()) ? BossConfig.heartBeaconXp() : BossConfig.heartXp());
        if (points <= e.getDroppedExperience()) return; // more would lie there than it keeps: let it lie
        heart.take(List.of(), points);
        e.setDroppedExperience(0);
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider r) {
        ListTag list = new ListTag();
        hearts.forEach((who, at) -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, at).result().ifPresent(t -> {
            CompoundTag one = new CompoundTag();
            one.putUUID("Owner", who);
            one.put("At", t);
            list.add(one);
        }));
        tag.put("Hearts", list);
        return tag;
    }

    private static HeartKeep load(CompoundTag tag, HolderLookup.Provider r) {
        HeartKeep k = new HeartKeep();
        for (Tag t : tag.getList("Hearts", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, one.get("At")).result().ifPresent(at -> k.hearts.put(one.getUUID("Owner"), at));
        }
        return k;
    }
}
