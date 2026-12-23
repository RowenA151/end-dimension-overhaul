package io.github.rowena151.endoverhaul.chorus;

import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

/**
 * Charged chorus (Rowen, 2026-12-23): once a crafted hive's Crawlers have turned their whole plant stable or unstable,
 * they go on tending its ripe buds, and each one they finish glows and holds charged fruit of its type: eaten in half
 * the time, with no wait before the next. There is no charged tree, and plain chorus has no charged fruit.
 */
public final class ChargedChorus {
    private ChargedChorus() {}

    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");

    public static boolean charged(BlockState s) {
        return s.getOptionalValue(CHARGED).orElse(false);
    }

    /** A ripe stable or unstable bud that is not charged yet. */
    public static boolean chargeable(BlockState s) {
        return s.hasProperty(CHARGED) && !s.getValue(CHARGED) && s.getValue(ChorusFlowerBlock.AGE) >= ChorusFlowerBlock.DEAD_AGE;
    }

    /** The charged fruit of {@code type}, or null for plain chorus, which has none. */
    public static @Nullable Item fruit(ChorusType type) {
        return switch (type) {
            case PLAIN -> null;
            case STABLE -> ModChorus.CHARGED_STABILISED_CHORUS_FRUIT.get();
            case UNSTABLE -> ModChorus.CHARGED_UNSTABLE_CHORUS_FRUIT.get();
        };
    }

    /** Client: a charged bud gives off a spark now and then. */
    static void sparks(BlockState s, Level level, BlockPos pos, RandomSource r) {
        if (!charged(s) || r.nextInt(4) != 0) return;
        level.addParticle(ModWeather.VOID_SPARK.get(), pos.getX() + r.nextDouble(), pos.getY() + 0.2 + r.nextDouble() * 0.9, pos.getZ() + r.nextDouble(), 0, 0.01, 0);
    }
}
