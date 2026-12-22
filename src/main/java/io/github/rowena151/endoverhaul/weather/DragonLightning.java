package io.github.rowena151.endoverhaul.weather;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;

/**
 * A Dragon Storm's purple lightning. Only ever sent to clients (as {@code Roost.strike} sends its bolts): no server
 * entity exists, so it sets no fire and harms no one; the client draws it purple ({@code DragonLightningRenderer}).
 * The scorch is done by the storm itself.
 */
public class DragonLightning extends LightningBolt {
    public DragonLightning(EntityType<? extends LightningBolt> type, Level level) {
        super(type, level);
        setVisualOnly(true);
    }

    private boolean told;

    /** On the client, its first tick shows where it struck: the burst and the flash come with the bolt, not on a clock of their own. */
    @Override
    public void tick() {
        if (level().isClientSide && !told) {
            told = true;
            DomainWeather.clientStruck.accept(blockPosition());
        }
        super.tick();
    }

    /** Seen across the Roost: as far as the storm is sent (vanilla's bolt is drawn only within 64 blocks). */
    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        double d = 256.0 * getViewScale();
        return distSqr < d * d;
    }
}
