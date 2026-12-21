package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Breath;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * What a cluster's dragon leaves when it dies: its Heart, its Head, two Wing Membranes, a pile of Dragon Scales and its
 * XP on the perch; the Roost's air collapsing into a breath storm (bottleable clouds and, for its duration, a violet
 * fog inside it); and the Eyrie Vault under the perch, sealed while the
 * dragon lived, opening (once per player, vanilla rules) for a Dragon Scale.
 */
public final class EyrieRewards {
    private EyrieRewards() {}

    public static final ResourceKey<LootTable> VAULT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("vault/eyrie"));

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EyrieRewards::sealedVault);
        // The dragon's body breaks what it flies through (vanilla checkWalls); never the Eyrie Spire, which stands
        // under its circle beside the perch.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent e) -> {
            if (e.getEntity() instanceof ClusterDragon && e.getEntity().level() instanceof ServerLevel level
                    && io.github.rowena151.endoverhaul.worldgen.EyrieGen.inSpire(level.getSeed(), e.getPos().getX(), e.getPos().getZ()))
                e.setCanceled(true);
        });
        // The kill's XP is paid on the perch by drop(), first kill or not; vanilla's death-animation XP would add 500 more.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent e) -> {
            if (e.getEntity() instanceof ClusterDragon) e.setDroppedExperience(0);
        });
    }

    /**
     * Drops every reward beside the bedrock socket on the perch floor {@code floor} (the block under the socket):
     * {@code firstKill} pays the large XP sum, and {@code storm} lets the Roost's air collapse into the breath storm.
     */
    public static List<ItemStack> drop(ServerLevel end, BlockPos floor, boolean firstKill, long domainAge, boolean storm) {
        return drop(end, floor, firstKill, domainAge, storm, 1);
    }

    /**
     * As {@link #drop(ServerLevel, BlockPos, boolean, long, boolean)}, for a fight of {@code fighters} players: each past
     * the first adds {@code dragonCombat.scalesPerFighter} Dragon Scales and {@code dragonCombat.xpPerFighter} of the XP.
     */
    public static List<ItemStack> drop(ServerLevel end, BlockPos floor, boolean firstKill, long domainAge, boolean storm, int fighters) {
        List<ItemStack> loot = new ArrayList<>();
        loot.add(new ItemStack(ModItems.DRAGON_HEART.get()));
        loot.add(new ItemStack(Items.DRAGON_HEAD));
        if (EndOverhaulConfig.killMembranes() > 0) loot.add(new ItemStack(ModItems.WING_MEMBRANE.get(), EndOverhaulConfig.killMembranes()));
        int min = EndOverhaulConfig.killScalesMin(), max = EndOverhaulConfig.killScalesMax();
        int scales = min + end.random.nextInt(max - min + 1)
                + DragonCombatRules.extraScales(fighters, io.github.rowena151.endoverhaul.config.DragonCombatConfig.scalesPerFighter());
        if (scales > 0) loot.add(new ItemStack(ModItems.DRAGON_SCALE.get(), scales));
        // The cluster's one egg (docs/05: a trophy and a compass): dropped with the rest, so it never sits on the
        // pedestal the Heart needs, and never teleports off the island when someone reaches for it.
        if (firstKill && EndOverhaulConfig.firstKillEgg()) loot.add(new ItemStack(Items.DRAGON_EGG));
        // On the dais, four blocks south of the post.
        Vec3 at = Vec3.atBottomCenterOf(floor.above().south(4));
        for (ItemStack stack : loot) {
            ItemEntity item = new ItemEntity(end, at.x, at.y, at.z, stack.copy(), 0.0, 0.0, 0.0);
            // The Heart is the only way to resummon this dragon, and the Head its trophy: neither may despawn.
            if (stack.is(ModItems.DRAGON_HEART.get()) || stack.is(Items.DRAGON_HEAD) || stack.is(Items.DRAGON_EGG)) item.setUnlimitedLifetime();
            else item.setExtendedLifetime();
            end.addFreshEntity(item);
        }
        int xp = DragonCombatRules.scaledXp(firstKill ? EndOverhaulConfig.firstKillXp() : EndOverhaulConfig.repeatKillXp(), fighters,
                io.github.rowena151.endoverhaul.config.DragonCombatConfig.xpPerFighter());
        // Orbs set down still: vanilla's award scatters them off the dais and down the hill.
        if (end.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT))
            while (xp > 0) {
                int v = ExperienceOrb.getExperienceValue(xp);
                xp -= v;
                ExperienceOrb orb = new ExperienceOrb(end, at.x, at.y + 0.5, at.z, v);
                orb.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                end.addFreshEntity(orb);
            }
        if (storm) {
            int days = (int) Math.min(Integer.MAX_VALUE, Math.max(0, domainAge) / 24000L);
            int clouds = Math.min(EndOverhaulConfig.breathStormCloudsMax(),
                    EndOverhaulConfig.breathStormClouds() + days * EndOverhaulConfig.breathStormCloudsPerDay());
            // no clouds settled (the Eyrie's ground unloaded or gone), no fog: the fog is the clouds'
            if (Breath.storm(end, floor, clouds, EndOverhaulConfig.breathStormDuration()) > 0)
                io.github.rowena151.endoverhaul.domain.BreathStormFog.begin(end, floor, days);
        }
        return loot;
    }

    /**
     * What a wild dragon leaves on its nest (V1-A): lesser drops than the portal dragon's, no Heart, no Head, no egg:
     * {@code wildDragons.membranes} Wing Membranes, {@code wildDragons.scalesMin..Max} Dragon Scales and
     * {@code wildDragons.xp} XP, at {@code at} (the ground on the nest), more for a fight of several {@code fighters} as
     * the Eyrie dragon's kill.
     */
    public static List<ItemStack> dropWild(ServerLevel end, BlockPos at, int fighters) {
        List<ItemStack> loot = new ArrayList<>();
        if (EndOverhaulConfig.wildMembranes() > 0) loot.add(new ItemStack(ModItems.WING_MEMBRANE.get(), EndOverhaulConfig.wildMembranes()));
        int min = EndOverhaulConfig.wildScalesMin(), max = EndOverhaulConfig.wildScalesMax();
        int scales = min + end.random.nextInt(max - min + 1)
                + DragonCombatRules.extraScales(fighters, io.github.rowena151.endoverhaul.config.DragonCombatConfig.scalesPerFighter());
        if (scales > 0) loot.add(new ItemStack(ModItems.DRAGON_SCALE.get(), scales));
        for (ItemStack stack : loot) {
            ItemEntity item = new ItemEntity(end, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, stack.copy(), 0.0, 0.0, 0.0);
            item.setExtendedLifetime();
            end.addFreshEntity(item);
        }
        int xp = DragonCombatRules.scaledXp(EndOverhaulConfig.wildXp(), fighters, io.github.rowena151.endoverhaul.config.DragonCombatConfig.xpPerFighter());
        if (end.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT))
            while (xp > 0) {
                int v = ExperienceOrb.getExperienceValue(xp);
                xp -= v;
                ExperienceOrb orb = new ExperienceOrb(end, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, v);
                orb.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                end.addFreshEntity(orb);
            }
        return loot;
    }

    /**
     * The perch floor under the bedrock socket at End (x, z): the first non-bedrock block below the socket, which lies at
     * the bottom of the nest's hollow (worlds made before 2026-12-17 have a three-high post there instead; it is found
     * the same way). Whatever stands on it (a Heart on its pedestal, a dropped block) is looked past. Loads the chunk.
     */
    public static BlockPos floor(ServerLevel end, int x, int z) {
        end.getChunk(x >> 4, z >> 4);
        int top = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top, z);
        for (int i = 0; i < POST_LOOK && p.getY() > end.getMinBuildHeight() && !end.getBlockState(p).is(Blocks.BEDROCK); i++) p.move(0, -1, 0);
        if (!end.getBlockState(p).is(Blocks.BEDROCK)) return new BlockPos(x, top, z);
        while (p.getY() > end.getMinBuildHeight() && end.getBlockState(p).is(Blocks.BEDROCK)) p.move(0, -1, 0);
        return p.immutable();
    }

    /** How far down from the top the socket is looked for, past whatever stands on it. */
    private static final int POST_LOOK = 16;

    /**
     * The pedestal: the place just above the perch's bedrock over {@code floor}, where the dragon lies and a Heart is
     * set to resummon it. The nest's socket is one block (an older world's post is three), so it is read, not assumed.
     */
    public static BlockPos pedestal(net.minecraft.world.level.BlockGetter level, BlockPos floor) {
        BlockPos.MutableBlockPos p = floor.above().mutable();
        for (int i = 0; i < 8 && level.getBlockState(p).is(Blocks.BEDROCK); i++) p.move(0, 1, 0);
        return p.immutable();
    }

    /** An Eyrie Vault, or a vanilla vault an older world generated in its place. */
    public static boolean isVault(BlockState s) {
        return s.is(io.github.rowena151.endoverhaul.registry.ModEnchanting.EYRIE_VAULT.get()) || s.is(Blocks.VAULT);
    }

    /** Whether the vault at {@code pos} is a cluster's Eyrie Vault whose dragon still lives. */
    public static boolean sealed(ServerLevel end, BlockPos pos) {
        if (end.dimension() != Level.END || !isVault(end.getBlockState(pos))) return false;
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        // The vault belongs to the nearest cluster: it sits in the Eyrie Spire's pod (T13), or under the perch in worlds
        // made before the Spire.
        Cluster c = l.nearestCluster(pos.getX() / (double) e, pos.getZ() / (double) e);
        int[] perch = DragonArena.perch(c, e, EndOverhaulConfig.perchOffset());
        int[] spire = EyrieLayout.spire(c.centerX() * e, c.centerZ() * e, EndOverhaulConfig.spireOffset());
        if (!DragonArena.inRoost(pos.getX(), pos.getZ(), perch[0], perch[1], EndOverhaulConfig.vaultReach())
                && !DragonArena.inRoost(pos.getX(), pos.getZ(), spire[0], spire[1], EyrieLayout.SPIRE_REACH)) return false;
        return DomainRegistry.get(end.getServer()).touch(c.cell(), end.getGameTime()).state() == DomainState.ACTIVE;
    }

    private static void sealedVault(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !sealed(level, e.getPos())) return;
        e.getEntity().displayClientMessage(Component.translatable("message.endoverhaul.vault_sealed"), true);
        e.setCancellationResult(InteractionResult.FAIL);
        e.setCanceled(true);
    }

    /** The perch floor of cluster {@code cell}. Loads its chunk. */
    public static BlockPos perch(ServerLevel end, CellPos cell) {
        ClusterLattice l = EndLattice.get(end.getServer());
        int[] p = DragonArena.perch(l.cluster(cell), l.settings().endScale(), EndOverhaulConfig.perchOffset());
        return floor(end, p[0], p[1]);
    }
}
