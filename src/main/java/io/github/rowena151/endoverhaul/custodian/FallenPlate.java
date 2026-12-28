package io.github.rowena151.endoverhaul.custodian;

import io.github.rowena151.endoverhaul.city.FallenPart;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModCustodian;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A plate that came off a Custodian ({@link Custodian#PLATES}), dying or coming loose. It lies there for {@code custodian.plateTicks}. */
public class FallenPlate extends FallenPart {
    /** Where each plate sat on it, blocks: to its left, up, and ahead. */
    static final double[][] SEAT = {{0.17, 0.4, 0.2}, {-0.17, 0.4, 0.2}, {0, 1.2, 0.25}, {0.17, 1.2, 0.2}, {-0.17, 1.2, 0.2}, {0, 2.3, -0.25},
            {0.45, 2.5, 0}, {-0.45, 2.5, 0}, {0.18, 2.3, 0.25}, {-0.18, 2.3, 0.25}, {0, 3.0, 0}};

    public FallenPlate(EntityType<? extends FallenPlate> type, Level level) {
        super(type, level);
    }

    /** Lets its {@code plate}th plate fall off {@code c}, thrown off a little by what is under it. {@code low}: blocks its body has sunk. */
    static void drop(Custodian c, int plate, double low) {
        if (!(c.level() instanceof ServerLevel sl) || EndOverhaulConfig.custodianPlateTicks() <= 0 || plate < 0 || plate >= SEAT.length) return;
        FallenPlate p = ModCustodian.FALLEN_PLATE.get().create(sl);
        if (p == null) return;
        Vec3 to = seat(c, plate, 1);
        float askew = (c.getRandom().nextFloat() - 0.5F) * 50;
        p.fall(sl, c, plate, Math.max(0.2, to.y - low), to.multiply(1, 0, 1), c.yBodyRot + askew, to.multiply(1, 0, 1).scale(0.22).add(0, 0.1, 0));
    }

    /** Where a plate sits, from its feet, {@code out} times as far from its middle. */
    static Vec3 seat(Custodian c, int plate, double out) {
        Vec3 ahead = Vec3.directionFromRotation(0, c.yBodyRot), left = new Vec3(ahead.z, 0, -ahead.x);
        double[] at = SEAT[plate];
        return left.scale(at[0] * out).add(ahead.scale(at[2] * out)).add(0, at[1], 0);
    }

    /** The name of its bone in {@code custodian_plates.geo.json}. */
    public String bone() {
        return Custodian.PLATES[Math.floorMod(which(), Custodian.PLATES.length)];
    }

    @Override
    protected void landed() {
        playSound(ModSounds.CUSTODIAN_PLATE.get(), 1.0F, 0.85F + random.nextFloat() * 0.3F);
    }

    @Override
    protected int lies() {
        return EndOverhaulConfig.custodianPlateTicks();
    }

    @Override
    protected Block dust() {
        return Blocks.PURPUR_BLOCK;
    }
}
