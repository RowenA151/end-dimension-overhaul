package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.ModAdvancements;
import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.FirstConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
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
 * day ({@link WellAsks}); the Wellkeeper holds one of it, and that is the whole of the telling (with a Jade line). It goes
 * into the well like everything else (Rowen, 2026-12-28), as much of the thrown stack as is still asked; the whole count
 * answers the ask, and the reward table ({@code firstAsks.rewardLoot}) rises out of the well.
 *
 * <p>Bounds: each player answers each well's ask once a day and counts toward it alone (two players never split one),
 * and answers at most {@code firstAsks.perPlayerPerDay} asks a day in all, kept in the player's persisted data so death
 * does not reset it. A machine's fake player is refused. What is over the count floats back, and once a player has
 * answered, the same thing is an ordinary offering again.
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

    /** Whether {@code item} is what the well at {@code heart} asks today, and its thrower may still give it. */
    public static boolean wants(ServerLevel sl, @Nullable WellHeartBlockEntity heart, ItemEntity item, long now) {
        if (heart == null || !(item.getOwner() instanceof Player player) || !may(player)) return false;
        Today t = today(sl, heart, now);
        if (t == null || !item.getItem().is(t.item())) return false;
        TheFirst f = keeper(sl, heart);
        if (f == null || f.mourning()) return false;
        heart.askDay(t.day());
        return whyNot(player, heart, now) == null;
    }

    private static boolean may(Player player) {
        return !(player instanceof FakePlayer) && !player.isSpectator();
    }

    /**
     * A thrown stack lies in the well's block at {@code pos}: what the well asks today is taken from it, up to what its thrower still
     * owes, and the rest floats back. False if the well asks nothing of the kind from them; then it is an ordinary offering.
     */
    public static boolean take(ServerLevel sl, BlockPos pos, WellHeartBlockEntity heart, ItemEntity item, long now) {
        if (!(item.getOwner() instanceof Player player) || !may(player)) return false;
        ItemStack stack = item.getItem();
        if (!wants(sl, heart, item, now)) {
            Today t = today(sl, heart, now);
            if (t != null && stack.is(t.item()) && keeper(sl, heart) != null) refuse(player, heart, stack, now);
            return false;
        }
        Today t = today(sl, heart, now);
        TheFirst f = keeper(sl, heart);
        int given = heart.askGiven(player.getUUID());
        int n = WellAsks.taken(t.count(), given, stack.getCount());
        if (n <= 0) return false;
        ModAdvancements.offering(player, stack.copyWithCount(1));
        FirstWell.take(sl, pos, item, stack, n);
        heart.askGive(player.getUUID(), n);
        f.getNavigation().stop();
        f.getLookControl().setLookAt(player);
        int left = t.count() - given - n;
        if (left > 0) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.well_ask.more", left, t.item().getDescription()), true);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0.02);
            sl.playSound(null, pos, ModSounds.WELL_SWALLOW.get(), SoundSource.BLOCKS, 0.6F, 1.1F);
            return true;
        }
        answer(sl, f, heart, player, now, pos);
        return true;
    }

    /** Why {@code player} can give no more toward today's ask: "already" (they answered it), "spent" (no more asks today), or null if they can. */
    @Nullable
    private static String whyNot(Player player, WellHeartBlockEntity heart, long now) {
        return heart.askAnswered(player.getUUID()) ? "already" : spent(player, now) ? "spent" : null;
    }

    /** Says why the well takes no more of what it asks, where the thing has no answer of its own. */
    private static void refuse(Player player, WellHeartBlockEntity heart, ItemStack stack, long now) {
        if (Offerings.row(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), EndOverhaulConfig.offerings()) != null) return;
        String why = whyNot(player, heart, now);
        if (why != null) player.displayClientMessage(Component.translatable("message.endoverhaul.well_ask." + why), true);
    }

    /** A player used the asked thing on the Wellkeeper itself: it takes nothing by hand, and they are told where it goes. PASS for anything else. */
    public static InteractionResult hint(TheFirst f, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // What it holds up is synced, so both sides agree.
        if (f.role() != FirstRole.WELLKEEPER || f.pilgrim() || stack.isEmpty() || !f.getMainHandItem().is(stack.getItem())) return InteractionResult.PASS;
        if (f.level().isClientSide) return InteractionResult.SUCCESS;
        if (f.well() != null) f.getLookControl().setLookAt(Vec3.atCenterOf(f.well()));
        WellHeartBlockEntity heart = f.heart();
        long now = f.level().getGameTime();
        Today t = heart == null ? null : today((ServerLevel) f.level(), heart, now);
        if (t != null) heart.askDay(t.day()); // yesterday's answers are forgotten
        String why = heart == null ? null : whyNot(player, heart, now);
        player.displayClientMessage(Component.translatable("message.endoverhaul.well_ask." + (why == null ? "throw" : why)), true);
        return InteractionResult.SUCCESS;
    }

    /** The whole count is in: the player's tally counts it, the First remember it, and the reward rises out of the well at {@code pos}. */
    private static void answer(ServerLevel sl, TheFirst f, WellHeartBlockEntity heart, Player player, long now, BlockPos pos) {
        DailyTally tally = tally(player);
        tally.take(now, FirstConfig.askPerPlayerPerDay());
        save(player, tally);
        heart.askAnswer(player.getUUID());
        heart.pleased(player, now, io.github.rowena151.endoverhaul.config.FirstDaysConfig.askRegard());
        // The First build their totem up for the answers; at full height the reward rolls once more (Dec 21).
        if (io.github.rowena151.endoverhaul.config.MarginConfig.totemGrowsOnAnswer()) Cairns.get(sl).answered(sl, heart.getBlockPos(), f);
        Vec3 centre = Vec3.atBottomCenterOf(pos).add(0, 0.5, 0);
        for (ItemStack gift : reward(sl, heart, player)) FirstWell.giveOut(sl, centre, gift, player);
        ModAdvancements.moment(player, Moment.WELL_ASK_ANSWERED);
        player.displayClientMessage(Component.translatable("message.endoverhaul.well_ask.answered"), true);
        f.playAction("offering");
        f.speak();
        WellHeartBlockEntity.shine(sl, pos);
        sl.sendParticles(ParticleTypes.SCULK_SOUL, f.getX(), f.getY() + 1.4, f.getZ(), 8, 0.3, 0.2, 0.3, 0.02);
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), centre.x, centre.y + 0.6, centre.z, 16, 0.3, 0.3, 0.3, 0.02);
        sl.playSound(null, f.blockPosition(), ModSounds.FIRST_BLESS.get(), SoundSource.NEUTRAL, 1.2F, 1.0F);
        sl.playSound(null, pos, ModSounds.WELL_SWALLOW.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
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
