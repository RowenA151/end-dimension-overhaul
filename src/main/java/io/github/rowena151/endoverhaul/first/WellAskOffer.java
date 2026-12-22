package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.FirstConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * The Wellkeeper asks (w6 audit, ticket B; docs/07). Every well with a Wellkeeper asks one of the End's everyday drops a
 * day ({@link WellAsks}); the Wellkeeper holds one of it, and that is the whole of the telling (with a Jade line). Using
 * the asked item on the Wellkeeper hands it over, up to what is still asked; the whole count answers the ask, and the
 * reward table ({@code firstAsks.rewardLoot}) rolls into the player's hands.
 *
 * <p>Bounds: each player answers each well's ask once a day and counts toward it alone (two players never split one),
 * and answers at most {@code firstAsks.perPlayerPerDay} asks a day in all, kept in the player's persisted data so death
 * does not reset it. A machine's fake player is refused. What is handed over is gone at once (nothing to take back), and
 * what is over the count stays in the hand. The ask never goes through the well, so it is never also an offering.
 */
public final class WellAskOffer {
    private WellAskOffer() {}

    private static final String TALLY_START = "endoverhaul_asks_start", TALLY_TAKEN = "endoverhaul_asks_taken";

    /** Today's ask at a well, with the item resolved. */
    public record Today(Item item, int count, long day) {}

    private static volatile List<TrinketGifts.Gift> knownFrom, known;

    /** The ask table with unknown items left out, so the weights of the rest hold. */
    static List<TrinketGifts.Gift> table() {
        List<TrinketGifts.Gift> raw = FirstConfig.askTable();
        if (raw == knownFrom && known != null) return known;
        List<TrinketGifts.Gift> out = new ArrayList<>();
        for (TrinketGifts.Gift g : raw) if (item(g.id()) != null) out.add(g);
        known = out;
        knownFrom = raw;
        return out;
    }

