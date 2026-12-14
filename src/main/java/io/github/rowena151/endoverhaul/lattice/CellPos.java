package io.github.rowena151.endoverhaul.lattice;

/** A lattice cell; cell (i, j) covers Overworld x in [i*S, (i+1)*S) and z in [j*S, (j+1)*S). */
public record CellPos(int i, int j) {
    public long key() {
        return ((long) i << 32) | (j & 0xFFFFFFFFL);
    }

    public static CellPos fromKey(long key) {
        return new CellPos((int) (key >> 32), (int) key);
    }

    @Override
    public String toString() {
        return i + "," + j;
    }
}
