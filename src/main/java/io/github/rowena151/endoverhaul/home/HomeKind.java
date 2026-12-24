package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.HomesConfig;
import net.minecraft.util.StringRepresentable;

/** The big ones that have a nest with a Brood Heart in it, and how long the next one stays away once its owner is dead. */
public enum HomeKind implements StringRepresentable {
    RAGWING("ragwing"), VEILWING("veilwing"), ELDER_WYRM("elder_wyrm");

    private final String id;

    HomeKind(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public static HomeKind byId(String id) {
        for (HomeKind k : values()) if (k.id.equals(id)) return k;
        return RAGWING;
    }

    /** Ticks from an owner's death until the next one comes. */
    public long returnTicks() {
        return switch (this) {
            case RAGWING -> EndOverhaulConfig.wildReturnTicks();
            case VEILWING -> HomesConfig.veilwingReturnTicks();
            case ELDER_WYRM -> HomesConfig.elderReturnTicks();
        };
    }
}
