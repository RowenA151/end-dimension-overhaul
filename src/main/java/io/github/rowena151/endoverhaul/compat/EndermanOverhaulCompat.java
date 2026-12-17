package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.domain.EndermanCalm;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * Optional compat with Enderman Overhaul (Bonsai Studios; NeoForge 1.21.1 build 2.0.3, entity ids
 * {@code endermanoverhaul:end_enderman} and {@code endermanoverhaul:end_islands_enderman} for the End). No compile
 * dependency: its Endermen are found by registry namespace and by our entity tag
 * {@code endoverhaul:enderman_overhaul/end_variants}; its per-biome spawns are data (biome modifiers under
 * {@code neoforge:mod_loaded}, in {@code data/endoverhaul/neoforge/biome_modifier/compat/endermanoverhaul}). Nothing
 * here is registered unless the mod is present.
 * <ul>
 * <li>Its End variants' natural spawns lean to living domains: kept by the spot's life ({@link DomainLife#spawnShare}).</li>
 * <li>Its always-hostile End variants keep our stare rule ({@link EndermanCalm}) inside living domains.</li>
 * <li>None of its Endermen turn on the First.</li>
 * </ul>
 * Its variants extend vanilla's Enderman, so the stare threshold and the dragon head already apply to them everywhere.
 */
public final class EndermanOverhaulCompat {
    private EndermanOverhaulCompat() {}

    public static final String MODID = "endermanoverhaul";
    /** Its End-relevant variants (optional entries, so the tag is empty without the mod). */
    public static final TagKey<EntityType<?>> END_VARIANTS = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("enderman_overhaul/end_variants"));

    public static boolean loaded() {
        return ModList.get() != null && ModList.get().isLoaded(MODID);
    }

    public static void register() {
        if (!loaded()) return;
        NeoForge.EVENT_BUS.addListener(EndermanOverhaulCompat::onPositionCheck);
        NeoForge.EVENT_BUS.addListener(EndermanOverhaulCompat::onTarget);
        EndOverhaul.LOGGER.info("Enderman Overhaul found: its End variants follow the domains");
    }

    /** Whether {@code type} is one of Enderman Overhaul's. */
    public static boolean isTheirs(EntityType<?> type) {
        return MODID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace());
    }

    /**
     * How alive End block (x, z) is, 0..1: by its distance into a living domain (1 at the centre, {@code domainEdgeLife}
     * at the edge), 0 in the Wastes or a slain domain. The life-value system can replace this one method.
     */
    public static double life(ServerLevel level, double x, double z) {
        Cluster c = Domains.livingAt(level, x, z);
        if (c == null) return 0;
        int e = EndLattice.get(level.getServer()).settings().endScale();
        return DomainLife.lushness(c.distance(x / e, z / e), c.domainRadius(), EndOverhaulConfig.eoDomainEdgeLife());
    }

    private static void onPositionCheck(MobSpawnEvent.PositionCheck e) {
        if (e.getSpawnType() != MobSpawnType.NATURAL && e.getSpawnType() != MobSpawnType.CHUNK_GENERATION) return;
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        Entity mob = e.getEntity();
        if (!mob.getType().is(END_VARIANTS)) return;
        double keep = DomainLife.spawnShare(life(level, mob.getX(), mob.getZ()), EndOverhaulConfig.eoQuietSpawnShare());
        if (keep < 1 && level.getRandom().nextDouble() >= keep) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    private static void onTarget(LivingChangeTargetEvent e) {
        if (!(e.getEntity() instanceof EnderMan man) || !isTheirs(man.getType())) return;
        var target = e.getNewAboutToBeSetTarget();
        if (target == null) return;
        if (target instanceof io.github.rowena151.endoverhaul.entity.TheFirst) {
            if (EndOverhaulConfig.eoSpareTheFirst()) e.setCanceled(true);
            return;
        }
        if (!(target instanceof Player p) || !EndOverhaulConfig.eoCalmInLivingDomains() || !man.getType().is(END_VARIANTS)) return;
        if (!(man.level() instanceof ServerLevel level) || man.isAngryAt(p) || man.getLastHurtByMob() == p) return;
        if (Domains.livingAt(level, man.getX(), man.getZ()) == null) return;
        if (!EndermanCalm.allowAnger(man, p, level.getGameTime())) e.setCanceled(true);
    }
}
