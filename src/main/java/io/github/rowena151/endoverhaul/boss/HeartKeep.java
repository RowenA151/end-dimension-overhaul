package io.github.rowena151.endoverhaul.boss;

import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.EnumMap;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import org.jetbrains.annotations.NotNull;

/** Where each player's {@link GatheredHeartBlock} stands, and what sends their things there as they die. */
public final class HeartKeep extends SavedData {
    private static final String NAME = "endoverhaul_gathered_hearts";
    /** Each player's, the one that counts last: when that goes, the one before it counts again. */
    private final Map<UUID, List<GlobalPos>> hearts = new HashMap<>();

    /** Somebody dying: what they had on, and the experience on its way to their heart ({@code lay}: what would have lain there). */
    private static final class Dying {
        final Map<EquipmentSlot, ItemStack> worn = new EnumMap<>(EquipmentSlot.class);
        int points, lay;
        boolean told;
    }

    /** Between a death and its drops, in one tick. */
    private final Map<UUID, Dying> dying = new HashMap<>();

    public static HeartKeep get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(HeartKeep::new, HeartKeep::load, null), NAME);
    }

    static void register() {
        // the drops early, after Curios has added what was worn but before the grave mods: who has set down a heart wants them
        // there. Quark's Totem of Holding asks to come last, but its library lets it listen at NORMAL. Of nothing left no
        // grave is made. Then once more, for what another mod has added since
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HeartKeep::onDeath);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HeartKeep::onExperience);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, true, (LivingDropsEvent e) -> onDrops(e, false));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, true, (LivingDropsEvent e) -> onDrops(e, true));
    }

    public void put(UUID owner, ServerLevel level, BlockPos pos) {
        GlobalPos at = GlobalPos.of(level.dimension(), pos.immutable());
        List<GlobalPos> all = hearts.computeIfAbsent(owner, k -> new ArrayList<>());
        all.remove(at);
        all.add(at);
        setDirty();
    }

    void forget(UUID owner, ServerLevel level, BlockPos pos) {
        List<GlobalPos> all = hearts.get(owner);
        if (all != null && all.remove(GlobalPos.of(level.dimension(), pos))) setDirty();
    }

    /** The heart {@code player}'s things go to, if one still stands. It loads the place it is in. */
    @Nullable
    private static GatheredHeartBlock.Entity of(ServerPlayer player) {
        if (!BossConfig.heartKeeps() || player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return null;
        HeartKeep keep = get(player.server);
        List<GlobalPos> all = keep.hearts.get(player.getUUID());
        while (all != null && !all.isEmpty()) {
            GlobalPos at = all.getLast();
            ServerLevel level = player.server.getLevel(at.dimension());
            if (level != null && level.getBlockEntity(at.pos()) instanceof GatheredHeartBlock.Entity e && player.getUUID().equals(e.owner())) return e;
            all.removeLast(); // it went without a word: a world edited, a dimension gone
            keep.setDirty();
        }
        return null;
    }

    /** Whether what {@code player} drops in death goes to a heart of theirs. */
    public static boolean keeps(ServerPlayer player) {
        return of(player) != null;
    }

    /** Before anything drops: afterwards nobody can tell what was on them from what was in a pocket. */
    private static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Dying d = new Dying();
        for (EquipmentSlot slot : EquipmentSlot.values()) if ((slot.isArmor() || slot == EquipmentSlot.OFFHAND) && !p.getItemBySlot(slot).isEmpty()) d.worn.put(slot, p.getItemBySlot(slot));
        get(p.server).dying.put(p.getUUID(), d);
    }

    private static void onExperience(LivingExperienceDropEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getDroppedExperience() < e.getOriginalExperience()) return; // another mod keeps it
        GatheredHeartBlock.Entity heart = of(p);
        Dying d = get(p.server).dying.get(p.getUUID());
        if (heart == null || heart.getLevel() == null || d == null) return;
        d.lay = e.getDroppedExperience();
        d.points = Math.max(d.lay, GatheredRules.kept(GatheredRules.points(p.experienceLevel, p.experienceProgress), BossBlock.crowned(heart.getLevel(), heart.getBlockPos()) ? BossConfig.heartBeaconXp() : BossConfig.heartXp()));
        e.setDroppedExperience(0);
    }

    /** Comes after the experience, for everybody who dies, twice: {@code last} is the second time. */
    private static void onDrops(LivingDropsEvent e, boolean last) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Map<UUID, Dying> dying = get(p.server).dying;
        Dying d = last ? dying.remove(p.getUUID()) : dying.get(p.getUUID());
        if (d == null) d = new Dying();
        GatheredHeartBlock.Entity heart = e.isCanceled() ? null : of(p);
        if (heart == null || !(heart.getLevel() instanceof ServerLevel there)) { // a grave took the things: the experience falls as it would have
            if (last && d.lay > 0) ExperienceOrb.award(p.serverLevel(), p.position(), d.lay);
            return;
        }
        if (e.getDrops().isEmpty() && d.points == 0) return;
        List<GatheredHeartBlock.Entity.Kept> items = new ArrayList<>();
        for (ItemEntity i : e.getDrops()) {
            EquipmentSlot worn = null;
            for (var on : d.worn.entrySet()) if (on.getValue() == i.getItem()) worn = on.getKey();
            items.add(new GatheredHeartBlock.Entity.Kept(i.getItem(), worn));
        }
        heart.take(items, d.points);
        d.points = d.lay = 0;
        e.getDrops().clear();
        if (d.told) return;
        d.told = true;
        BlockPos at = heart.getBlockPos();
        there.playSound(null, at, ModSounds.GATHERED_HEART_TAKE.get(), SoundSource.BLOCKS, 1.2F, 1);
        p.serverLevel().playSound(null, p.blockPosition(), ModSounds.GATHERED_HEART_TAKE.get(), SoundSource.PLAYERS, 0.8F, 1.1F);
        p.serverLevel().sendParticles(ModWeather.VOID_SPARK.get(), p.getX(), p.getY(0.5), p.getZ(), 24, 0.3, 0.6, 0.3, 0.04);
        p.sendSystemMessage(Component.translatable("message.endoverhaul.gathered_heart." + (there == p.serverLevel() ? "kept" : "kept_elsewhere"), at.getX(), at.getY(), at.getZ()));
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider r) {
        ListTag list = new ListTag();
        hearts.forEach((who, all) -> all.forEach(at -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, at).result().ifPresent(t -> {
            CompoundTag one = new CompoundTag();
            one.putUUID("Owner", who);
            one.put("At", t);
            list.add(one);
        })));
        tag.put("Hearts", list);
        return tag;
    }

    private static HeartKeep load(CompoundTag tag, HolderLookup.Provider r) {
        HeartKeep k = new HeartKeep();
        for (Tag t : tag.getList("Hearts", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, one.get("At")).result().ifPresent(at -> k.hearts.computeIfAbsent(one.getUUID("Owner"), w -> new ArrayList<>()).add(at));
        }
        return k;
    }
}
