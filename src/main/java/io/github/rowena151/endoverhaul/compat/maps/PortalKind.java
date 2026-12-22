package io.github.rowena151.endoverhaul.compat.maps;

import java.util.Locale;

/**
 * The portals map mods show, each with its own icon: {@code textures/map/decorations/<id>.png} for Map Atlases (with its
 * {@code moonlight/map_marker/<id>.json}) and {@code textures/atlas/marker/portal/<id>.png} for Antique Atlas. Both are
 * drawn by {@code scripts/map-icons.py}.
 */
public enum PortalKind {
    /** An open Rift Gate half. */
    RIFT_GATE(0xBE82FF),
    /** A Rift Gate half held by chains, or the arrival room's sealed gate. */
    CHAINED_RIFT_GATE(0xA6AEC6),
    /** A satellite's open gate to the dragon's Eyrie. */
    DRAGON_GATE(0xF0C860),
    /** A lit 2x2 frame, between a Threshold Stronghold and its arrival room. */
    THRESHOLD_PORTAL(0x40E0C8),
    /** A lit 3x3 End portal, between a stronghold and its Eyrie. */
    EYRIE_PORTAL(0xE6D28C),
    /** The First's cold doorway in an Ancient City. */
    COLD_DOORWAY(0x54D8E0),
    /** A stray doorway in a cave, into its Strayed Hall. */
    STRAY_DOORWAY(0x3FE6D2),
    /** A First well's Void Well, the way into the Lattice. */
    VOID_WELL(0x40C8E0);

    /** The tint for map mods that colour a marker themselves. */
    public final int color;

    PortalKind(int color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
