package app.navaa.mobile;

import android.app.*;
import android.content.*;
import android.net.TrafficStats;
import android.os.*;
import java.util.ArrayDeque;

public final class MonitorService extends Service {
    private static final String CHANNEL = "live_speed";
    private static final String STOP = "app.navaa.mobile.STOP";
    private static final int NOTICE = 14;
    static final ArrayDeque<double[]> history = new ArrayDeque<>();
    static boolean running;
    static boolean available = true;
    static double[] rates = {0, 0};

    static { System.loadLibrary("navaa_rate"); }
    private static native double rate(long previous, long current, long elapsedMillis);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long previousRx = -1;
    private long previousTx = -1;
    private long previousTime;
    private long lastSave;
    private long pendingRx;
    private long pendingTx;
    private java.time.LocalDate sampleDay;
    private Store store;
    private Readout readout;
    static MonitorService instance;
    private int source = -1;
    private int hour;
    static final long[] session = new long[2];
    static void saveNow() {
        if (instance != null) instance.flush();
    }
    private NotificationManager notices;

    static boolean start(Context context) {
        try {
            context.startForegroundService(new Intent(context, MonitorService.class));
            return true;
        } catch (IllegalStateException | SecurityException unavailable) {
            return false;
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        store = new Store(this);
        readout = new Readout(this, store);
        instance = this;
        session[0] = session[1] = 0;
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("limits", "Navaa · MB", NotificationManager.IMPORTANCE_DEFAULT));
        notices = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(CHANNEL, "Navaa", NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        channel.setSound(null, null);
        notices.createNotificationChannel(channel);
    }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        if (intent != null && STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!running) {
            startForeground(NOTICE, notification());
            running = true;
            history.clear();
            handler.post(sample);
        }
        return START_STICKY;
    }

    private final Runnable sample = new Runnable() {
        @Override public void run() {
            long now = SystemClock.elapsedRealtime();
            long rx = TrafficStats.getTotalRxBytes();
            long tx = TrafficStats.getTotalTxBytes();
            int selection = store.prefs.getInt("source",0);
            if (source != selection) {
                source = selection;
                previousRx = previousTx = -1;
                history.clear();
            }
            if (source == 1) {
                rx = TrafficStats.getMobileRxBytes();
                tx = TrafficStats.getMobileTxBytes();
            } else if (source == 2) {
                long mobileRx = TrafficStats.getMobileRxBytes();
                long mobileTx = TrafficStats.getMobileTxBytes();
                rx = mobileRx < 0 ? -1 : rx - mobileRx;
                tx = mobileTx < 0 ? -1 : tx - mobileTx;
            }
            long elapsed = now - previousTime;
            java.time.LocalDate day = java.time.LocalDate.now();
            int currentHour = java.time.LocalTime.now().getHour();
            if (!day.equals(sampleDay) || currentHour != hour) {
                flush();
                sampleDay = day;
                hour = currentHour;
            }
            available = rx >= 0 && tx >= 0;
            rates = new double[]{rate(previousRx, rx, elapsed), rate(previousTx, tx, elapsed)};
            if (previousTime != 0 && elapsed > 10_000) history.clear();
            history.addLast(rates);
            if (history.size() > 60) history.removeFirst();
            long down = previousRx < 0 ? 0 : Math.max(0, rx - previousRx);
            long up = previousTx < 0 ? 0 : Math.max(0, tx - previousTx);
            pendingRx += down;
            pendingTx += up;
            session[0] += down;
            session[1] += up;
            Interval.record(now, elapsed, down, up, rates);
            previousRx = rx;
            previousTx = tx;
            previousTime = now;
            if (now - lastSave >= 15_000) {
                flush();
                lastSave = now;
            }
            notices.notify(NOTICE, notification());
            handler.postDelayed(this, new int[]{1000,2000,5000}[store.prefs.getInt("refresh",0)]);
        }
    };

