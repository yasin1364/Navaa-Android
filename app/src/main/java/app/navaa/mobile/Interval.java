package app.navaa.mobile;

import android.os.SystemClock;

final class Interval {
    static boolean active;
    static long start, elapsed;
    static final long[] bytes = new long[2];
    static final double[] peak = new double[2];

    static void reset() {
        active = false;
        start = elapsed = 0;
        bytes[0] = bytes[1] = 0;
        peak[0] = peak[1] = 0;
    }
    static void toggle() {
        if (active) {
            elapsed = duration();
            active = false;
        } else {
            reset();
            start = SystemClock.elapsedRealtime();
            active = true;
        }
    }
    static long duration() {
        return active ? SystemClock.elapsedRealtime() - start : elapsed;
    }
    static void record(long now, long dt, long down, long up, double[] rates) {
        if (!active || dt <= 0) return;
        double fraction = Math.min(1, (now - start) / (double)dt);
        bytes[0] += Math.round(down * fraction);
        bytes[1] += Math.round(up * fraction);
        for (int i=0; i<2; i++) peak[i] = Math.max(peak[i], rates[i]);
    }
}
