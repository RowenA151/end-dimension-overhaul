package io.github.rowena151.endoverhaul.shelf;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.EndZones;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Low-gravity pockets of the Crystal Shelf (docs/11). Gravity is never a biome-wide rule: it is a bounded sphere around
 * each Drift Crystal, which is a point of interest saved with its chunk. A living entity inside one gets reduced gravity
 * (a transient modifier on {@code generic.gravity}, synced to players) and takes no fall damage while it drifts; leaving
 * the sphere puts it back. A Drift Crystal works only in the End and never inside a domain, where the world behaves
 * predictably. Checked every 10 ticks per entity.
 */
public final class DriftFields {
    private DriftFields() {}

    public static final ResourceLocation MODIFIER = EndOverhaul.id("drift_field");
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> SHELF_BIOME =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, EndOverhaul.id("crystal_shelf"));
    /** The game-test server runs in a superflat Overworld: fields work there too, so tests can reach them. */
    private static boolean testServer(Level level) {
        return level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DriftFields::onTick);
    }

    /** Whether a Drift Crystal at {@code pos} makes a field: in the End, outside every domain. */
    public static boolean activeAt(Level level, BlockPos pos) {
        if (level.dimension() != Level.END) return testServer(level);
        if (!EndLattice.hasActive()) return true;
        var l = EndLattice.active();
        double s = l.settings().endScale();
        return EndZones.pastEdge(l, (pos.getX() + 0.5) / s, (pos.getZ() + 0.5) / s) > 0;
    }

    /**
     * Whether a field could reach {@code pos} at all: in the End, only near the Shelf band (grown crystals stand only
     * there). Pure maths on the lattice, so the POI scan runs only for entities out on the Shelf.
     */
    static boolean nearShelf(Level level, BlockPos pos) {
        if (level.dimension() != Level.END) return testServer(level);
        if (!EndLattice.hasActive()) return false;
        var l = EndLattice.active();
        double s = l.settings().endScale(), slack = (EndOverhaulConfig.shelfRadius() + 32) / s;
        double past = EndZones.pastEdge(l, (pos.getX() + 0.5) / s, (pos.getZ() + 0.5) / s);
        double from = Math.max(EndOverhaulConfig.shelfStart(), EndOverhaulConfig.biomeMargin() + 1);
        return from < EndOverhaulConfig.biomeDeep() && past > from - slack && past < EndOverhaulConfig.biomeDeep() + slack;
    }

    /** The nearest working Drift Crystal whose field holds {@code pos}, if any. */
    public static Optional<BlockPos> fieldAt(ServerLevel level, BlockPos pos) {
        if (!nearShelf(level, pos)) return Optional.empty();
        int r = EndOverhaulConfig.shelfRadius();
        // The block check is needed: a crystal broken during a packet task leaves its POI until the next server task.
        return level.getPoiManager().getInRange(h -> h.is(ModShelf.DRIFT_POI), pos, r, PoiManager.Occupancy.ANY)
                .map(p -> p.getPos()).filter(p -> level.isLoaded(p) && level.getBlockState(p).is(ModShelf.DRIFT_CRYSTAL.get())
                        && level.getBlockState(p).getValue(DriftCrystalBlock.NATURAL) && activeAt(level, p))
                .min(java.util.Comparator.comparingDouble(p -> p.distSqr(pos)));
    }

    private static void onTick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof LivingEntity le) || !(le.level() instanceof ServerLevel level)) return;
        AttributeInstance g = le.getAttribute(Attributes.GRAVITY);
        if (g == null) return;
        AttributeModifier had = g.getModifier(MODIFIER);
        // Fields exist only in the End: elsewhere there is nothing to look for, and a modifier carried out (a player
        // keeps its entity across dimensions) comes off at once.
        if (level.dimension() != Level.END && !testServer(level)) {
            if (had != null) g.removeModifier(MODIFIER);
            return;
        }
        boolean in = had != null;
        if (in) le.resetFallDistance(); // drifting down is never a fall
        // Every 10 ticks; every tick for something falling fast toward a field, so it can't drop through one unseen.
        boolean due = (le.tickCount + le.getId()) % 10 == 0 || (!in && le.getDeltaMovement().y < -0.5);
        if (!due) return;
        boolean now = fieldAt(level, le.blockPosition()).isPresent();
        double amount = EndOverhaulConfig.shelfGravity() - 1.0;
        if (now && in && had.amount() == amount) return;
        if (!now && !in) return;
        g.removeModifier(MODIFIER);
        if (now) {
            g.addTransientModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            le.resetFallDistance();
        }
    }
}
