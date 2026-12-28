package io.github.rowena151.endoverhaul.stilled;

import io.github.rowena151.endoverhaul.city.FallenPart;
import io.github.rowena151.endoverhaul.config.StilledConfig;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Something that fell off one of the Stilled: an iron it was held by, its hod, or the block out of its hands. It lies there for {@code stilled.castOffTicks}. */
public class CastOff extends FallenPart {
    /** What fell; the names are the bones of {@code stilled_irons.geo.json}. */
    public enum Part {
        COLLAR(1.7), HOD(1.2), SHACKLE_LEFT(0.75), SHACKLE_RIGHT(0.75), LOAD(1.0);

        /** How high on it the thing sat, blocks. */
        final double height;

        Part(double height) {
            this.height = height;
        }

        public String bone() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public CastOff(EntityType<? extends CastOff> type, Level level) {
        super(type, level);
    }

    /** Lets {@code part} fall off {@code s}, a little to the side it was on. */
    static void drop(Stilled s, Part part) {
        if (!(s.level() instanceof ServerLevel sl) || StilledConfig.castOffTicks() <= 0) return;
        CastOff c = ModCityFolk.CAST_OFF.get().create(sl);
        if (c == null) return;
        Vec3 ahead = Vec3.directionFromRotation(0, s.yBodyRot), left = new Vec3(ahead.z, 0, -ahead.x);
        Vec3 to = switch (part) {
            case COLLAR -> ahead.scale(0.3);
            case HOD -> ahead.scale(-0.45);
            case SHACKLE_LEFT -> left.scale(0.55);
            case SHACKLE_RIGHT -> left.scale(-0.55);
            case LOAD -> ahead.scale(0.75);
        };
        c.fall(sl, s, part.ordinal(), part.height, to, s.yBodyRot, to.scale(0.08).add(0, part == Part.LOAD ? 0 : 0.06, 0));
    }

    public Part part() {
        return Part.values()[Math.floorMod(which(), Part.values().length)];
    }

    @Override
    protected void landed() {
        playSound(part() == Part.LOAD ? ModSounds.STILLED_LAY.get() : ModSounds.STILLED_CHAIN.get(), 1.0F, part() == Part.LOAD ? 0.8F : 0.75F + random.nextFloat() * 0.2F);
    }

    @Override
    protected int lies() {
        return StilledConfig.castOffTicks();
    }

    @Override
    protected Block dust() {
        return part() == Part.LOAD ? Blocks.PURPUR_BLOCK : Blocks.CHAIN;
    }
}
