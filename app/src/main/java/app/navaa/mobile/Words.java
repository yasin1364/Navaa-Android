package app.navaa.mobile;

import java.util.Locale;

final class Words {
    static final String[] LANGUAGES = {"English","فارسی","Français","Deutsch","简体中文","日本語","Русский","العربية"};
    private static final String[] TAGS = {"en","fa","fr","de","zh-CN","ja","ru","ar"};
    private static final String[][] TEXT = {
        row("Live|Reports|Settings|Start monitoring|Stop monitoring|Download|Upload|Last 60 samples|Today|This month|Export CSV|Upload first|Start monitoring on boot|Show bits per second|Appearance|Language|Monitoring is paused|Traffic counters are unavailable|Allow notifications to see live speeds outside Navaa.|Open notification settings|System|Light|Dark|Download color|Upload color|Saved|Could not save the report|Could not start monitoring|Blue|Purple|Green|Orange|Pink|Gold|Traffic recorded while monitoring is on."),
        row("زنده|گزارش‌ها|تنظیمات|شروع پایش|توقف پایش|دانلود|آپلود|۶۰ نمونهٔ اخیر|امروز|این ماه|خروجی CSV|آپلود اول|شروع خودکار پایش هنگام روشن شدن گوشی|نمایش بیت بر ثانیه|ظاهر|زبان|پایش متوقف است|شمارنده‌های ترافیک در دسترس نیستند|برای دیدن سرعت بیرون از ناوا، اعلان‌ها را مجاز کنید.|تنظیمات اعلان|سیستم|روشن|تاریک|رنگ دانلود|رنگ آپلود|ذخیره شد|گزارش ذخیره نشد|پایش شروع نشد|آبی|بنفش|سبز|نارنجی|صورتی|طلایی|مصرف در زمان فعال بودن پایش ثبت می‌شود."),
        row("Direct|Rapports|Paramètres|Démarrer le suivi|Arrêter le suivi|Réception|Envoi|60 derniers relevés|Aujourd’hui|Ce mois-ci|Exporter en CSV|Envoi en premier|Lancer après redémarrage|Afficher en bits par seconde|Apparence|Langue|Suivi en pause|Compteurs indisponibles|Autorisez les notifications pour voir le débit hors de Navaa.|Paramètres des notifications|Système|Clair|Sombre|Couleur de réception|Couleur d’envoi|Enregistré|Échec de l’enregistrement|Impossible de lancer le suivi|Bleu|Violet|Vert|Orange|Rose|Or|Trafic enregistré pendant le suivi."),
        row("Live|Berichte|Einstellungen|Messung starten|Messung stoppen|Download|Upload|Letzte 60 Messungen|Heute|Diesen Monat|CSV exportieren|Upload zuerst|Nach Neustart starten|Bit pro Sekunde anzeigen|Darstellung|Sprache|Messung pausiert|Verkehrszähler nicht verfügbar|Erlaube Benachrichtigungen für die Anzeige außerhalb von Navaa.|Benachrichtigungseinstellungen|System|Hell|Dunkel|Downloadfarbe|Uploadfarbe|Gespeichert|Bericht konnte nicht gespeichert werden|Messung konnte nicht starten|Blau|Violett|Grün|Orange|Rosa|Gold|Verkehr wird bei aktiver Messung erfasst."),
        row("实时|用量报告|设置|开始监测|停止监测|下载|上传|最近 60 次采样|今天|本月|导出 CSV|上传优先|开机后启动|显示每秒比特数|外观|语言|监测已暂停|无法读取流量计数|允许通知，以在 Navaa 外查看实时网速。|通知设置|跟随系统|浅色|深色|下载颜色|上传颜色|已保存|无法保存报告|无法开始监测|蓝色|紫色|绿色|橙色|粉色|金色|仅在监测期间记录流量。"),
        row("ライブ|レポート|設定|計測開始|計測停止|ダウンロード|アップロード|直近60件の測定値|今日|今月|CSVを出力|アップロードを先に表示|再起動後に開始|ビット/秒で表示|外観|言語|計測は停止中です|通信量を取得できません|アプリ外で速度を確認するには通知を許可してください。|通知の設定|システム|ライト|ダーク|ダウンロードの色|アップロードの色|保存しました|レポートを保存できません|計測を開始できません|青|紫|緑|オレンジ|ピンク|金色|計測が有効な間の通信量を記録します。"),
        row("Скорость|Отчёты|Настройки|Начать мониторинг|Остановить мониторинг|Загрузка|Отдача|Последние 60 измерений|Сегодня|Этот месяц|Экспорт CSV|Сначала отдача|Запуск после перезагрузки|Показывать биты в секунду|Оформление|Язык|Мониторинг приостановлен|Счётчики трафика недоступны|Разрешите уведомления для показа скорости вне Navaa.|Настройки уведомлений|Системная|Светлая|Тёмная|Цвет загрузки|Цвет отдачи|Сохранено|Не удалось сохранить отчёт|Не удалось запустить мониторинг|Синий|Фиолетовый|Зелёный|Оранжевый|Розовый|Золотой|Трафик учитывается во время мониторинга."),
        row("مباشر|التقارير|الإعدادات|بدء المراقبة|إيقاف المراقبة|تنزيل|رفع|آخر ٦٠ عينة|اليوم|هذا الشهر|تصدير CSV|الرفع أولاً|التشغيل بعد إعادة التشغيل|عرض البت في الثانية|المظهر|اللغة|المراقبة متوقفة|عدادات البيانات غير متاحة|اسمح بالإشعارات لعرض السرعة خارج التطبيق.|إعدادات الإشعارات|النظام|فاتح|داكن|لون التنزيل|لون الرفع|تم الحفظ|تعذر حفظ التقرير|تعذر بدء المراقبة|أزرق|بنفسجي|أخضر|برتقالي|وردي|ذهبي|يُسجَّل استخدام البيانات أثناء المراقبة.")
    };
    final int index;
    final Locale locale;
    Words(int index) {
        this.index = index;
        locale = Locale.forLanguageTag(TAGS[index]);
    }
    boolean rtl() { return index == 1 || index == 7; }
    String get(int key) { return TEXT[index][key]; }
    private static String[] row(String value) { return value.split("\\|"); }
}
