package io.github.rowena151.endoverhaul.client;

import java.util.Arrays;
import org.joml.FrustumIntersection;

/**
 * Which chunk sections are in view, asked of whole columns first, then of {@link #PILE} sections at a time, and of single
 * ones only along the edges of the view. Vanilla asks for each section by itself, and the End is so tall that a turn of the
 * head asked it of eight thousand or more. Gives vanilla's answers. No Minecraft types.
 */
final class SectionSieve {
    static final int OUT = 1, IN = 2, EDGE = 3;
    private static final int PILE = 4;
    private byte[] columns = {}, piles = {};
    /** Where each column looked at starts. */
    private int[] startX = {}, startZ = {};
    private FrustumIntersection view;
    private double camX, camY, camZ;
    private int sizeX, sizeY, high, bottom, cut;

    /** A new view. The grid is vanilla's {@code ViewArea}: {@code sizeX} by {@code sizeZ} columns of {@code sizeY} sections from {@code bottom} up; none from {@code cut} up is wanted. */
    void start(FrustumIntersection view, double camX, double camY, double camZ, int sizeX, int sizeY, int sizeZ, int bottom, int cut) {
        this.view = view;
        this.camX = camX;
        this.camY = camY;
        this.camZ = camZ;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.bottom = bottom;
        this.cut = cut;
        high = (sizeY + PILE - 1) / PILE;
        if (columns.length != sizeX * sizeZ) {
            columns = new byte[sizeX * sizeZ];
            startX = new int[columns.length];
            startZ = new int[columns.length];
        } else Arrays.fill(columns, (byte) 0);
        if (piles.length != columns.length * high) piles = new byte[columns.length * high];
        else Arrays.fill(piles, (byte) 0);
    }

    /** What is known of a section by its place in the grid alone: {@link #OUT}, {@link #IN}, {@link #EDGE} (ask {@link #single}), or 0: ask {@link #look}. */
    int known(int index) {
        int row = index / sizeX, y = row % sizeY;
        if (bottom + y * 16 >= cut) return OUT;
        int column = row / sizeY * sizeX + index % sizeX, c = columns[column];
        return c == EDGE ? piles[column * high + y / PILE] : c;
    }

    /** The same, working it out: the section's column starts at block ({@code x}, {@code z}). */
    int look(int index, int x, int z) {
        int row = index / sizeX, y = row % sizeY, column = row / sizeY * sizeX + index % sizeX;
        if (bottom + y * 16 >= cut) return OUT;
        if (columns[column] == 0) {
            startX[column] = x;
            startZ[column] = z;
            columns[column] = box(x, bottom, z, sizeY);
        }
        if (columns[column] != EDGE) return columns[column];
        int pile = column * high + y / PILE;
        if (piles[pile] == 0) piles[pile] = box(x, bottom + y / PILE * PILE * 16, z, PILE);
        return piles[pile];
    }

    /** Whether an {@link #EDGE} section is in view by itself. */
    boolean single(int index) {
        int row = index / sizeX, column = row / sizeY * sizeX + index % sizeX, y = bottom + row % sizeY * 16;
        return view.testAab((float) (startX[column] - camX), (float) (y - camY), (float) (startZ[column] - camZ),
                (float) (startX[column] + 16 - camX), (float) (y + 16 - camY), (float) (startZ[column] + 16 - camZ));
    }

    private byte box(int x, int y, int z, int tall) {
        int r = view.intersectAab((float) (x - camX), (float) (y - camY), (float) (z - camZ), (float) (x + 16 - camX), (float) (y + tall * 16 - camY), (float) (z + 16 - camZ));
        return (byte) (r == FrustumIntersection.INSIDE ? IN : r == FrustumIntersection.INTERSECT ? EDGE : OUT);
    }
}
