package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The kill's visible cost. A creature of the dragon's domain (one with a fate in config) outside an active domain and
 * outside a placed Heart's shelter is Destabilised; when its grace runs out it meets its fate. Its clock starts when its
 * domain died (the registry's clear tick), or when it was first found outside shelter, so an unloaded creature is in the
 * right state the moment it loads. Back in an active domain or a Heart's zone it recovers and its clock is cleared.
 * Chain Posts in a dead domain crumble as players come near them.
 */
public final class Destabilisation {
    private Destabilisation() {}

    public static final String SINCE = "endoverhaul_destabilised_since";

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == Level.END
                    && level.getGameTime() % EndOverhaulConfig.destabiliseInterval() == 0) tick(level, level.getGameTime());
        });
    }

    /** One check of every fated creature and of the Chain Posts near players, as of game time {@code now}. */
    public static void tick(ServerLevel end, long now) {
        Map<String, Fate> fates = fates();
        if (!fates.isEmpty()) {
            // Collect first: meeting a fate removes entities and drops items, which would change the map mid-walk.
            List<LivingEntity> fated = new ArrayList<>();
            for (Entity entity : end.getAllEntities()) {
                if (entity instanceof LivingEntity living && living.isAlive()
                        && fates.containsKey(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString())) fated.add(living);
            }
            List<BlockPos> hearts = HeartRegistry.get(end.getServer()).in(end.dimension().location().toString());
            for (LivingEntity living : fated) {
                if (!living.isAlive() || living.getTags().contains(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.RESHELLED)) continue; // the shell somebody gave it stays on
                Fate fate = fates.get(BuiltInRegistries.ENTITY_TYPE.getKey(living.getType()).toString());
                DomainRegistry.Entry dead = deadDomain(end, living.getX(), living.getZ());
                if (dead == null && living instanceof Shulker shulker && !shulker.hasCustomName() && !shulker.isNoAi() && !shulker.isPassenger()
                        && !Domains.isActive(end, living.getX(), living.getZ()) && !nearHeart(hearts, living.position())
                        && end.random.nextDouble() < EndOverhaulConfig.shelllessWastesChance()) {
                    // Out in the Wastes a shell stops making sense: now and then a shulker sheds it.
                    io.github.rowena151.endoverhaul.shellless.Shedding.shed(end, shulker);
                    continue;
                }
                if (dead == null || nearHeart(hearts, living.position()) || dragonkindAloft(end, living)) {
                    // Not in a dead domain (alive, or never one: the Wastes), sheltered by a Heart, or a Wyrm up in the sky: unaffected.
                    update(end, living, fate, true, 0, now);
                    continue;
                }
                update(end, living, fate, false, clockStart(living, dead), now);
            }
        }
        for (ServerPlayer p : end.players()) {
            if (!p.isSpectator() && deadDomain(end, p.getX(), p.getZ()) != null) crumblePosts(end, p.position());
        }
    }

    private static final java.util.Set<String> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Parsed fates from config, by entity type id. */
    public static Map<String, Fate> fates() {
        Map<String, Fate> out = new HashMap<>();
        EndOverhaulConfig.destabiliseFates().forEach((id, spec) -> {
            Fate f = Fate.parse(spec);
            if (f != null) out.put(id, f);
            else if (WARNED.add(id + "=" + spec)) EndOverhaul.LOGGER.warn("Ignoring malformed destabilised fate {}={}", id, spec);
        });
        return out;
    }

    /** Whether a creature at {@code at} is spared: outside any dead domain, or within a placed Heart's zone. */
    public static boolean sheltered(ServerLevel level, Vec3 at) {
        return deadDomain(level, at.x, at.z) == null || inHeartZone(level, at);
    }

    /** A Wyrm in the sky biomes (docs/22): the dragons' own air holds it, whatever became of the domain below. */
    private static boolean dragonkindAloft(ServerLevel end, LivingEntity e) {
        return e instanceof io.github.rowena151.endoverhaul.entity.Wyrm && io.github.rowena151.endoverhaul.skylife.SkyHold.inSky(end, e.position());
    }

    /** Whether {@code at} is within a placed Dragon Heart's radius in its level. */
    public static boolean inHeartZone(ServerLevel level, Vec3 at) {
        return nearHeart(HeartRegistry.get(level.getServer()).in(level.dimension().location().toString()), at);
    }

    /** A placed Dragon Heart whose radius holds {@code at}, or null. */
    public static BlockPos heartOver(ServerLevel level, Vec3 at) {
        double r2 = (double) EndOverhaulConfig.heartRadius() * EndOverhaulConfig.heartRadius();
        for (BlockPos h : HeartRegistry.get(level.getServer()).in(level.dimension().location().toString()))
            if (Vec3.atCenterOf(h).distanceToSqr(at) <= r2) return h;
        return null;
    }

    private static boolean nearHeart(List<BlockPos> hearts, Vec3 at) {
        double r2 = (double) EndOverhaulConfig.heartRadius() * EndOverhaulConfig.heartRadius();
        for (BlockPos h : hearts) if (Vec3.atCenterOf(h).distanceToSqr(at) <= r2) return true;
        return false;
    }

    /**
     * When the creature's grace began: when its domain died. A clock from an earlier death (before a resummon and a
     * second kill) never runs ahead of the latest death.
     */
    static long clockStart(LivingEntity e, DomainRegistry.Entry dead) {
        var data = e.getPersistentData();
        long since = dead.stateSince();
        if (data.contains(SINCE) && dead.state() != DomainState.SLAIN) since = data.getLong(SINCE);
        else if (data.contains(SINCE)) since = Math.max(data.getLong(SINCE), dead.stateSince());
        return since;
    }

    /**
     * Applies the state to one creature as of {@code now}. Sheltered: the effect and clock go. Otherwise Destabilised for
     * the grace left, or its fate if none is left. Returns true if the fate was met.
     */
    public static boolean update(ServerLevel level, LivingEntity e, Fate fate, boolean sheltered, long since, long now) {
        var effect = io.github.rowena151.endoverhaul.registry.ModPotions.DESTABILISED;
        if (sheltered) {
            if (e.hasEffect(effect)) e.removeEffect(effect);
            e.getPersistentData().remove(SINCE);
            return false;
        }
        e.getPersistentData().putLong(SINCE, since);
        long left = fate.remaining(since, now);
        if (left > 0) {
            int ticks = (int) Math.min(Integer.MAX_VALUE, left);
            MobEffectInstance cur = e.getEffect(effect);
            if (cur == null || cur.getDuration() < ticks - EndOverhaulConfig.destabiliseInterval() * 2) {
                if (cur != null) e.removeEffect(effect);
                e.addEffect(new MobEffectInstance(effect, ticks, 0, false, true, true));
            }
            return false;
        }
        // A named or kept creature is not taken: it stays Destabilised until a Heart or a resummon saves it.
        // An Ingestor shrinking back into a Brewer loses nothing for good (it keeps its name, its spill drops), so it shrinks even when kept.
        boolean shrinks = fate.kind() == Fate.Kind.SHRINK && e instanceof io.github.rowena151.endoverhaul.brewer.Ingestor;
        if (!shrinks && (e.hasCustomName() || (e instanceof net.minecraft.world.entity.Mob m && m.isPersistenceRequired() && !(e instanceof Shulker)))) {
            if (!e.hasEffect(effect)) e.addEffect(new MobEffectInstance(effect, 20 * 60 * 60, 0, false, true, true));
            return false;
        }
        meet(level, e, fate.kind());
        return true;
    }

    private static void meet(ServerLevel level, LivingEntity e, Fate.Kind kind) {
        if (e instanceof net.minecraft.world.entity.Mob m && m.isLeashed()) m.dropLeash(true, true);
        switch (kind) {
            case DIE -> e.kill();
            // A Wyrm drops from the sky and dies where it lands, scattering its last scales.
            case FALL -> {
                if (e instanceof io.github.rowena151.endoverhaul.entity.Wyrm w) w.fall();
                else e.kill();
            }
            case SHRINK -> {
                if (e instanceof io.github.rowena151.endoverhaul.brewer.Ingestor i) i.shrink();
                else e.discard();
            }
            case SHED -> {
                // The shell falls away cracked, and the soft body is left as a Shellless Shulker.
                if (e instanceof Shulker s) io.github.rowena151.endoverhaul.shellless.Shedding.shed(level, s);
                else e.discard();
            }
        }
    }

    /** The registry entry of the dead (slain or abandoned) domain covering End block (x, z), or null. */
    public static DomainRegistry.Entry deadDomain(ServerLevel end, double x, double z) {
        if (end.dimension() != Level.END) return null;
        // The one rule Domains uses (main and wild domains alike), so "dead" and "active" never disagree near a border.
        var c = Domains.at(end, x, z);
        if (c == null) return null;
        var entry = DomainRegistry.get(end.getServer()).peek(c);
        return entry != null && entry.state() != DomainState.ACTIVE ? entry : null;
    }

    /** Chain Posts near {@code at} that stand in a dead domain go inert and crumble. Returns how many. */
    public static int crumblePosts(ServerLevel end, Vec3 at) {
        int r = EndOverhaulConfig.postRange();
        BlockPos center = BlockPos.containing(at);
        List<BlockPos> posts = end.getPoiManager()
                .getInSquare(h -> h.is(ModDomain.CHAIN_POST_POI), center, r, PoiManager.Occupancy.ANY)
                .map(poi -> poi.getPos()).filter(end::isLoaded).filter(p -> deadDomain(end, p.getX(), p.getZ()) != null).toList();
        for (BlockPos p : posts) {
            io.github.rowena151.endoverhaul.block.PendingBlockEntities.settle(end, p); // a post at the loaded area's edge
            end.destroyBlock(p, false);
        }
        return posts.size();
    }
}