    @Nullable
    private static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        Item i = BuiltInRegistries.ITEM.getOptional(rl).orElse(Items.AIR);
        return i == Items.AIR ? null : i;
    }

    /** What the well asks at {@code now}, or null: asks off, or the well is quiet, emptied or without its Wellkeeper. */
    @Nullable
    public static Today today(ServerLevel sl, WellHeartBlockEntity heart, long now) {
        if (!FirstConfig.asksOn() || heart.keeper() == null || heart.quiet(now) || heart.hidden(now)) return null;
        long seed = sl.getSeed();
        int x = heart.getBlockPos().getX(), z = heart.getBlockPos().getZ();
        long day = WellAsks.dayIndex(seed, x, z, now, FirstConfig.askDayTicks());
        WellAsks.Ask a = WellAsks.ask(seed, x, z, day, table(), heart.age(sl), FirstConfig.askAges());
        Item i = a == null ? null : item(a.id());
        return i == null ? null : new Today(i, a.count(), day);
    }

    /** The well's Wellkeeper, if it is about. */
    @Nullable
    public static TheFirst keeper(ServerLevel sl, WellHeartBlockEntity heart) {
        if (heart.keeper() == null) return null;
        for (TheFirst f : heart.first(sl)) if (heart.keeper().equals(f.getUUID())) return f;
        return null;
    }

    /** Puts today's asked item in the Wellkeeper's hand (never dropped), or empties it when the well asks nothing. */
    public static void dress(ServerLevel sl, WellHeartBlockEntity heart) {
        TheFirst f = keeper(sl, heart);
        if (f == null || f.role() != FirstRole.WELLKEEPER) return;
        Today t = today(sl, heart, sl.getGameTime());
        ItemStack held = f.getMainHandItem();
        if (t == null) {
            if (!held.isEmpty()) f.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            return;
        }
        if (held.is(t.item())) return;
        f.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(t.item()));
        f.setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    private static CompoundTag persisted(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    /** The player's answered-asks tally for the day (kept through death and dimension changes). */
    public static DailyTally tally(Player p) {
        CompoundTag d = persisted(p);
        DailyTally t = new DailyTally();
        t.load(d.contains(TALLY_START) ? d.getLong(TALLY_START) : -1, d.getInt(TALLY_TAKEN));
        return t;
    }

    private static void save(Player p, DailyTally t) {
        CompoundTag d = persisted(p);
        d.putLong(TALLY_START, t.start());
        d.putInt(TALLY_TAKEN, t.taken());
    }

    /** Whether {@code p} may answer no more asks today. */
    public static boolean spent(Player p, long now) {
        return tally(p).full(now, FirstConfig.askPerPlayerPerDay());
    }

    /** A player used something on one of the First: PASS unless it is a Wellkeeper and the thing is what its well asks today. */
    public static InteractionResult offer(TheFirst f, Player player, InteractionHand hand) {
        return offer(f, player, hand, f.level().getGameTime());
    }

    /** {@link #offer(TheFirst, Player, InteractionHand)} at the game time {@code now}, for tests. */
    public static InteractionResult offer(TheFirst f, Player player, InteractionHand hand, long now) {
        if (f.role() != FirstRole.WELLKEEPER || f.pilgrim()) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) return InteractionResult.PASS;
        if (!(f.level() instanceof ServerLevel sl)) {
            // The client sees only the held item (synced): the arm swings when it matches.
            return f.getMainHandItem().is(stack.getItem()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        WellHeartBlockEntity heart = f.heart();
        if (heart == null || !f.getUUID().equals(heart.keeper())) return InteractionResult.PASS;
        Today t = today(sl, heart, now);
        if (t == null || !stack.is(t.item())) return InteractionResult.PASS;
        if (player instanceof FakePlayer || player.isSpectator() || f.mourning()) return InteractionResult.FAIL;
        heart.askDay(t.day());
        if (heart.askAnswered(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.well_ask.already"), true);
            return InteractionResult.FAIL;
        }
        if (spent(player, now)) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.well_ask.spent"), true);
            f.playAction("flicker");
            return InteractionResult.FAIL;
        }
        int given = heart.askGiven(player.getUUID());
        int n = WellAsks.taken(t.count(), given, stack.getCount());
        if (n <= 0) return InteractionResult.FAIL;
        stack.consume(n, player);
        heart.askGive(player.getUUID(), n);
        f.getNavigation().stop();
        f.getLookControl().setLookAt(player);
        int left = t.count() - given - n;
        if (left > 0) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.well_ask.more", left, t.item().getDescription()), true);
            sl.playSound(null, f.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.NEUTRAL, 0.8F, 1.0F);
            return InteractionResult.SUCCESS;
        }
        answer(sl, f, heart, player, now);
        return InteractionResult.SUCCESS;
    }

    /** The whole count is in: the player's tally counts it, the well warms, and the reward rolls into the player's hands. */
    private static void answer(ServerLevel sl, TheFirst f, WellHeartBlockEntity heart, Player player, long now) {
        DailyTally tally = tally(player);
        tally.take(now, FirstConfig.askPerPlayerPerDay());
        save(player, tally);
        heart.askAnswer(player.getUUID(), now);
        heart.pleased(player, now, io.github.rowena151.endoverhaul.config.FirstDaysConfig.askRegard());
        // The First build their totem up for the answers; at full height the reward rolls once more (Dec 21).
        if (io.github.rowena151.endoverhaul.config.MarginConfig.totemGrowsOnAnswer()) Cairns.get(sl).answered(sl, heart.getBlockPos(), f);
        for (ItemStack gift : reward(sl, heart, player)) if (!player.getInventory().add(gift)) player.drop(gift, false);
        ModAdvancements.moment(player, Moment.WELL_ASK_ANSWERED);
        player.displayClientMessage(Component.translatable("message.endoverhaul.well_ask.answered"), true);
        f.playAction("offering");
        f.speak();
        Vec3 at = player.position();
        sl.sendParticles(ParticleTypes.SCULK_SOUL, f.getX(), f.getY() + 1.4, f.getZ(), 8, 0.3, 0.2, 0.3, 0.02);
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), at.x, at.y + 1.0, at.z, 16, 0.3, 0.3, 0.3, 0.02);
        sl.playSound(null, f.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.2F, 0.7F);
        sl.playSound(null, heart.getBlockPos(), io.github.rowena151.endoverhaul.registry.ModSounds.WELL_SWALLOW.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    /** What an answered ask brings: {@code firstAsks.rewardLoot} rolled once, or {@code oldRewardRolls} times at an old well, and {@code margin.totemBonusRolls} more where the totem stands full. */
    public static List<ItemStack> reward(ServerLevel sl, WellHeartBlockEntity heart, Player player) {
        List<ItemStack> out = new ArrayList<>();
        var key = FirstConfig.askRewardLoot();
        if (key == null) return out;
        var table = sl.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(sl).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(heart.getBlockPos()))
                .withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.GIFT);
        int rolls = WellAsks.rewardRolls(heart.age(sl), FirstConfig.askAges());
        if (Cairns.get(sl).totemGrown(heart.getBlockPos())) rolls += io.github.rowena151.endoverhaul.config.MarginConfig.totemBonusRolls();
        for (int i = 0; i < rolls; i++) out.addAll(table.getRandomItems(params));
        return out;
    }
}
