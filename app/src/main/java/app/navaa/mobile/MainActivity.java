package app.navaa.mobile;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;

public final class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Store store;
    private Words words;
    private int tab;
    private boolean dark;
    private int surface, card, ink, muted, accent, accentInk, line;
    private LinearLayout content;
    private TextView downValue, upValue, monitorButton, liveStatus;
    private SpeedGraph graph;
    private TextView session, timer, timerAction, networks;
    private long nextNetwork;

    private String tr(String en, String fa) { return words.index == 1 ? fa : en; }
    private String amount(double n) { return Store.format(n,false,false,words.locale); }
    private String speed(double n) { return Store.format(n,true,store.prefs.getBoolean("bits",false),words.locale); }
    private String pair(String down, String up) {
        return store.prefs.getBoolean("uploadFirst",false) ? "↑ " + up + "    ↓ " + down : "↓ " + down + "    ↑ " + up;
    }
    private void updateDetails() {
        setChanged(session, tr("Session","این نشست") + "   " + pair(amount(MonitorService.session[0]),amount(MonitorService.session[1])));
    }

    private TextView pc;
    private String code="";
    private boolean polling=false;
    private long nextPoll;
    private void computer() {
        LinearLayout box=panel(content);
        box.addView(label(tr("Navaa on Windows","نوای ویندوز"),18,ink,true));
        box.addView(label(tr("USB • Enable Phone link in More and enter the 10-digit code.","اتصال USB • در تب بیشتر ویندوز، اتصال گوشی را فعال و کد ده‌رقمی را وارد کنید."),13,muted,false));
        pc=label("—",16,ink,true);
        box.addView(pc);
        TextView pairButton=action(tr("Connect","اتصال"),true,()->{});
        pairButton.setOnClickListener(v->{
            if(!code.isEmpty()){
                code="";pc.setText("—");pairButton.setText(tr("Connect","اتصال"));return;
            }
            EditText field=new EditText(this);
            field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(10)});
            new AlertDialog.Builder(this).setTitle(tr("Windows code","کد ویندوز")).setView(field)
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(dlg,which)->{
                StringBuilder digits=new StringBuilder();
                for(char ch:field.getText().toString().toCharArray()){
                    int n=Character.digit(ch,10);if(n>=0)digits.append(n);
                }
                if(digits.length()!=10){pc.setText(tr("Enter 10 digits","۱۰ رقم وارد کنید"));return;}
                code=digits.toString();nextPoll=0;pairButton.setText(tr("Disconnect","قطع اتصال"));pc.setText("…");pollPC();
            }).show();
        });
        if(!code.isEmpty())pairButton.setText(tr("Disconnect","قطع اتصال"));
        box.addView(pairButton);
    }
    private void pollPC(){
        if(code.isEmpty()||polling||pc==null||SystemClock.elapsedRealtime()<nextPoll)return;
        final String key=code;
        polling=true;nextPoll=SystemClock.elapsedRealtime()+2000;
        new Thread(()->{
            org.json.JSONObject result=null;
            try{result=new org.json.JSONObject(PcLink.read(key));}catch(Exception ignored){}
            final org.json.JSONObject obj=result;
            handler.post(()->{
                polling=false;
                if(!key.equals(code)||tab!=2||isDestroyed())return;
                if(obj==null||obj.optJSONArray("today")==null){
                    pc.setText(tr("Check the code and USB connection","کد و اتصال USB را بررسی کنید"));return;
                }
                org.json.JSONArray t=obj.optJSONArray("today");
                pc.setText(tr("Windows • Live","ویندوز • زنده")+"\n"+pair(speed(obj.optDouble("downloadBps",0)),speed(obj.optDouble("uploadBps",0)))+"\n"+tr("Today","امروز")+"   "+pair(amount(t.optDouble(0)),amount(t.optDouble(1))));
            });
        },"Navaa-PC").start();
    }

    private void updateTools() {
        pollPC();
        long ms = Interval.duration();
        String time = String.format(java.util.Locale.US,"%02d:%02d:%02d", ms/3600000, ms/60000%60, ms/1000%60);
        double seconds = Math.max(0.001, ms/1000.0);
        setChanged(timer, time + "\n" + pair(amount(Interval.bytes[0]),amount(Interval.bytes[1]))
            + "\n" + tr("Average","میانگین") + "   " + pair(speed(Interval.bytes[0]/seconds),speed(Interval.bytes[1]/seconds))
            + "\n" + tr("Peak","اوج") + "   " + pair(speed(Interval.peak[0]),speed(Interval.peak[1])));
        setChanged(timerAction, Interval.active ? tr("Stop","توقف") : tr("Start","شروع"));
        if (SystemClock.elapsedRealtime() >= nextNetwork) {
            nextNetwork = SystemClock.elapsedRealtime()+5000;
            setChanged(networks, Extra.networks(this));
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        if (state != null) tab = state.getInt("tab");
        build();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("tab", tab);
    }
    @Override protected void onResume() {
        super.onResume();
        if (tab == 0) build();
        handler.post(refresh);
    }
    @Override protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            if (tab == 0) updateLive();
            if (tab == 2) updateTools();
            handler.postDelayed(this, 500);
        }
    };
    private void build() {
        words = store.words();
        int theme = store.prefs.getInt("theme", 0);
        dark = theme == 2 || (theme == 0 && (getResources().getConfiguration().uiMode
            & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
        surface = dark ? 0xff0c151e : 0xfff1f6f7;
        card = dark ? 0xff172531 : 0xffffffff;
        ink = dark ? 0xffeef3ff : 0xff152540;
        muted = dark ? 0xffaebfda : 0xff4c5f7c;
        accent = dark ? 0xff65e3ce : 0xff006d65;
        accentInk = dark ? 0xff101f42 : 0xffffffff;
        line = dark ? 0xff3a4964 : 0xffc7d2e6;

        LinearLayout root = column();
        root.setLayoutDirection(words.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setBackgroundColor(surface);
        int flags = dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setStatusBarColor(surface);
        getWindow().setNavigationBarColor(card);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30 && Build.VERSION.SDK_INT >= 35
                && getApplicationInfo().targetSdkVersion >= 35) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            }
            return insets;
        });
        if (Build.VERSION.SDK_INT >= 35) getWindow().setDecorFitsSystemWindows(false);

        LinearLayout header = row();
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(12), dp(20), dp(8));
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_navaa);
        header.addView(mark, new LinearLayout.LayoutParams(dp(42), dp(42)));
        TextView title = label("Navaa", 28, ink, true);
        title.setPaddingRelative(dp(12), 0, 0, 0);
        header.addView(title);
        String[] pages = {words.get(0), words.get(1), tr("Tools","ابزارها"), words.get(2)};
        TextView section = label(pages[tab], 16, muted, true);
        section.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        header.addView(section, new LinearLayout.LayoutParams(0,-2,1));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = column();
        content.setPadding(dp(16), dp(12), dp(16), dp(20));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (tab == 0) live();
        else if (tab == 1) reports();
        else if (tab == 2) tools();
        else settings();

        LinearLayout nav = row();
        nav.setBackgroundColor(card);
        nav.setPadding(dp(8), dp(6), dp(8), dp(8));
        int[] symbols = {R.drawable.nav_0,R.drawable.nav_1,R.drawable.nav_2,R.drawable.nav_3};
        for (int i = 0; i < 4; i++) {
            final int item = i;
            TextView button = action(pages[i], tab == i, () -> { tab = item; build(); });
            android.graphics.drawable.Drawable icon = getDrawable(symbols[i]).mutate();
            icon.setTint(tab == i ? accentInk : muted);
            button.setCompoundDrawablesRelativeWithIntrinsicBounds(null,icon,null,null);
            button.setCompoundDrawablePadding(dp(4));
            button.setGravity(Gravity.CENTER);
            button.setTextSize(12);
            button.setMinWidth(0);
            button.setPadding(dp(2),dp(8),dp(2),dp(8));
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -2, 1);
            size.setMargins(dp(2), 0, dp(2), 0);
            button.setSelected(tab == i);
            nav.addView(button, size);
        }
        root.addView(nav);
        setContentView(root);
        root.requestApplyInsets();
    }

    private void live() {
        LinearLayout readings = row();
        boolean flip = store.prefs.getBoolean("uploadFirst", false);
        readings.addView(metric(flip), new LinearLayout.LayoutParams(0, -1, 1));
        View gap = new View(this);
        readings.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        readings.addView(metric(!flip), new LinearLayout.LayoutParams(0, -1, 1));
        content.addView(readings);
        LinearLayout chart = panel(content);
        chart.addView(label(words.get(7), 13, muted, true));
        graph = new SpeedGraph();
        graph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        TextView sampleText = label("",13,muted,false);
        graph.setOnTouchListener((v,e) -> {
            if (!MonitorService.history.isEmpty()) {
                int offset = Math.round((1-e.getX()/Math.max(1,v.getWidth()))*59);
                ArrayList<double[]> samples = new ArrayList<>(MonitorService.history);
                double[] point = samples.get(Math.max(0,Math.min(samples.size()-1,samples.size()-1-offset)));
                sampleText.setText(pair(speed(point[0]),speed(point[1])));
            }
            return true;
        });
        sampleText.setMinHeight(dp(20));
        chart.addView(sampleText);
        chart.addView(graph, new LinearLayout.LayoutParams(-1, dp(166)));
        monitorButton = action(words.get(3), true, () -> {
            if (MonitorService.running) stopService(new Intent(this, MonitorService.class));
            else if (!MonitorService.start(this)) toast(27);
            else if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED && !store.prefs.getBoolean("asked", false)) {
                store.prefs.edit().putBoolean("asked", true).apply();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 4);
            }
        });
        space(content, 14);
        content.addView(monitorButton);
        liveStatus = label("", 13, muted, false);
        liveStatus.setPadding(dp(4), dp(8), dp(4), 0);
        content.addView(liveStatus);
        LinearLayout details = panel(content);
        session = label("",14,ink,true);
        details.addView(session);
        updateLive();
    }

    private void tools() {
        computer();
        LinearLayout watch = panel(content);
        watch.addView(label(tr("Stopwatch","کرنومتر"),18,ink,true));
        timer = label("",15,muted,false);
        timer.setLineSpacing(dp(9),1);
        timer.setGravity(Gravity.CENTER);
        timer.setTextSize(17);
        timer.setPadding(0,dp(22),0,dp(22));
        timer.setFontFeatureSettings("tnum");
        watch.addView(timer);
        LinearLayout controls = row();
        timerAction = action("",true, () -> {
            if (!MonitorService.running && !MonitorService.start(this)) { toast(27); return; }
            Interval.toggle();
            updateTools();
        });
        controls.addView(timerAction,new LinearLayout.LayoutParams(0,-2,1));
        controls.addView(action(tr("Reset","بازنشانی"),false, () -> { Interval.reset(); updateTools(); }),
            new LinearLayout.LayoutParams(0,-2,1));
        watch.addView(controls);
        LinearLayout connection = panel(content);
        connection.addView(label(tr("Network interfaces","رابط‌های شبکه"),18,ink,true));
        networks = label("",14,muted,false);
        networks.setLineSpacing(dp(5),1);
        networks.setTextIsSelectable(true);
        networks.setTextDirection(View.TEXT_DIRECTION_LTR);
        connection.addView(networks);
        nextNetwork = 0;
        updateTools();
    }

    private LinearLayout metric(boolean upload) {
        LinearLayout box = column();
        box.setPadding(dp(13), dp(14), dp(13), dp(14));
        box.setBackground(background(card, 20));
        int color = store.color(upload, dark);
        GradientDrawable tint = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb((Color.red(card)*5+Color.red(color))/6,
                (Color.green(card)*5+Color.green(color))/6,(Color.blue(card)*5+Color.blue(color))/6),card});
        tint.setCornerRadius(dp(20));
        box.setBackground(tint);
        box.addView(label((upload ? "↑  " : "↓  ") + words.get(upload ? 6 : 5), 14, color, true));
        TextView value = label("—", 24, ink, true);
        value.setFontFeatureSettings("tnum");
        value.setTextDirection(View.TEXT_DIRECTION_LTR);
        value.setMaxLines(1);
        value.setAutoSizeTextTypeUniformWithConfiguration(13, 24, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        value.setMinimumHeight(dp(38));
        box.addView(value, new LinearLayout.LayoutParams(-1, dp(40)));
        if (upload) upValue = value;
        else downValue = value;
        return box;
    }

    private void updateLive() {
        boolean active = MonitorService.running;
        boolean bits = store.prefs.getBoolean("bits", false);
        double[] rates = MonitorService.rates;
        boolean hasRate = active && MonitorService.available;
        setChanged(downValue, hasRate ? Store.format(rates[0], true, bits, words.locale) : "—");
        setChanged(upValue, hasRate ? Store.format(rates[1], true, bits, words.locale) : "—");
        setChanged(monitorButton, words.get(active ? 4 : 3));
        boolean notice = getSystemService(NotificationManager.class).areNotificationsEnabled();
        setChanged(liveStatus, !active ? words.get(16) : !MonitorService.available ? words.get(17) : !notice ? words.get(18) : "");
        updateDetails();
        graph.invalidate();
    }

    private void reports() {
        LocalDate today = LocalDate.now();
        MonitorService.saveNow();
        int hour = java.time.LocalTime.now().getHour();
        SharedPreferences hours = getSharedPreferences("hours",MODE_PRIVATE);
        String prefix = today + "/";
        LinearLayout hourly = panel(content);
        hourly.addView(label(tr("This hour","این ساعت"),19,ink,true));
        long[] current = {hours.getLong(prefix+hour+"d",0),hours.getLong(prefix+hour+"u",0)};
        boolean flip = store.prefs.getBoolean("uploadFirst",false);
        reportLine(hourly,current,flip);
        reportLine(hourly,current,!flip);
        hourly.addView(new View(this) {
            protected void onDraw(Canvas canvas) {
                Paint paint = new Paint();
                long max = 1;
                for (int h=0;h<24;h++) max = Math.max(max,Math.max(hours.getLong(prefix+h+"d",0),hours.getLong(prefix+h+"u",0)));
                float w = getWidth()/24f;
                for (int h=0;h<24;h++) {
                    for (int i=0;i<2;i++) {
                        boolean up = (i==1) != flip;
                        float x = w*(h+i*0.43f);
                        paint.setColor(store.color(up,dark));
                        float height = getHeight() * (hours.getLong(prefix+h+(up?"u":"d"),0)/(float)max);
                        canvas.drawRect(x,getHeight()-height,x+w*0.38f,getHeight(),paint);
                    }
                }
            }
        },new LinearLayout.LayoutParams(-1,dp(72)));
        hourly.addView(label("00                    12                    23",12,muted,false));
        report(words.get(8), today, today);
        report(tr("This week","این هفته"),today.minusDays(today.getDayOfWeek().getValue()-1),today);
        report(words.get(9), today.withDayOfMonth(1), today);
        space(content, 12);
        long[] month = store.totals(today.withDayOfMonth(1),today);
        double estimate = (month[0]+month[1])*24.0*today.lengthOfMonth()/((today.getDayOfMonth()-1)*24+hour+1);
        content.addView(label(tr("Month-end estimate","برآورد پایان ماه") + "   " + amount(estimate),16,ink,true));
        content.addView(label(words.get(34), 14, muted, false));
        space(content, 12);
        content.addView(action(words.get(10), true, () -> {
            MonitorService.saveNow();
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/csv").putExtra(Intent.EXTRA_TITLE, "Navaa-" + LocalDate.now() + ".csv");
            startActivityForResult(intent, 8);
        }));
    }
    private void report(String period, LocalDate start, LocalDate end) {
        long[] bytes = store.totals(start, end);
        LinearLayout box = panel(content);
        box.addView(label(period, 19, ink, true));
        boolean flip = store.prefs.getBoolean("uploadFirst", false);
        reportLine(box, bytes, flip);
        reportLine(box, bytes, !flip);
    }
    private void reportLine(LinearLayout box, long[] bytes, boolean upload) {
        LinearLayout entry = row();
        entry.setPadding(0, dp(9), 0, 0);
        entry.addView(label(words.get(upload ? 6 : 5), 15, store.color(upload, dark), true),
            new LinearLayout.LayoutParams(0, -2, 1));
        entry.addView(label(Store.format(bytes[upload ? 1 : 0], false, false, words.locale), 15, ink, true));
        box.addView(entry);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 8 || result != RESULT_OK || data == null || data.getData() == null) return;
        try (OutputStream output = getContentResolver().openOutputStream(data.getData())) {
            if (output == null) throw new java.io.IOException();
            output.write(store.csv().getBytes(StandardCharsets.UTF_8));
            toast(25);
        } catch (java.io.IOException | SecurityException error) { toast(26); }
    }

    private void pick(LinearLayout box, String title, String key, int fallback, String... names) {
        box.addView(action(title+"  ·  "+names[store.prefs.getInt(key,fallback)],false, () -> {
            new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(names,
                store.prefs.getInt(key,fallback),(dialog,index) -> {
                    store.prefs.edit().putInt(key,index).apply();
                    dialog.dismiss();
                    build();
                }).show();
        }));
    }
    private void limit(LinearLayout box,String title,String key) {
        int value = store.prefs.getInt(key,0);
        box.addView(action(title+"  ·  "+(value==0?"—":value+" MB"),false, () -> {
            EditText input = new EditText(this);
            input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            input.setText(String.valueOf(value));
            input.selectAll();
            new AlertDialog.Builder(this).setTitle(title+" (MB)").setView(input)
                .setPositiveButton(android.R.string.ok,(dialog,id) -> {
                    try {
                        int mb = Integer.parseInt(input.getText().toString());
                        store.prefs.edit().putInt(key,Math.max(0,mb)).apply();
                        build();
                    } catch (NumberFormatException ignored) { toast(26); }
                }).setNegativeButton(android.R.string.cancel,null).show();
        }));
    }
    private int expanded = 0;
    private LinearLayout group(int id, String name) {
        LinearLayout box = panel(content);
        TextView title = action(name,false, () -> {
            expanded = expanded == id ? -1 : id;
            build();
        });
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        title.setTextSize(17);
        title.setTextColor(expanded == id ? accent : ink);
        title.setText((expanded == id ? "−   " : "+   ") + name);
        box.addView(title);
        LinearLayout body = column();
        body.setVisibility(expanded == id ? View.VISIBLE : View.GONE);
        box.addView(body);
        return body;
    }

    private void settings() {
        LinearLayout startup = panel(content);
        option(startup, 12, "boot");
        LinearLayout meter = group(0, tr("Speed & network","سرعت و شبکه"));
        pick(meter,tr("Status bar","نوار وضعیت"),"iconMode",0,tr("Total","مجموع"),words.get(5),words.get(6));
        pick(meter,tr("Refresh","به‌روزرسانی"),"refresh",0,"1 s","2 s","5 s");
        pick(meter,tr("Smoothing","هموارسازی"),"smooth",0,"1","3","5");
        pick(meter,tr("Network","شبکه"),"source",0,tr("All","همه"),tr("Mobile","همراه"),tr("Non-mobile","غیر همراه"));
        option(meter,tr("Show decimals","نمایش اعشار"),"decimal",true);
        LinearLayout overlay = group(1, tr("Floating display","نمایشگر شناور"));
        option(overlay,tr("Floating speeds","نمایشگر شناور سرعت"),"floating",false);
        option(overlay,tr("Lock position","قفل موقعیت"),"lock",false);
        option(overlay,tr("Two rows","دو ردیف"),"two",false);
        option(overlay,tr("Bold","فونت ضخیم"),"bold",true);
        pick(overlay,tr("Font","فونت"),"font",0,"Sans","Condensed","Mono");
        pick(overlay,tr("Size","اندازه"),"size",1,"12","14","16","18","20");
        overlay.addView(label(tr("Tap to hide for 10 seconds. Drag to move.","برای مخفی شدن ۱۰ ثانیه لمس کنید. برای حرکت بکشید."),13,muted,false));
        LinearLayout alerts = group(2, tr("Usage alerts","هشدارهای مصرف"));
        limit(alerts,tr("Daily alert","هشدار روزانه"),"daily");
        limit(alerts,tr("Monthly alert","هشدار ماهانه"),"monthly");
        alerts.addView(label(tr("0 disables alerts","صفر هشدار را خاموش می‌کند"),13,muted,false));

        LinearLayout behavior = group(3, tr("General","عمومی"));
        option(behavior, 11, "uploadFirst");
        option(behavior, 13, "bits");
        behavior.addView(action(words.get(19), false, () -> startActivity(
            new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()))));

        LinearLayout appearance = group(4, tr("Appearance & language","ظاهر و زبان"));
        appearance.addView(action(words.get(14) + "  ·  " + words.get(20 + store.prefs.getInt("theme", 0)), false,
            () -> choose(14, "theme", new String[]{words.get(20), words.get(21), words.get(22)}, 0)));
        palette(appearance, false);
        palette(appearance, true);
        appearance.addView(action(words.get(15) + "  ·  " + Words.LANGUAGES[words.index], false,
            () -> choose(15, "language", Words.LANGUAGES, 0)));
    }
    private void palette(LinearLayout box, boolean upload) {
        String key = upload ? "upColor" : "downColor";
        int fallback = upload ? 1 : 0;
        int selected = store.prefs.getInt(key, fallback);
        int title = upload ? 24 : 23;
        String[] names = new String[Store.DARK.length];
        for (int i = 0; i < names.length; i++) names[i] = words.get(28 + i);
        TextView button = action(words.get(title) + "  ·  " + names[selected], false,
            () -> choose(title, key, names, fallback));
        button.setTextColor(store.color(upload, dark));
        box.addView(button);
    }
    private void choose(int title, String key, String[] choices, int fallback) {
        int dialogTheme = dark ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert;
        new AlertDialog.Builder(this, dialogTheme).setTitle(words.get(title))
            .setSingleChoiceItems(choices, store.prefs.getInt(key, fallback), (dialog, selected) -> {
                store.prefs.edit().putInt(key, selected).apply();
                dialog.dismiss();
                build();
            }).setNegativeButton(android.R.string.cancel, null).show();
    }
    private void option(LinearLayout box, int title, String key) {
        option(box,words.get(title),key,false);
    }
    private void option(LinearLayout box,String name,String key,boolean fallback) {
        Switch toggle = new Switch(this);
        toggle.setText(name);
        toggle.setTextColor(ink);
        toggle.setTextSize(15);
        toggle.setMinHeight(dp(52));
        toggle.setPaddingRelative(dp(8), dp(6), dp(8), dp(6));
        toggle.setChecked(store.prefs.getBoolean(key, fallback));
        toggle.setOnCheckedChangeListener((control, value) -> {
            store.prefs.edit().putBoolean(key,value).apply();
            if ("boot".equals(key) && value && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 4);
            }
            if (key.equals("floating") && value && !Settings.canDrawOverlays(this)) {
                Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:"+getPackageName()));
                if (permission.resolveActivity(getPackageManager()) != null) startActivity(permission);
                else startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            }
        });
        box.addView(toggle);
    }

    private LinearLayout panel(LinearLayout parent) {
        space(parent, 12);
        LinearLayout box = column();
        box.setPadding(dp(14), dp(14), dp(14), dp(14));
        box.setBackground(background(card, 20));
        parent.addView(box, new LinearLayout.LayoutParams(-1, -2));
        return box;
    }
    private TextView action(String text, boolean primary, Runnable click) {
        Button view = new Button(this);
        view.setText(text);
        view.setAllCaps(false);
        if (tab == 3 && !primary) view.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        view.setTextSize(14);
        view.setTextColor(primary ? accentInk : ink);
        view.setMinHeight(dp(48));
        view.setPadding(dp(6), dp(7), dp(6), dp(7));
        GradientDrawable base = background(primary ? accent : card, 14);
        view.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(dark ? 0x33ffffff : 0x22000000), base, null));
        view.setOnClickListener(v -> click.run());
        return view;
    }
    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }
    private GradientDrawable background(int color, int radius) {
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(color);
        fill.setCornerRadius(dp(radius));
        return fill;
    }
    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }
    private LinearLayout row() { return new LinearLayout(this); }
    private void space(LinearLayout layout, int height) {
        layout.addView(new View(this), new LinearLayout.LayoutParams(1, dp(height)));
    }
    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void toast(int key) { Toast.makeText(this, words.get(key), Toast.LENGTH_SHORT).show(); }
    private static void setChanged(TextView view, String text) {
        if (!text.contentEquals(view.getText())) view.setText(text);
    }

    private final class SpeedGraph extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        SpeedGraph() { super(MainActivity.this); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float top = dp(15), bottom = getHeight() - dp(7);
            float left = dp(3), right = getWidth() - dp(3);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(line);
            paint.setStrokeWidth(dp(1));
            for (int i = 0; i <= 4; i++) {
                float y = top + (bottom - top) * i / 4f;
                canvas.drawLine(left, y, right, y, paint);
            }
            ArrayList<double[]> samples = new ArrayList<>(MonitorService.history);
            if (samples.size() < 2) return;
            double max = 1;
            for (double[] point : samples) max = Math.max(max, Math.max(point[0], point[1]));
            paint.setStrokeWidth(dp(2));
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeCap(Paint.Cap.ROUND);
            for (int direction = 0; direction < 2; direction++) {
                path.reset();
                for (int i = 0; i < samples.size(); i++) {
                    float x = right - (right - left) * (samples.size() - 1 - i) / 59f;
                    float y = bottom - (float)(samples.get(i)[direction] / max) * (bottom - top);
                    if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
                }
                paint.setColor(store.color(direction == 1, dark));
                canvas.drawPath(path, paint);
                Path area = new Path(path);
                area.lineTo(right,bottom);
                area.lineTo(right-(right-left)*(samples.size()-1)/59f,bottom);
                area.close();
                int color = store.color(direction==1,dark);
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new LinearGradient(0,top,0,bottom,(color & 0xffffff) | 0x44000000,
                    color & 0xffffff,Shader.TileMode.CLAMP));
                canvas.drawPath(area,paint);
                paint.setShader(null);
                paint.setStyle(Paint.Style.STROKE);
            }
        }
    }
}
