package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.aberrant.Aberrant;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.FirstConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * What the First hear near their well (docs/07, Offerings; ticket A, 2026-12-19): a goat horn sways them by its variant,
 * note blocks by how their notes sit with the First's F#, a jukebox while it plays (the disc Lattice most); they stand
 * and face what they hear, and flicker back from a harsh horn or a sour note. And an Aberrant a player lays to rest
 * where the First saw it earns their well's credit for a day, and may leave an Echo Shard. Pure rules: {@link WellMusic}.
 */
public final class WellListening {
    private WellListening() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(WellListening::onHorn);
        NeoForge.EVENT_BUS.addListener(WellListening::onGameEvent);
        NeoForge.EVENT_BUS.addListener(WellListening::onDeath);
    }

    private static void onHorn(PlayerInteractEvent.RightClickItem e) {
        // Fires only when the horn is off cooldown, so this is a horn about to sound.
        if (!(e.getLevel() instanceof ServerLevel level) || !(e.getItemStack().getItem() instanceof InstrumentItem)) return;
        var held = e.getItemStack().get(DataComponents.INSTRUMENT);
        if (held == null) return;
        String id = held.unwrapKey().map(k -> k.location().toString()).orElse("");
        if (hornHeard(level, e.getEntity().blockPosition(), id) != null) io.github.rowena151.endoverhaul.ModAdvancements.moment(e.getEntity(), io.github.rowena151.endoverhaul.advancement.Moment.WELL_HORN);
    }

    private static void onGameEvent(VanillaGameEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (e.getVanillaEvent().is(GameEvent.NOTE_BLOCK_PLAY)) {
            BlockPos pos = BlockPos.containing(e.getEventPosition());
            var s = level.getBlockState(pos);
            if (s.hasProperty(NoteBlock.NOTE)) noteHeard(level, pos, s.getValue(NoteBlock.NOTE));
        } else if (e.getVanillaEvent().is(GameEvent.JUKEBOX_PLAY)) {
            BlockPos pos = BlockPos.containing(e.getEventPosition());
            if (level.getBlockEntity(pos) instanceof JukeboxBlockEntity j) jukeboxHeard(level, pos, j.getTheItem());
        }
    }

    private static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Aberrant a) || !(a.level() instanceof ServerLevel level)) return;
        if (e.getSource().getEntity() instanceof Player p) laidToRest(level, a, p);
    }

    /** The well whose heart is nearest {@code pos} within the music range, or null. */
    @Nullable
    static WellHeartBlockEntity wellNear(ServerLevel level, BlockPos pos) {
        int r = FirstConfig.musicRange();
        if (r <= 0) return null;
        BlockPos at = VillageSculk.nearest(level, pos, r, WellHeartBlockEntity.class);
        return at != null && level.getBlockEntity(at) instanceof WellHeartBlockEntity h ? h : null;
    }

    /** A goat horn {@code instrument} sounded at {@code pos}; returns the well that heard it, or null. */
    @Nullable
    public static WellHeartBlockEntity hornHeard(ServerLevel level, BlockPos pos, String instrument) {
        WellHeartBlockEntity heart = wellNear(level, pos);
        if (heart == null) return null;
        double v = WellMusic.horn(instrument, FirstConfig.hornTable());
        heart.hornHeard(level.getGameTime(), v);
        react(level, heart, Vec3.atCenterOf(pos), v);
        return heart;
    }

    /** A note block played {@code note} at {@code pos}; returns the well that heard it, or null. */
    @Nullable
    public static WellHeartBlockEntity noteHeard(ServerLevel level, BlockPos pos, int note) {
        WellHeartBlockEntity heart = wellNear(level, pos);
        if (heart == null) return null;
        heart.noteHeard(level.getGameTime(), note);
        react(level, heart, Vec3.atCenterOf(pos), WellMusic.consonance(note));
        return heart;
    }

    /** A jukebox at {@code pos} is playing {@code disc}; returns the well that heard it, or null. */
    @Nullable
    public static WellHeartBlockEntity jukeboxHeard(ServerLevel level, BlockPos pos, ItemStack disc) {
        WellHeartBlockEntity heart = wellNear(level, pos);
        if (heart == null) return null;
        boolean own = disc.is(ModItems.MUSIC_DISC_LATTICE.get());
        heart.jukeboxHeard(level.getGameTime(), own ? FirstConfig.jukeboxLatticeGenerosity() : FirstConfig.jukeboxGenerosity());
        react(level, heart, Vec3.atCenterOf(pos), 1);
        return heart;
    }

    /** The well's First turn to the sound and stand; a harsh one makes them flicker back out of phase. */
    private static void react(ServerLevel level, WellHeartBlockEntity heart, Vec3 from, double sway) {
        for (TheFirst f : heart.first(level)) {
            f.listen(FirstConfig.listenTicks(), from);
            if (sway < 0) f.playAction("flicker");
        }
    }

    /**
     * {@code killer} killed Aberrant {@code a}: if any of the First stand within {@code firstTable.aberrantCreditRadius}
     * of it, each of their wells is kinder for a day, they bow toward it, and it may leave an Echo Shard (what a First
     * leaves when it finally fades). Returns the wells credited.
     */
    public static Set<WellHeartBlockEntity> laidToRest(ServerLevel level, Aberrant a, Player killer) {
        Set<WellHeartBlockEntity> wells = new LinkedHashSet<>();
        int r = FirstConfig.aberrantCreditRadius();
        if (r <= 0) return wells;
        var near = level.getEntitiesOfClass(TheFirst.class, new AABB(a.blockPosition()).inflate(r), TheFirst::isAlive);
        if (near.isEmpty()) return wells;
        io.github.rowena151.endoverhaul.ModAdvancements.moment(killer, io.github.rowena151.endoverhaul.advancement.Moment.ABERRANT_LAID_TO_REST);
        long now = level.getGameTime();
        Vec3 c = a.position().add(0, 1, 0);
        for (TheFirst f : near) {
            var heart = f.heart();
            if (heart != null && wells.add(heart)) {
                heart.aberrantLaidToRest(now);
                heart.pleased(killer, now, io.github.rowena151.endoverhaul.config.FirstDaysConfig.aberrantRegard());
            }
            if (f.getTarget() == a) f.setTarget(null);
            // The Mourner bows longest; the rest stand a moment.
            f.listen(f.role() == FirstRole.MOURNER ? FirstConfig.listenTicks() * 2 : FirstConfig.listenTicks(), c);
            if (f.role() == FirstRole.MOURNER)
                level.sendParticles(ParticleTypes.SCULK_SOUL, f.getX(), f.getY() + f.getBbHeight() * 0.9, f.getZ(), 4, 0.2, 0.1, 0.2, 0.01);
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y, c.z, 10, 0.3, 0.6, 0.3, 0.02);
        level.playSound(null, a.blockPosition(), ModSounds.WELL_ANSWER.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
        if (level.random.nextDouble() < FirstConfig.aberrantShardChance()) {
            ItemEntity shard = new ItemEntity(level, a.getX(), a.getY() + 0.5, a.getZ(), new ItemStack(Items.ECHO_SHARD));
            shard.setDefaultPickUpDelay();
            level.addFreshEntity(shard);
        }
        return wells;
    }
}
