package io.github.rowena151.endfilm;

import com.google.gson.JsonObject;
import io.github.rowena151.endoverhaul.block.VoidWellBlock;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.WellAgeConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.FirstRole;
import io.github.rowena151.endoverhaul.first.WellAskOffer;
import io.github.rowena151.endoverhaul.first.Wells;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What happens at a First well (films/pl_well.py), and where the wells are ({@code stage.py ask "wells X Z R"}). Server thread. */
final class WellActs {
    private WellActs() {}

    static final Set<String> ACTS = Set.of("well", "throw", "asked", "answer", "swallow", "surface");

    /**
     * {@code well}: the well whose Heart is at {@code pos} is full, and the First about it are its own, the Wellkeeper among them its keeper;
     * {@code throw}: {@code item} flies from the actor's hand to {@code to}, thrown by a player, so that a well takes it for an offering;
     * {@code asked}: the actor holds what that well's Wellkeeper asks for today, {@code answer}: and gives all of it;
     * {@code swallow}: the well has taken the actor (its liquid gone with them), {@code surface}: the actor comes out beside one.
     */
    static void act(ServerLevel level, Understudy u, String does, JsonObject o) {
        if (does.equals("throw")) {
            var p = o.getAsJsonArray("to");
            Vec3 from = u.getEyePosition().add(0, -0.3, 0), way = new Vec3(p.get(0).getAsDouble(), p.get(1).getAsDouble(), p.get(2).getAsDouble()).subtract(from);
            int n = 14; // ticks in the air, falling 0.04 a tick more each tick
            ItemEntity e = new ItemEntity(level, from.x, from.y, from.z, Understudy.item(level.registryAccess(), o.get("item").getAsString()));
            e.setThrower(u);
            e.setPickUpDelay(200);
            double reach = 0, fall = 0, slow = 1, down = 0; // how far one block a tick carries it, and how far its weight pulls it meanwhile (the air takes 2% a tick)
            for (int i = 0; i < n; i++) {
                reach += slow;
                slow *= 0.98;
                down += 0.04;
                fall += down;
                down *= 0.98;
            }
            e.setDeltaMovement(way.x / reach, (way.y + fall) / reach, way.z / reach);
            level.addFreshEntity(e);
            u.setItemSlot(EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
            u.swing(InteractionHand.MAIN_HAND, true);
            return;
        }
        if (does.equals("surface")) {
            WellHeartBlockEntity.portal(level, u.position());
            level.playSound(null, u.blockPosition(), ModSounds.WELL_SURFACE.get(), SoundSource.PLAYERS, 1, 1);
            return;
        }
        var p = o.getAsJsonArray("pos");
        BlockPos pos = new BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt());
        if (!(level.getBlockEntity(pos) instanceof WellHeartBlockEntity heart)) throw new IllegalArgumentException("no Well Heart there: " + o);
        switch (does) {
            case "well" -> ours(level, pos, heart);
            case "asked" -> {
                WellAskOffer.dress(level, heart);
                var asked = WellAskOffer.today(level, heart, level.getGameTime());
                if (asked == null) throw new IllegalStateException("the well asks nothing: " + o);
                u.setItemSlot(EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(asked.item(), asked.count()));
            }
            case "answer" -> { // the mod itself refuses a stand-in player, so past that check
                TheFirst keeper = WellAskOffer.keeper(level, heart);
                if (keeper == null) throw new IllegalStateException("no Wellkeeper: " + o);
                u.swing(InteractionHand.MAIN_HAND, true);
                u.setItemSlot(EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
                try {
                    var m = WellAskOffer.class.getDeclaredMethod("answer", ServerLevel.class, TheFirst.class, WellHeartBlockEntity.class, Player.class, long.class, BlockPos.class);
                    m.setAccessible(true);
                    m.invoke(null, level, keeper, heart, u, level.getGameTime(), pos.north());
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
            case "swallow" -> { // as WellSink.enter, but for the journey
                level.sendParticles(ParticleTypes.SCULK_SOUL, u.getX(), u.getY() + 0.6, u.getZ(), 14, 0.4, 0.5, 0.4, 0.03);
                level.playSound(null, u.blockPosition(), ModSounds.WELL_SWALLOW.get(), SoundSource.PLAYERS, 1, 0.7F);
                heart.carry(level, false);
            }
            default -> throw new IllegalArgumentException("no such act: " + o);
        }
    }

    private static void ours(ServerLevel level, BlockPos pos, WellHeartBlockEntity heart) {
        List<TheFirst> about = level.getEntitiesOfClass(TheFirst.class, new AABB(pos).inflate(24), TheFirst::isAlive);
        CompoundTag tag = heart.saveWithoutMetadata(level.registryAccess());
        for (String gone : List.of("Keeper", "QuietUntil", "HiddenUntil", "Drains", "AskAnswered", "AskGiven", "Regards")) tag.remove(gone);
        ListTag all = new ListTag();
        for (TheFirst f : about) {
            all.add(new IntArrayTag(UUIDUtil.uuidToIntArray(f.getUUID())));
            f.setWell(pos);
            if (f.role() == FirstRole.WELLKEEPER) tag.putUUID("Keeper", f.getUUID());
        }
        tag.put("Members", all);
        tag.putInt("Population", about.size());
        tag.putBoolean("Full", true);
        heart.loadWithComponents(tag, level.registryAccess());
        VoidWellBlock.setFull(level, pos, true);
    }

    /** The standing wells within {@code r} blocks of (x, z), nearest first, with their age and the Heart's place (that land is made). */
    static String near(ServerLevel end, int x, int z, int r) {
        StringBuilder said = new StringBuilder();
        var sites = EndLattice.wells(end.getSeed());
        for (var s : sites.near(x, z, r)) {
            if (!Wells.stands(end, s)) continue;
            var chunk = end.getChunk(s.chunkX(), s.chunkZ(), ChunkStatus.FULL, true);
            int y = end.getMaxBuildHeight() - 1;
            while (y > end.getMinBuildHeight() && !chunk.getBlockState(new BlockPos(s.x(), y, s.z())).is(ModFirst.WELL_HEART.get())) y--;
            if (y > end.getMinBuildHeight()) said.append(sites.age(s, WellAgeConfig.ages())).append(' ').append(s.x()).append(' ').append(y).append(' ').append(s.z()).append('\n');
        }
        return said.isEmpty() ? "no well there" : said.toString();
    }
}
