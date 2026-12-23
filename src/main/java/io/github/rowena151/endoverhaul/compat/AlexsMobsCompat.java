package io.github.rowena151.endoverhaul.compat;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.AlexsMobsConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.fluid.VoidTearsBlock;
import io.github.rowena151.endoverhaul.lattice.DomainLife;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Optional compat with Alex's Mobs. It has no official 1.21.1 build; its three NeoForge ports (Alex's Mobs Continued, the
 * Unofficial Port and AlexsMobsNeo) share one mod id, one set of entity and item ids and the original's class names, so
 * everything here goes by id, by name or by data and works with any of them. No compile dependency; nothing is
 * registered unless the mod is present.
 * <ul>
 * <li>Its End creatures come by {@code #minecraft:is_end}, which here is ten biomes: biome modifiers under
 * {@code compat/alexsmobs} leave each the few that suit it, and their numbers lean to living land (this class).</li>
 * <li>Its Void Worm hunts any dragon on sight and would win the player's kill: it leaves ours be. It is
 * called by an item lost under y -60, where our sea floor mostly holds one at just -60: the tears take it.</li>
 * <li>It reads the ground off the heightmap, which here can be a sky island: mixins {@code AlexsMobs*Mixin} ask {@link #ground}.</li>
 * <li>Its Transmutation Table and Mimicream copy items: ours in {@link #NOT_TRANSMUTED} and {@link #NOT_COPIED} join its own block lists.</li>
 * </ul>
 */
public final class AlexsMobsCompat {
    private AlexsMobsCompat() {}

    public static final String MODID = "alexsmobs";
    /** Its creatures that spawn in the End by biome (optional entries, so the tag is empty without the mod). */
    public static final TagKey<EntityType<?>> END_CREATURES = TagKey.create(Registries.ENTITY_TYPE, EndOverhaul.id("alexs_mobs/end_creatures"));
    public static final TagKey<Item> NOT_TRANSMUTED = TagKey.create(Registries.ITEM, EndOverhaul.id("alexs_mobs/not_transmuted"));
    public static final TagKey<Item> NOT_COPIED = TagKey.create(Registries.ITEM, EndOverhaul.id("alexs_mobs/not_copied"));

    private static final String CONFIG = "com.github.alexthe666.alexsmobs.config.AMConfig";

    /** Under the height (-60) where its Mysterious Worm calls the Void Worm. */
    private static final double WORM_CALLED = -60.5;
    /** On a Mysterious Worm the tears have taken once: should its config call no worm, the item is left where it is. */
    private static final String TAKEN = EndOverhaul.MODID + ":taken_by_tears";

    private static boolean listsBroken;

    public static boolean loaded() {
        return ModList.get() != null && ModList.get().isLoaded(MODID);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public static void register() {
        if (!loaded()) return;
        NeoForge.EVENT_BUS.addListener(AlexsMobsCompat::onPositionCheck);
        NeoForge.EVENT_BUS.addListener(AlexsMobsCompat::onTarget);
        NeoForge.EVENT_BUS.addListener(AlexsMobsCompat::onDamage);
        NeoForge.EVENT_BUS.addListener(AlexsMobsCompat::onEntityTick);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> protectItems());
        // its config, when it is read again, puts its own lists back
        NeoForge.EVENT_BUS.addListener((PlayerContainerEvent.Open e) -> protectItems());
        EndOverhaul.LOGGER.info("Alex's Mobs found: its End creatures keep to their biomes");
    }

    /** Whether {@code type} is one of Alex's Mobs'. */
    public static boolean isTheirs(EntityType<?> type) {
        return MODID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace());
    }

    private static boolean isWorm(@Nullable Entity e) {
        return e != null && isTheirs(e.getType()) && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().startsWith("void_worm");
    }

    private static void onPositionCheck(MobSpawnEvent.PositionCheck e) {
        boolean newLand = e.getSpawnType() == MobSpawnType.CHUNK_GENERATION;
        if (!newLand && e.getSpawnType() != MobSpawnType.NATURAL || !e.getEntity().getType().is(END_CREATURES)) return;
        ServerLevel level = e.getLevel().getLevel();
        if (level.dimension() != Level.END) return;
        // new land is made off the server thread and knows nothing of live domains: a flat share
        double keep = newLand ? AlexsMobsConfig.newLandSpawnShare()
                : DomainLife.spawnShare(Domains.life(level, e.getX(), e.getZ()), AlexsMobsConfig.quietSpawnShare());
        if (keep < 1 && e.getLevel().getRandom().nextDouble() >= keep) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    /** Whether {@code by}, one of theirs, is to leave {@code victim} alone. */
    private static boolean spared(@Nullable Entity by, LivingEntity victim) {
        if (victim instanceof TheFirst) return AlexsMobsConfig.spareTheFirst() && by != null && isTheirs(by.getType());
        return victim instanceof EnderDragon && AlexsMobsConfig.voidWormSparesDragons() && isWorm(by);
    }

    private static void onTarget(LivingChangeTargetEvent e) {
        LivingEntity target = e.getNewAboutToBeSetTarget();
        if (target != null && spared(e.getEntity(), target)) e.setCanceled(true);
    }

    private static void onDamage(LivingIncomingDamageEvent e) {
        // whoever is behind the blow: a player's shot from one of its weapons is the player's
        Entity by = e.getSource().getEntity() != null ? e.getSource().getEntity() : e.getSource().getDirectEntity();
        if (spared(by, e.getEntity())) e.setCanceled(true);
    }

    /**
     * Its Void Worm comes for a Mysterious Worm under y -60, checked at the start of the item's tick. Two in three that fall
     * into the tears end on a sea floor at -60 or higher and called nothing: a block deep in the tears is lost enough.
     */
    private static void onEntityTick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof ItemEntity item) || item.getY() > VoidTearsBlock.SEA_LEVEL - 1 || item.level().isClientSide || item.level().dimension() != Level.END) return;
        if (item.getY() < -60 || item.isRemoved() || !AlexsMobsConfig.tearsTakeMysteriousWorm() || !item.getItem().is(h -> h.is(id("mysterious_worm")))) return;
        if (!(item.level().getBlockState(item.blockPosition()).getBlock() instanceof VoidTearsBlock) || item.getPersistentData().getBoolean(TAKEN)) return;
        item.getPersistentData().putBoolean(TAKEN, true);
        item.setPos(item.getX(), WORM_CALLED, item.getZ());
    }

    /** The ground its creatures and portals mean by the heightmap: the islands', never a sky island's top in the End. */
    public static BlockPos ground(Level level, Heightmap.Types type, BlockPos pos) {
        return AlexsMobsConfig.groundBelowSky() ? SkyGround.heightmapPos(level, type, pos) : level.getHeightmapPos(type, pos);
    }

    public static int ground(Level level, Heightmap.Types type, int x, int z) {
        return AlexsMobsConfig.groundBelowSky() ? SkyGround.height(level, type, x, z) : level.getHeight(type, x, z);
    }

    /**
     * The ground a Void Worm flies over. It looks for the first solid block below it and, over a void with none, keeps to the
     * islands' height; our End has a floor under the tear sea, so it stayed down there, under the islands, and never saw the
     * player. The deep counts only when whom it hunts is in it; else its ground is the island over it, or the islands' height.
     */
    public static BlockPos wormGround(Mob worm, BlockPos found) {
        int from = AlexsMobsConfig.voidWormGroundFrom();
        if (found.getY() >= from || worm.level().dimension() != Level.END || huntsBelow(worm, from)) return found;
        // never the raw heightmap: a sky island far over the sea is no ground to fly to
        BlockPos island = SkyGround.heightmapPos(worm.level(), Heightmap.Types.MOTION_BLOCKING, found);
        return island.getY() > from ? island.below() : found.atY(AlexsMobsConfig.voidWormOpenHeight());
    }

    /** Where a Void Worm's portal leads: over open sea it comes out as if there were nothing below, as in the void it was made for. */
    public static BlockPos wormPortal(Mob worm, Heightmap.Types type, BlockPos pos) {
        BlockPos ground = ground(worm.level(), type, pos);
        int from = AlexsMobsConfig.voidWormGroundFrom();
        return ground.getY() < from && !huntsBelow(worm, from) ? ground.atY(from) : ground;
    }

    private static boolean huntsBelow(Mob worm, int y) {
        return worm.getTarget() != null && worm.getTarget().getY() < y;
    }

    /**
     * The height a tamed Cosmaw takes its falling owner to be at: in the End, low enough to be caught at once from
     * {@code alexsMobs.cosmawCatchHeight} down. Its own -50 leaves a fall two ticks before the tears carry the owner home.
     * Only over open tears and not on wings: a catch lifts the owner to the Cosmaw, and a hop down the deep layer is no fall.
     */
    public static double fallHeight(LivingEntity owner, double y) {
        if (y <= -50 || y > AlexsMobsConfig.cosmawCatchHeight() || owner.level().dimension() != Level.END || owner.isFallFlying()) return y;
        return overOpenTears(owner.level(), owner.blockPosition()) ? -50 : y;
    }

    private static boolean overOpenTears(Level level, BlockPos from) {
        BlockPos.MutableBlockPos m = from.mutable();
        for (int y = from.getY(); y >= VoidTearsBlock.SEA_LEVEL - 1; y--) {
            var state = level.getBlockState(m.setY(y));
            if (state.getBlock() instanceof VoidTearsBlock) return true;
            if (state.blocksMotion()) return false;
        }
        return false;
    }

    /**
     * Where a Dimensional Carver leads a player who never slept: it takes the height of its own dimension at 0, 0, which in
     * our End is the tear sea or a sky island, for a height in the Overworld. From the End it is the world's spawn.
     */
    public static BlockPos carverHome(Level level, BlockPos otherwise) {
        return level instanceof ServerLevel s && s.dimension() == Level.END ? s.getServer().overworld().getSharedSpawnPos() : otherwise;
    }

    /** Adds our tagged items to its two block lists (public static fields its config fills), if they are not there. */
    static synchronized void protectItems() {
        if (listsBroken || !AlexsMobsConfig.protectItems()) return;
        try {
            Class<?> config = Class.forName(CONFIG);
            extend(config, "transmutationBlacklist", NOT_TRANSMUTED);
            extend(config, "mimicreamBlacklist", NOT_COPIED);
        } catch (ReflectiveOperationException | ClassCastException | LinkageError x) {
            listsBroken = true; // a port that keeps them elsewhere: say so once
            EndOverhaul.LOGGER.warn("Alex's Mobs keeps its item block lists somewhere new; its Transmutation Table and Mimicream may copy End items", x);
        }
    }

    private static void extend(Class<?> config, String field, TagKey<Item> tag) throws ReflectiveOperationException {
        var f = config.getField(field);
        List<?> now = (List<?>) f.get(null);
        Set<Object> all = new LinkedHashSet<>(now);
        for (var item : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) item.unwrapKey().ifPresent(k -> all.add(k.location().toString()));
        if (all.size() > new LinkedHashSet<>(now).size()) f.set(null, List.copyOf(all));
    }
}
