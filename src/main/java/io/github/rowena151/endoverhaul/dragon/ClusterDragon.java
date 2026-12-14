package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.mixin.EnderDragonAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.phys.AABB;

/**
 * One cluster's dragon: vanilla's model, sounds and attacks, flying around its own perch instead of the End's origin.
 * It belongs to a lattice cell and reports its death to {@link ClusterFights}, which owns the fight around it.
 */
public class ClusterDragon extends EnderDragon {
    private CellPos cell = new CellPos(0, 0);
    private int crystals;
    private long crystalsCountedAt = Long.MIN_VALUE;

    public ClusterDragon(EntityType<? extends EnderDragon> type, Level level) {
        super(type, level);
    }

    public CellPos cell() {
        return cell;
    }

    public void setCell(CellPos cell) {
        this.cell = cell;
    }

    /** Live crystals on this perch's pillars, counted at most once a second. */
    public int crystalsAlive() {
        long now = level().getGameTime();
        if (now - crystalsCountedAt >= 20) {
            BlockPos o = getFightOrigin();
            int r = EndOverhaulConfig.pillarRing() + 12;
            crystals = level().getEntitiesOfClass(EndCrystal.class, new AABB(o).inflate(r, 96, r)).size();
            crystalsCountedAt = now;
        }
        return crystals;
    }

    /** Vanilla's 24 flight nodes (rings of 60, 40 and 20), centered on the perch and never below it. */
    @Override
    public int findClosestNode() {
        Node[] nodes = ((EnderDragonAccessor) this).endoverhaul$nodes();
        if (nodes[0] == null) {
            BlockPos o = getFightOrigin();
            for (int i = 0; i < 24; i++) {
                int up = 5, x, z;
                if (i < 12) {
                    x = Mth.floor(60.0F * Mth.cos(2.0F * (-(float) Math.PI + (float) (Math.PI / 12) * i)));
                    z = Mth.floor(60.0F * Mth.sin(2.0F * (-(float) Math.PI + (float) (Math.PI / 12) * i)));
                } else if (i < 20) {
                    x = Mth.floor(40.0F * Mth.cos(2.0F * (-(float) Math.PI + (float) (Math.PI / 8) * (i - 12))));
                    z = Mth.floor(40.0F * Mth.sin(2.0F * (-(float) Math.PI + (float) (Math.PI / 8) * (i - 12))));
                    up += 10;
                } else {
                    x = Mth.floor(20.0F * Mth.cos(2.0F * (-(float) Math.PI + (float) (Math.PI / 4) * (i - 20))));
                    z = Mth.floor(20.0F * Mth.sin(2.0F * (-(float) Math.PI + (float) (Math.PI / 4) * (i - 20))));
                }
                int ground = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(o.getX() + x, 0, o.getZ() + z)).getY();
                int y = Math.max(o.getY() + 10, ground + up);
                nodes[i] = new Node(o.getX() + x, y, o.getZ() + z);
            }
            int[] adj = ((EnderDragonAccessor) this).endoverhaul$nodeAdjacency();
            int[] vanilla = {6146, 8197, 8202, 16404, 32808, 32848, 65696, 131392, 131712, 263424, 526848, 525313, 1581057, 3166214,
                    2138120, 6373424, 4358208, 12910976, 9044480, 9706496, 15216640, 13688832, 11763712, 8257536};
            System.arraycopy(vanilla, 0, adj, 0, 24);
        }
        return findClosestNode(getX(), getY(), getZ());
    }

    /** The player who dealt the killing blow, kept through the 10 s death (vanilla forgets kill credit after 5 s). */
    @org.jetbrains.annotations.Nullable
    private java.util.UUID slayer;

    @org.jetbrains.annotations.Nullable
    public java.util.UUID slayer() {
        return slayer;
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource src) {
        if (slayer == null && !isRemoved()) {
            net.minecraft.world.entity.Entity by = src.getEntity() != null ? src.getEntity() : getKillCredit();
            // A machine's fake player never counts: no real player could then ever lift the Heart.
            if (by instanceof net.minecraft.world.entity.player.Player pl && !(pl instanceof net.neoforged.neoforge.common.util.FakePlayer)) slayer = pl.getUUID();
        }
        super.die(src);
    }

    @Override
    public void remove(RemovalReason reason) {
        boolean first = !isRemoved();
        super.remove(reason);
        if (!first || !(level() instanceof ServerLevel server)) return;
        if (reason == RemovalReason.KILLED) ClusterFights.onKilled(server, this);
        else if (reason == RemovalReason.DISCARDED) ClusterFights.onDiscarded(server, this);
    }

    @Override
    public void tick() {
        super.tick();
        // A dragon that is not its cluster's recorded dragon (a stale copy reloaded with an old chunk, or a leftover
        // in a slain domain) leaves, so a cluster never has two.
        if (level() instanceof ServerLevel server && tickCount % 100 == 0 && dragonDeathTime == 0 && !ClusterFights.isCurrent(server, this)) {
            discard();
            return;
        }
        if (level() instanceof ServerLevel server && dragonDeathTime == 0 && tickCount % EndOverhaulConfig.xpTrailInterval() == 0) trailXp(server);
    }

    /** Flying over the Roost, the dragon trails XP: standing in the most dangerous part of the domain is paid for. */
    public boolean trailXp(ServerLevel server) {
        if (getPhaseManager().getCurrentPhase().isSitting()) return false;
        BlockPos o = getFightOrigin();
        int r = EndOverhaulConfig.roostRadius();
        if (!DragonArena.inRoost(getX(), getZ(), o.getX(), o.getZ(), r)) return false;
        // Paid to whoever stands in the Roost: no one there, no XP.
        boolean someone = false;
        for (var p : server.players()) {
            if (!p.isSpectator() && DragonArena.inRoost(p.getX(), p.getZ(), o.getX(), o.getZ(), r)) {
                someone = true;
                break;
            }
        }
        if (!someone) return false;
        net.minecraft.world.entity.ExperienceOrb.award(server, position().add(0, -2, 0), EndOverhaulConfig.xpTrailValue());
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("Cell", cell.key());
        BlockPos o = getFightOrigin();
        tag.putIntArray("Perch", new int[] {o.getX(), o.getY(), o.getZ()});
        if (slayer != null) tag.putUUID("Slayer", slayer);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cell = CellPos.fromKey(tag.getLong("Cell"));
        int[] p = tag.getIntArray("Perch");
        if (p.length == 3) setFightOrigin(new BlockPos(p[0], p[1], p[2]));
        if (tag.hasUUID("Slayer")) slayer = tag.getUUID("Slayer");
    }
}
