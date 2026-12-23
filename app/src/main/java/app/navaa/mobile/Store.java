package app.navaa.mobile;

import android.content.*;
import java.time.LocalDate;
import java.util.*;

final class Store {
    static final int[] DARK = {0xff75ceff, 0xffc7a8ff, 0xff65e2b0, 0xffffb46e, 0xffff96af, 0xfff0da75};
    static final int[] LIGHT = {0xff05639b, 0xff793bbc, 0xff007853, 0xff9a4300, 0xffa52551, 0xff786100};

    final SharedPreferences prefs;
    private final SharedPreferences data;
    Store(Context context) {
        prefs = context.getSharedPreferences("preferences", Context.MODE_PRIVATE);
        data = context.getSharedPreferences("traffic", Context.MODE_PRIVATE);
    }
    Words words() { return new Words(prefs.getInt("language", 0)); }
    int color(boolean upload, boolean dark) {
        int position = prefs.getInt(upload ? "upColor" : "downColor", upload ? 1 : 0);
        return (dark ? DARK : LIGHT)[position];
    }
    void add(LocalDate day, long down, long up) {
        String key = day.toString();
        long[] entry = parse(data.getString(key, "0,0"));
        SharedPreferences.Editor change = data.edit();
        change.putString(key, (entry[0] + down) + "," + (entry[1] + up));
        for (String date : data.getAll().keySet()) {
            if (date.compareTo(day.minusDays(365).toString()) < 0) change.remove(date);
        }
        change.apply();
    }
    long[] totals(LocalDate start, LocalDate end) {
        long[] total = {0, 0};
        for (Map.Entry<String, ?> entry : data.getAll().entrySet()) {
            String date = entry.getKey();
            if (date.compareTo(start.toString()) >= 0 && date.compareTo(end.toString()) <= 0) {
                long[] parts = parse((String) entry.getValue());
                total[0] += parts[0];
                total[1] += parts[1];
            }
        }
        return total;
    }
    String csv() {
        StringBuilder out = new StringBuilder("date,download_bytes,upload_bytes\r\n");
        Map<String, ?> rows = new TreeMap<>(data.getAll());
        rows.forEach((date, bytes) -> out.append(date).append(',').append(bytes).append("\r\n"));
        return out.toString();
    }
    private static long[] parse(String stored) {
        String[] parts = stored.split(",");
        return new long[]{Long.parseLong(parts[0]), Long.parseLong(parts[1])};
    }
    static String format(double value, boolean rate, boolean bits, Locale locale) {
        String[] units = bits ? new String[]{"b","kb","Mb","Gb","Tb"} : new String[]{"B","KB","MB","GB","TB"};
        if (bits) value *= 8;
        int i = 0;
        while (value >= 1000 && i < units.length - 1) {
            value /= 1000;
            i++;
        }
        return String.format(locale, i == 0 || value >= 100 ? "%.0f %s%s" : "%.1f %s%s",
            value, units[i], rate ? "/s" : "");
    }
}
