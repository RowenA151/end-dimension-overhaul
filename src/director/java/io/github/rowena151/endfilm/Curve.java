package io.github.rowena151.endfilm;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

/** A smooth curve through timed keys {@code [t, a, b, c...]} (cubic Hermite, tangents from the neighbours); held flat past its ends. Two keys at the same time make a cut. */
final class Curve {
    private final double[][] k;

    Curve(JsonArray keys) {
        k = new double[keys.size()][];
        for (int i = 0; i < k.length; i++) {
            JsonArray a = keys.get(i).getAsJsonArray();
            k[i] = new double[a.size()];
            int j = 0;
            for (JsonElement e : a) k[i][j++] = e.getAsDouble();
        }
    }

    double[] at(double t) {
        int n = k.length, w = k[0].length - 1;
        double[] out = new double[w];
        int i = 0;
        while (i < n - 2 && t >= k[i + 1][0]) i++;
        if (n == 1 || t <= k[0][0] || t >= k[n - 1][0]) {
            System.arraycopy(k[n == 1 || t <= k[0][0] ? 0 : n - 1], 1, out, 0, w);
            return out;
        }
        double h = k[i + 1][0] - k[i][0], u = (t - k[i][0]) / h, u2 = u * u, u3 = u2 * u;
        for (int c = 1; c <= w; c++)
            out[c - 1] = (2 * u3 - 3 * u2 + 1) * k[i][c] + (u3 - 2 * u2 + u) * h * slope(i, c) + (3 * u2 - 2 * u3) * k[i + 1][c] + (u3 - u2) * h * slope(i + 1, c);
        return out;
    }

    private double slope(int i, int c) {
        int a = Math.max(0, i - 1), b = Math.min(k.length - 1, i + 1);
        // two keys at one time are a cut: nothing on the far side bends this side
        if (k[a][0] == k[i][0]) a = i;
        if (k[b][0] == k[i][0]) b = i;
        if (a == b) return 0;
        return (k[b][c] - k[a][c]) / (k[b][0] - k[a][0]);
    }
}