    private Notification notification() {
        Words words = store.words();
        boolean uploadFirst = store.prefs.getBoolean("uploadFirst", false);
        boolean bits = store.prefs.getBoolean("bits", false);
        int mode = getResources().getConfiguration().uiMode;
        boolean dark = (mode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        double[] shown = new double[2];
        int window = 1 + 2 * store.prefs.getInt("smooth",0);
        int count = 0;
        java.util.Iterator<double[]> iterator = history.descendingIterator();
        while (iterator.hasNext() && count < window) {
            double[] sample = iterator.next();
            shown[0] += sample[0];
            shown[1] += sample[1];
            count++;
        }
        shown[0] /= Math.max(1,count);
        shown[1] /= Math.max(1,count);
        CharSequence down = colored("↓ " + Store.format(shown[0], true, bits, words.locale), store.color(false, dark));
        CharSequence up = colored("↑ " + Store.format(shown[1], true, bits, words.locale), store.color(true, dark));
        CharSequence first = uploadFirst ? up : down;
        CharSequence second = uploadFirst ? down : up;
        readout.update(available ? android.text.TextUtils.concat(
            colored(first.toString(),store.color(uploadFirst,true)),
            store.prefs.getBoolean("two",false) ? "\n" : "   ",
            colored(second.toString(),store.color(!uploadFirst,true))) : words.get(17));
        Intent open = new Intent(this, MainActivity.class);
        Intent stop = new Intent(this, MonitorService.class).setAction(STOP);
        Notification.Builder builder = new Notification.Builder(this, CHANNEL)
            .setSmallIcon(readout.icon(shown, available))
            .setContentTitle("Navaa")
            .setContentText(!available ? words.get(17) : android.text.TextUtils.concat(
                uploadFirst ? up : down, "   ·   ", uploadFirst ? down : up))
            .setContentIntent(PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_IMMUTABLE))
            .addAction(new Notification.Action.Builder(null, words.get(4),
                PendingIntent.getService(this, 2, stop, PendingIntent.FLAG_IMMUTABLE)).build())
            .setShowWhen(false).setOnlyAlertOnce(true).setOngoing(true);
        if (Build.VERSION.SDK_INT >= 31) builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return builder.build();
    }

    private static CharSequence colored(String value, int color) {
        android.text.SpannableString span = new android.text.SpannableString(value);
        span.setSpan(new android.text.style.ForegroundColorSpan(color), 0, span.length(), 0);
        return span;
    }

    private void flush() {
        if (sampleDay != null && (pendingRx != 0 || pendingTx != 0)) {
            store.add(sampleDay, pendingRx, pendingTx);
            String bucket = sampleDay + "/" + hour;
            SharedPreferences hours = getSharedPreferences("hours", MODE_PRIVATE);
            if (!sampleDay.toString().equals(hours.getString("day",""))) {
                hours.edit().clear().putString("day",sampleDay.toString()).apply();
            }
            hours.edit().putLong(bucket+"d", hours.getLong(bucket+"d",0)+pendingRx)
                .putLong(bucket+"u", hours.getLong(bucket+"u",0)+pendingTx).apply();
            checkLimit("daily", sampleDay, 100, 21);
            checkLimit("monthly", sampleDay.withDayOfMonth(1), 80, 22);
            checkLimit("monthly", sampleDay.withDayOfMonth(1), 100, 23);
        }
        pendingRx = 0;
        pendingTx = 0;
    }

    private void checkLimit(String name, java.time.LocalDate start, int percent, int id) {
        long limit = store.prefs.getInt(name,0) * 1000000L;
        String marker = "alert" + id;
        if (limit == 0 || start.toString().equals(store.prefs.getString(marker,""))) return;
        long[] totals = store.totals(start,sampleDay);
        if (totals[0]+totals[1] < limit * percent / 100) return;
        notices.notify(id, new Notification.Builder(this,"limits")
            .setSmallIcon(R.drawable.ic_monitor).setContentTitle("Navaa · " + percent + "%")
            .setContentText(store.words().get(id == 21 ? 8 : 9) + " · " + limit/1000000 + " MB")
            .setAutoCancel(true).build());
        store.prefs.edit().putString(marker,start.toString()).apply();
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        flush();
        instance = null;
        readout.close();
        if (Interval.active) Interval.toggle();
        running = false;
        available = true;
        rates = new double[]{0, 0};
        history.clear();
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
