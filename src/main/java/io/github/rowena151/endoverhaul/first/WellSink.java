package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.advancement.Moment;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.WellEntryConfig;
import io.github.rowena151.endoverhaul.lattice.WellRoute;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.sky.StarLock;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Into the well (Rowen, 2026-12-20: "it was supposed to be walking into the first liquid"). The well is the First's
 * portal (docs/07): a player who stands in a well's First Liquid sinks into it for {@code firstWells.entrySinkTicks}
 * (sculk souls, the well's sound, held slow) and is then carried through the Lattice the way a Sealed First Liquid
 * carries them ({@link SealedFirstLiquidItem#target}, from the Heart: their locked star, else the well road they face
 * when the sinking begins, {@link Wells#road}: a far well that way, never straight back to the one they came from;
 * the action bar names the way and the distance, and the rising souls lean toward it),
 * landing on the rim beside it. Crouching or stepping out cancels the sinking, so it is never an accident. A dry well
 * takes no one (a hint says it must refill); entering leaves the well dry ({@code entryEmpties}: it cannot sustain them
 * twice in a day), and no well takes the same player again for {@code entryCooldownTicks}. Players only, End only.
 */
public final class WellSink {
    private WellSink() {}

    /** What one tick in (or out of) a well came to. {@code target} is set for ENTERED and NO_LATTICE. */
    public enum Kind { NONE, SINKING, HELD, DRY, COOLING, NOWHERE, NO_LATTICE, ENTERED }

    public record Result(Kind kind, Optional<int[]> target) {
        static final Result NONE = new Result(Kind.NONE, Optional.empty());

        static Result of(Kind k) {
            return new Result(k, Optional.empty());
        }
    }

    /**
     * A player sinking into a well: ticks so far, the Heart, where it leads (found when the sinking began), a hint already
     * shown, and the game time it was last seen (a stay that broke off, as by leaving the End mid-sink, starts over).
     */
    private record Sink(int ticks, BlockPos heart, int[] target, Kind hinted, long seen) {}

    private static final Map<UUID, Sink> SINKING = new ConcurrentHashMap<>();
    /** Persistent tag: game time of the player's last well entry or Lattice arrival. */
    public static final String REST = "endoverhaul_well_rest";
    /** Persistent tag: the Heart column {x, z} of the well the player last sank into (a well road never leads straight back). */
    public static final String FROM = "endoverhaul_well_from";

    /** The well {@code p} last sank into, or null. */
    public static WellRoute.Point lastFrom(ServerPlayer p) {
        int[] a = p.getPersistentData().getIntArray(FROM);
        return a.length == 2 ? new WellRoute.Point(a[0], a[1]) : null;
    }

    /** Remembers the well at Heart column (x, z) as the one {@code p} last sank into. */
    public static void markFrom(ServerPlayer p, int x, int z) {
        p.getPersistentData().putIntArray(FROM, new int[] {x, z});
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && !(p instanceof FakePlayer) && p.level().dimension() == Level.END) tick(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SINKING.remove(e.getEntity().getUUID()));
    }

    /** No well takes {@code p} for {@code entryCooldownTicks} from now (after an entry, or on arriving out of the Lattice). */
    public static void rest(ServerPlayer p) {
        p.getPersistentData().putLong(REST, p.server.overworld().getGameTime());
        SINKING.remove(p.getUUID());
    }

    private static boolean resting(ServerPlayer p) {
        var d = p.getPersistentData();
        if (!d.contains(REST)) return false;
        long since = p.server.overworld().getGameTime() - d.getLong(REST);
        return since >= 0 && since < WellEntryConfig.cooldownTicks();
    }

    /**
     * The Heart of the well whose basin {@code p} stands in (its liquid surface, dry or not, or on the Heart itself), or
     * null. Reads only the few blocks under the player's feet.
     */
    public static WellHeartBlockEntity basin(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        AABB bb = p.getBoundingBox();
        int y = Mth.floor(bb.minY + 1.0E-3);
        BlockPos found = null;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        search:
        for (int x = Mth.floor(bb.minX); x <= Mth.floor(bb.maxX); x++)
            for (int z = Mth.floor(bb.minZ); z <= Mth.floor(bb.maxZ); z++)
                for (int dy = 0; dy >= -1; dy--) {
                    BlockState s = level.getBlockState(m.set(x, y + dy, z));
                    if (s.is(ModFirst.VOID_WELL.get()) || s.is(ModFirst.WELL_HEART.get())) {
                        found = m.immutable();
                        break search;
                    }
                }
        if (found == null) return null;
        WellHeartBlockEntity heart = WellHeartBlockEntity.near(level, found);
        if (heart == null) return null;
        BlockPos h = heart.getBlockPos();
        // Inside the 3x3 of the well (its liquid and its Heart), not on the rim leaning over it.
        if (Math.abs(p.getX() - h.getX() - 0.5) >= 1.5 || Math.abs(p.getZ() - h.getZ() - 0.5) >= 1.5) return null;
        if (p.getY() < h.getY() - 0.01 || p.getY() > h.getY() + 1.05) return null;
        return heart;
    }

    /** One tick of {@code p} at the wells (the tick event calls it; game tests call it directly). */
    public static Result tick(ServerPlayer p) {
        if (!WellEntryConfig.entry() || !p.isAlive() || p.isSpectator() || p.isPassenger() || p.level().dimension() != Level.END) {
            SINKING.remove(p.getUUID());
            return Result.NONE;
        }
        WellHeartBlockEntity heart = basin(p);
        Sink was = SINKING.get(p.getUUID());
        if (heart == null) {
            if (was != null) SINKING.remove(p.getUUID());
            return Result.NONE;
        }
        ServerLevel level = p.serverLevel();
        BlockPos h = heart.getBlockPos();
        long now = level.getGameTime();
        // Another well, or a stay that broke off (they left the End mid-sink and came back): start over.
        if (was != null && (!was.heart().equals(h) || was.seen() < now - 1)) was = null;
        Kind hinted = was == null ? Kind.NONE : was.hinted();
        if (!heart.full()) return hold(p, h, Kind.DRY, hinted, "dry");
        if (resting(p)) return hold(p, h, Kind.COOLING, hinted, "cooling");
        if (p.isShiftKeyDown()) return hold(p, h, Kind.HELD, hinted, "held");
        if (was != null && (was.hinted() == Kind.NOWHERE || was.hinted() == Kind.NO_LATTICE)) return Result.of(was.hinted()); // until they step out
        int[] target = was != null && was.ticks() > 0 ? was.target() : null;
        if (target == null) {
            // Picked from the facing at the first tick of the sinking and held; stepping out and turning picks again.
            Optional<int[]> to = SealedFirstLiquidItem.target(level, p, h.getX() + 0.5, h.getZ() + 0.5, p.getYRot(), true);
            if (to.isEmpty()) return hold(p, h, Kind.NOWHERE, hinted, "nowhere");
            target = to.get();
        }
        int ticks = (was == null || was.ticks() <= 0 ? 0 : was.ticks()) + 1;
        double cx = p.getX(), cy = p.getY(), cz = p.getZ();
        if (ticks == 1) {
            level.playSound(null, cx, cy, cz, ModSounds.WELL_SURFACE.get(), SoundSource.PLAYERS, 0.9F, 0.7F);
            p.displayClientMessage(sinkingLine(h, target).withStyle(ChatFormatting.DARK_AQUA), true);
        }
        if (ticks % 3 == 1) {
            double py = cy + 0.2 + 1.4 * ticks / (double) WellEntryConfig.sinkTicks();
            level.sendParticles(ParticleTypes.SCULK_SOUL, cx, py, cz, 2, 0.35, 0.15, 0.35, 0.01);
            double lean = WellEntryConfig.roadParticleLean(), dx = target[0] - h.getX(), dz = target[1] - h.getZ(), len = Math.sqrt(dx * dx + dz * dz);
            // A soul that drifts off toward where the way leads (count 0: the offsets are its motion).
            if (lean > 0 && len > 0)
                level.sendParticles(ParticleTypes.SCULK_SOUL, cx + dx / len * 0.4, py, cz + dz / len * 0.4, 0, dx / len * lean, 0.35, dz / len * lean, 0.08);
        }
        if (ticks % 6 == 0) level.sendParticles(ParticleTypes.SQUID_INK, cx, cy + 0.1, cz, 3, 0.4, 0.0, 0.4, 0.005);
        if (ticks == WellEntryConfig.sinkTicks() / 2) level.playSound(null, cx, cy, cz, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 0.7F, 0.6F);
        int slow = WellEntryConfig.sinkSlowness();
        if (slow > 0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, slow - 1, false, false, false));
        if (ticks < WellEntryConfig.sinkTicks()) {
            SINKING.put(p.getUUID(), new Sink(ticks, h, target, Kind.SINKING, now));
            return new Result(Kind.SINKING, Optional.of(target));
        }
        return enter(p, heart, target);
    }

    /** The sinking is done: into the Lattice toward {@code to}, the liquid going with them. */
    private static Result enter(ServerPlayer p, WellHeartBlockEntity heart, int[] to) {
        ServerLevel level = p.serverLevel();
        BlockPos h = heart.getBlockPos();
        if (!heart.full()) return hold(p, h, Kind.DRY, Kind.NONE, "dry"); // drained under them by someone else
        boolean locked = StarLock.of(p).isPresent();
        double cx = p.getX(), cy = p.getY(), cz = p.getZ();
        if (!LatticeTravel.enterGuided(p, to[0], to[1])) {
            SINKING.put(p.getUUID(), new Sink(0, h, null, Kind.NO_LATTICE, level.getGameTime()));
            return new Result(Kind.NO_LATTICE, Optional.of(to));
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, cx, cy + 0.6, cz, 14, 0.4, 0.5, 0.4, 0.03);
        level.playSound(null, cx, cy, cz, ModSounds.WELL_SWALLOW.get(), SoundSource.PLAYERS, 1.0F, 0.7F);
        io.github.rowena151.endoverhaul.EndOverhaul.LOGGER.debug("{} sank into the well at {}, bound for {} {}{}", p.getGameProfile().getName(), h, to[0], to[1], locked ? " (a locked star)" : "");
        if (locked) StarLock.clear(p);
        markFrom(p, h.getX(), h.getZ());
        if (WellEntryConfig.empties()) heart.carry(level, WellEntryConfig.countsAsDrain());
        rest(p);
        io.github.rowena151.endoverhaul.ModAdvancements.moment(p, Moment.WELL_ENTERED);
        return new Result(Kind.ENTERED, Optional.of(to));
    }

    /**
     * The sinking line: which way the well pulls and about how far ({@code well_entry.sinking_to}, a compass word from the
     * Heart's bearing to the target and the distance rounded to tens), or the plain line when the target is the Heart itself.
     */
    public static net.minecraft.network.chat.MutableComponent sinkingLine(BlockPos h, int[] to) {
        double dx = to[0] - h.getX(), dz = to[1] - h.getZ();
        long d = Math.round(Math.sqrt(dx * dx + dz * dz) / 10.0) * 10;
        if (d <= 0) return Component.translatable("message.endoverhaul.well_entry.sinking");
        return Component.translatable("message.endoverhaul.well_entry.sinking_to",
                Component.translatable("message.endoverhaul.well_entry.dir." + WellRoute.COMPASS[WellRoute.compass(dx, dz)]),
                String.format(java.util.Locale.ROOT, "%,d", d));
    }

    /** Standing in the well without sinking: a hint once per stay (it says why), and no sinking carried over. */
    private static Result hold(ServerPlayer p, BlockPos h, Kind why, Kind hinted, String key) {
        if (hinted != why)
            p.displayClientMessage(Component.translatable("message.endoverhaul.well_entry." + key).withStyle(ChatFormatting.GRAY), true);
        SINKING.put(p.getUUID(), new Sink(0, h, null, why, p.serverLevel().getGameTime()));
        return Result.of(why);
    }

    /** Tests: forget any sinking under way. */
    public static void forget(ServerPlayer p) {
        SINKING.remove(p.getUUID());
    }
}
