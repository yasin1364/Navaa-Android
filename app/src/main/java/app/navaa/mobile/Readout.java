package app.navaa.mobile;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Icon;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.*;
import android.widget.TextView;
import java.util.Locale;

final class Readout {
    private final Context context;
    private final SharedPreferences prefs;
    private final WindowManager wm;
    private TextView floating;
    private WindowManager.LayoutParams layout;
    private long hiddenUntil;
    private String previous = "";
    private Icon cached;

    Readout(Context context, Store store) {
        this.context = context;
        prefs = store.prefs;
        wm = context.getSystemService(WindowManager.class);
    }

    private Typeface font() {
        String[] names = {"sans-serif", "sans-serif-condensed", "monospace"};
        return Typeface.create(names[prefs.getInt("font", 0)],
            prefs.getBoolean("bold", true) ? Typeface.BOLD : Typeface.NORMAL);
    }

    Icon icon(double[] values, boolean available) {
        int source = prefs.getInt("iconMode", 0);
        double speed = source == 0 ? values[0] + values[1] : values[source - 1];
        boolean bits = prefs.getBoolean("bits", false);
        double amount = speed * (bits ? 8 : 1) / 1000;
        int unit = 0;
        while (amount >= 999.5 && unit < 2) {
            amount /= 1000;
            unit++;
        }
        String number = !available ? "–" : String.format(Locale.US,
            amount >= 1 && amount < 9.95 && prefs.getBoolean("decimal", true) ? "%.1f" : "%.0f", amount);
        String label = (bits ? new String[]{"kb/s","Mb/s","Gb/s"} : new String[]{"KB/s","MB/s","GB/s"})[unit];
        String key = number + label + prefs.getInt("font",0) + prefs.getBoolean("bold",true);
        if (key.equals(previous)) return cached;
        Bitmap image = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888);
        image.setDensity(Bitmap.DENSITY_NONE);
        Canvas canvas = new Canvas(image);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.WHITE);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(font());
        drawLine(canvas, paint, number, 3, 73);
        drawLine(canvas, paint, label, 82, 124);
        cached = Icon.createWithBitmap(image);
        previous = key;
        return cached;
    }

    private static void drawLine(Canvas canvas, Paint paint, String value, int top, int bottom) {
        Rect bounds = new Rect();
        paint.setTextSize(100);
        paint.getTextBounds(value, 0, value.length(), bounds);
        paint.setTextSize(100 * Math.min(120f / paint.measureText(value), (bottom - top) / (float) bounds.height()));
        paint.getTextBounds(value, 0, value.length(), bounds);
        canvas.drawText(value, 64, (top + bottom - bounds.top - bounds.bottom) / 2f, paint);
    }

    void update(CharSequence text) {
        if (!prefs.getBoolean("floating", false) || !Settings.canDrawOverlays(context)
                || SystemClock.elapsedRealtime() < hiddenUntil) {
            close();
            return;
        }
        try {
            if (floating == null) {
                layout = new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
                layout.gravity = Gravity.TOP | Gravity.START;
                layout.x = prefs.getInt("x", 20);
                layout.y = prefs.getInt("y", 80);
                floating = new TextView(context);
                floating.setBackgroundColor(0xe6172539);
                floating.setPadding(16, 8, 16, 8);
                floating.setTextColor(Color.WHITE);
                floating.setOnTouchListener(new View.OnTouchListener() {
                    float startX, startY;
                    int x, y;
                    public boolean onTouch(View view, MotionEvent e) {
                        if (e.getAction() == MotionEvent.ACTION_DOWN) {
                            startX = e.getRawX(); startY = e.getRawY();
                            x = layout.x; y = layout.y;
                        } else if (e.getAction() == MotionEvent.ACTION_MOVE && !prefs.getBoolean("lock", false)) {
                            layout.x = Math.max(0, x + Math.round(e.getRawX() - startX));
                            layout.y = Math.max(0, y + Math.round(e.getRawY() - startY));
                            wm.updateViewLayout(view, layout);
                        } else if (e.getAction() == MotionEvent.ACTION_UP) {
                            prefs.edit().putInt("x", layout.x).putInt("y", layout.y).apply();
                            if (Math.hypot(e.getRawX()-startX,e.getRawY()-startY) < 12) {
                                hiddenUntil = SystemClock.elapsedRealtime() + 10000;
                                close();
                            }
                        }
                        return true;
                    }
                });
                wm.addView(floating, layout);
            }
            floating.setTypeface(font());
            floating.setTextSize(12 + prefs.getInt("size",1) * 2);
            floating.setText(text);
        } catch (RuntimeException error) { close(); }
    }

    void close() {
        if (floating != null && floating.isAttachedToWindow()) wm.removeView(floating);
        floating = null;
    }
}
