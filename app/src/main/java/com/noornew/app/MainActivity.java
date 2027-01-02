package com.noornew.app;

import android.app.*;
import android.os.*;
import android.content.Intent;
import android.net.Uri;
import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.graphics.drawable.RotateDrawable;
import android.graphics.Color;

import android.graphics.Typeface;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import java.net.*;
import org.json.*;

public class MainActivity extends Activity {
LinearLayout root, content;
    int gold = Color.rgb(205,165,70);
    int dark = Color.rgb(18,28,25);
    String currentPage = "home";
    private android.media.MediaPlayer quranPlayer;
    private Button quranAudioButton;
    private Button quranAyahButton;
    private Button quranDownloadButton;
    private Button quranOfflineButton;
    private final android.os.Handler quranAudioHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private int selectedGlobalAyahNumber = -1;
    private int selectedAyahNumber = -1;
    private boolean isSurahPlaying = false;
    private volatile boolean isQuranDownloadRunning = false;

    boolean isDarkMode = true;
    private long lastBackPressTime = 0;
    private SensorManager qiblaSensorManager;
    private Sensor qiblaRotationSensor;
    private ImageView qiblaArrow;
    private TextView qiblaDirectionText;
    private float qiblaBearing = 0f;
    private float[] qiblaRotationMatrix = new float[9];
    private float[] qiblaOrientation = new float[3];

    // بيانات المسابقة الإسلامية
    JSONArray quizQuestions;
    ArrayList<JSONObject> quizRound = new ArrayList<>();
    ArrayList<JSONObject> quizWrong = new ArrayList<>();
    int quizIndex = 0;
    int quizScore = 0;
    int quizCorrect = 0;
    boolean quizAnswered = false;
    boolean quizResultSaved = false;
    String quizCategory = "all";
    String quizDifficulty = "all";


    String[] surahs = {
        "الفاتحة","البقرة","آل عمران","النساء","المائدة","الأنعام","الأعراف",
        "الأنفال","التوبة","يونس","هود","يوسف","الرعد","إبراهيم","الحجر",
        "النحل","الإسراء","الكهف","مريم","طه","الأنبياء","الحج","المؤمنون",
        "النور","الفرقان","الشعراء","النمل","القصص","العنكبوت","الروم",
        "لقمان","السجدة","الأحزاب","سبأ","فاطر","يس","الصافات","ص","الزمر",
        "غافر","فصلت","الشورى","الزخرف","الدخان","الجاثية","الأحقاف","محمد",
        "الفتح","الحجرات","ق","الذاريات","الطور","النجم","القمر","الرحمن",
        "الواقعة","الحديد","المجادلة","الحشر","الممتحنة","الصف","الجمعة",
        "المنافقون","التغابن","الطلاق","التحريم","الملك","القلم","الحاقة",
        "المعارج","نوح","الجن","المزمل","المدثر","القيامة","الإنسان","المرسلات",
        "النبأ","النازعات","عبس","التكوير","الانفطار","المطففين","الانشقاق",
        "البروج","الطارق","الأعلى","الغاشية","الفجر","البلد","الشمس","الليل",
        "الضحى","الشرح","التين","العلق","القدر","البينة","الزلزلة","العاديات",
        "القارعة","التكاثر","العصر","الهمزة","الفيل","قريش","الماعون","الكوثر",
        "الكافرون","النصر","المسد","الإخلاص","الفلق","الناس"
    };

    String[] adhkar = {
        "سبحان الله","الحمد لله","الله أكبر","لا إله إلا الله",
        "أستغفر الله","سبحان الله وبحمده","سبحان الله العظيم",
        "لا حول ولا قوة إلا بالله","حسبي الله ونعم الوكيل",
        "اللهم صل وسلم على نبينا محمد","رب اغفر لي","اللهم اهدني",
        "اللهم ارزقني","اللهم احفظني","رب اشرح لي صدري",
        "رب زدني علما","اللهم أعني على ذكرك وشكرك وحسن عبادتك"
    };

    String[] names = {
        "الله","الرحمن","الرحيم","الملك","القدوس","السلام","المؤمن",
        "المهيمن","العزيز","الجبار","المتكبر","الخالق","البارئ","المصور",
        "الغفار","القهار","الوهاب","الرزاق","الفتاح","العليم","السميع",
        "البصير","الحكم","العدل","اللطيف","الخبير","الحليم","العظيم",
        "الغفور","الشكور","العلي","الكبير","الحفيظ","المقيت","الحسيب"
    };

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        isDarkMode = getSharedPreferences("noor_settings", MODE_PRIVATE).getBoolean("dark_mode", true);
        quizQuestions = loadQuizQuestions();
        showHome();
        checkForUpdates();
    }

    private void checkForUpdates() {
        new Thread(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                    "https://raw.githubusercontent.com/trk547549-sudo/noor-new/master/version.json"
                );

                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                if (connection.getResponseCode() != 200) {
                    return;
                }

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8")
                );

                StringBuilder result = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }

                reader.close();

                JSONObject data = new JSONObject(result.toString());

                int latestCode = data.getInt("versionCode");
                String latestName = data.getString("versionName");
                String notes = data.optString("releaseNotes", "");
                String apkUrl = data.getString("apkUrl");

                android.content.pm.PackageInfo info =
                    getPackageManager().getPackageInfo(getPackageName(), 0);

                long installedCode;

                if (Build.VERSION.SDK_INT >= 28) {
                    installedCode = info.getLongVersionCode();
                } else {
                    installedCode = info.versionCode;
                }

                if (latestCode > installedCode) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        new AlertDialog.Builder(this)
                            .setTitle("يتوفر تحديث جديد")
                            .setMessage(
                                "الإصدار الجديد: " + latestName +
                                "\n" + notes
                            )
                            .setPositiveButton("تحديث الآن", (dialog, which) -> {
                                try {
                                    Intent intent = new Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(apkUrl)
                                    );
                                    startActivity(intent);
                                } catch (Exception e) {
                                    Toast.makeText(
                                        this,
                                        "تعذر فتح رابط التحديث",
                                        Toast.LENGTH_LONG
                                    ).show();
                                }
                            })
                            .setNegativeButton("لاحقاً", (dialog, which) -> dialog.dismiss())
                            .show();
                    });
                }

            } catch (Exception e) {
                // إذا لم يتوفر الإنترنت، يستمر التطبيق بشكل طبيعي.
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }).start();
    }

    TextView title(String t, int size) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextColor(currentPage.equals("home") || isDarkMode ? Color.WHITE : Color.BLACK);
        v.setTextSize(size);
        v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setShadowLayer(dp(2), 0, dp(1),
            currentPage.equals("home")
                ? Color.rgb(8, 45, 32)
                : (isDarkMode ? Color.BLACK : Color.rgb(190, 170, 110))
        );
        v.setGravity(Gravity.CENTER);
        v.setPadding(15,25,15,25);
        return v;
    }

    Button btn(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(18);
        boolean home = currentPage.equals("home");
        b.setTextColor(home || isDarkMode ? Color.WHITE : Color.BLACK);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setTextDirection(View.TEXT_DIRECTION_RTL);
        b.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        b.setSingleLine(false);
        b.setMaxLines(3);
        b.setMinHeight(home ? 100 : 130);
        b.setIncludeFontPadding(true);
        b.setPadding(8, home ? 10 : 14, 8, home ? 10 : 14);
        b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        int[] buttonColors;

        if (currentPage.equals("home")) {
            buttonColors = new int[] {
                Color.rgb(12,105,73),
                Color.rgb(7,62,47)
            };
        } else if (isDarkMode) {
            buttonColors = new int[] {
                Color.rgb(39,105,78),
                Color.rgb(20,55,43)
            };
        } else {
            buttonColors = new int[] {
                Color.rgb(24,119,83),
                Color.rgb(9,72,53)
            };
        }

        GradientDrawable buttonShape = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            buttonColors
        );
        buttonShape.setCornerRadius(dp(22));
        buttonShape.setStroke(dp(1), gold);

        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(
                Color.argb(45,255,255,255)
            ),
            buttonShape,
            null
        ));
        b.setElevation(dp(3));
        return b;
    }

    int blendCardColor(int color, int target, float ratio) {
        int r = Math.round(Color.red(color) * (1 - ratio) + Color.red(target) * ratio);
        int g = Math.round(Color.green(color) * (1 - ratio) + Color.green(target) * ratio);
        int b = Math.round(Color.blue(color) * (1 - ratio) + Color.blue(target) * ratio);
        return Color.rgb(r, g, b);
    }

    GradientDrawable cardBackground(int color,int stroke,int radius) {
        int top = blendCardColor(color, Color.WHITE, 0.07f);
        int bottom = blendCardColor(color, Color.BLACK, 0.06f);

        GradientDrawable g = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[] {top, color, bottom}
        );
        g.setCornerRadius(dp(radius));
        g.setStroke(dp(1), stroke);
        return g;
    }

    void base(String head) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        BitmapDrawable bg = new BitmapDrawable(
            getResources(),
            BitmapFactory.decodeResource(
                getResources(),
                R.drawable.noor_background
            )
        );
        bg.setGravity(Gravity.FILL);

        if (currentPage.equals("home")) {
            root.setBackground(bg);
        } else {
            root.setBackgroundColor(isDarkMode ? Color.rgb(18,28,25) : Color.rgb(248,246,239));
        }

        TextView header = title(head,24);
        header.setTextColor(gold);
        header.setPadding(12,16,12,16);
        root.addView(header);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        if (!currentPage.equals("home")) {
            content.setBackgroundColor(isDarkMode ? Color.rgb(18,28,25) : Color.rgb(248,246,239));
        }
        content.setPadding(8,4,8,20);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(content);

        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        addBottomNavigation();

        setContentView(root);
    }

    int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    void addBottomNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(4, 5, 4, 5);
        GradientDrawable navBackground = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            isDarkMode
                ? new int[] {Color.rgb(20, 48, 39), Color.rgb(10, 29, 24)}
                : new int[] {Color.rgb(255, 255, 250), Color.rgb(239, 246, 238)}
        );
        navBackground.setStroke(
            dp(1),
            Color.argb(75, Color.red(gold), Color.green(gold), Color.blue(gold))
        );
        nav.setBackground(navBackground);

        addNavItem(nav, "🏠\nالرئيسية", "home", () -> showHome());
        addNavItem(nav, "📖\nالقرآن", "quran", () -> showQuran());
        addNavItem(nav, "🤲\nالعبادات", "worship", () -> showWorship());
        addNavItem(nav, "📚\nالمكتبة", "library", () -> showLibrary());
        addNavItem(nav, "☰\nالمزيد", "more", () -> showMore());

        root.addView(nav, new LinearLayout.LayoutParams(-1, dp(62)));
    }

    void addNavItem(LinearLayout nav, String label, String tab, Runnable action) {
        TextView item = new TextView(this);
        item.setText(label);
        item.setGravity(Gravity.CENTER);
        item.setTextSize(12);
        item.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        item.setPadding(2, 4, 2, 4);

        boolean active =
            (tab.equals("home") && currentPage.equals("home")) ||
            (tab.equals("quran") && (
                currentPage.equals("quran") ||
                currentPage.equals("surah") ||
                currentPage.equals("favorites")
            )) ||
            (tab.equals("worship") && (
                currentPage.equals("worship") ||
                currentPage.equals("daily_wird") ||
                currentPage.equals("adhkar") ||
                currentPage.equals("tasbeeh") ||
                currentPage.equals("qibla") ||
                currentPage.equals("prayer") ||
                currentPage.equals("daily_dua") ||
                currentPage.equals("dhikr_category")
            )) ||
            (tab.equals("library") && (
                currentPage.equals("library") ||
                currentPage.equals("hadith") ||
                currentPage.equals("prophets") ||
                currentPage.equals("islamic") ||
                currentPage.equals("islamic_topic") ||
                currentPage.equals("prophet_story") ||
                currentPage.equals("names") ||
                currentPage.equals("books") ||
                currentPage.equals("book_chapters") ||
                currentPage.equals("book_reader")
            )) ||
            (tab.equals("more") && (
                currentPage.equals("more") ||
                currentPage.equals("settings") ||
                currentPage.equals("hijri") ||
                currentPage.equals("search")
            ));

        item.setTextColor(active ? gold : (isDarkMode ? Color.LTGRAY : dark));
        item.setTextDirection(View.TEXT_DIRECTION_RTL);
        item.setIncludeFontPadding(false);

        GradientDrawable navShape;
        if (active) {
            navShape = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                isDarkMode
                    ? new int[] {Color.rgb(42, 105, 76), Color.rgb(22, 65, 48)}
                    : new int[] {Color.rgb(220, 242, 224), Color.rgb(190, 224, 199)}
            );
            navShape.setStroke(
                dp(1),
                Color.argb(190, Color.red(gold), Color.green(gold), Color.blue(gold))
            );
        } else {
            navShape = new GradientDrawable();
            navShape.setColor(Color.TRANSPARENT);
        }
        navShape.setCornerRadius(dp(14));

        item.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(
                Color.argb(35, gold >> 16 & 0xff, gold >> 8 & 0xff, gold & 0xff)
            ),
            navShape,
            null
        ));

        item.setOnClickListener(v -> action.run());

        LinearLayout.LayoutParams navParams =
            new LinearLayout.LayoutParams(0, -1, 1);
        navParams.setMargins(dp(2), dp(2), dp(2), dp(2));
        nav.addView(item, navParams);
    }

    Button btn2(String main, String sub) {
        Button b = btn(main + "\n" + sub);

        android.text.SpannableString sp =
            new android.text.SpannableString(main + "\n" + sub);

        int startSub = main.length() + 1;

        sp.setSpan(
            new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
            0, main.length(),
            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        sp.setSpan(
            new android.text.style.RelativeSizeSpan(0.72f),
            startSub, sp.length(),
            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        sp.setSpan(
            new android.text.style.StyleSpan(android.graphics.Typeface.NORMAL),
            startSub, sp.length(),
            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        sp.setSpan(
            new android.text.style.ForegroundColorSpan(
                android.graphics.Color.rgb(225,239,220)
            ),
            startSub, sp.length(),
            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        b.setText(sp);
        b.setGravity(android.view.Gravity.CENTER);
        b.setLineSpacing(3, 1.0f);
        return b;
    }

    View homeDateCard() {
        Calendar now = Calendar.getInstance();
        int day = now.get(Calendar.DAY_OF_MONTH);
        int month = now.get(Calendar.MONTH) + 1;
        int year = now.get(Calendar.YEAR);

        String[] gregorianMonths = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        };

        String[] hijriMonths = {
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
            "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
            "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        };

        int[] hijri = gregorianToHijri(day, month, year);

        LinearLayout paper = new LinearLayout(this);
        paper.setOrientation(LinearLayout.HORIZONTAL);
        paper.setGravity(Gravity.CENTER_VERTICAL);
        paper.setPadding(dp(14), dp(12), dp(14), dp(12));
        paper.setBackground(cardBackground(
            Color.rgb(249, 243, 220), gold, 20
        ));
        paper.setElevation(dp(3));

        TextView dayNumber = new TextView(this);
        dayNumber.setText(String.valueOf(day));
        dayNumber.setTextColor(Color.rgb(13, 82, 58));
        dayNumber.setTextSize(35);
        dayNumber.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        dayNumber.setGravity(Gravity.CENTER);
        dayNumber.setBackground(cardBackground(
            Color.rgb(237, 226, 188), gold, 14
        ));
        paper.addView(dayNumber, new LinearLayout.LayoutParams(
            dp(76), dp(76)
        ));

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setGravity(Gravity.CENTER_VERTICAL);
        details.setPadding(dp(14), 0, dp(8), 0);

        TextView heading = new TextView(this);
        heading.setText("✦ التقويم اليومي ✦");
        heading.setTextColor(Color.rgb(139, 105, 35));
        heading.setTextSize(14);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        TextView gregorian = new TextView(this);
        gregorian.setText(gregorianMonths[month - 1] + " " + year);
        gregorian.setTextColor(Color.rgb(30, 65, 48));
        gregorian.setTextSize(17);
        gregorian.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        TextView hijriDate = new TextView(this);
        hijriDate.setText("🌙 " + hijri[0] + " " +
            hijriMonths[hijri[1] - 1] + " " + hijri[2] + " هـ");
        hijriDate.setTextColor(Color.rgb(105, 83, 43));
        hijriDate.setTextSize(15);
        hijriDate.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        details.addView(heading);
        details.addView(gregorian);
        details.addView(hijriDate);

        paper.addView(details, new LinearLayout.LayoutParams(
            0, -2, 1
        ));

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(3), 0, dp(7));
        paper.setLayoutParams(params);
        return paper;
    }

    TextView prayerTile(String name, String time, boolean next) {
        TextView tile = new TextView(this);
        tile.setText("✦ " + name + "\n" + time);
        tile.setTextColor(next ? Color.rgb(255, 239, 183) : Color.WHITE);
        tile.setTextSize(16);
        tile.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(5), dp(9), dp(5), dp(9));
        tile.setLineSpacing(dp(3), 1.0f);
        tile.setBackground(cardBackground(
            next ? Color.rgb(40, 105, 73) : Color.rgb(17, 76, 55),
            next ? gold : Color.rgb(91, 139, 103),
            13
        ));
        return tile;
    }

    View homePrayerCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(cardBackground(
            Color.rgb(10, 65, 45), gold, 20
        ));
        card.setElevation(dp(3));
        card.setOnClickListener(v -> showPrayer());

        TextView heading = new TextView(this);
        heading.setText("🕌  مواقيت الصلاة");
        heading.setTextColor(gold);
        heading.setTextSize(20);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, dp(2), 0, dp(10));
        card.addView(heading);

        TextView loading = new TextView(this);
        loading.setText("جاري تحميل مواقيت الصلاة...");
        loading.setTextColor(Color.WHITE);
        loading.setTextSize(15);
        loading.setGravity(Gravity.CENTER);
        loading.setPadding(0, dp(12), 0, dp(12));
        card.addView(loading);

        TextView nextLabel = new TextView(this);
        nextLabel.setText("⏳  الصلاة القادمة: جاري التحديد");
        nextLabel.setTextColor(gold);
        nextLabel.setTextSize(16);
        nextLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        nextLabel.setGravity(Gravity.CENTER);
        nextLabel.setPadding(0, dp(10), 0, dp(2));
        card.addView(nextLabel);

        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String city = "Sanaa";
                String country = "Yemen";

                boolean fine = checkSelfPermission(
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

                boolean coarse = checkSelfPermission(
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

                if (fine || coarse) {
                    try {
                        LocationManager lm =
                            (LocationManager) getSystemService(LOCATION_SERVICE);
                        Location location = null;

                        if (fine) {
                            location = lm.getLastKnownLocation(
                                LocationManager.GPS_PROVIDER);
                        }
                        if (location == null) {
                            location = lm.getLastKnownLocation(
                                LocationManager.NETWORK_PROVIDER);
                        }

                        if (location != null) {
                            android.location.Geocoder geocoder =
                                new android.location.Geocoder(
                                    this, Locale.getDefault());
                            List<android.location.Address> addresses =
                                geocoder.getFromLocation(
                                    location.getLatitude(),
                                    location.getLongitude(), 1);

                            if (addresses != null && !addresses.isEmpty()) {
                                android.location.Address a = addresses.get(0);
                                if (a.getLocality() != null)
                                    city = a.getLocality();
                                if (a.getCountryName() != null)
                                    country = a.getCountryName();
                            }
                        }
                    } catch (Exception ignored) {}
                }

                String date = new java.text.SimpleDateFormat(
                    "dd-MM-yyyy", Locale.US
                ).format(new java.util.Date());

                URL url = new URL(
                    "https://api.aladhan.com/v1/timingsByCity/" + date +
                    "?city=" + URLEncoder.encode(city, "UTF-8") +
                    "&country=" + URLEncoder.encode(country, "UTF-8")
                );

                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null)
                    response.append(line);
                reader.close();

                JSONObject timings = new JSONObject(response.toString())
                    .getJSONObject("data").getJSONObject("timings");

                String[] names = {
                    "الفجر", "الشروق", "الظهر",
                    "العصر", "المغرب", "العشاء"
                };
                String[] keys = {
                    "Fajr", "Sunrise", "Dhuhr",
                    "Asr", "Maghrib", "Isha"
                };

                String[] times = new String[keys.length];

                for (int i = 0; i < keys.length; i++) {
                    String[] parts = timings.getString(keys[i]).split(":");
                    int hour = Integer.parseInt(parts[0]);
                    int minute = Integer.parseInt(parts[1]);
                    String period = hour >= 12 ? "م" : "ص";
                    int hour12 = hour % 12;
                    if (hour12 == 0) hour12 = 12;

                    times[i] = String.format(
                        Locale.getDefault(), "%02d:%02d %s",
                        hour12, minute, period
                    );
                }

                String next = "الفجر";
                String[] nextNames = {
                    "الفجر", "الظهر", "العصر", "المغرب", "العشاء"
                };
                String[] nextKeys = {
                    "Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"
                };
                Calendar now = Calendar.getInstance();
                boolean foundNext = false;

                for (int i = 0; i < nextKeys.length; i++) {
                    String[] parts = timings.getString(nextKeys[i]).split(":");
                    Calendar target = Calendar.getInstance();
                    target.set(Calendar.HOUR_OF_DAY,
                        Integer.parseInt(parts[0]));
                    target.set(Calendar.MINUTE,
                        Integer.parseInt(parts[1]));
                    target.set(Calendar.SECOND, 0);
                    target.set(Calendar.MILLISECOND, 0);

                    if (target.after(now)) {
                        next = nextNames[i];
                        foundNext = true;
                        break;
                    }
                }

                if (!foundNext) next = "الفجر غدًا";

                String finalNext = next;
                runOnUiThread(() -> {
                    if (card.getParent() == null) return;

                    card.removeView(loading);

                    LinearLayout row = null;
                    for (int i = 0; i < names.length; i++) {
                        if (i % 2 == 0) {
                            row = new LinearLayout(this);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            LinearLayout.LayoutParams rowParams =
                                new LinearLayout.LayoutParams(-1, -2);
                            rowParams.setMargins(0, 0, 0, dp(7));
                            card.addView(row, card.indexOfChild(nextLabel), rowParams);
                        }

                        boolean isNext = finalNext.equals("الفجر غدًا")
                            ? names[i].equals("الفجر")
                            : names[i].equals(finalNext);
                        TextView tile = prayerTile(
                            names[i], times[i], isNext
                        );
                        LinearLayout.LayoutParams tileParams =
                            new LinearLayout.LayoutParams(0, -2, 1);
                        tileParams.setMargins(dp(3), 0, dp(3), 0);
                        row.addView(tile, tileParams);
                    }

                    nextLabel.setText("⏳  الصلاة القادمة: " + finalNext);
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (card.getParent() == null) return;
                    loading.setText("تعذر تحميل المواقيت حاليًا");
                    nextLabel.setText("اضغط هنا لفتح صفحة الصلاة");
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(3), 0, dp(7));
        card.setLayoutParams(params);
        return card;
    }

    void showHome() {
        currentPage = "home";
        base("🌙 نور الهدى");

        TextView logo = title("☾  نــور الهدى  ☽", 31);
        logo.setTextColor(Color.WHITE);
        logo.setPadding(10,18,10,4);
        content.addView(logo);

        TextView sub = title(
            "رفيقك إلى الطمأنينة وذكر الله",
            17
        );
        sub.setTextColor(Color.WHITE);
        sub.setPadding(10,0,10,14);
        content.addView(sub);


        TextView welcome = title(
            "السلام عليكم ورحمة الله وبركاته\n\n" +
            "﴿ وَاذْكُر رَّبَّكَ إِذَا نَسِيتَ ﴾\n\n" +
            "اجعل يومك أقرب إلى الله",
            18
        );
        welcome.setTextColor(Color.WHITE);
        welcome.setPadding(20,18,20,18);
        welcome.setBackground(
            cardBackground(Color.rgb(10,65,45), gold, 24)
        );
        welcome.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        content.addView(welcome);

        Button assistant = btn2(
            "🤖 رفيق نور الهدى الذكي",
            "اسأل عن القرآن والحديث والعبادات"
        );
        assistant.setOnClickListener(v -> showAssistant());
        content.addView(assistant);

        section("✦ الوصول السريع ✦");

        Button quran = btn2(
            "📖 القرآن الكريم",
            "أكمل قراءتك من حيث توقفت"
        );
        quran.setOnClickListener(v -> {
            markTodayProgress("quran");
            showQuran();
        });

        Button wird = btn2(
            "🌙 وردك اليومي",
            "أذكار الصباح والمساء والاستغفار والدعاء"
        );
        wird.setOnClickListener(v -> showDailyWird());

        addRow(quran, wird);

        Button prayer = btn2(
            "🕌 مواقيت الصلاة والأذان",
            "صلاتك في وقتها مع تنبيه الأذان"
        );
        prayer.setOnClickListener(v -> {
            markTodayProgress("prayer");
            showPrayer();
        });

        content.addView(prayer);

        Button quiz = btn2(
            "🏆 اختبر معلوماتك الإسلامية",
            "مسابقة تفاعلية • 88 سؤالاً • اختبر معلوماتك"
        );
        quiz.setOnClickListener(v -> showQuizMenu());

        Button basira = btn2(
            "🧠 بصيرة",
            "اكتشف موضوعات القرآن وروابط الآيات"
        );
        basira.setOnClickListener(v -> showBasira());

        addRow(quiz, basira);
    }




    void addDailyWirdCounter(
        String keyName,
        String heading,
        String phrase
    ) {
        String today = new java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.US
        ).format(new java.util.Date());

        android.content.SharedPreferences prefs =
            getSharedPreferences("noor_daily_wird", MODE_PRIVATE);

        String key = today + "_" + keyName;
        long[] count = {prefs.getLong(key, 0L)};

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(20, 20, 20, 20);
        card.setBackground(
            cardBackground(Color.rgb(15,27,31), gold, 20)
        );

        TextView headingView = title(heading, 21);
        headingView.setTextColor(gold);
        headingView.setGravity(Gravity.CENTER);
        card.addView(headingView);

        TextView phraseView = title(phrase, 19);
        phraseView.setTextColor(Color.WHITE);
        phraseView.setGravity(Gravity.CENTER);
        phraseView.setTextDirection(View.TEXT_DIRECTION_RTL);
        phraseView.setPadding(8, 12, 8, 12);
        card.addView(phraseView);

        TextView countView = title("", 27);
        countView.setTextColor(gold);
        countView.setGravity(Gravity.CENTER);
        countView.setPadding(8, 10, 8, 15);
        card.addView(countView);

        Runnable update = () ->
            countView.setText("عدد مرات الذكر: " + count[0]);

        Button add = btn2("＋ اضغط للتسبيح", "سجّل ذكرًا جديدًا");
        add.setOnClickListener(v -> {
            if (count[0] < Long.MAX_VALUE) {
                count[0]++;
                prefs.edit().putLong(key, count[0]).apply();
                update.run();
            }
        });

        card.addView(add);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(6, 8, 6, 8);
        card.setLayoutParams(lp);

        update.run();
        content.addView(card);
    }


    void addWirdTaskButton(String key, String label) {
        boolean done = isTodayProgressDone(key);

        Button task = btn2(
            (done ? "✅ " : "◯ ") + label,
            done ? "تم تسجيل الإنجاز لهذا اليوم" : "اضغط بعد إتمام العمل"
        );

        task.setEnabled(!done);
        task.setAlpha(done ? 0.75f : 1f);

        task.setOnClickListener(v -> {
            markTodayProgress(key);
            showDailyWird();
        });

        content.addView(task);
    }


    void showDailyWird() {
        currentPage = "daily_wird";
        base("🌙 وردك اليومي");

        TextView hero = title(
            "☾  وردك اليومي  ☽\n\n" +
            "اجعل لسانك رطبًا بذكر الله\n" +
            "خطوات بسيطة تقرّبك إلى الطمأنينة",
            22
        );
        hero.setTextColor(Color.WHITE);
        hero.setGravity(Gravity.CENTER);
        hero.setTextDirection(View.TEXT_DIRECTION_RTL);
        hero.setPadding(20, 26, 20, 26);
        hero.setBackground(
            cardBackground(Color.rgb(10,65,45), gold, 24)
        );
        content.addView(hero);

        section("🌅 أذكار الصباح");

        for (String[] item : getDhikrList("🌅 أذكار الصباح")) {
            addDhikrCard(
                item[0],
                Integer.parseInt(item[1]),
                item[2],
                "🌅 أذكار الصباح"
            );
        }

        section("🌙 أذكار المساء");

        for (String[] item : getDhikrList("🌙 أذكار المساء")) {
            addDhikrCard(
                item[0],
                Integer.parseInt(item[1]),
                item[2],
                "🌙 أذكار المساء"
            );
        }

        updateDhikrSectionProgress("🌅 أذكار الصباح");
        updateDhikrSectionProgress("🌙 أذكار المساء");

        section("📿 الاستغفار والصلاة على النبي ﷺ");

        addDailyWirdCounter(
            "istighfar",
            "🌿 الاستغفار",
            "أستغفر الله وأتوب إليه"
        );

        addDailyWirdCounter(
            "salah",
            "ﷺ الصلاة على النبي",
            "اللهم صل وسلم على نبينا محمد"
        );

        section("🤲 دعاء اليوم");

        String[][] dailyDuas = getDailyDuas();
        Calendar today = Calendar.getInstance();
        int duaIndex =
            (today.get(Calendar.DAY_OF_YEAR) - 1) % dailyDuas.length;

        TextView duaCard = title(
            "🤲 " + dailyDuas[duaIndex][0] +
            "\n\n📖 " + dailyDuas[duaIndex][1],
            20
        );
        duaCard.setTextColor(Color.WHITE);
        duaCard.setGravity(Gravity.CENTER);
        duaCard.setTextDirection(View.TEXT_DIRECTION_RTL);
        duaCard.setPadding(20, 24, 20, 24);
        duaCard.setBackground(
            cardBackground(Color.rgb(15,27,31), gold, 20)
        );
        content.addView(duaCard);

        Button copyDua = btn2(
            "📋 نسخ دعاء اليوم",
            "نسخ الدعاء مع الاحتفاظ بنصه"
        );
        copyDua.setOnClickListener(v -> {
            android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager)
                    getSystemService(CLIPBOARD_SERVICE);

            clipboard.setPrimaryClip(
                android.content.ClipData.newPlainText(
                    "الدعاء اليومي",
                    dailyDuas[duaIndex][0]
                )
            );

            Toast.makeText(
                this,
                "تم نسخ الدعاء ✅",
                Toast.LENGTH_SHORT
            ).show();
        });
        content.addView(copyDua);

        section("🌱 عمل صالح اليوم");

        String[] goodDeeds = {
            "برّ الوالدين والإحسان إليهما",
            "مساعدة محتاج أو تقديم معروف",
            "إدخال السرور على مسلم",
            "صلة الرحم والسؤال عن الأقارب",
            "إماطة الأذى عن الطريق",
            "قراءة شيء نافع وتعليمه لغيرك",
            "الدعاء بظهر الغيب للمسلمين",
            "المحافظة على الصلاة في وقتها",
            "الكلمة الطيبة والرفق بالناس",
            "الصدقة ولو بشيء يسير"
        };

        int deedIndex =
            (today.get(Calendar.DAY_OF_YEAR) - 1) % goodDeeds.length;

        TextView deedCard = title(
            "✨ عملك المقترح اليوم\n\n" + goodDeeds[deedIndex],
            20
        );
        deedCard.setTextColor(Color.WHITE);
        deedCard.setGravity(Gravity.CENTER);
        deedCard.setTextDirection(View.TEXT_DIRECTION_RTL);
        deedCard.setPadding(20, 24, 20, 24);
        deedCard.setBackground(
            cardBackground(Color.rgb(10,65,45), gold, 20)
        );
        content.addView(deedCard);

        addWirdTaskButton("wird_good_deed", "أنجزت العمل الصالح");

        section("🏆 إنجازات وردك اليومي");

        boolean morningDone =
            isTodayProgressDone("wird_morning");
        boolean eveningDone =
            isTodayProgressDone("wird_evening");
        boolean deedDone =
            isTodayProgressDone("wird_good_deed");

        int completedTasks =
            (morningDone ? 1 : 0) +
            (eveningDone ? 1 : 0) +
            (deedDone ? 1 : 0);

        int percentage = completedTasks * 100 / 3;

        LinearLayout progressCard = new LinearLayout(this);
        progressCard.setOrientation(LinearLayout.VERTICAL);
        progressCard.setPadding(20, 20, 20, 20);
        progressCard.setBackground(
            cardBackground(Color.rgb(15,27,31), gold, 20)
        );

        TextView progressTitle = title(
            "🌟 تقدمك اليوم",
            22
        );
        progressTitle.setTextColor(gold);
        progressTitle.setGravity(Gravity.CENTER);
        progressCard.addView(progressTitle);

        TextView progressText = title(
            completedTasks + " من 3 إنجازات مكتملة",
            18
        );
        progressText.setTextColor(Color.WHITE);
        progressText.setGravity(Gravity.CENTER);
        progressText.setPadding(5, 12, 5, 8);
        progressCard.addView(progressText);

        android.widget.ProgressBar progressBar =
            new android.widget.ProgressBar(
                this,
                null,
                android.R.attr.progressBarStyleHorizontal
            );

        progressBar.setMax(100);
        progressBar.setProgress(percentage);
        progressBar.setProgressTintList(
            android.content.res.ColorStateList.valueOf(gold)
        );
        progressBar.setProgressBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(55,65,60)
            )
        );

        LinearLayout.LayoutParams progressParams =
            new LinearLayout.LayoutParams(-1, dp(14));
        progressParams.setMargins(8, 12, 8, 12);
        progressBar.setLayoutParams(progressParams);
        progressCard.addView(progressBar);

        TextView percentageText = title(
            percentage + "%",
            24
        );
        percentageText.setTextColor(gold);
        percentageText.setGravity(Gravity.CENTER);
        progressCard.addView(percentageText);

        content.addView(progressCard);


    }


    String normalizeBasira(String text) {
        return text
                .replaceAll("[\\u064B-\\u065F\\u0670\\u0640]", "")
                .replace("أ", "ا")
                .replace("إ", "ا")
                .replace("آ", "ا")
                .replace("ٱ", "ا")
                .replace("ى", "ي")
                .replace("ة", "ه")
                .trim();
    }

    String[][] basiraTopics() {
        try {
            StringBuilder json = new StringBuilder();

            java.io.BufferedReader reader =
                    new java.io.BufferedReader(
                            new java.io.InputStreamReader(
                                    getAssets().open("basira_topics.json"),
                                    java.nio.charset.StandardCharsets.UTF_8
                            )
                    );

            String line;
            while ((line = reader.readLine()) != null) {
                json.append(line);
            }
            reader.close();

            org.json.JSONArray list =
                    new org.json.JSONObject(json.toString())
                            .getJSONArray("topics");

            String[][] result = new String[list.length()][3];

            for (int i = 0; i < list.length(); i++) {
                org.json.JSONObject item = list.getJSONObject(i);
                org.json.JSONArray terms = item.getJSONArray("terms");

                StringBuilder keywords = new StringBuilder();

                for (int j = 0; j < terms.length(); j++) {
                    if (j > 0) keywords.append(",");
                    keywords.append(terms.getString(j));
                }

                result[i][0] = item.getString("title");
                result[i][1] = item.getString("category");
                result[i][2] = keywords.toString();
            }

            return result;

        } catch (Exception e) {
            android.util.Log.e("Basira", "تعذر تحميل فهرس الموضوعات", e);
            return new String[0][3];
        }
    }

    void showBasira() {
        currentPage = "basira";
        base("🧠 بصيرة");

        TextView hero = title("اكتشف القرآن بطريقة مختلفة", 24);
        hero.setTextColor(gold);
        content.addView(hero);

        TextView intro = title(
                "مساحة للاستكشاف والبحث والانتقال بين موضوعات القرآن وآياته.",
                16
        );
        content.addView(intro);

        Button atlas = btn2(
                "🗺️ أطلس الموضوعات",
                "استكشف موضوعات قرآنية متعددة"
        );
        atlas.setOnClickListener(v -> showBasiraAtlas());
        content.addView(atlas);

        Button search = btn2(
                "🔎 البحث والاستكشاف",
                "ابحث عن لفظ أو عبارة في الآيات"
        );
        search.setOnClickListener(v -> showBasiraSearch());
        content.addView(search);

        Button journey = btn2(
                "🌌 رحلة قرآنية",
                "انتقل بين موضوعات مختارة للقراءة"
        );
        journey.setOnClickListener(v -> showBasiraJourney());
        content.addView(journey);

        TextView source = title(
                "مصدر نص القرآن: Tanzil Project\nالنص محفوظ دون تعديل.",
                13
        );
        source.setTextColor(Color.LTGRAY);
        content.addView(source);

        source.setOnClickListener(v -> {
            try {
                startActivity(new android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://tanzil.net/")
                ));
            } catch (Exception ignored) {}
        });
    }

    void showBasiraAtlas() {
        currentPage = "basira";
        base("🗺️ أطلس القرآن");

        TextView heading = title("اختر موضوعًا للاستكشاف", 21);
        heading.setTextColor(gold);
        content.addView(heading);

        String[][] topics = basiraTopics();

        for (int i = 0; i < topics.length; i += 2) {
            Button first = btn2(
                    "✦ " + topics[i][0],
                    topics[i][1]
            );

            final String firstTitle = topics[i][0];
            String firstTerms = topics[i][2];
            first.setOnClickListener(
                    v -> showBasiraTopic(firstTitle, firstTerms)
            );

            if (i + 1 < topics.length) {
                final int next = i + 1;
                Button second = btn2(
                        "✦ " + topics[next][0],
                        topics[next][1]
                );

                String secondTerms = topics[next][2];
                second.setOnClickListener(
                        v -> showBasiraTopic(topics[next][0], secondTerms)
                );

                addRow(first, second);
            } else {
                content.addView(first);
            }
        }
    }

    void showBasiraTopic(String topic, String terms) {
        currentPage = "basira";
        base("🧠 بصيرة");

        TextView heading = title("✦ " + topic, 25);
        heading.setTextColor(gold);
        content.addView(heading);

        TextView explanation = title(
                "الآيات التي وردت فيها ألفاظ مرتبطة بهذا الموضوع.",
                15
        );
        content.addView(explanation);

        TextView mapHeading = title("🗺️ استكشف موضوعات أخرى", 19);
        mapHeading.setTextColor(gold);
        content.addView(mapHeading);

        TextView mapNote = title(
                "اقتراحات للتنقل بين موضوعات من التصنيف نفسه، وليست تفسيرًا أو إثباتًا لعلاقة بين الآيات.",
                13
        );
        content.addView(mapNote);

        String selectedCategory = "";
        String[][] allTopics = basiraTopics();

        for (String[] item : allTopics) {
            if (item.length >= 3 && item[0].equals(topic)) {
                selectedCategory = item[1];
                break;
            }
        }

        int shown = 0;
        for (String[] item : allTopics) {
            if (item.length < 3 || item[0].equals(topic)) {
                continue;
            }

            if (item[1].equals(selectedCategory) && shown < 6) {
                final String nextTopic = item[0];
                final String nextTerms = item[2];

                Button related = btn2(
                        "✦ " + nextTopic,
                        "من تصنيف " + selectedCategory
                );
                related.setOnClickListener(
                        v -> showBasiraTopic(nextTopic, nextTerms)
                );
                content.addView(related);
                shown++;
            }
        }

        if (shown == 0) {
            content.addView(title(
                    "لا توجد اقتراحات أخرى في هذا التصنيف حاليًا.",
                    14
            ));
        }

        TextView resultsHeading = title("📖 الآيات المرتبطة بألفاظ الموضوع", 19);
        resultsHeading.setTextColor(gold);
        content.addView(resultsHeading);

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        content.addView(results);

        TextView count = title("جارٍ البحث...", 15);
        content.addView(count);

        showBasiraResults(terms, results, count);
    }

    void showBasiraSearch() {
        currentPage = "basira";
        base("🔎 البحث والاستكشاف");

        TextView heading = title("ما الذي تريد اكتشافه؟", 22);
        heading.setTextColor(gold);
        content.addView(heading);

        EditText input = new EditText(this);
        input.setHint("اكتب كلمة أو عبارة قرآنية...");
        input.setSingleLine(false);
        input.setTextSize(17);
        input.setGravity(Gravity.RIGHT);
        input.setTextDirection(View.TEXT_DIRECTION_RTL);
        input.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
        input.setHintTextColor(Color.GRAY);
        input.setPadding(18, 15, 18, 15);
        input.setBackground(cardBackground(
                isDarkMode ? Color.rgb(30,42,37) : Color.WHITE,
                gold, 18
        ));
        content.addView(input);

        Button searchButton = btn2(
                "🔍 ابدأ الاستكشاف",
                "ابحث في نص الآيات"
        );
        content.addView(searchButton);

        TextView count = title(
                "اكتب كلمة أو عبارة ثم اضغط البحث.",
                15
        );
        content.addView(count);

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        content.addView(results);

        searchButton.setOnClickListener(v -> {
            String query = input.getText().toString().trim();
            if (query.isEmpty()) {
                count.setText("اكتب كلمة للبحث أولًا.");
                return;
            }

            showBasiraResults(query, results, count);
        });
    }

    void showBasiraJourney() {
        currentPage = "basira";
        base("🌌 رحلة قرآنية");

        TextView heading = title("رحلة اكتشاف الموضوعات", 23);
        heading.setTextColor(gold);
        content.addView(heading);

        TextView description = title(
                "اختر موضوعًا، اقرأ الآيات المرتبطة بألفاظه، ثم انتقل إلى موضوع آخر. هذا مسار قراءة مقترح وليس ترتيبًا تفسيريًا.",
                16
        );
        content.addView(description);

        String[][] topics = basiraTopics();

        for (int i = 0; i < topics.length; i++) {
            final int index = i;

            Button step = btn2(
                    "المحطة " + (i + 1) + " • " + topics[i][0],
                    topics[i][1]
            );

            step.setOnClickListener(v ->
                    showBasiraTopic(
                            topics[index][0],
                            topics[index][2]
                    )
            );

            content.addView(step);
        }
    }

    void showBasiraResults(
            String query,
            LinearLayout results,
            TextView count
    ) {
        results.removeAllViews();

        String normalizedQuery = normalizeBasira(query);
        java.util.ArrayList<String> terms = new java.util.ArrayList<>();

        for (String part : normalizedQuery.split("[،,]+")) {
            if (part.length() >= 3 && !terms.contains(part)) {
                terms.add(part);
            }
        }

        if (terms.isEmpty()) {
            count.setText("اكتب كلمة أو عبارة أوضح.");
            return;
        }

        int found = 0;

        try {
            java.io.BufferedReader reader =
                    new java.io.BufferedReader(
                            new java.io.InputStreamReader(
                                    getAssets().open("quran-simple.txt"),
                                    java.nio.charset.StandardCharsets.UTF_8
                            )
                    );

            String line;

            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|", 3);
                if (parts.length != 3) continue;

                int sn;
                int an;

                try {
                    sn = Integer.parseInt(parts[0]);
                    an = Integer.parseInt(parts[1]);
                } catch (NumberFormatException ignored) {
                    continue;
                }

                if (sn < 1 || sn > surahs.length) continue;

                String normalizedVerse = normalizeBasira(parts[2]);
                boolean matched = false;

                for (String term : terms) {
                    if (normalizedVerse.contains(term)) {
                        matched = true;
                        break;
                    }
                }

                if (!matched) continue;

                final int selectedSurah = sn;
                final int selectedAyah = an;

                TextView item = title(
                        "﴿ " + parts[2] + " ﴾\n\n" +
                        "سورة " + surahs[sn - 1] +
                        " • الآية " + an,
                        17
                );

                item.setGravity(Gravity.RIGHT);
                item.setPadding(18, 20, 18, 20);
                item.setTextColor(
                        isDarkMode ? Color.WHITE : dark
                );
                item.setBackground(cardBackground(
                        isDarkMode
                                ? Color.rgb(20,55,42)
                                : Color.WHITE,
                        gold, 16
                ));

                item.setOnClickListener(
                        v -> showSurah(surahs[selectedSurah - 1], 0, selectedAyah)
                );

                results.addView(item);
                found++;

                if (found >= 80) break;
            }

            reader.close();

        } catch (Exception e) {
            count.setText("تعذر تحميل نص القرآن.");
            return;
        }

        count.setText(
                found == 0
                        ? "لم نعثر على آيات تحتوي ألفاظ البحث."
                        : "عدد الآيات المعروضة: " + found
        );
    }

    void showAssistant() {
        currentPage = "assistant";
        base("🤖 رفيق نور الهدى");

        TextView intro = title(
            "مرحباً بك في رفيق نور الهدى\n\n" +
            "اكتب سؤالك عن القرآن الكريم والحديث " +
            "والعبادات والمعلومات الإسلامية.",
            18
        );
        intro.setTextColor(isDarkMode ? Color.WHITE : dark);
        intro.setPadding(18, 20, 18, 20);
        intro.setBackground(cardBackground(
            isDarkMode ? Color.rgb(13,82,58) : Color.WHITE,
            gold, 20
        ));
        content.addView(intro);

        TextView conversation = title(
            "ستظهر المحادثة هنا.",
            16
        );
        conversation.setTextColor(isDarkMode ? Color.WHITE : dark);
        conversation.setPadding(16, 18, 16, 18);
        conversation.setMinHeight(dp(130));
        conversation.setBackground(cardBackground(
            isDarkMode ? Color.rgb(30,42,37) : Color.WHITE,
            gold, 16
        ));
        content.addView(conversation);

        EditText question = new EditText(this);
        question.setHint("اكتب سؤالك هنا...");
        question.setTextSize(16);
        question.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        question.setMinHeight(dp(55));
        question.setPadding(14, 10, 14, 10);
        content.addView(question);

        Button send = btn2("إرسال السؤال", "إضافة سؤالك إلى المحادثة");
        send.setEnabled(true);

        send.setOnClickListener(v -> {
            String text = question.getText().toString().trim();

            if (text.isEmpty()) {
                Toast.makeText(this, "اكتب سؤالك أولاً", Toast.LENGTH_SHORT).show();
                return;
            }

            conversation.append("\n\nأنت:\n" + text);
            conversation.append(
                "\n\nسيتم إرسال السؤال عند ربط خدمة الذكاء الاصطناعي."
            );
            question.setText("");
        });

        content.addView(send);

        TextView notice = title(
            "تنبيه: المساعد أداة مساعدة، وليس بديلاً عن أهل العلم.",
            14
        );
        notice.setTextColor(isDarkMode ? Color.LTGRAY : dark);
        notice.setPadding(10, 18, 10, 10);
        content.addView(notice);
    }

    void showAbout() {
        TextView info = new TextView(this);
        info.setText(
            "نور الهدى\n\n" +
            "منشئ التطبيق والمطور:\n" +
            "علاء العمراني\n" +
            "ala alamrany\n\n" +
            "مساعد المطور:\n" +
            "صابر العمراني\n\n" +
            "📧 hamdalmrany833@gmail.com"
        );
        info.setTextSize(18);
        info.setGravity(Gravity.CENTER);
        info.setPadding(40,20,40,20);
        info.setAutoLinkMask(
            android.text.util.Linkify.EMAIL_ADDRESSES
        );
        info.setLinksClickable(true);
        info.setMovementMethod(
            android.text.method.LinkMovementMethod.getInstance()
        );

        new AlertDialog.Builder(this)
            .setTitle("🌙 نور الهدى")
            .setView(info)
            .setPositiveButton("حسنًا", null)
            .show();
    }

    void updateDhikrSectionProgress(String category) {
        String progressKey = null;

        if (category.contains("الصباح")) {
            progressKey = "wird_morning";
        } else if (category.contains("المساء")) {
            progressKey = "wird_evening";
        } else {
            return;
        }

        String[][] adhkar = getDhikrList(category);

        android.content.SharedPreferences prefs =
            getSharedPreferences("noor_dhikr_progress", MODE_PRIVATE);

        boolean allCompleted = true;

        for (String[] item : adhkar) {
            int target = Integer.parseInt(item[1]);
            String key = "count_" + category + "_" + item[0];
            int count = prefs.getInt(key, 0);

            if (count < target) {
                allCompleted = false;
                break;
            }
        }

        String today = new java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.US
        ).format(new java.util.Date());

        getSharedPreferences("noor_daily_progress", MODE_PRIVATE)
            .edit()
            .putBoolean(today + "_" + progressKey, allCompleted)
            .apply();
    }


    void markTodayProgress(String item) {
        String today = new java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.US
        ).format(new java.util.Date());

        getSharedPreferences("noor_daily_progress", MODE_PRIVATE)
            .edit()
            .putBoolean(today + "_" + item, true)
            .apply();
    }

    boolean isTodayProgressDone(String item) {
        String today = new java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.US
        ).format(new java.util.Date());

        return getSharedPreferences("noor_daily_progress", MODE_PRIVATE)
            .getBoolean(today + "_" + item, false);
    }


    void showWorship() {
        currentPage = "worship";
        base("🤲 العبادات");

        section("✦ عباداتك اليومية ✦");

        Button adhkar = btn2(
            "📿 الأذكار والأدعية",
            "أذكار الصباح والمساء وغيرها"
        );
        adhkar.setOnClickListener(v -> showAdhkar());

        Button dua = btn2(
            "🤲 الدعاء اليومي",
            "أدعية مختارة من القرآن والسنة"
        );
        dua.setOnClickListener(v -> showDailyDua());

        addRow(adhkar, dua);

        Button tasbeeh = btn2(
            "📿 المسبحة الإلكترونية",
            "سبّح واحفظ عدد تسبيحاتك"
        );
        tasbeeh.setOnClickListener(v -> showTasbeeh());

        Button prayer = btn2(
            "🕌 مواقيت الصلاة والأذان",
            "تابع أوقات الصلاة والتنبيه"
        );
        prayer.setOnClickListener(v -> showPrayer());

        addRow(tasbeeh, prayer);

        Button qibla = btn2(
            "🕋 اتجاه القبلة",
            "اعرف اتجاه القبلة"
        );
        qibla.setOnClickListener(v -> showQibla());

        content.addView(qibla);
    }

    void showIslamicTopics() {
        currentPage = "islamic";
        base("📚 إسلاميات");

        TextView intro = title(
            "تعلم أمور دينك بسهولة",
            21
        );
        intro.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
        intro.setGravity(Gravity.CENTER);
        intro.setTextDirection(View.TEXT_DIRECTION_RTL);
        intro.setPadding(10,10,10,20);
        content.addView(intro);

        addIslamicButton("🕌 أركان الإسلام",
            "أركان الإسلام خمسة...",
            "أركان الإسلام أساس العبادة والطاعة.");

        addIslamicButton("💎 أركان الإيمان",
            "الإيمان بالله وملائكته وكتبه ورسله واليوم الآخر والقدر.",
            "الإيمان أصل عظيم في حياة المسلم.");

        addIslamicButton("❤️ بر الوالدين",
            "الإحسان إلى الوالدين واحترامهما والكلام الطيب معهما ومساعدتهما.",
            "البر يكون بالرحمة والأدب والصبر.");

        addIslamicButton("⚠️ عقوق الوالدين",
            "الإساءة إلى الوالدين أو إيذاؤهما أو رفع الصوت عليهما من الأمور التي يجب على المسلم تجنبها.",
            "احرص دائمًا على الكلام الطيب وحسن التعامل.");

        addIslamicButton("🌙 فضل صيام رمضان",
            "رمضان شهر عظيم يكثر فيه المسلم من الصيام والصلاة والقرآن والذكر والصدقة.",
            "الصيام عبادة وتربية على التقوى والصبر.");

        addIslamicButton("📖 فضل القرآن",
            "القرآن الكريم كتاب الله، وقراءته وتدبره والعمل به من أبواب الخير.",
            "اجعل لك وردًا يوميًا من القرآن.");

        addIslamicButton("🤲 التوبة والاستغفار",
            "باب التوبة مفتوح، ومن أخطأ فليستغفر الله وليترك الذنب وليعزم على عدم العودة إليه.",
            "لا تيأس من رحمة الله وابدأ بخطوة صادقة نحو الخير.");

        addIslamicButton("🕌 الصلاة وأهميتها",
            "الصلاة عبادة عظيمة وهي من أهم أعمال المسلم اليومية.",
            "حافظ على صلاتك في أوقاتها واجعلها سببًا للطمأنينة.");

        addIslamicButton("🧼 الطهارة والوضوء",
            "الطهارة والوضوء من الأعمال المهمة التي يستعد بها المسلم للصلاة.",
            "تعلم الوضوء الصحيح وحافظ على النظافة والطهارة.");

        addIslamicButton("🌿 الأخلاق الإسلامية",
            "من الأخلاق الإسلامية الرحمة والصدق والتواضع والصبر وحسن التعامل مع الناس.",
            "اجعل أخلاقك الحسنة دليلًا على إيمانك.");

        addIslamicButton("🤝 الصدق والأمانة",
            "الصدق والأمانة من الأخلاق المهمة التي تجعل الإنسان موثوقًا ومحترمًا.",
            "كن صادقًا في كلامك وأمينًا في معاملاتك.");

        addIslamicButton("🏠 حقوق الجار",
            "من حسن التعامل مع الجار احترامه ومساعدته وعدم إيذائه والمحافظة على حقوقه.",
            "أحسن إلى جارك وتعاون معه في الخير.");
    }

    void addIslamicButton(
        String heading,
        String explanation,
        String tip
    ) {
        Button b = new Button(this);

        b.setText(heading);
        b.setTextSize(20);
        b.setTextColor(Color.WHITE);
        b.setGravity(Gravity.CENTER);
        b.setAllCaps(false);
        b.setTextDirection(View.TEXT_DIRECTION_RTL);
        b.setMinHeight(90);
        b.setPadding(18,18,18,18);

        b.setBackground(
            cardBackground(
                Color.rgb(15,27,31),
                gold,
                20
            )
        );

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        lp.setMargins(5,8,5,8);
        b.setLayoutParams(lp);

        b.setOnClickListener(v ->
            showIslamicTopic(
                heading,
                explanation,
                tip
            )
        );

        content.addView(b);
    }

    String getIslamicContent(String heading) {

        if (heading.contains("أركان الإسلام")) {
            return
                "📚 مقدمة\n\n" +
                "أركان الإسلام هي الأسس العظيمة التي يقوم عليها دين المسلم، وقد جعلها الإسلام عبادات وأعمالًا تربط العبد بربه وتربيه على الطاعة والانضباط والإحسان. وهي خمسة أركان: الشهادتان، وإقامة الصلاة، وإيتاء الزكاة، وصوم رمضان، وحج البيت لمن استطاع إليه سبيلًا.\n\n" +

                "1️⃣ الشهادتان\n\n" +
                "الشهادتان هما شهادة أن لا إله إلا الله وأن محمدًا رسول الله. ومعناهما توحيد الله تعالى وإفراده بالعبادة، والإيمان برسالة النبي محمد ﷺ واتباع ما جاء به.\n\n" +

                "2️⃣ الصلاة\n\n" +
                "الصلاة من أعظم عبادات الإسلام، وهي صلة يومية بين المسلم وربه. يحافظ المسلم عليها في أوقاتها ويؤديها بخشوع ويحاول أن يجعل أثرها ظاهرًا في أخلاقه وتصرفاته.\n\n" +

                "3️⃣ الزكاة\n\n" +
                "الزكاة عبادة مالية تطهر المال والنفس، وتساعد المحتاجين وتربي المسلم على البذل والشكر وعدم التعلق بالمال وحده.\n\n" +

                "4️⃣ صيام رمضان\n\n" +
                "الصيام عبادة عظيمة يتعلم فيها المسلم الصبر وضبط النفس وتقوى الله، ولا يقتصر الصيام على ترك الطعام والشراب، بل يشمل أيضًا حفظ اللسان والجوارح عن الخطأ.\n\n" +

                "5️⃣ الحج\n\n" +
                "الحج إلى بيت الله الحرام عبادة عظيمة تجتمع فيها أعمال كثيرة، وهو واجب على المسلم المستطيع مرة في العمر.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿وَأَقِيمُوا الصَّلَاةَ وَآتُوا الزَّكَاةَ وَارْكَعُوا مَعَ الرَّاكِعِينَ﴾\n" +
                "سورة البقرة: 43\n\n" +

                "💡 ماذا نتعلم؟\n\n" +
                "تعلم أركان الإسلام لا يكون بحفظ أسمائها فقط، بل بفهم معناها والعمل بها تدريجيًا. اجعل لكل عبادة مكانًا ثابتًا في يومك، وحافظ على الاستمرار ولو كان العمل قليلًا.";

        } else if (heading.contains("أركان الإيمان")) {
            return
                "📚 معنى الإيمان\n\n" +
                "الإيمان أساس عظيم في حياة المسلم، وهو اعتقاد القلب بالله وما أخبر به، وما يترتب على ذلك من أعمال صالحة وطاعة لله. ومن أصول الإيمان الإيمان بالله وملائكته وكتبه ورسله واليوم الآخر والقدر.\n\n" +

                "1️⃣ الإيمان بالله\n\n" +
                "يؤمن المسلم بأن الله واحد لا شريك له، وأنه الخالق والمالك والمدبر، ويعبده وحده ولا يجعل معه شريكًا.\n\n" +

                "2️⃣ الإيمان بالملائكة\n\n" +
                "الملائكة خلق من خلق الله، والإيمان بهم يكون بتصديق ما جاء في القرآن والسنة عنهم دون تجاوز ما ورد في النصوص.\n\n" +

                "3️⃣ الإيمان بالكتب والرسل\n\n" +
                "يؤمن المسلم بأن الله أرسل رسلًا إلى الناس وأنزل كتبًا لهداية البشر، ويؤمن بالرسل جميعًا ولا يفرق بينهم من حيث أصل الرسالة.\n\n" +

                "4️⃣ الإيمان باليوم الآخر\n\n" +
                "الإيمان بالآخرة يجعل المسلم يتذكر الحساب والجزاء، فيحرص على الخير ويتجنب الظلم والمعصية.\n\n" +

                "5️⃣ الإيمان بالقدر\n\n" +
                "يؤمن المسلم بأن الله يعلم كل شيء، ومع ذلك فهو مأمور بالعمل والأخذ بالأسباب وتحمل مسؤولية اختياراته.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ﴾\n" +
                "سورة البقرة: 285\n\n" +

                "💡 فائدة\n\n" +
                "الإيمان الحقيقي يظهر أثره في حياة المسلم: صدقًا وأمانة ورحمة وصبرًا وخوفًا من ظلم الناس ورغبة في الخير.";

        } else if (heading.contains("بر الوالدين")) {
            return
                "❤️ مكانة الوالدين\n\n" +
                "بر الوالدين من الأخلاق والعبادات العظيمة. ويكون البر بالكلام الطيب والاحترام والمساعدة والصبر والإحسان، مع المحافظة على الأدب حتى عند الاختلاف.\n\n" +

                "👨‍👩‍👦 صور من البر\n\n" +
                "من البر أن يستمع المسلم إلى والديه، ويساعدهما فيما يستطيع، ويدعو لهما، ويحافظ على مشاعرهما، ولا يرفع صوته عليهما، ويشكرهما على ما قدماه له.\n\n" +

                "🌿 البر في الحياة اليومية\n\n" +
                "يمكن أن يكون البر بأعمال بسيطة جدًا: سؤال الوالدين عن حالهما، مساعدتهما في المنزل، تقديم شيء يحتاجانه، أو مجرد كلمة طيبة تدخل السرور إلى قلبيهما.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿وَبِالْوَالِدَيْنِ إِحْسَانًا﴾\n" +
                "سورة الإسراء: 23\n\n" +

                "💡 تذكر\n\n" +
                "الإحسان إلى الوالدين لا يحتاج إلى مال كثير؛ كثير من البر يكون بالأدب والرحمة والكلمة الطيبة والوفاء.";

        } else if (heading.contains("عقوق الوالدين")) {
            return
                "⚠️ ما هو العقوق؟\n\n" +
                "عقوق الوالدين هو الإساءة إليهما أو إيذاؤهما أو معاملتهما بفظاظة أو رفع الصوت عليهما أو تجاهل حقوقهما. ويجب على المسلم أن يحذر من كل تصرف يسبب لهما الأذى بغير حق.\n\n" +

                "🗣️ الكلام مع الوالدين\n\n" +
                "من أهم صور الاحترام اختيار الكلمات المناسبة، وعدم السخرية أو الإهانة أو الصراخ. وإذا غضب الإنسان فعليه أن يهدأ قبل أن يتكلم.\n\n" +

                "🤲 إذا أخطأت\n\n" +
                "إذا أخطأ المسلم في حق والديه فالأفضل أن يبادر بالاعتذار والإصلاح، وأن يتعلم من الخطأ ولا يكرر الإساءة.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿فَلَا تَقُل لَّهُمَا أُفٍّ وَلَا تَنْهَرْهُمَا وَقُل لَّهُمَا قَوْلًا كَرِيمًا﴾\n" +
                "سورة الإسراء: 23\n\n" +

                "💡 نصيحة\n\n" +
                "قبل أن ترد على والديك، فكر في نبرة صوتك وكلماتك. الاحترام لا يعني أن توافق على كل شيء، لكنه يعني أن تتعامل بأدب ورحمة.";

        } else if (heading.contains("رمضان")) {
            return
                "🌙 شهر رمضان\n\n" +
                "رمضان شهر عظيم يجتمع فيه الصيام والصلاة والقرآن والذكر والدعاء والصدقة. وهو فرصة لتربية النفس على الصبر وتقوى الله ومراجعة العادات اليومية.\n\n" +

                "🍽️ معنى الصيام\n\n" +
                "الصيام ليس مجرد الامتناع عن الطعام والشراب، بل هو تدريب للنفس على ضبط الشهوات وحفظ اللسان والعين والجوارح عن الخطأ.\n\n" +

                "📖 رمضان والقرآن\n\n" +
                "من أجمل الأعمال في رمضان تخصيص وقت ثابت لقراءة القرآن وتدبره، ويمكن للمسلم أن يضع لنفسه وردًا يوميًا يناسب قدرته.\n\n" +

                "🤲 الدعاء والصدقة\n\n" +
                "رمضان فرصة للإكثار من الدعاء ومساعدة المحتاجين وإدخال السرور على الآخرين، حتى بالأعمال البسيطة.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿كُتِبَ عَلَيْكُمُ الصِّيَامُ كَمَا كُتِبَ عَلَى الَّذِينَ مِن قَبْلِكُمْ لَعَلَّكُمْ تَتَّقُونَ﴾\n" +
                "سورة البقرة: 183\n\n" +

                "💡 فائدة\n\n" +
                "الهدف من الصيام ليس الجوع فقط، بل تربية النفس على التقوى والصبر وحسن الخلق.";

        } else if (heading.contains("فضل القرآن")) {
            return
                "📖 القرآن الكريم\n\n" +
                "القرآن الكريم كتاب الله الذي أنزله هداية للناس. وقراءة القرآن عبادة عظيمة، لكن الانتفاع به يزداد عندما يقرأ المسلم بتدبر ويحاول فهم المعاني والعمل بما يتعلمه.\n\n" +

                "🌿 كيف نعيش مع القرآن؟\n\n" +
                "يمكنك تخصيص وقت يومي للقراءة، والاستماع إلى التلاوة، ومراجعة معنى الآيات، واختيار آية واحدة للتفكر في أثرها على حياتك.\n\n" +

                "🧠 التدبر\n\n" +
                "التدبر يعني أن يتوقف المسلم عند الآيات ويتأمل ما فيها من توجيه وهداية، دون أن يتكلم في تفسير القرآن بغير علم.\n\n" +

                "📚 القرآن والأخلاق\n\n" +
                "من ثمار القرآن أن يتحسن سلوك الإنسان، فيصبح أكثر صدقًا ورحمة وصبرًا وأمانة وحسنًا في التعامل.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿إِنَّ هَٰذَا الْقُرْآنَ يَهْدِي لِلَّتِي هِيَ أَقْوَمُ﴾\n" +
                "سورة الإسراء: 9\n\n" +

                "💡 نصيحة\n\n" +
                "لا تجعل هدفك عدد الصفحات فقط؛ اجعل لك هدفًا في الفهم والعمل أيضًا.";

        } else if (heading.contains("التوبة")) {
            return
                "🤲 باب التوبة\n\n" +
                "الإنسان قد يخطئ، ولكن من رحمة الله أن جعل باب التوبة مفتوحًا. والتوبة الصادقة تكون بالندم على الذنب وتركه والعزم على عدم العودة إليه، ورد الحقوق إلى أصحابها إذا تعلق الأمر بحقوق الناس.\n\n" +

                "🌿 لا تيأس\n\n" +
                "لا ينبغي للإنسان أن يعتقد أن أخطاءه تمنعه من العودة إلى الله. المطلوب هو أن يبدأ بالإصلاح ويبتعد عن أسباب الخطأ ويستعين بالله.\n\n" +

                "🕊️ الاستغفار\n\n" +
                "الاستغفار عبادة عظيمة، ويمكن للمسلم أن يكثر منه في يومه، مع الحرص على إصلاح العمل وليس مجرد ترديد الكلمات.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ﴾\n" +
                "سورة الزمر: 53\n\n" +

                "💡 خطوة عملية\n\n" +
                "إذا أخطأت، لا تؤجل الإصلاح: اعترف بخطئك، اتركه، أصلح ما تستطيع، وابدأ من جديد.";

        } else if (heading.contains("الصلاة")) {
            return
                "🕌 مكانة الصلاة\n\n" +
                "الصلاة من أعظم عبادات المسلم، وهي عبادة تتكرر في اليوم والليلة وتربي المسلم على النظام والخشوع ومراقبة الله.\n\n" +

                "⏰ المحافظة على الوقت\n\n" +
                "من المهم أن يتعلم المسلم أوقات الصلاة وأن يجعل لها مكانًا ثابتًا في يومه، وألا يجعل الأعمال الأخرى سببًا دائمًا لتأخيرها.\n\n" +

                "❤️ الخشوع\n\n" +
                "الخشوع يحتاج إلى تدريب. ومن أسبابه الاستعداد للصلاة، وفهم ما يقرأه المسلم، وتقليل المشتتات، وتذكر الوقوف بين يدي الله.\n\n" +

                "🌿 أثر الصلاة\n\n" +
                "الصلاة ليست حركة تؤدى ثم تنتهي، بل ينبغي أن يظهر أثرها في أخلاق المسلم وابتعاده عن الفحشاء والمنكر.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾\n" +
                "سورة النساء: 103\n\n" +

                "💡 فائدة\n\n" +
                "اجعل الصلاة نقطة تنظيم ليومك، وليس شيئًا تحاول وضعه في آخر الوقت.";

        } else if (heading.contains("الطهارة")) {
            return
                "🧼 معنى الطهارة\n\n" +
                "الطهارة والنظافة من الأمور المهمة في حياة المسلم، والوضوء عبادة واستعداد للصلاة. ويتعلم المسلم أحكام الطهارة من مصادر العلم الموثوقة ويطبقها كما شرع الله.\n\n" +

                "💧 الوضوء\n\n" +
                "الوضوء عبادة معروفة قبل الصلاة عند الحاجة إليه، وفيه غسل ومسح لأعضاء معينة. ومن المهم تعلم صفته الصحيحة وعدم الإسراف في الماء.\n\n" +

                "🚿 النظافة\n\n" +
                "النظافة الشخصية والمحافظة على المكان والملابس من السلوكيات الحسنة، وينبغي للمسلم أن يهتم بنظافته دون إسراف أو تكلف.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿إِنَّ اللَّهَ يُحِبُّ التَّوَّابِينَ وَيُحِبُّ الْمُتَطَهِّرِينَ﴾\n" +
                "سورة البقرة: 222\n\n" +

                "💡 فائدة\n\n" +
                "اجعل النظافة عادة يومية، وتعلم أحكام الوضوء من مصدر موثوق إذا كنت غير متأكد من التفاصيل.";

        } else if (heading.contains("الأخلاق")) {
            return
                "🌿 الأخلاق الإسلامية\n\n" +
                "الأخلاق الحسنة تظهر في تعامل الإنسان مع أسرته وأصدقائه وجيرانه وكل من حوله. ومن الأخلاق المهمة الرحمة والصدق والتواضع والصبر والعفو واحترام الآخرين.\n\n" +

                "❤️ الرحمة\n\n" +
                "الرحمة تعني أن يتعامل الإنسان بلطف، وأن يراعي مشاعر الآخرين، ويساعد من يحتاج إلى المساعدة دون تكبر.\n\n" +

                "🗣️ الكلام الطيب\n\n" +
                "الكلمة قد ترفع معنويات إنسان أو تؤذيه، ولذلك ينبغي التفكير قبل الكلام، والابتعاد عن السخرية والتنمر والإهانة.\n\n" +

                "🧘 الصبر\n\n" +
                "الصبر لا يعني الاستسلام، بل يعني ضبط النفس والتصرف بحكمة عند الغضب والمشكلات.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿وَإِنَّكَ لَعَلَىٰ خُلُقٍ عَظِيمٍ﴾\n" +
                "سورة القلم: 4\n\n" +

                "💡 تطبيق يومي\n\n" +
                "اختر خلقًا واحدًا كل أسبوع وحاول تدريبه في حياتك، مثل الصدق أو الصبر أو مساعدة الآخرين.";

        } else if (heading.contains("الصدق")) {
            return
                "🤝 الصدق والأمانة\n\n" +
                "الصدق أن يقول الإنسان الحق ولا يتعمد خداع الآخرين، والأمانة أن يحافظ على الحقوق والمسؤوليات التي اؤتمن عليها. وهذان الخلقان من أسباب الثقة بين الناس.\n\n" +

                "🗣️ الصدق في الكلام\n\n" +
                "يشمل الصدق الحديث عن النفس والآخرين وعدم نشر الأخبار غير الموثوقة. وإذا لم يعرف الإنسان شيئًا فقول: لا أعلم، أفضل من اختلاق جواب.\n\n" +

                "📱 الصدق في العالم الرقمي\n\n" +
                "الصدق لا يتغير بسبب الهاتف أو الإنترنت. فلا ينبغي نشر معلومة قبل التأكد منها، ولا انتحال شخصية الآخرين، ولا أخذ شيء ليس للإنسان.\n\n" +

                "🔐 الأمانة\n\n" +
                "الأمانة تشمل المال والأشياء والوعود والمهام والمعلومات التي يأتمنك عليها الآخرون.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ وَكُونُوا مَعَ الصَّادِقِينَ﴾\n" +
                "سورة التوبة: 119\n\n" +

                "💡 فائدة\n\n" +
                "إذا بنيت سمعتك على الصدق، أصبحت ثقة الناس بك نتيجة طبيعية مع مرور الوقت.";

        } else if (heading.contains("حقوق الجار")) {
            return
                "🏠 مكانة الجار\n\n" +
                "الجار له حق في حسن التعامل وعدم الإيذاء، ومن صور الإحسان إليه احترامه ومساعدته في حدود الاستطاعة ومراعاة راحته وعدم الاعتداء على حقوقه.\n\n" +

                "🤝 التعامل مع الجيران\n\n" +
                "يمكن أن يكون الإحسان بكلمة طيبة أو مساعدة بسيطة أو مشاركة مناسبة أو سؤال عن الجار عند الحاجة. كما ينبغي تجنب رفع الصوت وإزعاج الآخرين والتعدي على ممتلكاتهم.\n\n" +

                "🚫 عدم الأذى\n\n" +
                "من المهم ألا يؤذي الإنسان جاره بالكلام أو التصرفات أو نشر الخصوصيات أو التدخل في شؤونه دون حق.\n\n" +

                "🌿 التعاون\n\n" +
                "المجتمع الذي يحترم فيه الناس بعضهم بعضًا يصبح أكثر أمانًا وراحة، ويشعر فيه الصغير والكبير أن لهم مكانًا محفوظًا.\n\n" +

                "📖 آية مرتبطة\n\n" +
                "﴿وَالْجَارِ ذِي الْقُرْبَىٰ وَالْجَارِ الْجُنُبِ﴾\n" +
                "سورة النساء: 36\n\n" +

                "💡 فائدة\n\n" +
                "ابدأ بالتصرفات الصغيرة: لا تؤذِ جارك، احترم خصوصيته، وساعده عندما تستطيع.";

        }

        return
            "📚 معلومات إسلامية\n\n" +
            "هذا القسم يقدم معلومات تعليمية مبسطة تساعد المسلم على فهم الموضوع والعمل بما يتعلمه.\n\n" +
            "📖 القرآن الكريم مصدر الهداية، وتعلم الدين يحتاج إلى الرجوع إلى المصادر الموثوقة عند المسائل التفصيلية.\n\n" +
            "💡 اجعل التعلم خطوة مستمرة، وطبق ما تتعلمه في حياتك اليومية.";
    }


    void showIslamicTopic(
        String heading,
        String explanation,
        String tip
    ) {
        currentPage = "islamic_topic";
        base(heading);

        TextView text = title(
            getIslamicContent(heading),
            20
        );

        text.setTextColor(Color.WHITE);
        text.setGravity(Gravity.RIGHT);
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        text.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_END);
        text.setLineSpacing(14,1.35f);
        text.setPadding(20,24,20,24);

        text.setBackground(
            cardBackground(
                Color.rgb(15,27,31),
                gold,
                20
            )
        );

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        lp.setMargins(8,12,8,12);
        text.setLayoutParams(lp);

        content.addView(text);
    }



    void showLibrary() {
        currentPage = "library";
        base("📚 المكتبة");

        section("✦ مكتبة نور الهدى ✦");

        Button hadith = btn2(
            "📜 الأحاديث النبوية",
            "نور من السنة النبوية"
        );
        hadith.setOnClickListener(v -> showHadith());

        Button prophets = btn2(
            "📖 قصص الأنبياء",
            "عبر ودروس من حياتهم"
        );
        prophets.setOnClickListener(v -> showProphets());

        addRow(hadith, prophets);

        Button islamic = btn2(
            "🌙 إسلاميات",
            "تعلم أمور دينك بطريقة سهلة"
        );
        islamic.setOnClickListener(v -> showIslamicTopics());

        Button names = btn2(
            "✨ أسماء الله الحسنى",
            "تعرف على أسماء الله ومعانيها"
        );
        names.setOnClickListener(v -> showNames());

        addRow(islamic, names);

        Button books = btn2(
            "📚 الكتب الإسلامية",
            "تصفح الكتب واقرأ فصولها دون إنترنت"
        );
        books.setOnClickListener(v -> showBooks());
        content.addView(books);
    }

    JSONArray loadIslamicBooks() {
        try {
            java.io.InputStream input =
                getAssets().open("islamic_books.json");

            java.io.BufferedReader reader =
                new java.io.BufferedReader(
                    new java.io.InputStreamReader(
                        input,
                        java.nio.charset.StandardCharsets.UTF_8
                    )
                );

            StringBuilder json = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                json.append(line);
            }

            reader.close();
            input.close();

            return new JSONArray(json.toString());

        } catch (Exception e) {
            e.printStackTrace();
            return new JSONArray();
        }
    }


    JSONArray loadQuizQuestions() {
        try {
            InputStream input = getAssets().open("quiz_questions.json");
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, "UTF-8")
            );

            StringBuilder json = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                json.append(line);
            }

            reader.close();
            input.close();

            return new JSONArray(json.toString());
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(
                this,
                "تعذر تحميل أسئلة المسابقة",
                Toast.LENGTH_LONG
            ).show();
            return new JSONArray();
        }
    }


    void showQuizMenu() {
        currentPage = "quiz_menu";
        base("🏆 المسابقة الإسلامية");

        TextView intro = title(
            "اختبر معلوماتك الإسلامية",
            22
        );
        intro.setTextColor(gold);
        intro.setPadding(10, 16, 10, 12);
        content.addView(intro);

        TextView description = title(
            "اختر المجال والمستوى، ثم ابدأ التحدي!",
            16
        );
        description.setTextColor(isDarkMode ? Color.WHITE : dark);
        content.addView(description);

        section("📚 اختر التصنيف");

        String[][] categories = {
            {"all", "🌟 جميع التصنيفات"},
            {"quran", "📖 القرآن الكريم"},
            {"seerah", "🌙 السيرة النبوية"},
            {"prophets", "🕌 الأنبياء"},
            {"aqidah", "🤲 العقيدة"},
            {"fiqh", "⚖️ الفقه"},
            {"hadith", "📜 الحديث"},
            {"akhlaq", "💚 الأخلاق"}
        };

        for (String[] item : categories) {
            Button b = btn2(
                item[1],
                quizCategory.equals(item[0]) ? "✓ التصنيف المحدد" : "اضغط للاختيار"
            );
            b.setOnClickListener(v -> {
                quizCategory = item[0];
                showQuizMenu();
            });
            content.addView(b);
        }

        section("🎯 مستوى الصعوبة");

        String[][] levels = {
            {"all", "جميع المستويات"},
            {"easy", "🟢 سهل"},
            {"medium", "🟡 متوسط"},
            {"hard", "🔴 صعب"}
        };

        for (String[] level : levels) {
            Button b = btn2(
                level[1],
                quizDifficulty.equals(level[0]) ? "✓ المستوى المحدد" : "اضغط للاختيار"
            );
            b.setOnClickListener(v -> {
                quizDifficulty = level[0];
                showQuizMenu();
            });
            content.addView(b);
        }

        Button start = btn2(
            "🚀 ابدأ المسابقة",
            "استعد للإجابة عن الأسئلة"
        );
        start.setOnClickListener(v -> startQuiz());
        content.addView(start);

        Button stats = btn2(
            "📊 إحصائياتي",
            "شاهد نقاطك وجولاتك وإنجازاتك"
        );
        stats.setOnClickListener(v -> showQuizStats());
        content.addView(stats);
    }


    void showQuizStats() {
        currentPage = "quiz_stats";
        base("📊 إحصائيات المسابقة");

        android.content.SharedPreferences prefs =
            getSharedPreferences("noor_quiz", MODE_PRIVATE);

        int best = prefs.getInt("best_score", 0);
        int rounds = prefs.getInt("rounds", 0);
        int points = prefs.getInt("total_points", 0);

        TextView summary = title(
            "⭐ إجمالي النقاط: " + points
                + "\n🏆 أفضل نتيجة: " + best
                + "\n🎮 الجولات المكتملة: " + rounds,
            19
        );
        summary.setTextColor(gold);
        summary.setPadding(12, 24, 12, 24);
        summary.setBackground(cardBackground(
            isDarkMode ? Color.rgb(30,42,37) : Color.WHITE,
            gold, 18
        ));
        content.addView(summary);

        java.util.Set<String> badges = prefs.getStringSet(
            "badges",
            new java.util.HashSet<String>()
        );

        section("🏅 الشارات التي حصلت عليها");

        StringBuilder badgeText = new StringBuilder();

        if (badges.contains("first"))
            badgeText.append("🥉 أول جولة\n");
        if (badges.contains("learner"))
            badgeText.append("🥈 متعلم\n");
        if (badges.contains("perfect"))
            badgeText.append("🥇 علامة كاملة\n");
        if (badges.contains("persistent"))
            badgeText.append("🔥 مثابر\n");

        if (badgeText.length() == 0)
            badgeText.append("لم تحصل على شارات بعد. ابدأ أول جولة!");

        TextView badgeView = title(badgeText.toString(), 17);
        badgeView.setTextColor(isDarkMode ? Color.WHITE : dark);
        badgeView.setPadding(12, 18, 12, 18);
        content.addView(badgeView);

        Button back = btn2("↩️ العودة", "الرجوع إلى قائمة المسابقة");
        back.setOnClickListener(v -> showQuizMenu());
        content.addView(back);
    }


    void startQuiz() {
        if (quizQuestions == null || quizQuestions.length() == 0) {
            Toast.makeText(this, "لا توجد أسئلة متاحة حالياً", Toast.LENGTH_LONG).show();
            return;
        }

        quizRound.clear();
        quizWrong.clear();
        quizIndex = 0;
        quizScore = 0;
        quizCorrect = 0;
        quizAnswered = false;
        quizResultSaved = false;

        for (int i = 0; i < quizQuestions.length(); i++) {
            JSONObject q = quizQuestions.optJSONObject(i);
            if (q == null) continue;

            boolean categoryMatch =
                quizCategory.equals("all") ||
                quizCategory.equals(q.optString("category"));

            boolean difficultyMatch =
                quizDifficulty.equals("all") ||
                quizDifficulty.equals(q.optString("difficulty"));

            if (categoryMatch && difficultyMatch) {
                quizRound.add(q);
            }
        }

        if (quizRound.isEmpty()) {
            Toast.makeText(this, "لا توجد أسئلة لهذا الاختيار", Toast.LENGTH_LONG).show();
            return;
        }

        Collections.shuffle(quizRound);

        if (quizRound.size() > 10) {
            quizRound = new ArrayList<>(quizRound.subList(0, 10));
        }

        showQuizQuestion();
    }

    void showQuizQuestion() {
        if (quizIndex >= quizRound.size()) {
            showQuizResult();
            return;
        }

        quizAnswered = false;
        currentPage = "quiz_play";
        base("🏆 المسابقة الإسلامية");

        JSONObject q = quizRound.get(quizIndex);

        TextView progress = title(
            "السؤال " + (quizIndex + 1) + " من " + quizRound.size()
                + "     •     ⭐ " + quizScore + " نقطة",
            17
        );
        progress.setTextColor(gold);
        content.addView(progress);

        TextView question = title(q.optString("question"), 21);
        question.setTextColor(isDarkMode ? Color.WHITE : dark);
        question.setPadding(12, 24, 12, 24);
        question.setBackground(cardBackground(
            isDarkMode ? Color.rgb(30,42,37) : Color.WHITE,
            gold, 18
        ));
        content.addView(question);

        JSONArray options = q.optJSONArray("options");
        if (options == null || options.length() != 4) {
            Toast.makeText(this, "هناك خطأ في خيارات هذا السؤال", Toast.LENGTH_LONG).show();
            quizIndex++;
            showQuizQuestion();
            return;
        }

        TextView feedback = title("", 16);
        feedback.setTextColor(isDarkMode ? Color.WHITE : dark);

        Button[] choices = new Button[4];

        for (int i = 0; i < 4; i++) {
            final int selected = i;
            choices[i] = btn2(
                options.optString(i),
                "اختر هذه الإجابة"
            );

            choices[i].setOnClickListener(v -> {
                if (quizAnswered) return;
                quizAnswered = true;

                int correctAnswer = q.optInt("answer", -1);
                boolean correct = selected == correctAnswer;

                if (correct) {
                    quizCorrect++;
                    quizScore += 10;
                    feedback.setText("✅ إجابة صحيحة! حصلت على 10 نقاط.");
                } else {
                    quizWrong.add(q);
                    String correctText = correctAnswer >= 0 && correctAnswer < 4
                        ? options.optString(correctAnswer) : "غير محددة";
                    feedback.setText("❌ إجابة غير صحيحة. الإجابة الصحيحة: " + correctText);
                }

                for (Button choice : choices) {
                    choice.setEnabled(false);
                }

                feedback.append(
                    "\n\nالتوضيح: " + q.optString("explanation", "لا يوجد توضيح.")
                    + "\n\nالمصدر: " + q.optString("source", "غير محدد")
                );

                Button next = btn2(
                    quizIndex + 1 < quizRound.size()
                        ? "➡️ السؤال التالي" : "🏁 عرض النتيجة",
                    "تابع المسابقة"
                );
                next.setOnClickListener(x -> {
                    quizIndex++;
                    showQuizQuestion();
                });
                content.addView(next);
            });

            content.addView(choices[i]);
        }

        content.addView(feedback);
    }

    void showQuizResult() {
        currentPage = "quiz_result";
        base("🏆 نتيجة المسابقة");

        int total = quizRound.size();
        int percentage = total == 0 ? 0 : (quizCorrect * 100 / total);

        TextView result = title(
            "أحسنت! انتهت الجولة 🎉",
            23
        );
        result.setTextColor(gold);
        content.addView(result);

        TextView details = title(
            "إجابات صحيحة: " + quizCorrect + " من " + total
                + "\nالنقاط: " + quizScore
                + "\nالنسبة: " + percentage + "%",
            20
        );
        details.setTextColor(isDarkMode ? Color.WHITE : dark);
        details.setPadding(12, 24, 12, 24);
        content.addView(details);

        android.content.SharedPreferences prefs =
            getSharedPreferences("noor_quiz", MODE_PRIVATE);

        int best = Math.max(
            prefs.getInt("best_score", 0),
            quizScore
        );

        if (!quizResultSaved) {
            int rounds = prefs.getInt("rounds", 0) + 1;
            int totalPoints = prefs.getInt("total_points", 0) + quizScore;

            prefs.edit()
                .putInt("best_score", best)
                .putInt("rounds", rounds)
                .putInt("total_points", totalPoints)
                .apply();

            quizResultSaved = true;
        }

        int rounds = prefs.getInt("rounds", 0);

        java.util.Set<String> badges = new java.util.HashSet<>(
            prefs.getStringSet("badges", new java.util.HashSet<String>())
        );

        if (rounds >= 1) badges.add("first");
        if (percentage >= 70) badges.add("learner");
        if (percentage == 100) badges.add("perfect");
        if (rounds >= 5) badges.add("persistent");

        prefs.edit().putStringSet("badges", badges).apply();

        StringBuilder badgeText = new StringBuilder("🏆 إنجازاتك\n");

        if (badges.contains("first"))
            badgeText.append("🥉 أول جولة\n");
        if (badges.contains("learner"))
            badgeText.append("🥈 متعلم\n");
        if (badges.contains("perfect"))
            badgeText.append("🥇 علامة كاملة\n");
        if (badges.contains("persistent"))
            badgeText.append("🔥 مثابر\n");

        TextView badgeView = title(badgeText.toString(), 18);
        badgeView.setTextColor(gold);
        badgeView.setPadding(12, 18, 12, 18);
        badgeView.setBackground(cardBackground(
            isDarkMode ? Color.rgb(30,42,37) : Color.WHITE,
            gold, 18
        ));
        content.addView(badgeView);

        TextView record = title(
            "🏅 أفضل نتيجة: " + best
                + "\nعدد الجولات: " + rounds,
            16
        );
        record.setTextColor(gold);
        content.addView(record);

        Button review = btn2(
            "📋 مراجعة الإجابات الخاطئة",
            "عدد الأخطاء: " + quizWrong.size()
        );
        review.setOnClickListener(v -> showQuizWrongAnswers());
        content.addView(review);

        Button again = btn2("🔄 جولة جديدة", "ابدأ تحدياً جديداً");
        again.setOnClickListener(v -> showQuizMenu());
        content.addView(again);

        Button home = btn2("🏠 الرئيسية", "العودة إلى نور الهدى");
        home.setOnClickListener(v -> showHome());
        content.addView(home);
    }


    void showQuizWrongAnswers() {
        currentPage = "quiz_wrong";
        base("📋 مراجعة الإجابات الخاطئة");

        if (quizWrong.isEmpty()) {
            TextView perfect = title(
                "🎉 أحسنت! لم تخطئ في أي سؤال.",
                20
            );
            perfect.setTextColor(gold);
            content.addView(perfect);
        } else {
            TextView heading = title(
                "راجع الأسئلة التي تحتاج إلى تعلمها",
                17
            );
            heading.setTextColor(gold);
            content.addView(heading);

            for (JSONObject q : quizWrong) {
                TextView question = title(
                    "❓ " + q.optString("question"),
                    18
                );
                question.setTextColor(isDarkMode ? Color.WHITE : dark);
                question.setPadding(12, 16, 12, 10);
                content.addView(question);

                JSONArray options = q.optJSONArray("options");
                int answer = q.optInt("answer", -1);

                if (options != null && answer >= 0 && answer < options.length()) {
                    TextView correct = title(
                        "✅ الإجابة الصحيحة: " + options.optString(answer),
                        16
                    );
                    correct.setTextColor(gold);
                    content.addView(correct);
                }

                TextView explanation = title(
                    "التوضيح: " + q.optString("explanation")
                        + "\n\nالمصدر: " + q.optString("source"),
                    15
                );
                explanation.setTextColor(isDarkMode ? Color.LTGRAY : dark);
                explanation.setPadding(12, 8, 12, 18);
                content.addView(explanation);
                section("ــــــــــــــــــــــــــــ");
            }
        }

        Button back = btn2("↩️ العودة للنتيجة", "الرجوع إلى نتيجة الجولة");
        back.setOnClickListener(v -> showQuizResult());
        content.addView(back);
    }

    void showBooks() {
        currentPage = "books";
        base("📚 مكتبة الكتب");

        TextView intro = title(
            "✦ مكتبة المعرفة الإسلامية ✦",
            21
        );
        intro.setTextColor(gold);
        content.addView(intro);

        TextView description = title(
            "اختر كتاباً، ثم تصفح فصوله واقرأ براحتك",
            15
        );
        description.setTextColor(
            isDarkMode ? Color.LTGRAY : dark
        );
        content.addView(description);

        JSONArray books = loadIslamicBooks();

        if (books.length() == 0) {
            TextView error = title(
                "تعذر تحميل الكتب",
                18
            );
            error.setTextColor(Color.RED);
            content.addView(error);
            return;
        }

        int[] coverColors = {
            Color.rgb(13, 82, 58),
            Color.rgb(35, 65, 82),
            Color.rgb(91, 55, 37),
            Color.rgb(66, 57, 89),
            Color.rgb(35, 83, 76)
        };

        for (int i = 0; i < books.length(); i++) {
            try {
                JSONObject book = books.getJSONObject(i);

                String bookTitle = book.optString("title", "كتاب");
                String subtitle = book.optString("subtitle", "");
                String iconText = book.optString("icon", "📚");

                JSONArray chapters = book.optJSONArray("chapters");
                int chapterCount =
                    chapters == null ? 0 : chapters.length();

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                card.setPadding(dp(12), dp(12), dp(12), dp(12));

                card.setBackground(
                    cardBackground(
                        isDarkMode
                            ? Color.rgb(27, 42, 35)
                            : Color.WHITE,
                        gold,
                        20
                    )
                );

                LinearLayout cover = new LinearLayout(this);
                cover.setOrientation(LinearLayout.VERTICAL);
                cover.setGravity(Gravity.CENTER);
                cover.setPadding(dp(8), dp(10), dp(8), dp(10));

                GradientDrawable coverBackground =
                    new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{
                            coverColors[i % coverColors.length],
                            Color.rgb(12, 38, 30)
                        }
                    );

                coverBackground.setCornerRadius(dp(15));
                coverBackground.setStroke(dp(2), gold);
                cover.setBackground(coverBackground);

                TextView icon = new TextView(this);
                icon.setText(iconText);
                icon.setTextSize(31);
                icon.setGravity(Gravity.CENTER);
                cover.addView(icon);

                TextView coverName = new TextView(this);
                coverName.setText(bookTitle);
                coverName.setTextColor(Color.WHITE);
                coverName.setTextSize(13);
                coverName.setGravity(Gravity.CENTER);
                coverName.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
                );
                cover.addView(coverName);

                cover.setLayoutParams(
                    new LinearLayout.LayoutParams(
                        dp(112),
                        dp(145)
                    )
                );

                LinearLayout details = new LinearLayout(this);
                details.setOrientation(LinearLayout.VERTICAL);
                details.setGravity(Gravity.CENTER_VERTICAL);

                TextView name = new TextView(this);
                name.setText(bookTitle);
                name.setTextColor(gold);
                name.setTextSize(18);
                name.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
                );

                TextView sub = new TextView(this);
                sub.setText(subtitle);
                sub.setTextColor(
                    isDarkMode ? Color.LTGRAY : dark
                );
                sub.setTextSize(14);
                sub.setPadding(0, dp(8), 0, dp(8));

                TextView count = new TextView(this);
                count.setText(
                    "📖 " + chapterCount + " فصول"
                );
                count.setTextColor(
                    isDarkMode ? Color.WHITE : dark
                );
                count.setTextSize(13);

                details.addView(name);
                details.addView(sub);
                details.addView(count);

                LinearLayout.LayoutParams detailsParams =
                    new LinearLayout.LayoutParams(0, -2, 1);

                detailsParams.setMargins(
                    dp(12), 0, 0, 0
                );

                card.addView(cover);
                card.addView(details, detailsParams);

                LinearLayout.LayoutParams cardParams =
                    new LinearLayout.LayoutParams(-1, -2);

                cardParams.setMargins(
                    dp(5), dp(8), dp(5), dp(8)
                );

                card.setOnClickListener(
                    v -> showBookChapters(book)
                );

                content.addView(card, cardParams);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    void showBookChapters(JSONObject book) {
        currentPage = "book_chapters";

        String bookTitle = book.optString("title", "الكتاب");
        base(bookTitle);

        Button back = btn2(
            "↩ العودة للمكتبة",
            "الرجوع إلى جميع الكتب"
        );
        back.setOnClickListener(v -> showBooks());
        content.addView(back);

        section("✦ فهرس الكتاب ✦");

        JSONArray chapters = book.optJSONArray("chapters");

        if (chapters == null || chapters.length() == 0) {
            TextView empty = title("لا توجد فصول لهذا الكتاب", 17);
            content.addView(empty);
            return;
        }

        for (int i = 0; i < chapters.length(); i++) {
            try {
                JSONObject chapter = chapters.getJSONObject(i);

                String chapterTitle =
                    chapter.optString("title", "فصل");

                String chapterContent =
                    chapter.optString("content", "");

                TextView item = new TextView(this);

                item.setText(
                    "📖  الفصل " + (i + 1) +
                    "\n\n" + chapterTitle +
                    "\n\nاضغط لبدء القراءة"
                );

                item.setTextColor(
                    isDarkMode ? Color.WHITE : dark
                );
                item.setTextSize(17);
                item.setGravity(Gravity.RIGHT);
                item.setPadding(
                    dp(20), dp(18), dp(20), dp(18)
                );

                item.setBackground(
                    cardBackground(
                        isDarkMode
                            ? Color.rgb(27, 42, 35)
                            : Color.WHITE,
                        gold,
                        18
                    )
                );

                LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(-1, -2);

                lp.setMargins(
                    dp(5), dp(7), dp(5), dp(7)
                );

                item.setOnClickListener(
                    v -> showBookReader(
                        book,
                        chapterTitle,
                        chapterContent
                    )
                );

                content.addView(item, lp);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    void showBookReader(
        JSONObject book,
        String chapterTitle,
        String chapterContent
    ) {
        currentPage = "book_reader";
        base(chapterTitle);

        Button back = btn2(
            "↩ فهرس الكتاب",
            "العودة إلى قائمة الفصول"
        );

        back.setOnClickListener(
            v -> showBookChapters(book)
        );

        content.addView(back);

        TextView bookName = title(
            book.optString("title", "الكتاب"),
            17
        );
        bookName.setTextColor(gold);
        content.addView(bookName);

        TextView reading = new TextView(this);
        reading.setText(chapterContent);
        reading.setTextColor(
            isDarkMode ? Color.WHITE : Color.rgb(35, 45, 40)
        );
        reading.setTextSize(20);
        reading.setGravity(Gravity.RIGHT);
        reading.setTextDirection(View.TEXT_DIRECTION_RTL);
        reading.setLineSpacing(dp(9), 1.1f);
        reading.setTextIsSelectable(true);
        reading.setPadding(
            dp(20), dp(25), dp(20), dp(25)
        );

        reading.setBackground(
            cardBackground(
                isDarkMode
                    ? Color.rgb(27, 42, 35)
                    : Color.WHITE,
                gold,
                20
            )
        );

        LinearLayout.LayoutParams readingParams =
            new LinearLayout.LayoutParams(-1, -2);

        readingParams.setMargins(
            dp(5), dp(10), dp(5), dp(15)
        );

        content.addView(reading, readingParams);
    }


    void showMore() {
        currentPage = "more";
        base("☰ المزيد");

        section("✦ المزيد من الخدمات ✦");

        Button search = btn2(
            "🔎 البحث العام",
            "ابحث في محتوى نور الهدى"
        );
        search.setOnClickListener(v -> showGlobalSearch());

        Button hijri = btn2(
            "📅 التقويم الهجري",
            "اعرف التاريخ الهجري"
        );
        hijri.setOnClickListener(v -> showHijriCalendar());

        addRow(search, hijri);

        Button settings = btn2(
            "⚙️ الإعدادات",
            "تحكم في تجربتك"
        );
        settings.setOnClickListener(v -> showSettings());

        Button about = btn2(
            "ℹ️ حول التطبيق",
            "تعرف على نور الهدى"
        );
        about.setOnClickListener(v -> showAbout());

        addRow(settings, about);
    }

    void showSettings() {
        currentPage = "settings";
        base("⚙️ الإعدادات");

        TextView info = title("إعدادات تطبيق نور", 20);
        info.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
        content.addView(info);

        android.widget.Switch darkMode = new android.widget.Switch(this);
        darkMode.setText("🌙 الوضع الداكن");
        darkMode.setTextColor(isDarkMode ? Color.WHITE : Color.rgb(35,45,40));
        darkMode.setTextSize(18);
        darkMode.setPadding(20, 25, 20, 25);
        darkMode.setChecked(isDarkMode);
        darkMode.setOnCheckedChangeListener((buttonView, enabled) -> {
            getSharedPreferences("noor_settings", MODE_PRIVATE)
                .edit().putBoolean("dark_mode", enabled).apply();
            isDarkMode = enabled;
            showSettings();
        });
        content.addView(darkMode);

        android.widget.Switch adhanSwitch =
            new android.widget.Switch(this);

        adhanSwitch.setText("🔔 أذان الصلاة والتنبيهات");
        adhanSwitch.setTextColor(Color.WHITE);
        adhanSwitch.setTextSize(18);
        adhanSwitch.setGravity(Gravity.RIGHT);
        adhanSwitch.setPadding(20, 25, 20, 25);
        adhanSwitch.setBackground(
            cardBackground(Color.rgb(15,27,31), gold, 18)
        );

        android.content.SharedPreferences prefs =
            getSharedPreferences("noor_settings", MODE_PRIVATE);

        adhanSwitch.setChecked(
            prefs.getBoolean("adhan_enabled", true)
        );

        adhanSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
            prefs.edit()
                .putBoolean("adhan_enabled", isChecked)
                .apply()
        );

        content.addView(adhanSwitch);

        // إعدادات الأذكار العائمة
        section("🌿 الأذكار العائمة");

        TextView dhikrInfo = new TextView(this);
        dhikrInfo.setText(
            "بطاقة ذكر تظهر فوق التطبيقات، وتُقرأ بصوت عربي ثم تختفي تلقائياً بعد 10 ثوانٍ."
        );
        dhikrInfo.setTextColor(Color.WHITE);
        dhikrInfo.setTextSize(15);
        dhikrInfo.setGravity(Gravity.RIGHT);
        dhikrInfo.setPadding(16, 12, 16, 12);
        content.addView(dhikrInfo);

        android.widget.Switch dhikrSwitch =
            new android.widget.Switch(this);
        dhikrSwitch.setText("📿 تشغيل الأذكار العائمة");
        dhikrSwitch.setTextColor(Color.WHITE);
        dhikrSwitch.setTextSize(18);
        dhikrSwitch.setPadding(20, 20, 20, 20);

        dhikrSwitch.setChecked(
            prefs.getBoolean("dhikr_floating_enabled", false)
        );

        dhikrSwitch.setOnCheckedChangeListener((buttonView, enabled) -> {
            if (enabled &&
                !android.provider.Settings.canDrawOverlays(this)) {

                buttonView.setChecked(false);

                new android.app.AlertDialog.Builder(this)
                    .setTitle("إذن الظهور فوق التطبيقات")
                    .setMessage(
                        "يحتاج نور الهدى إلى إذن الظهور فوق التطبيقات لعرض بطاقة الذكر."
                    )
                    .setPositiveButton("فتح الإعدادات", (dialog, which) -> {
                        android.content.Intent permissionIntent =
                            new android.content.Intent(
                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                android.net.Uri.parse("package:" + getPackageName())
                            );
                        startActivity(permissionIntent);
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
                return;
            }

            prefs.edit()
                .putBoolean("dhikr_floating_enabled", enabled)
                .apply();

            android.content.Intent serviceIntent =
                new android.content.Intent(
                    this,
                    DhikrFloatingService.class
                );

            if (enabled) {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(serviceIntent);
                } else {
                    startService(serviceIntent);
                }
            } else {
                stopService(serviceIntent);
            }
        });

        content.addView(dhikrSwitch);

        android.widget.Button overlayPermissionButton =
            new android.widget.Button(this);
        overlayPermissionButton.setText("🔐 إذن الظهور فوق التطبيقات");
        overlayPermissionButton.setTextColor(Color.WHITE);
        overlayPermissionButton.setBackground(
            cardBackground(Color.rgb(15,27,31), gold, 18)
        );
        overlayPermissionButton.setOnClickListener(v -> {
            if (android.provider.Settings.canDrawOverlays(this)) {
                android.widget.Toast.makeText(
                    this,
                    "إذن الظهور فوق التطبيقات ممنوح بالفعل.",
                    android.widget.Toast.LENGTH_SHORT
                ).show();
                return;
            }

            android.content.Intent permissionIntent =
                new android.content.Intent(
                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:" + getPackageName())
                );
            startActivity(permissionIntent);
        });
        content.addView(overlayPermissionButton);

        android.widget.Button intervalButton =
            new android.widget.Button(this);
        intervalButton.setText("⏱ فترة التذكير: " +
            prefs.getInt("dhikr_interval_minutes", 15) + " دقيقة");
        intervalButton.setTextColor(Color.WHITE);
        intervalButton.setBackground(
            cardBackground(Color.rgb(15,27,31), gold, 18)
        );

        intervalButton.setOnClickListener(v -> {
            String[] intervals = {
                "5 دقائق", "10 دقائق", "15 دقيقة",
                "20 دقيقة", "30 دقيقة", "60 دقيقة"
            };
            int[] values = {5, 10, 15, 20, 30, 60};

            new android.app.AlertDialog.Builder(this)
                .setTitle("اختر فترة التذكير")
                .setItems(intervals, (dialog, which) -> {
                    prefs.edit()
                        .putInt("dhikr_interval_minutes", values[which])
                        .apply();

                    if (prefs.getBoolean("dhikr_floating_enabled", false)) {
                        android.content.Intent updateIntent =
                            new android.content.Intent(
                                this,
                                DhikrFloatingService.class
                            );
                        updateIntent.setAction(
                            DhikrFloatingService.ACTION_UPDATE_INTERVAL
                        );

                        if (android.os.Build.VERSION.SDK_INT >= 26) {
                            startForegroundService(updateIntent);
                        } else {
                            startService(updateIntent);
                        }
                    }

                    showSettings();
                })
                .setNegativeButton("إلغاء", null)
                .show();
        });
        content.addView(intervalButton);


        TextView about = new TextView(this);
        about.setText("ℹ️ حول نور\n\nمطور التطبيق: علاء العمراني\nala alamrany");
        about.setTextColor(Color.WHITE);
        about.setTextSize(17);
        about.setGravity(Gravity.RIGHT);
        about.setPadding(20, 25, 20, 25);
        about.setBackground(cardBackground(Color.rgb(15,27,31), gold, 18));
        content.addView(about);
    }

    void addRow(Button left, Button right) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(4,5,4,5);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(4,5,4,5);

        left.setLayoutParams(new LinearLayout.LayoutParams(lp));
        right.setLayoutParams(new LinearLayout.LayoutParams(lp));

        row.addView(left);
        row.addView(right);
        content.addView(row);
    }

    void section(String text) {
        TextView t = title(text,19);
        t.setTextColor(gold);
        t.setGravity(Gravity.RIGHT);
        t.setPadding(12,22,12,7);

        android.graphics.drawable.GradientDrawable underline =
            new android.graphics.drawable.GradientDrawable();
        underline.setColor(gold);
        underline.setCornerRadius(dp(2));

        View line = new View(this);
        line.setBackground(underline);
        LinearLayout.LayoutParams lineParams =
            new LinearLayout.LayoutParams(dp(38), dp(2));
        lineParams.gravity = Gravity.RIGHT;
        lineParams.setMargins(dp(12), 0, dp(12), dp(5));

        content.addView(t);
        content.addView(line, lineParams);
    }


    @Override
    public void onBackPressed() {

        if ("quiz_wrong".equals(currentPage)) {
            showQuizResult();
            return;
        }

        if ("quiz_play".equals(currentPage) ||
            "quiz_result".equals(currentPage) ||
            "quiz_favorites".equals(currentPage) ||
            "quiz_stats".equals(currentPage)) {
            showQuizMenu();
            return;
        }

        if ("quiz_menu".equals(currentPage)) {
            showHome();
            return;
        }

        if ("daily_wird".equals(currentPage)) {
            showHome();
            return;
        }

        // الصفحات الفرعية
        if ("islamic_topic".equals(currentPage)) {
            showIslamicTopics();
            return;
        }

        if ("prophet_story".equals(currentPage)) {
            showProphets();
            return;
        }

        if ("dhikr_category".equals(currentPage)) {
            showAdhkar();
            return;
        }

        if ("khatma".equals(currentPage)) {
            showQuran();
            return;
        }

        if ("surah".equals(currentPage) ||
            "favorites".equals(currentPage)) {
            showQuran();
            return;
        }

        // الرجوع إلى التبويب المناسب
        if ("adhkar".equals(currentPage) ||
            "daily_dua".equals(currentPage) ||
            "tasbeeh".equals(currentPage) ||
            "qibla".equals(currentPage) ||
            "prayer".equals(currentPage)) {
            showWorship();
            return;
        }

        if ("hadith".equals(currentPage) ||
            "prophets".equals(currentPage) ||
            "islamic".equals(currentPage) ||
            "names".equals(currentPage)) {
            showLibrary();
            return;
        }

        if ("settings".equals(currentPage) ||
            "hijri".equals(currentPage) ||
            "search".equals(currentPage)) {
            showMore();
            return;
        }

        if ("quran".equals(currentPage)) {
            showHome();
            return;
        }

        // من أي تبويب رئيسي إلى الرئيسية
        if (!"home".equals(currentPage)) {
            showHome();
            return;
        }

        // في الرئيسية: ضغطتان للخروج
        long now = System.currentTimeMillis();

        if (now - lastBackPressTime < 2000) {
            finish();
            return;
        }

        lastBackPressTime = now;

        android.widget.Toast.makeText(
            this,
            "اضغط مرة أخرى للخروج",
            android.widget.Toast.LENGTH_SHORT
        ).show();
    }


    void showGlobalSearch() {
        currentPage = "search";
        base("البحث العام");

        TextView heading = title("🔎 البحث في نور الهدى", 22);
        heading.setTextColor(Color.rgb(235,205,120));
        content.addView(heading);

        EditText search = new EditText(this);
        search.setHint("ابحث عن سورة أو ذكر أو اسم من أسماء الله...");
        search.setTextSize(16);
        search.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
        search.setHintTextColor(isDarkMode ? Color.LTGRAY : Color.GRAY);
        search.setSingleLine(true);
        search.setGravity(Gravity.RIGHT);
        search.setTextDirection(View.TEXT_DIRECTION_RTL);
        search.setPadding(20,15,20,15);
        search.setBackground(cardBackground(
            isDarkMode ? Color.rgb(30,42,37) : Color.WHITE, gold, 18
        ));
        content.addView(search);

        TextView info = title("اكتب كلمة للبحث", 15);
        info.setTextColor(Color.LTGRAY);
        content.addView(info);

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        content.addView(results);

        search.addTextChangedListener(
            new android.text.TextWatcher() {

                public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

                public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                    String query = s.toString().trim();

                    results.removeAllViews();

                    if (query.length() == 0) {
                        info.setText("اكتب كلمة للبحث");
                        return;
                    }

                    int found = 0;

                    // البحث في السور
                    for (int i = 0; i < surahs.length; i++) {
                        if (surahs[i].contains(query) ||
                            String.valueOf(i + 1).equals(query)) {

                            final String name = surahs[i];

                            Button b = btn(
                                "📖 سورة " + name +
                                "  (" + (i + 1) + ")"
                            );

                            b.setOnClickListener(
                                v -> showSurah(name)
                            );

                            results.addView(b);
                            found++;
                        }
                    }

                    // البحث في الأذكار
                    for (String dhikr : adhkar) {
                        if (dhikr.contains(query)) {
                            TextView item = title(
                                "📿 " + dhikr,
                                17
                            );

                            item.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
                            item.setPadding(18,18,18,18);

                            results.addView(item);
                            found++;
                        }
                    }

                    // البحث في أسماء الله الحسنى
                    for (String name : names) {
                        if (name.contains(query)) {
                            TextView item = title(
                                "✨ " + name,
                                18
                            );

                            item.setTextColor(
                                Color.rgb(235,205,120)
                            );

                            item.setPadding(18,18,18,18);

                            results.addView(item);
                            found++;
                        }
                    }

                    info.setText(
                        found == 0
                            ? "لم يتم العثور على نتائج"
                            : "عدد النتائج: " + found
                    );
                }

                public void afterTextChanged(
                    android.text.Editable s) {}
            }
        );
    }

    void showKhatma() {
        currentPage = "khatma";
        base("📊 تقدم الختمة");

        final int totalVerses = 6236;

        android.content.SharedPreferences prefs =
                getSharedPreferences("noor_khatma", MODE_PRIVATE);

        java.util.Set<String> savedVerses =
                new java.util.HashSet<>(
                        prefs.getStringSet(
                                "read_verses",
                                java.util.Collections.emptySet()
                        )
                );

        int readCount = Math.min(savedVerses.size(), totalVerses);
        int remaining = totalVerses - readCount;
        int percentage = Math.round(
                readCount * 100f / totalVerses
        );

        TextView intro = title(
                "🌙 رحلتك في ختم القرآن الكريم",
                21
        );
        intro.setTextColor(gold);
        content.addView(intro);

        TextView readInfo = title(
                "📖 الآيات المقروءة والمسجلة: " + readCount
                        + " من " + totalVerses,
                18
        );
        content.addView(readInfo);

        android.widget.ProgressBar progress =
                new android.widget.ProgressBar(
                        this,
                        null,
                        android.R.attr.progressBarStyleHorizontal
                );

        progress.setMax(totalVerses);
        progress.setProgress(readCount);

        LinearLayout.LayoutParams progressParams =
                new LinearLayout.LayoutParams(-1, 28);
        progressParams.setMargins(16, 20, 16, 20);
        content.addView(progress, progressParams);

        TextView percentInfo = title(
                "نسبة إكمال الختمة: " + percentage + "%",
                22
        );
        percentInfo.setTextColor(gold);
        content.addView(percentInfo);

        TextView remainingInfo = title(
                "📚 الآيات المتبقية: " + remaining,
                19
        );
        content.addView(remainingInfo);

        if (remaining == 0) {
            TextView completed = title(
                    "🎉 مبارك! اكتملت الختمة",
                    21
            );
            completed.setTextColor(gold);
            content.addView(completed);
        } else {
            TextView encouragement = title(
                    "واصل القراءة وسجّل كل صفحة بعد الانتهاء منها.",
                    16
            );
            content.addView(encouragement);
        }
    }

    void showQuran() {
        currentPage = "quran";
        base("القرآن الكريم");

        TextView info = title("✦  سُوَرُ القُرآنِ الكَرِيم  ✦",20);
        info.setTextColor(Color.rgb(235,205,120));
        content.addView(info);

        Button khatmaButton = btn("📊 تقدم الختمة");
        khatmaButton.setOnClickListener(v -> showKhatma());
        content.addView(khatmaButton);

        Button globalSearch = btn("🔎 البحث العام");
        globalSearch.setOnClickListener(v -> showGlobalSearch());
        content.addView(globalSearch);

        Button favorites = btn("⭐ المفضلة");
        favorites.setOnClickListener(v -> showFavorites());
        content.addView(favorites);

        android.content.SharedPreferences readingPrefs =
                getSharedPreferences("noor_reading", MODE_PRIVATE);

        String savedSurah =
                readingPrefs.getString("last_surah", "");

        if (java.util.Arrays.asList(surahs).contains(savedSurah)) {
            Button resume = btn("▶ مواصلة القراءة");
            resume.setOnClickListener(v ->
                    showSurah(
                            savedSurah,
                            readingPrefs.getInt("last_page", 0)
                    )
            );
            content.addView(resume);
        }

        EditText search = new EditText(this);
        search.setHint("🔎 ابحث عن سورة...");
        search.setTextSize(17);
        search.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
        search.setHintTextColor(isDarkMode ? Color.LTGRAY : Color.GRAY);
        search.setSingleLine(true);
        search.setGravity(Gravity.RIGHT);
        search.setTextDirection(View.TEXT_DIRECTION_RTL);
        search.setPadding(20,15,20,15);
        search.setBackground(
            cardBackground(
                isDarkMode ? Color.rgb(30,42,37) : Color.WHITE,
                gold, 18
            )
        );
        content.addView(search);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);

        for (int i=0; i<surahs.length; i++) {
            final String name = surahs[i];
            final int number = i + 1;

            Button b = btn(number + " - سورة " + name);
            b.setOnClickListener(v -> showSurah(name));
            list.addView(b);
        }

        search.addTextChangedListener(
            new android.text.TextWatcher() {
                public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

                public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                    String query = s.toString().trim();

                    for (int i=0; i<list.getChildCount(); i++) {
                        View child = list.getChildAt(i);

                        if (child instanceof Button) {
                            String name = surahs[i];

                            boolean visible =
                                query.length() == 0 ||
                                name.contains(query) ||
                                false;

                            child.setVisibility(
                                visible ? View.VISIBLE : View.GONE
                            );
                        }
                    }
                }

                public void afterTextChanged(
                    android.text.Editable s) {}
            }
        );
    }

    void showFavorites() {
        currentPage = "favorites";
        base("المفضلة");

        Button back = btn("↩ العودة إلى القرآن");
        back.setOnClickListener(v -> showQuran());
        content.addView(back);

        TextView heading = title("⭐ السور المفضلة", 21);
        heading.setTextColor(Color.rgb(235,205,120));
        content.addView(heading);

        android.content.SharedPreferences pref =
            getSharedPreferences("noor_favorites", MODE_PRIVATE);

        boolean found = false;

        for (int i = 0; i < surahs.length; i++) {
            final String name = surahs[i];

            if (pref.getBoolean("surah_" + name, false)) {
                found = true;

                Button b = btn((i + 1) + " - سورة " + name);
                b.setOnClickListener(v -> showSurah(name));
                content.addView(b);
            }
        }

        if (!found) {
            TextView empty = title(
                "لا توجد سور محفوظة في المفضلة بعد ⭐",
                17
            );
            empty.setTextColor(Color.LTGRAY);
            content.addView(empty);
        }
    }

    void showSurah(String name) {
        showSurah(name, 0);
    }

    void showSurah(String name, int startPage) {
        showSurah(name, startPage, -1);
    }

    void showSurah(String name, int startPage, int targetAyah) {
        stopQuranAudio();
        quranAudioButton = null;
        quranAyahButton = null;
        quranDownloadButton = null;
        quranOfflineButton = null;
        selectedGlobalAyahNumber = -1;
        selectedAyahNumber = -1;

        currentPage = "surah";
        base("");

        content.removeAllViews();
        content.setPadding(0, 0, 0, 0);
        content.setBackgroundColor(android.graphics.Color.rgb(250, 248, 238));

        int surahNumber = -1;

        for (int i = 0; i < surahs.length; i++) {
            if (surahs[i].equals(name)) {
                surahNumber = i + 1;
                break;
            }
        }

        final int selectedSurahNumber = surahNumber;

        final java.util.ArrayList<String> verses =
                new java.util.ArrayList<>();

        final java.util.ArrayList<Integer> verseNumbers =
                new java.util.ArrayList<>();

        final java.util.ArrayList<Integer> globalAyahNumbers =
                new java.util.ArrayList<>();

        try {
            java.io.InputStream is =
                    getAssets().open("quran-simple.txt");

            java.io.BufferedReader br =
                    new java.io.BufferedReader(
                            new java.io.InputStreamReader(
                                    is,
                                    java.nio.charset.StandardCharsets.UTF_8
                            )
                    );

            String line;

            int globalAyahNumber = 0;

            while ((line = br.readLine()) != null) {

                String[] parts = line.split("\\|", 3);

                if (parts.length != 3) {
                    continue;
                }

                int lineSurah;
                int lineAyah;

                try {
                    lineSurah = Integer.parseInt(parts[0]);
                    lineAyah = Integer.parseInt(parts[1]);
                } catch (NumberFormatException ignored) {
                    continue;
                }

                globalAyahNumber++;

                if (lineSurah == selectedSurahNumber) {

                    int verseNumber = lineAyah;
                    String verseText = parts[2].trim();

                    // منع تكرار البسملة في بداية السور
                    // مع الحفاظ على آية البسملة في سورة الفاتحة
                    if (verseNumber == 1 &&
                            selectedSurahNumber != 9) {

                        String[] basmalaPrefixes = {
                            "بِسْمِ اللَّهِ الرَّحْمَـٰنِ الرَّحِيمِ",
                            "بِّسْمِ اللَّهِ الرَّحْمَـٰنِ الرَّحِيمِ"
                        };

                        for (String prefix : basmalaPrefixes) {
                            if (verseText.startsWith(prefix)) {
                                verseText = verseText
                                        .substring(prefix.length())
                                        .trim();
                                break;
                            }
                        }
                    }

                    verseNumbers.add(verseNumber);
                    verses.add(verseText);
                    globalAyahNumbers.add(globalAyahNumber);
                }
            }

            br.close();

        } catch (Exception e) {

            android.widget.Toast.makeText(
                    this,
                    "تعذر قراءة القرآن: " + e.getMessage(),
                    android.widget.Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (verses.isEmpty()) {

            android.widget.Toast.makeText(
                    this,
                    "لم يتم العثور على آيات السورة",
                    android.widget.Toast.LENGTH_LONG
            ).show();

            return;
        }

        /*
         * تقسيم القرآن إلى صفحات عرض داخل الهاتف.
         * هذا تقسيم بصري تلقائي، وليس ترقيم صفحات المصحف الورقي.
         */

        final java.util.ArrayList<String> pages =
                new java.util.ArrayList<>();

        final java.util.ArrayList<java.util.ArrayList<String>> pageVerseKeys =
                new java.util.ArrayList<>();

        final java.util.ArrayList<java.util.ArrayList<int[]>> pageAyahRanges =
                new java.util.ArrayList<>();

        java.util.ArrayList<String> currentPageVerseKeys =
                new java.util.ArrayList<>();

        java.util.ArrayList<int[]> currentPageAyahRanges =
                new java.util.ArrayList<>();

        final int charsPerPage = 1750;

        StringBuilder currentText = new StringBuilder();

        int currentChars = 0;

        for (int i = 0; i < verses.size(); i++) {

            String verse =
                    verses.get(i)
                            + " ﴿"
                            + verseNumbers.get(i)
                            + "﴾ ";

            if (currentChars > 0 &&
                    currentChars + verse.length() > charsPerPage) {

                pages.add(currentText.toString().trim());
                pageVerseKeys.add(
                        new java.util.ArrayList<>(currentPageVerseKeys)
                );

                pageAyahRanges.add(
                        new java.util.ArrayList<>(currentPageAyahRanges)
                );

                currentPageVerseKeys.clear();
                currentPageAyahRanges.clear();

                currentText.setLength(0);
                currentChars = 0;
            }

            currentPageVerseKeys.add(
                    selectedSurahNumber + ":" + verseNumbers.get(i)
            );

            int verseStart = currentText.length();

            currentPageAyahRanges.add(
                    new int[] {
                            verseStart,
                            verseStart + verse.length(),
                            globalAyahNumbers.get(i),
                            verseNumbers.get(i)
                    }
            );

            currentText.append(verse);
            currentChars += verse.length();
        }

        if (currentText.length() > 0) {
            pages.add(currentText.toString().trim());
            pageVerseKeys.add(
                    new java.util.ArrayList<>(currentPageVerseKeys)
            );

            pageAyahRanges.add(
                    new java.util.ArrayList<>(currentPageAyahRanges)
            );
        }

        final float density =
                getResources().getDisplayMetrics().density;

        final int d8  = (int)(8  * density);
        final int d12 = (int)(12 * density);
        final int d18 = (int)(18 * density);
        final int d22 = (int)(22 * density);

        /*
         * الصفحة الرئيسية
         */

        final android.widget.LinearLayout mushaf =
                new android.widget.LinearLayout(this);

        mushaf.setOrientation(
                android.widget.LinearLayout.VERTICAL
        );

        mushaf.setGravity(
                android.view.Gravity.CENTER_HORIZONTAL
        );

        mushaf.setBackgroundColor(
                android.graphics.Color.rgb(250, 248, 238)
        );

        /*
         * رأس السورة المزخرف
         */

        final android.widget.TextView surahHeader =
                new android.widget.TextView(this);

        surahHeader.setText(
                "۞   ﴿ " + name + " ﴾   ۞"
        );

        surahHeader.setTextSize(24);

        surahHeader.setTextColor(
                android.graphics.Color.rgb(35, 35, 25)
        );

        surahHeader.setGravity(
                android.view.Gravity.CENTER
        );

        surahHeader.setTypeface(
                android.graphics.Typeface.create(
                        "serif",
                        android.graphics.Typeface.BOLD
                )
        );

        surahHeader.setPadding(
                d12,
                d8,
                d12,
                d8
        );

        android.graphics.drawable.GradientDrawable header =
                new android.graphics.drawable.GradientDrawable();

        header.setColor(
                android.graphics.Color.rgb(248, 244, 222)
        );

        header.setStroke(
                (int)(2 * density),
                android.graphics.Color.rgb(91, 97, 48)
        );

        header.setCornerRadius(
                16 * density
        );

        surahHeader.setBackground(header);

        mushaf.addView(
                surahHeader,
                new android.widget.LinearLayout.LayoutParams(
                        -1,
                        (int)(68 * density)
                )
        );

        /*
         * تشغيل سورة كاملة بصوت مشاري العفاسي
         */

        final Button audioButton = btn("▶ استماع للسورة");
        quranAudioButton = audioButton;

        audioButton.setOnClickListener(v -> {

            if (quranPlayer != null && isSurahPlaying) {
                stopQuranAudio();
                return;
            }

            String audioUrl =
                    "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/"
                            + selectedSurahNumber
                            + ".mp3";

            audioButton.setText("⏳ جاري تجهيز التلاوة...");
            playQuranAudio(audioUrl, true);
        });

        mushaf.addView(
                audioButton,
                new android.widget.LinearLayout.LayoutParams(
                        -1,
                        -2
                )
        );

        final Button downloadButton = btn("⬇ تنزيل السورة");
        quranDownloadButton = downloadButton;

        java.io.File savedAudio =
                getSurahAudioFile(selectedSurahNumber);

        if (savedAudio != null
                && savedAudio.isFile()
                && savedAudio.length() > 0) {
            downloadButton.setText("✓ السورة محمّلة");
        }

        downloadButton.setOnClickListener(
                v -> downloadSurahAudio(selectedSurahNumber)
        );
        mushaf.addView(
                downloadButton,
                new android.widget.LinearLayout.LayoutParams(-1, -2)
        );

        final Button offlineButton = btn("▶ استماع دون إنترنت");
        quranOfflineButton = offlineButton;
        offlineButton.setOnClickListener(
                v -> playOfflineSurahAudio(selectedSurahNumber)
        );
        mushaf.addView(
                offlineButton,
                new android.widget.LinearLayout.LayoutParams(-1, -2)
        );

        /*
         * البسملة مستقلة عن أول آية
         */

        final android.widget.TextView basmala =
                new android.widget.TextView(this);

        if (selectedSurahNumber != 9) {

            basmala.setText(
                    "۞  بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ  ۞"
            );

        } else {

            basmala.setText("");
        }

        basmala.setTextSize(25);

        basmala.setTextColor(
                android.graphics.Color.rgb(25, 25, 25)
        );

        basmala.setGravity(
                android.view.Gravity.CENTER
        );

        basmala.setTypeface(
                android.graphics.Typeface.create(
                        "serif",
                        android.graphics.Typeface.NORMAL
                )
        );

        basmala.setPadding(
                d8,
                d12,
                d8,
                d12
        );

        mushaf.addView(
                basmala,
                new android.widget.LinearLayout.LayoutParams(
                        -1,
                        selectedSurahNumber == 9
                                ? d8
                                : (int)(72 * density)
                )
        );

        /*
         * نص القرآن
         */

        final android.widget.TextView page =
                new android.widget.TextView(this);

        page.setTextSize(22);

        page.setTextColor(
                android.graphics.Color.rgb(30, 30, 28)
        );

        page.setGravity(
                android.view.Gravity.RIGHT |
                android.view.Gravity.TOP
        );

        page.setTextDirection(
                android.view.View.TEXT_DIRECTION_RTL
        );

        page.setTextAlignment(
                android.view.View.TEXT_ALIGNMENT_VIEW_START
        );

        page.setTypeface(
                android.graphics.Typeface.create(
                        "serif",
                        android.graphics.Typeface.NORMAL
                )
        );

        page.setIncludeFontPadding(true);

        page.setLineSpacing(
                5 * density,
                1.12f
        );

        page.setPadding(
                d22,
                d8,
                d22,
                d8
        );

        /*
         * جعل النص مبررًا مثل صفحات المصحف
         * Android 8.1 يدعم ذلك.
         */

        if (android.os.Build.VERSION.SDK_INT >= 26) {
            page.setJustificationMode(
                    android.graphics.text.LineBreaker
                            .JUSTIFICATION_MODE_INTER_WORD
            );
        }

        android.widget.LinearLayout.LayoutParams
                pageParams =
                new android.widget.LinearLayout.LayoutParams(
                        -1,
                        0,
                        1f
                );

        mushaf.addView(page, pageParams);

        /*
         * رقم الصفحة
         */

        final android.widget.TextView pageNumber =
                new android.widget.TextView(this);

        pageNumber.setTextSize(12);

        pageNumber.setTextColor(
                android.graphics.Color.rgb(90, 90, 75)
        );

        pageNumber.setGravity(
                android.view.Gravity.CENTER
        );

        mushaf.addView(
                pageNumber,
                new android.widget.LinearLayout.LayoutParams(
                        -1,
                        (int)(28 * density)
                )
        );

        final Button ayahAudioButton = btn("▶ استماع للآية المحددة");
        quranAyahButton = ayahAudioButton;
        ayahAudioButton.setVisibility(android.view.View.GONE);

        ayahAudioButton.setOnClickListener(v -> {
            if (selectedGlobalAyahNumber < 1) {
                return;
            }

            if (quranPlayer != null && !isSurahPlaying) {
                stopQuranAudio();
                return;
            }

            String ayahAudioUrl =
                    "https://cdn.islamic.network/quran/audio/64/ar.alafasy/"
                            + selectedGlobalAyahNumber
                            + ".mp3";

            ayahAudioButton.setText("⏳ جاري تجهيز الآية...");
            playQuranAudio(ayahAudioUrl, false);
        });

        mushaf.addView(
                ayahAudioButton,
                new android.widget.LinearLayout.LayoutParams(
                        -1,
                        -2
                )
        );

        content.addView(
                mushaf,
                new android.widget.LinearLayout.LayoutParams(
                        -1,
                        -1
                )
        );

        /*
         * التنقل بين الصفحات بالسحب
         */

        final int[] currentPageIndex = {
                Math.max(0, Math.min(startPage, pages.size() - 1))
        };

        if (targetAyah > 0) {
            boolean targetPageFound = false;
            for (int pageIndex = 0; pageIndex < pageAyahRanges.size(); pageIndex++) {
                for (int[] range : pageAyahRanges.get(pageIndex)) {
                    if (range[3] == targetAyah) {
                        currentPageIndex[0] = pageIndex;
                        targetPageFound = true;
                        break;
                    }
                }
                if (targetPageFound) break;
            }
        }

        final android.content.SharedPreferences bookmark =
                getSharedPreferences("noor_bookmark", MODE_PRIVATE);

        android.widget.LinearLayout bookmarkBar =
                new android.widget.LinearLayout(this);

        bookmarkBar.setOrientation(
                android.widget.LinearLayout.HORIZONTAL
        );

        bookmarkBar.setPadding(d8, d8, d8, d8);

        Button saveBookmark = btn("🔖 حفظ المرجعية");

        Button openBookmark = btn("📖 العودة للمرجعية");

        saveBookmark.setOnClickListener(v -> {
            bookmark.edit()
                    .putString("surah", name)
                    .putInt("page", currentPageIndex[0])
                    .putBoolean("saved", true)
                    .apply();

            android.widget.Toast.makeText(
                    this,
                    "تم حفظ مرجعيتك في سورة " + name,
                    android.widget.Toast.LENGTH_SHORT
            ).show();
        });

        openBookmark.setOnClickListener(v -> {
            if (!bookmark.getBoolean("saved", false)) {
                android.widget.Toast.makeText(
                        this,
                        "لا توجد مرجعية محفوظة بعد",
                        android.widget.Toast.LENGTH_SHORT
                ).show();
                return;
            }

            String savedSurah = bookmark.getString("surah", "");

            if (savedSurah == null ||
                    !java.util.Arrays.asList(surahs).contains(savedSurah)) {
                return;
            }

            showSurah(
                    savedSurah,
                    bookmark.getInt("page", 0)
            );
        });

        bookmarkBar.addView(
                saveBookmark,
                new android.widget.LinearLayout.LayoutParams(
                        0, -2, 1f
                )
        );

        bookmarkBar.addView(
                openBookmark,
                new android.widget.LinearLayout.LayoutParams(
                        0, -2, 1f
                )
        );

        mushaf.addView(bookmarkBar);

        final android.content.SharedPreferences khatmaPrefs =
                getSharedPreferences("noor_khatma", MODE_PRIVATE);

        Button markPageRead = btn("✓ تمت قراءة الصفحة");

        mushaf.addView(
                markPageRead,
                new android.widget.LinearLayout.LayoutParams(
                        -1, -2
                )
        );

        markPageRead.setOnClickListener(v -> {
            java.util.Set<String> savedVerses =
                    new java.util.HashSet<>(
                            khatmaPrefs.getStringSet(
                                    "read_verses",
                                    java.util.Collections.emptySet()
                            )
                    );

            int oldCount = savedVerses.size();

            savedVerses.addAll(
                    pageVerseKeys.get(currentPageIndex[0])
            );

            if (savedVerses.size() == oldCount) {
                android.widget.Toast.makeText(
                        this,
                        "هذه الصفحة مسجلة مسبقًا ✓",
                        android.widget.Toast.LENGTH_SHORT
                ).show();
                return;
            }

            khatmaPrefs.edit()
                    .putStringSet("read_verses", savedVerses)
                    .apply();

            markPageRead.setText("✓ تم تسجيل قراءة هذه الصفحة");

            android.widget.Toast.makeText(
                    this,
                    "تم تسجيل قراءة الصفحة وحفظ تقدمك",
                    android.widget.Toast.LENGTH_SHORT
            ).show();
        });


        final android.content.SharedPreferences reading =
                getSharedPreferences("noor_reading", MODE_PRIVATE);

        final float[] downX = {0};

        final float[] downY = {0};

        final Runnable showPage = new Runnable() {

            @Override
            public void run() {

                int index = currentPageIndex[0];

                java.util.Set<String> savedVerses =
                        khatmaPrefs.getStringSet(
                                "read_verses",
                                java.util.Collections.emptySet()
                        );

                markPageRead.setText(
                        savedVerses.containsAll(pageVerseKeys.get(index))
                                ? "✓ تم تسجيل قراءة هذه الصفحة"
                                : "✓ تمت قراءة الصفحة"
                );



                reading.edit()
                        .putString("last_surah", name)
                        .putInt("last_page", index)
                        .apply();

                page.setText(
                        pages.get(index)
                );

                if (selectedSurahNumber != 9 && index == 0) {
                    basmala.setVisibility(
                            android.view.View.VISIBLE
                    );
                } else {
                    basmala.setVisibility(
                            android.view.View.GONE
                    );
                }

                pageNumber.setText(
                        "سورة "
                                + name
                                + "   •   "
                                + (index + 1)
                                + " / "
                                + pages.size()
                );
            }
        };

        page.setOnTouchListener(
                (v, event) -> {

                    switch (event.getActionMasked()) {

                        case android.view.MotionEvent.ACTION_DOWN:

                            downX[0] = event.getX();
                            downY[0] = event.getY();

                            return true;

                        case android.view.MotionEvent.ACTION_UP:

                            float dx =
                                    event.getX() - downX[0];

                            float dy =
                                    event.getY() - downY[0];

                            if (Math.abs(dx) > 80 &&
                                    Math.abs(dx) > Math.abs(dy)) {

                                int previousPageIndex = currentPageIndex[0];

                                /*
                                 * سحب لليسار = الصفحة التالية
                                 */

                                if (dx < 0 &&
                                        currentPageIndex[0]
                                                < pages.size() - 1) {

                                    currentPageIndex[0]++;

                                /*
                                 * سحب لليمين = الصفحة السابقة
                                 */

                                } else if (dx > 0 &&
                                        currentPageIndex[0] > 0) {

                                    currentPageIndex[0]--;
                                }

                                if (currentPageIndex[0] != previousPageIndex) {
                                    stopQuranAudio();

                                    selectedGlobalAyahNumber = -1;
                                    selectedAyahNumber = -1;

                                    ayahAudioButton.setVisibility(
                                            android.view.View.GONE
                                    );

                                    ayahAudioButton.setText(
                                            "▶ استماع للآية المحددة"
                                    );

                                    showPage.run();
                                }

                            } else if (Math.abs(dx) < 20 &&
                                    Math.abs(dy) < 20) {

                                int offset = page.getOffsetForPosition(
                                        event.getX(),
                                        event.getY()
                                );

                                stopQuranAudio();

                                selectedGlobalAyahNumber = -1;
                                selectedAyahNumber = -1;

                                ayahAudioButton.setVisibility(
                                        android.view.View.GONE
                                );

                                for (int[] range :
                                        pageAyahRanges.get(currentPageIndex[0])) {

                                    if (offset >= range[0] &&
                                            offset < range[1]) {

                                        selectedGlobalAyahNumber = range[2];
                                        selectedAyahNumber = range[3];

                                        ayahAudioButton.setText(
                                                "▶ استماع للآية "
                                                        + selectedAyahNumber
                                        );

                                        ayahAudioButton.setVisibility(
                                                android.view.View.VISIBLE
                                        );

                                        break;
                                    }
                                }
                            }

                            return true;
                    }

                    return true;
                }
        );

        showPage.run();
    }

    String[][] getDailyDuas() {
        return new String[][] {

            {"اللهم إنك عفو تحب العفو فاعف عني.", "دعاء جامع للعفو والمغفرة"},
            {"ربنا آتنا في الدنيا حسنة وفي الآخرة حسنة وقنا عذاب النار.", "سورة البقرة: 201"},
            {"رب اشرح لي صدري ويسر لي أمري.", "سورة طه: 25-26"},
            {"رب زدني علمًا.", "سورة طه: 114"},
            {"رب اغفر لي ولوالدي وللمؤمنين يوم يقوم الحساب.", "سورة إبراهيم: 41"},
            {"حسبي الله لا إله إلا هو عليه توكلت وهو رب العرش العظيم.", "سورة التوبة: 129"},
            {"لا إله إلا أنت سبحانك إني كنت من الظالمين.", "دعاء يونس عليه السلام"},
            {"ربنا لا تزغ قلوبنا بعد إذ هديتنا وهب لنا من لدنك رحمة إنك أنت الوهاب.", "سورة آل عمران: 8"},
            {"ربنا ظلمنا أنفسنا وإن لم تغفر لنا وترحمنا لنكونن من الخاسرين.", "سورة الأعراف: 23"},
            {"اللهم أعني على ذكرك وشكرك وحسن عبادتك.", "دعاء مأثور"},
            {"اللهم إني أسألك الهدى والتقى والعفاف والغنى.", "دعاء مأثور"},
            {"رب إني لما أنزلت إلي من خير فقير.", "سورة القصص: 24"},
            {"رب هب لي من لدنك ذرية طيبة إنك سميع الدعاء.", "سورة آل عمران: 38"},
            {"اللهم اغفر لي وارحمني واهدني وعافني وارزقني.", "دعاء مأثور"},
            {"اللهم إني أسألك علمًا نافعًا ورزقًا طيبًا وعملًا متقبلًا.", "دعاء مأثور"},
            {"ربنا تقبل منا إنك أنت السميع العليم.", "سورة البقرة: 127"},
            {"رب اجعلني مقيم الصلاة ومن ذريتي ربنا وتقبل دعاء.", "سورة إبراهيم: 40"},
            {"اللهم إني أسألك العفو والعافية في الدنيا والآخرة.", "دعاء مأثور"},
            {"اللهم أصلح لي شأني كله ولا تكلني إلى نفسي طرفة عين.", "دعاء مأثور"},
            {"يا مقلب القلوب ثبت قلبي على دينك.", "دعاء مأثور"},
            {"اللهم إني أعوذ بك من الهم والحزن والعجز والكسل.", "دعاء مأثور"},
            {"ربنا هب لنا من أزواجنا وذرياتنا قرة أعين واجعلنا للمتقين إمامًا.", "سورة الفرقان: 74"},
            {"رب اغفر وارحم وأنت خير الراحمين.", "سورة المؤمنون: 118"},
            {"اللهم بارك لنا فيما رزقتنا وقنا عذاب النار.", "دعاء مأثور"},
            {"اللهم اهدني وسددني.", "دعاء مأثور"},
            {"اللهم ارزقني قلبًا مطمئنًا ولسانًا ذاكرًا وعملًا صالحًا.", "دعاء مأثور"}
                };
    }

    void showDailyDua() {
        currentPage = "daily_dua";
        base("🤲 الدعاء اليومي");

        TextView intro = title("🌙 دعاء اليوم", 24);
        intro.setGravity(Gravity.CENTER);
        content.addView(intro);

        String[][] duas = getDailyDuas();

        Calendar cal = Calendar.getInstance();
        int index = (cal.get(Calendar.DAY_OF_YEAR) - 1) % duas.length;

        TextView day = title(
                "📅 دعاء اليوم — " + cal.get(Calendar.DAY_OF_YEAR),
                18
        );
        day.setGravity(Gravity.CENTER);
        content.addView(day);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(28, 28, 28, 28);

        TextView dua = title("🤲 " + duas[index][0], 23);
        dua.setGravity(Gravity.CENTER);
        dua.setTextIsSelectable(true);
        card.addView(dua);

        TextView source = title("📖 " + duas[index][1], 16);
        source.setGravity(Gravity.CENTER);
        card.addView(source);

        content.addView(card);

        Button another = btn2("🔄 دعاء آخر", "عرض دعاء مختلف");
        another.setOnClickListener(v -> {
            int next = (index + 1) % duas.length;
            showDailyDuaByIndex(duas, next);
        });
        content.addView(another);

        Button copy = btn2("📋 نسخ الدعاء", "انسخ دعاء اليوم");
        copy.setOnClickListener(v -> {
            android.content.ClipboardManager clipboard =
                    (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(
                    android.content.ClipData.newPlainText("الدعاء اليومي", duas[index][0])
            );
            Toast.makeText(this, "تم نسخ الدعاء ✅", Toast.LENGTH_SHORT).show();
        });
        content.addView(copy);
    }

    void showDailyDuaByIndex(String[][] duas, int index) {
        currentPage = "daily_dua";
        base("🤲 الدعاء اليومي");

        TextView intro = title("🌙 دعاء مختار", 24);
        intro.setGravity(Gravity.CENTER);
        content.addView(intro);

        TextView dua = title("🤲 " + duas[index][0], 23);
        dua.setGravity(Gravity.CENTER);
        dua.setTextIsSelectable(true);
        content.addView(dua);

        TextView source = title("📖 " + duas[index][1], 16);
        source.setGravity(Gravity.CENTER);
        content.addView(source);

        Button another = btn2("🔄 دعاء آخر", "عرض دعاء مختلف");
        another.setOnClickListener(v ->
                showDailyDuaByIndex(duas, (index + 1) % duas.length)
        );
        content.addView(another);
    }

    void showAdhkar() {
        currentPage = "adhkar";
        base("🤲 الأذكار والأدعية");

        TextView intro = title(
            "اختر قسم الأذكار الذي تريد قراءته",
            20
        );
        intro.setTextColor(gold);
        intro.setGravity(Gravity.CENTER);
        intro.setTextDirection(View.TEXT_DIRECTION_RTL);
        content.addView(intro);

        addDhikrSection(
            "🌅 أذكار الصباح",
            "أذكار تبدأ بها يومك بذكر الله وطلب الحفظ والطمأنينة."
        );

        addDhikrSection(
            "🌙 أذكار المساء",
            "أذكار المساء والتحصين وذكر الله في نهاية اليوم."
        );

        addDhikrSection(
            "🕌 أذكار بعد الصلاة",
            "أذكار وأدعية تقال بعد أداء الصلاة."
        );

        addDhikrSection(
            "😴 أذكار النوم",
            "أذكار وأدعية قبل النوم تساعد على ختم اليوم بالذكر."
        );

        addDhikrSection(
            "🏠 أذكار المنزل",
            "أذكار مرتبطة بدخول المنزل والخروج منه وحياة المسلم اليومية."
        );

        addDhikrSection(
            "🚗 أذكار السفر",
            "أدعية وأذكار يحتاجها المسلم عند السفر والتنقل."
        );

        addDhikrSection(
            "🍽️ أذكار الطعام",
            "أذكار وآداب الطعام والشراب."
        );

        addDhikrSection(
            "🤲 أدعية وأذكار متنوعة",
            "مجموعة من الأدعية والأذكار العامة للاستغفار والتسبيح والطلب من الله."
        );
    }

    void addDhikrSection(String heading, String description) {
        Button b = new Button(this);

        b.setText(
            heading + "\n\n" +
            description
        );

        b.setTextSize(19);
        b.setTextColor(Color.WHITE);
        b.setGravity(Gravity.CENTER);
        b.setAllCaps(false);
        b.setTextDirection(View.TEXT_DIRECTION_RTL);
        b.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        b.setSingleLine(false);
        b.setMinHeight(125);
        b.setPadding(20,20,20,20);

        b.setBackground(
            cardBackground(
                Color.rgb(15,27,31),
                gold,
                20
            )
        );

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        lp.setMargins(6,8,6,8);
        b.setLayoutParams(lp);

        b.setOnClickListener(v ->
            showDhikrCategory(heading)
        );

        content.addView(b);
    }

    void showDhikrCategory(String category) {
        currentPage = "dhikr_category";
        base(category);

        TextView intro = title(
            "🤲 أذكار مرتبة حسب القسم",
            20
        );

        intro.setTextColor(gold);
        intro.setGravity(Gravity.CENTER);
        intro.setTextDirection(View.TEXT_DIRECTION_RTL);
        content.addView(intro);

        String[][] list = getDhikrList(category);

        for (String[] item : list) {
            addDhikrCard(
                item[0],
                Integer.parseInt(item[1]),
                item[2],
                category
            );
        }
    }

    String[][] getDhikrList(String category) {

        if (category.contains("الصباح")) {
            return new String[][] {
                {
                    "اللهم أنت ربي لا إله إلا أنت، خلقتني وأنا عبدك، وأنا على عهدك ووعدك ما استطعت، أعوذ بك من شر ما صنعت، أبوء لك بنعمتك علي وأبوء بذنبي فاغفر لي، فإنه لا يغفر الذنوب إلا أنت",
                    "1",
                    "صحيح البخاري 6306"
                },
                {
                    "رضيت بالله ربًا، وبالإسلام دينًا، وبمحمد صلى الله عليه وسلم نبيًا",
                    "3",
                    "رواه أبو داود والترمذي"
                },
                {
                    "بسم الله الذي لا يضر مع اسمه شيء في الأرض ولا في السماء وهو السميع العليم",
                    "3",
                    "رواه أبو داود والترمذي"
                },
                {
                    "حسبي الله لا إله إلا هو، عليه توكلت وهو رب العرش العظيم",
                    "7",
                    "ورد عن أبي الدرداء رضي الله عنه"
                },
                {
                    "سبحان الله وبحمده",
                    "100",
                    "رواه مسلم"
                },
                {
                    "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير",
                    "10",
                    "ورد في أذكار الصباح"
                },
                {
                    "سورة الإخلاص:\nقُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ\n\nسورة الفلق:\nقُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ\n\nسورة الناس:\nقُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ",
                    "3",
                    "سور الإخلاص والفلق والناس 112-114"
                }
            };
        }

        if (category.contains("المساء")) {
            return new String[][] {
                {
                    "اللهم أنت ربي لا إله إلا أنت، خلقتني وأنا عبدك، وأنا على عهدك ووعدك ما استطعت، أعوذ بك من شر ما صنعت، أبوء لك بنعمتك علي وأبوء بذنبي فاغفر لي، فإنه لا يغفر الذنوب إلا أنت",
                    "1",
                    "صحيح البخاري 6306"
                },
                {
                    "رضيت بالله ربًا، وبالإسلام دينًا، وبمحمد صلى الله عليه وسلم نبيًا",
                    "3",
                    "رواه أبو داود والترمذي"
                },
                {
                    "بسم الله الذي لا يضر مع اسمه شيء في الأرض ولا في السماء وهو السميع العليم",
                    "3",
                    "رواه أبو داود والترمذي"
                },
                {
                    "حسبي الله لا إله إلا هو، عليه توكلت وهو رب العرش العظيم",
                    "7",
                    "ورد عن أبي الدرداء رضي الله عنه"
                },
                {
                    "سبحان الله وبحمده",
                    "100",
                    "رواه مسلم"
                },
                {
                    "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير",
                    "10",
                    "ورد في أذكار الصباح والمساء"
                },
                {
                    "سورة الإخلاص:\nقُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ\n\nسورة الفلق:\nقُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ\n\nسورة الناس:\nقُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ",
                    "3",
                    "سور الإخلاص والفلق والناس 112-114"
                }
            };
        }

        if (category.contains("بعد الصلاة")) {
            return new String[][] {
                {
                    "أستغفر الله",
                    "3",
                    "رواه مسلم"
                },
                {
                    "اللهم أنت السلام ومنك السلام تباركت يا ذا الجلال والإكرام",
                    "1",
                    "رواه مسلم"
                },
                {
                    "سبحان الله",
                    "33",
                    "رواه مسلم"
                },
                {
                    "الحمد لله",
                    "33",
                    "رواه مسلم"
                },
                {
                    "الله أكبر",
                    "34",
                    "رواه مسلم"
                },
                {
                    "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير",
                    "1",
                    "رواه مسلم"
                }
            };
        }

        if (category.contains("النوم")) {
            return new String[][] {
                {
                    "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
                    "1",
                    "رواه البخاري في قصة أبي هريرة"
                },
                {
                    "آمَنَ الرَّسُولُ بِمَا أُنْزِلَ إِلَيْهِ مِنْ رَبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِنْ رُسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ۝ لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِنْ نَسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِنْ قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنْتَ مَوْلَانَا فَانْصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ",
                    "1",
                    "رواه البخاري ومسلم"
                },
                {
                    "سورة الإخلاص:\nقُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ\n\nسورة الفلق:\nقُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ\n\nسورة الناس:\nقُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ",
                    "3",
                    "سور الإخلاص والفلق والناس 112-114"
                },
                {
                    "سبحان الله",
                    "33",
                    "رواه البخاري ومسلم"
                },
                {
                    "الحمد لله",
                    "33",
                    "رواه البخاري ومسلم"
                },
                {
                    "الله أكبر",
                    "34",
                    "رواه البخاري ومسلم"
                },
                {
                    "باسمك اللهم أموت وأحيا",
                    "1",
                    "رواه البخاري"
                }
            };
        }

        if (category.contains("المنزل")) {
            return new String[][] {
                {
                    "بسم الله",
                    "1",
                    "يقال عند دخول المنزل والطعام"
                },
                {
                    "السلام عليكم ورحمة الله",
                    "1",
                    "من هدي السلام بين المسلمين"
                },
                {
                    "اللهم إني أسألك خير المولج وخير المخرج، بسم الله ولجنا وبسم الله خرجنا وعلى الله ربنا توكلنا",
                    "1",
                    "ورد في سنن أبي داود"
                },
                {
                    "أعوذ بكلمات الله التامات من شر ما خلق",
                    "1",
                    "رواه مسلم"
                }
            };
        }

        if (category.contains("السفر")) {
            return new String[][] {
                {
                    "سبحان الذي سخر لنا هذا وما كنا له مقرنين وإنا إلى ربنا لمنقلبون",
                    "1",
                    "سورة الزخرف 13-14"
                },
                {
                    "اللهم إنا نسألك في سفرنا هذا البر والتقوى ومن العمل ما ترضى",
                    "1",
                    "رواه مسلم"
                },
                {
                    "اللهم هون علينا سفرنا هذا واطو عنا بعده",
                    "1",
                    "رواه مسلم"
                },
                {
                    "اللهم أنت الصاحب في السفر والخليفة في الأهل",
                    "1",
                    "رواه مسلم"
                }
            };
        }

        if (category.contains("الطعام")) {
            return new String[][] {
                {
                    "بسم الله",
                    "1",
                    "رواه أبو داود والترمذي"
                },
                {
                    "بسم الله أوله وآخره",
                    "1",
                    "رواه أبو داود والترمذي"
                },
                {
                    "الحمد لله الذي أطعمني هذا ورزقنيه من غير حول مني ولا قوة",
                    "1",
                    "رواه أبو داود والترمذي"
                },
                {
                    "الحمد لله",
                    "1",
                    "من حمد الله بعد الطعام"
                }
            };
        }

        return new String[][] {
            {
                "سبحان الله",
                "1",
                "ذكر عام"
            },
            {
                "الحمد لله",
                "1",
                "ذكر عام"
            },
            {
                "الله أكبر",
                "1",
                "ذكر عام"
            },
            {
                "لا إله إلا الله",
                "1",
                "ذكر عام"
            },
            {
                "أستغفر الله",
                "1",
                "ذكر عام"
            },
            {
                "سبحان الله وبحمده",
                "1",
                "رواه مسلم"
            },
            {
                "لا حول ولا قوة إلا بالله",
                "1",
                "رواه البخاري ومسلم"
            },
            {
                "رب اغفر لي",
                "1",
                "دعاء"
            },
            {
                "رب زدني علمًا",
                "1",
                "سورة طه 114"
            }
        };
    }

    void resetDailyDhikrIfNeeded(String category) {
        if (!category.contains("الصباح") &&
            !category.contains("المساء")) {
            return;
        }

        android.content.SharedPreferences prefs =
            getSharedPreferences("noor_dhikr_progress", MODE_PRIVATE);

        String today = new java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.US
        ).format(new java.util.Date());

        String dateKey = "last_reset_" + category;

        if (today.equals(prefs.getString(dateKey, ""))) {
            return;
        }

        String prefix = "count_" + category + "_";

        android.content.SharedPreferences.Editor editor =
            prefs.edit();

        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith(prefix)) {
                editor.remove(key);
            }
        }

        editor.putString(dateKey, today);
        editor.apply();
    }


    void addDhikrCard(
        String dhikr,
        int target,
        String source,
        String category
    ) {
        addDhikrCard(dhikr, target, source, category, content);
    }

    void addDhikrCard(
        String dhikr,
        int target,
        String source,
        String category,
        LinearLayout targetContainer
    ) {

        resetDailyDhikrIfNeeded(category);

        android.content.SharedPreferences prefs =
            getSharedPreferences(
                "noor_dhikr_progress",
                MODE_PRIVATE
            );

        String key = "count_" + category + "_" + dhikr;

        int[] count = { prefs.getInt(key, 0) };

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(18,18,18,18);

        box.setBackground(
            cardBackground(
                Color.rgb(15,27,31),
                gold,
                18
            )
        );

        TextView text = new TextView(this);
        text.setText("✦ " + dhikr);
        text.setTextColor(Color.WHITE);
        text.setTextSize(20);
        text.setGravity(Gravity.RIGHT);
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        text.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_END);
        text.setLineSpacing(10,1.25f);
        text.setPadding(10,10,10,15);

        TextView sourceView = new TextView(this);
        sourceView.setText("📚 " + source);
        sourceView.setTextColor(gold);
        sourceView.setTextSize(14);
        sourceView.setGravity(Gravity.RIGHT);
        sourceView.setTextDirection(View.TEXT_DIRECTION_RTL);
        sourceView.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_END);
        sourceView.setPadding(10,5,10,10);

        TextView counter = new TextView(this);
        counter.setTextSize(18);
        counter.setTextColor(gold);
        counter.setGravity(Gravity.CENTER);
        counter.setTextDirection(View.TEXT_DIRECTION_RTL);

        TextView remaining = new TextView(this);
        remaining.setTextSize(15);
        remaining.setTextColor(Color.LTGRAY);
        remaining.setGravity(Gravity.CENTER);
        remaining.setTextDirection(View.TEXT_DIRECTION_RTL);
        remaining.setPadding(5,3,5,8);

        Button add = new Button(this);
        add.setText("🔢 ذكرته");
        add.setTextSize(18);
        add.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
        add.setAllCaps(false);
        add.setMinHeight(60);
        add.setBackground(cardBackground(
            isDarkMode ? Color.rgb(30,42,37) : Color.WHITE,
            gold, 16
        ));

        Button reset = new Button(this);
        reset.setText("↩️ إعادة");
        reset.setTextSize(16);
        reset.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
        reset.setAllCaps(false);
        reset.setBackground(cardBackground(
            isDarkMode ? Color.rgb(30,42,37) : Color.WHITE,
            gold, 16
        ));

        Runnable updateCounter = () -> {

            if (count[0] >= target) {

                count[0] = target;

                counter.setText(
                    "✅ مكتمل — " +
                    target + " / " + target
                );

                remaining.setText(
                    "🌟 أحسنت، أتممت هذا الذكر"
                );

                add.setText("✅ مكتمل");

            } else {

                int left = target - count[0];

                counter.setText(
                    "التكرار: " +
                    count[0] +
                    " / " +
                    target
                );

                remaining.setText(
                    "باقي: " + left
                );

                add.setText("🔢 ذكرته");
            }
        };

        updateCounter.run();

        add.setOnClickListener(v -> {

            if (count[0] < target) {

                count[0]++;

                prefs.edit()
                    .putInt(key,count[0])
                    .apply();

                updateCounter.run();
                updateDhikrSectionProgress(category);
            }
        });

        reset.setOnClickListener(v -> {

            count[0] = 0;

            prefs.edit()
                .putInt(key,0)
                .apply();

            updateCounter.run();
            updateDhikrSectionProgress(category);
        });

        box.addView(text);
        box.addView(sourceView);
        box.addView(counter);
        box.addView(remaining);
        box.addView(add);
        box.addView(reset);

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        lp.setMargins(6,7,6,7);
        box.setLayoutParams(lp);

        targetContainer.addView(box);
    }

    void showHadith() {
        currentPage = "hadith";
        base("📜 الأحاديث النبوية");

        String[][] hs = {
            {"إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى",
             "صحيح البخاري 1"},
            {"من لا يرحم لا يُرحم",
             "صحيح البخاري 5997"},
            {"المسلم من سلم المسلمون من لسانه ويده",
             "صحيح البخاري 10"},
            {"لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه",
             "صحيح البخاري 13"},
            {"يسروا ولا تعسروا، وبشروا ولا تنفروا",
             "صحيح البخاري 69"},
            {"الدين النصيحة",
             "صحيح مسلم 55a"},
            {"خيركم من تعلم القرآن وعلمه",
             "صحيح البخاري 5027"}
        };

        for (String[] h : hs) {
            TextView card = new TextView(this);
            card.setText("📜  " + h[0] + "\n\n📚 " + h[1]);
            card.setTextColor(Color.WHITE);
            card.setTextSize(18);
            card.setGravity(Gravity.RIGHT);
            card.setPadding(20,22,20,22);
            card.setBackground(
                cardBackground(Color.rgb(15,27,31),gold,18)
            );

            LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(5,7,5,7);
            card.setLayoutParams(lp);

            content.addView(card);
        }
    }

    void showHijriCalendar() {
        currentPage = "hijri";
        base("📅 التقويم الهجري");

        Calendar now = Calendar.getInstance();

        int day = now.get(Calendar.DAY_OF_MONTH);
        int month = now.get(Calendar.MONTH) + 1;
        int year = now.get(Calendar.YEAR);
        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);

        String[] weekdays = {
            "", "الأحد", "الاثنين", "الثلاثاء",
            "الأربعاء", "الخميس", "الجمعة", "السبت"
        };

        String[] gregorianMonths = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        };

        String[] hijriMonths = {
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
            "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
            "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        };

        int[] hijri = gregorianToHijri(day, month, year);

        String weekday = weekdays[now.get(Calendar.DAY_OF_WEEK)];
        String gregorianISO = String.format(
            Locale.US, "%04d-%02d-%02d", year, month, day
        );
        String hijriISO = String.format(
            Locale.US, "%04d-%02d-%02d", hijri[2], hijri[1], hijri[0]
        );

        int mainText = isDarkMode ? Color.WHITE : Color.rgb(38, 55, 45);
        int mutedText = isDarkMode
            ? Color.rgb(190, 205, 195)
            : Color.rgb(120, 116, 101);
        int green = isDarkMode
            ? Color.rgb(112, 190, 145)
            : Color.rgb(17, 105, 72);

        TextView weekdayView = new TextView(this);
        weekdayView.setText(weekday);
        weekdayView.setTextColor(gold);
        weekdayView.setTextSize(25);
        weekdayView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        weekdayView.setGravity(Gravity.CENTER);
        weekdayView.setPadding(8, dp(20), 8, dp(8));
        content.addView(weekdayView);

        TextView caption = new TextView(this);
        caption.setText("التاريخ حسب التقويمين");
        caption.setTextColor(mutedText);
        caption.setTextSize(15);
        caption.setGravity(Gravity.CENTER);
        caption.setPadding(8, 0, 8, dp(18));
        content.addView(caption);

        LinearLayout calendarCard = new LinearLayout(this);
        calendarCard.setOrientation(LinearLayout.VERTICAL);
        calendarCard.setGravity(Gravity.CENTER);
        calendarCard.setPadding(dp(12), dp(22), dp(12), dp(22));
        calendarCard.setBackground(cardBackground(
            isDarkMode ? Color.rgb(28, 43, 36) : Color.rgb(255, 253, 244),
            gold, 24
        ));
        calendarCard.setElevation(dp(4));

        LinearLayout datesRow = new LinearLayout(this);
        datesRow.setOrientation(LinearLayout.HORIZONTAL);
        datesRow.setGravity(Gravity.CENTER);
        datesRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        LinearLayout gregorianColumn = new LinearLayout(this);
        gregorianColumn.setOrientation(LinearLayout.VERTICAL);
        gregorianColumn.setGravity(Gravity.CENTER);
        gregorianColumn.setPadding(dp(4), dp(12), dp(4), dp(12));

        TextView gregorianLabel = new TextView(this);
        gregorianLabel.setText("الميلادي");
        gregorianLabel.setTextColor(gold);
        gregorianLabel.setTextSize(17);
        gregorianLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        gregorianLabel.setGravity(Gravity.CENTER);
        gregorianColumn.addView(gregorianLabel);

        TextView gregorianNumber = new TextView(this);
        gregorianNumber.setText(String.valueOf(day));
        gregorianNumber.setTextColor(green);
        gregorianNumber.setTextSize(54);
        gregorianNumber.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        gregorianNumber.setGravity(Gravity.CENTER);
        gregorianNumber.setPadding(0, dp(8), 0, dp(2));
        gregorianColumn.addView(gregorianNumber);

        TextView gregorianMonth = new TextView(this);
        gregorianMonth.setText(gregorianMonths[month - 1] + " " + year);
        gregorianMonth.setTextColor(mainText);
        gregorianMonth.setTextSize(17);
        gregorianMonth.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        gregorianMonth.setGravity(Gravity.CENTER);
        gregorianColumn.addView(gregorianMonth);

        TextView gregorianFull = new TextView(this);
        gregorianFull.setText(gregorianISO);
        gregorianFull.setTextColor(mutedText);
        gregorianFull.setTextSize(12);
        gregorianFull.setGravity(Gravity.CENTER);
        gregorianFull.setPadding(0, dp(12), 0, 0);
        gregorianColumn.addView(gregorianFull);

        View divider = new View(this);
        GradientDrawable dividerShape = new GradientDrawable();
        dividerShape.setColor(gold);
        dividerShape.setCornerRadius(dp(3));
        divider.setBackground(dividerShape);

        LinearLayout hijriColumn = new LinearLayout(this);
        hijriColumn.setOrientation(LinearLayout.VERTICAL);
        hijriColumn.setGravity(Gravity.CENTER);
        hijriColumn.setPadding(dp(4), dp(12), dp(4), dp(12));

        TextView hijriLabel = new TextView(this);
        hijriLabel.setText("الهجري");
        hijriLabel.setTextColor(gold);
        hijriLabel.setTextSize(17);
        hijriLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        hijriLabel.setGravity(Gravity.CENTER);
        hijriColumn.addView(hijriLabel);

        TextView hijriNumber = new TextView(this);
        hijriNumber.setText(String.valueOf(hijri[0]));
        hijriNumber.setTextColor(green);
        hijriNumber.setTextSize(54);
        hijriNumber.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        hijriNumber.setGravity(Gravity.CENTER);
        hijriNumber.setPadding(0, dp(8), 0, dp(2));
        hijriColumn.addView(hijriNumber);

        TextView hijriMonth = new TextView(this);
        hijriMonth.setText(hijriMonths[hijri[1] - 1] + " " + hijri[2] + " هـ");
        hijriMonth.setTextColor(mainText);
        hijriMonth.setTextSize(17);
        hijriMonth.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        hijriMonth.setGravity(Gravity.CENTER);
        hijriColumn.addView(hijriMonth);

        TextView hijriFull = new TextView(this);
        hijriFull.setText(hijriISO);
        hijriFull.setTextColor(mutedText);
        hijriFull.setTextSize(12);
        hijriFull.setGravity(Gravity.CENTER);
        hijriFull.setPadding(0, dp(12), 0, 0);
        hijriColumn.addView(hijriFull);

        datesRow.addView(gregorianColumn,
            new LinearLayout.LayoutParams(0, -2, 1));
        datesRow.addView(divider,
            new LinearLayout.LayoutParams(dp(2), dp(155)));
        datesRow.addView(hijriColumn,
            new LinearLayout.LayoutParams(0, -2, 1));

        calendarCard.addView(datesRow);
        content.addView(calendarCard,
            new LinearLayout.LayoutParams(-1, -2));

        TextView timeInfo = new TextView(this);
        timeInfo.setText(
            "⏰ الوقت الآن  " +
            String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        );
        timeInfo.setTextColor(mutedText);
        timeInfo.setTextSize(15);
        timeInfo.setGravity(Gravity.CENTER);
        timeInfo.setPadding(8, dp(22), 8, dp(8));
        content.addView(timeInfo);

        TextView note = new TextView(this);
        note.setText("يُعرض التاريخ وفق تقويم جهازك عند فتح هذه الصفحة.");
        note.setTextColor(mutedText);
        note.setTextSize(13);
        note.setGravity(Gravity.CENTER);
        note.setPadding(dp(12), dp(8), dp(12), dp(18));
        content.addView(note);
    }

    int[] gregorianToHijri(int day, int month, int year) {
        int a = (14 - month) / 12;
        int y = year + 4800 - a;
        int m = month + 12 * a - 3;

        int jd = day + (153 * m + 2) / 5 + 365 * y
                + y / 4 - y / 100 + y / 400 - 32045;

        int l = jd - 1948440 + 10632;
        int n = (l - 1) / 10631;
        l = l - 10631 * n + 354;

        int j = ((10985 - l) / 5316) * ((50 * l) / 17719)
                + (l / 5670) * ((43 * l) / 15238);

        l = l - ((30 - j) / 15) * ((17719 * j) / 50)
                - (j / 16) * ((15238 * j) / 43) + 29;

        int hMonth = (24 * l) / 709;
        int hDay = l - (709 * hMonth) / 24;
        int hYear = 30 * n + j - 30;

        return new int[]{hDay, hMonth, hYear};
    }

    JSONArray loadProphetStories() {
        try {
            java.io.InputStream input = getAssets().open("prophets_stories.json");
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8)
            );

            StringBuilder json = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                json.append(line);
            }

            reader.close();
            input.close();

            return new JSONArray(json.toString());

        } catch (Exception e) {
            e.printStackTrace();
            return new JSONArray();
        }
    }

    void showProphets() {
        currentPage = "prophets";
        base("📚 قصص الأنبياء");

        TextView intro = title(
            "قصص مختصرة مستندة إلى ما ورد في القرآن الكريم",
            18
        );
        intro.setTextColor(gold);
        intro.setGravity(Gravity.CENTER);
        content.addView(intro);

        JSONArray storiesJson = loadProphetStories();

        if (storiesJson.length() == 0) {
            TextView error = title(
                    "⚠️ تعذر تحميل قصص الأنبياء",
                    18
            );
            error.setTextColor(Color.rgb(180, 40, 40));
            error.setGravity(Gravity.CENTER);
            content.addView(error);
            return;
        }

        String[][] stories = new String[storiesJson.length()][3];

        try {
            for (int i = 0; i < storiesJson.length(); i++) {
                JSONObject obj = storiesJson.getJSONObject(i);

                stories[i][0] = obj.optString("name", "نبي");
                stories[i][1] = obj.optString("story", "");
                stories[i][2] = obj.optString("sources", "");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        EditText search = new EditText(this);
        search.setHint("🔎 ابحث عن نبي");
        search.setTextSize(17);
        search.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
        search.setHintTextColor(isDarkMode ? Color.LTGRAY : Color.GRAY);
        search.setSingleLine(true);
        search.setBackground(cardBackground(
            isDarkMode ? Color.rgb(30,42,37) : Color.WHITE, gold, 18
        ));
        content.addView(search);

        Button favorites = btn("⭐ المفضلة");
        content.addView(favorites);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);

        for (String[] story : stories) {
            TextView card = new TextView(this);

            card.setText(
                "🌙 " + story[0] +
                "\n\n" + story[1] +
                "\n\n📖 " + story[2] +
                "\n\nاضغط لفتح القصة"
            );

            card.setTextColor(Color.WHITE);
            card.setTextSize(17);
            card.setGravity(Gravity.RIGHT);
            card.setPadding(20,22,20,22);
            card.setBackground(
                cardBackground(
                    Color.rgb(15,27,31),
                    gold,
                    18
                )
            );

            LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1,-2);

            lp.setMargins(5,7,5,7);
            card.setLayoutParams(lp);

            card.setOnClickListener(v ->
                showProphetStory(
                    story[0],
                    story[1],
                    story[2]
                )
            );

            list.addView(card);
        }

        search.addTextChangedListener(
            new android.text.TextWatcher() {

                public void beforeTextChanged(
                    CharSequence s, int start,
                    int count, int after) {}

                public void onTextChanged(
                    CharSequence s, int start,
                    int before, int count) {

                    String q = s.toString().trim();

                    for (int i = 0; i < list.getChildCount(); i++) {
                        View item = list.getChildAt(i);

                        String name = stories[i][0];

                        item.setVisibility(
                            q.isEmpty() || name.contains(q)
                            ? View.VISIBLE
                            : View.GONE
                        );
                    }
                }

                public void afterTextChanged(
                    android.text.Editable e) {}
            }
        );

        favorites.setOnClickListener(v -> {

            StringBuilder text = new StringBuilder();

            android.content.SharedPreferences pref =
                getSharedPreferences(
                    "noor_prophet_favorites",
                    MODE_PRIVATE
                );

            for (String[] story : stories) {
                if (pref.getBoolean(story[0], false)) {
                    text.append("⭐ ")
                        .append(story[0])
                        .append("\n\n");
                }
            }

            if (text.length() == 0) {
                text.append("لا توجد قصص مفضلة بعد.");
            }

            new AlertDialog.Builder(this)
                .setTitle("⭐ قصصك المفضلة")
                .setMessage(text.toString())
                .setPositiveButton("حسنًا", null)
                .show();
        });
    }

    void showProphetStory(
        String name,
        String story,
        String source
    ) {
        currentPage = "prophet_story";
        base("📖 " + name);

        TextView heading = title(
            "🌙 " + name,
            26
        );
        heading.setTextColor(gold);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(10, 15, 10, 20);
        content.addView(heading);

        TextView text = new TextView(this);

        text.setText(
            story +
            "\n\n━━━━━━━━━━━━━━━━━━━━\n\n" +
            "📚 المصادر:\n" +
            source
        );

        text.setTextColor(isDarkMode ? Color.WHITE : Color.rgb(35, 35, 35));
        text.setTextSize(20);
        text.setGravity(Gravity.RIGHT);
        text.setPadding(25, 25, 25, 25);
        text.setLineSpacing(10, 1.18f);

        content.addView(text);

        android.content.SharedPreferences pref =
            getSharedPreferences(
                "noor_prophet_favorites",
                MODE_PRIVATE
            );

        boolean saved = pref.getBoolean(name, false);

        Button fav = btn(
            saved
                ? "⭐ إزالة من المفضلة"
                : "☆ إضافة للمفضلة"
        );

        content.addView(fav);

        fav.setOnClickListener(v -> {
            boolean now =
                !pref.getBoolean(name, false);

            pref.edit()
                .putBoolean(name, now)
                .apply();

            fav.setText(
                now
                    ? "⭐ إزالة من المفضلة"
                    : "☆ إضافة للمفضلة"
            );
        });

        Button copy = btn("📋 نسخ القصة");
        content.addView(copy);

        copy.setOnClickListener(v -> {
            android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager)
                getSystemService(CLIPBOARD_SERVICE);

            clipboard.setPrimaryClip(
                android.content.ClipData.newPlainText(
                    name,
                    text.getText().toString()
                )
            );

            Toast.makeText(
                this,
                "تم نسخ القصة والمصادر",
                Toast.LENGTH_SHORT
            ).show();
        });

        Button share = btn("📤 مشاركة القصة");
        content.addView(share);

        share.setOnClickListener(v -> {
            Intent intent =
                new Intent(Intent.ACTION_SEND);

            intent.setType("text/plain");

            intent.putExtra(
                Intent.EXTRA_TEXT,
                text.getText().toString()
            );

            startActivity(
                Intent.createChooser(
                    intent,
                    "مشاركة قصة " + name
                )
            );
        });
    }

void showTasbeeh() {
        currentPage = "tasbeeh";
        base("المسبحة");

        final TextView count=new TextView(this);
        count.setText("0");
        count.setTextColor(Color.rgb(235,205,120));
        count.setTextSize(55);
        count.setGravity(Gravity.CENTER);
        content.addView(count);

        Button plus=btn("📿 تسبيح");
        content.addView(plus);

        Button reset=btn("إعادة العداد");
        content.addView(reset);

        final int[] n={0};

        plus.setOnClickListener(v -> {
            n[0]++;
            count.setText(String.valueOf(n[0]));
        });

        reset.setOnClickListener(v -> {
            n[0]=0;
            count.setText("0");
        });

    }

    void showNames() {
        currentPage = "names";
        base("أسماء الله الحسنى");

        for(String x:names) {
            TextView t=new TextView(this);
            t.setText("﴿ "+x+" ﴾");
            t.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
            t.setTextSize(21);
            t.setGravity(Gravity.CENTER);
            t.setPadding(10,12,10,12);
            content.addView(t);
        }

    }

    void showPrayer() {
        currentPage = "prayer";
        base("🕌 مواقيت الصلاة");

        TextView loading = title("جاري تحديد الموقع وتحميل المواقيت...",18);
        loading.setTextColor(isDarkMode ? Color.WHITE : Color.BLACK);
        content.addView(loading);

        android.location.LocationManager lm =
            (android.location.LocationManager) getSystemService(LOCATION_SERVICE);

        boolean fine =
            checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
            == android.content.pm.PackageManager.PERMISSION_GRANTED;

        boolean coarse =
            checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)
            == android.content.pm.PackageManager.PERMISSION_GRANTED;

        if (!fine && !coarse) {
            requestPermissions(
                new String[]{
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                },
                1001
            );

            loading.setText("📍 اسمح للتطبيق بالوصول إلى موقعك لحساب مواقيت الصلاة.");
            return;
        }

        new Thread(() -> {
            try {
                android.location.Location location = null;

                if (fine) {
                    try {
                        location = lm.getLastKnownLocation(
                            android.location.LocationManager.GPS_PROVIDER);
                    } catch (Exception ignored) {}
                }

                if (location == null) {
                    try {
                        location = lm.getLastKnownLocation(
                            android.location.LocationManager.NETWORK_PROVIDER);
                    } catch (Exception ignored) {}
                }

                String city = "Sanaa";
                String country = "Yemen";
                String locationText = "📍 صنعاء - اليمن";

                if (location != null) {
                    android.location.Geocoder geocoder =
                        new android.location.Geocoder(
                            this, java.util.Locale.getDefault());

                    try {
                        java.util.List<android.location.Address> addresses =
                            geocoder.getFromLocation(
                                location.getLatitude(),
                                location.getLongitude(),
                                1);

                        if (addresses != null && !addresses.isEmpty()) {
                            android.location.Address a = addresses.get(0);

                            if (a.getLocality() != null &&
                                !a.getLocality().isEmpty()) {
                                city = a.getLocality();
                            } else if (a.getSubAdminArea() != null) {
                                city = a.getSubAdminArea();
                            }

                            if (a.getCountryName() != null &&
                                !a.getCountryName().isEmpty()) {
                                country = a.getCountryName();
                            }

                            locationText = "📍 " + city + " - " + country;
                        }
                    } catch (Exception ignored) {}
                }

                java.text.SimpleDateFormat f =
                    new java.text.SimpleDateFormat(
                        "dd-MM-yyyy",
                        java.util.Locale.US);

                String date = f.format(new java.util.Date());

                URL url = new URL(
                    "https://api.aladhan.com/v1/timingsByCity/" +
                    date +
                    "?city=" +
                    java.net.URLEncoder.encode(city, "UTF-8") +
                    "&country=" +
                    java.net.URLEncoder.encode(country, "UTF-8"));

                HttpURLConnection c =
                    (HttpURLConnection) url.openConnection();

                c.setRequestMethod("GET");
                c.setConnectTimeout(10000);
                c.setReadTimeout(10000);

                BufferedReader r = new BufferedReader(
                    new InputStreamReader(c.getInputStream()));

                StringBuilder b = new StringBuilder();
                String line;

                while ((line = r.readLine()) != null) {
                    b.append(line);
                }

                r.close();
                c.disconnect();

                JSONObject rootJson =
                    new JSONObject(b.toString());

                JSONObject timings =
                    rootJson.getJSONObject("data")
                           .getJSONObject("timings");

                String[] names = {
                    "الفجر",
                    "الشروق",
                    "الظهر",
                    "العصر",
                    "المغرب",
                    "العشاء"
                };

                String[] keys = {
                    "Fajr",
                    "Sunrise",
                    "Dhuhr",
                    "Asr",
                    "Maghrib",
                    "Isha"
                };

                final String displayLocation = locationText;

                // بيانات الصلاة القادمة
                final String[] nextNames = {
                    "الفجر", "الظهر", "العصر", "المغرب", "العشاء"
                };

                final String[] nextKeys = {
                    "Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"
                };
                runOnUiThread(() -> {
                    content.removeAllViews();

                    int textColor = isDarkMode
                        ? Color.WHITE : Color.rgb(28, 48, 38);
                    int mutedColor = isDarkMode
                        ? Color.rgb(190, 205, 195)
                        : Color.rgb(110, 115, 101);

                    // رأس الصفحة بطابع إسلامي
                    LinearLayout hero = new LinearLayout(this);
                    hero.setOrientation(LinearLayout.VERTICAL);
                    hero.setGravity(Gravity.CENTER);
                    hero.setPadding(dp(12), dp(18), dp(12), dp(18));

                    GradientDrawable heroBg = new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[] {
                            Color.rgb(15, 91, 65),
                            Color.rgb(7, 48, 37)
                        }
                    );
                    heroBg.setCornerRadius(dp(22));
                    heroBg.setStroke(dp(1), gold);
                    hero.setBackground(heroBg);
                    hero.setElevation(dp(4));

                    TextView mosque = new TextView(this);
                    mosque.setText("🕌");
                    mosque.setTextSize(38);
                    mosque.setGravity(Gravity.CENTER);
                    hero.addView(mosque);

                    TextView heroTitle = new TextView(this);
                    heroTitle.setText("مواقيت الصلاة");
                    heroTitle.setTextColor(Color.WHITE);
                    heroTitle.setTextSize(23);
                    heroTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                    heroTitle.setGravity(Gravity.CENTER);
                    hero.addView(heroTitle);

                    TextView heroSubtitle = new TextView(this);
                    heroSubtitle.setText("مواقيت يومك • الطمأنينة في وقتها");
                    heroSubtitle.setTextColor(Color.rgb(235, 215, 165));
                    heroSubtitle.setTextSize(13);
                    heroSubtitle.setGravity(Gravity.CENTER);
                    heroSubtitle.setPadding(0, dp(5), 0, 0);
                    hero.addView(heroSubtitle);

                    LinearLayout.LayoutParams heroLp =
                        new LinearLayout.LayoutParams(-1, -2);
                    heroLp.setMargins(dp(3), dp(5), dp(3), dp(12));
                    content.addView(hero, heroLp);

                    // تحديد الصلاة القادمة لتمييز بطاقتها
                    int nextPrayerPosition = 0;
                    Calendar checkNow = Calendar.getInstance();

                    for (int i = 0; i < nextKeys.length; i++) {
                        try {
                            String[] parts =
                                timings.optString(nextKeys[i]).split(":");

                            Calendar candidate = Calendar.getInstance();
                            candidate.set(Calendar.HOUR_OF_DAY,
                                Integer.parseInt(parts[0]));
                            candidate.set(Calendar.MINUTE,
                                Integer.parseInt(parts[1]));
                            candidate.set(Calendar.SECOND, 0);
                            candidate.set(Calendar.MILLISECOND, 0);

                            if (candidate.after(checkNow)) {
                                nextPrayerPosition = (i == 0) ? 0 : i + 1;
                                break;
                            }
                        } catch (Exception ignored) {}
                    }

                    // بطاقة الصلاة القادمة والعد التنازلي
                    LinearLayout nextCard = new LinearLayout(this);
                    nextCard.setOrientation(LinearLayout.VERTICAL);
                    nextCard.setGravity(Gravity.CENTER);
                    nextCard.setPadding(dp(12), dp(15), dp(12), dp(15));

                    GradientDrawable nextBg = new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[] {
                            Color.rgb(18, 112, 76),
                            Color.rgb(5, 55, 40)
                        }
                    );
                    nextBg.setCornerRadius(dp(22));
                    nextBg.setStroke(dp(2), gold);
                    nextCard.setBackground(nextBg);
                    nextCard.setElevation(dp(5));

                    TextView nextPrayerView = new TextView(this);
                    nextPrayerView.setText("⏳ الصلاة القادمة: حساب...");
                    nextPrayerView.setTextColor(Color.WHITE);
                    nextPrayerView.setTextSize(20);
                    nextPrayerView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                    nextPrayerView.setGravity(Gravity.CENTER);
                    nextPrayerView.setPadding(dp(5), dp(5), dp(5), dp(5));
                    nextCard.addView(nextPrayerView);

                    LinearLayout.LayoutParams nextLp =
                        new LinearLayout.LayoutParams(-1, -2);
                    nextLp.setMargins(dp(3), 0, dp(3), dp(14));
                    content.addView(nextCard, nextLp);

                    final GradientDrawable[] prayerBackgrounds =
                        new GradientDrawable[6];
                    final TextView[] prayerNameViews = new TextView[6];
                    final TextView[] prayerTimeViews = new TextView[6];

                    final android.os.Handler countdownHandler =
                        new android.os.Handler(android.os.Looper.getMainLooper());

                    final Runnable countdownRunnable = new Runnable() {
                        @Override
                        public void run() {
                            try {
                                Calendar now = Calendar.getInstance();
                                Calendar target = null;
                                String nextName = null;
                                int currentNextPosition = 0;

                                for (int i = 0; i < nextKeys.length; i++) {
                                    String value = timings.optString(nextKeys[i]);
                                    String[] parts = value.split(":");

                                    Calendar candidate = Calendar.getInstance();
                                    candidate.set(Calendar.HOUR_OF_DAY,
                                        Integer.parseInt(parts[0]));
                                    candidate.set(Calendar.MINUTE,
                                        Integer.parseInt(parts[1]));
                                    candidate.set(Calendar.SECOND, 0);
                                    candidate.set(Calendar.MILLISECOND, 0);

                                    if (candidate.after(now)) {
                                        target = candidate;
                                        nextName = nextNames[i];
                                        currentNextPosition =
                                            (i == 0) ? 0 : i + 1;
                                        break;
                                    }
                                }

                                if (target == null) {
                                    String value = timings.optString("Fajr");
                                    String[] parts = value.split(":");

                                    target = Calendar.getInstance();
                                    target.set(Calendar.HOUR_OF_DAY,
                                        Integer.parseInt(parts[0]));
                                    target.set(Calendar.MINUTE,
                                        Integer.parseInt(parts[1]));
                                    target.set(Calendar.SECOND, 0);
                                    target.set(Calendar.MILLISECOND, 0);
                                    target.add(Calendar.DAY_OF_YEAR, 1);

                                    nextName = "الفجر";
                                    currentNextPosition = 0;
                                }

                                // تحديث البطاقة المميزة مع الصلاة القادمة
                                for (int j = 0; j < 6; j++) {
                                    boolean active = j == currentNextPosition;

                                    prayerBackgrounds[j].setColors(
                                        active
                                            ? new int[] {
                                                Color.rgb(27, 135, 88),
                                                Color.rgb(8, 73, 51)
                                            }
                                            : (isDarkMode
                                                ? new int[] {
                                                    Color.rgb(34, 65, 49),
                                                    Color.rgb(18, 39, 31)
                                                }
                                                : new int[] {
                                                    Color.rgb(255, 253, 244),
                                                    Color.rgb(239, 235, 214)
                                                })
                                    );

                                    prayerBackgrounds[j].setStroke(
                                        dp(active ? 2 : 1), gold
                                    );

                                    prayerNameViews[j].setText(
                                        (active ? "✦ " : "") + names[j]
                                    );

                                    prayerNameViews[j].setTextColor(
                                        active || isDarkMode
                                            ? Color.WHITE
                                            : Color.rgb(18, 91, 62)
                                    );

                                    prayerTimeViews[j].setTextColor(
                                        active || isDarkMode
                                            ? Color.WHITE
                                            : Color.rgb(40, 52, 43)
                                    );
                                }

                                long diff =
                                    target.getTimeInMillis()
                                    - System.currentTimeMillis();

                                long hours = diff / (1000 * 60 * 60);
                                long minutes = (diff / (1000 * 60)) % 60;
                                long seconds = (diff / 1000) % 60;

                                nextPrayerView.setText(
                                    "الصلاة القادمة: " + nextName +
                                    "\n⏳ متبقي " +
                                    String.format(
                                        java.util.Locale.getDefault(),
                                        "%02d:%02d:%02d",
                                        hours, minutes, seconds
                                    )
                                );

                                countdownHandler.postDelayed(this, 1000);

                            } catch (Exception e) {
                                nextPrayerView.setText(
                                    "⏳ تعذر حساب الصلاة القادمة"
                                );
                            }
                        }
                    };


                    // جدولة الأذان للصلوات الخمس كما كانت
                    scheduleAdhan("الفجر", timings.optString("Fajr"));
                    scheduleAdhan("الظهر", timings.optString("Dhuhr"));
                    scheduleAdhan("العصر", timings.optString("Asr"));
                    scheduleAdhan("المغرب", timings.optString("Maghrib"));
                    scheduleAdhan("العشاء", timings.optString("Isha"));

                    // بطاقات الصلوات الست
                    for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER);
                        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

                        for (int col = 0; col < 3; col++) {
                            final int i = rowIndex * 3 + col;
                            boolean isNext = i == nextPrayerPosition;

                            LinearLayout prayerCard =
                                new LinearLayout(this);
                            prayerCard.setOrientation(LinearLayout.VERTICAL);
                            prayerCard.setGravity(Gravity.CENTER);
                            prayerCard.setPadding(
                                dp(3), dp(13), dp(3), dp(13)
                            );

                            GradientDrawable prayerBg =
                                new GradientDrawable(
                                    GradientDrawable.Orientation.TOP_BOTTOM,
                                    isNext
                                        ? new int[] {
                                            Color.rgb(27, 135, 88),
                                            Color.rgb(8, 73, 51)
                                        }
                                        : (isDarkMode
                                            ? new int[] {
                                                Color.rgb(34, 65, 49),
                                                Color.rgb(18, 39, 31)
                                            }
                                            : new int[] {
                                                Color.rgb(255, 253, 244),
                                                Color.rgb(239, 235, 214)
                                            })
                                );
                            prayerBg.setCornerRadius(dp(17));
                            prayerBg.setStroke(
                                dp(isNext ? 2 : 1),
                                gold
                            );
                            prayerCard.setBackground(prayerBg);
                            prayerCard.setElevation(dp(3));
                            prayerBackgrounds[i] = prayerBg;

                            TextView prayerName = new TextView(this);
                            prayerNameViews[i] = prayerName;
                            prayerName.setText(
                                (isNext ? "✦ " : "") + names[i]
                            );
                            prayerName.setTextColor(
                                isNext || isDarkMode
                                    ? Color.WHITE : Color.rgb(18, 91, 62)
                            );
                            prayerName.setTextSize(16);
                            prayerName.setTypeface(
                                Typeface.DEFAULT, Typeface.BOLD
                            );
                            prayerName.setGravity(Gravity.CENTER);
                            prayerCard.addView(prayerName);

                            String formattedTime = "--:--";

                            try {
                                String value = timings.getString(keys[i]);
                                String[] parts = value.split(":");

                                int h = Integer.parseInt(parts[0]);
                                int m = Integer.parseInt(parts[1]);
                                String period = h >= 12 ? "م" : "ص";
                                int h12 = h % 12;
                                if (h12 == 0) h12 = 12;

                                formattedTime = String.format(
                                    java.util.Locale.getDefault(),
                                    "%02d:%02d %s",
                                    h12, m, period
                                );
                            } catch (Exception ignored) {}

                            TextView prayerTime = new TextView(this);
                            prayerTimeViews[i] = prayerTime;
                            prayerTime.setText(formattedTime);
                            prayerTime.setTextColor(
                                isNext || isDarkMode
                                    ? Color.WHITE : Color.rgb(40, 52, 43)
                            );
                            prayerTime.setTextSize(15);
                            prayerTime.setTypeface(
                                Typeface.DEFAULT, Typeface.BOLD
                            );
                            prayerTime.setGravity(Gravity.CENTER);
                            prayerTime.setPadding(0, dp(8), 0, 0);
                            prayerCard.addView(prayerTime);

                            LinearLayout.LayoutParams cardLp =
                                new LinearLayout.LayoutParams(0, -2, 1);
                            cardLp.setMargins(
                                dp(3), dp(4), dp(3), dp(4)
                            );
                            row.addView(prayerCard, cardLp);
                        }

                        content.addView(row);
                    }

                    // بدء العدّ بعد إنشاء جميع بطاقات الصلوات
                    countdownHandler.post(countdownRunnable);

                    // الموقع وتوقيت الجهاز
                    LinearLayout infoCard = new LinearLayout(this);
                    infoCard.setOrientation(LinearLayout.VERTICAL);
                    infoCard.setGravity(Gravity.CENTER);
                    infoCard.setPadding(dp(10), dp(13), dp(10), dp(13));
                    infoCard.setBackground(cardBackground(
                        isDarkMode
                            ? Color.rgb(25, 54, 41)
                            : Color.rgb(235, 244, 226),
                        gold, 17
                    ));

                    TextView locationView = new TextView(this);
                    locationView.setText(displayLocation);
                    locationView.setTextColor(
                        isDarkMode ? Color.WHITE : Color.rgb(20, 91, 61)
                    );
                    locationView.setTextSize(17);
                    locationView.setTypeface(
                        Typeface.DEFAULT, Typeface.BOLD
                    );
                    locationView.setGravity(Gravity.CENTER);
                    infoCard.addView(locationView);

                    TextView deviceTimeView = new TextView(this);
                    deviceTimeView.setText(
                        "🕰️ المواقيت حسب توقيت جهازك"
                    );
                    deviceTimeView.setTextColor(mutedColor);
                    deviceTimeView.setTextSize(13);
                    deviceTimeView.setGravity(Gravity.CENTER);
                    deviceTimeView.setPadding(0, dp(5), 0, 0);
                    infoCard.addView(deviceTimeView);

                    LinearLayout.LayoutParams infoLp =
                        new LinearLayout.LayoutParams(-1, -2);
                    infoLp.setMargins(dp(3), dp(10), dp(3), dp(8));
                    content.addView(infoCard, infoLp);

                    TextView note = new TextView(this);
                    note.setText(
                        "ℹ️ الشروق وقت مهم، لكنه ليس وقت أذان."
                    );
                    note.setTextColor(mutedColor);
                    note.setTextSize(13);
                    note.setGravity(Gravity.CENTER);
                    note.setPadding(dp(8), dp(10), dp(8), dp(15));
                    content.addView(note);
                });
            } catch (Exception e) {
                runOnUiThread(() ->
                    loading.setText(
                        "تعذر تحميل المواقيت. تحقق من اتصال الإنترنت."
                    )
                );
            }
        }).start();
    }


    void scheduleAdhan(String prayerName, String time24) {
        try {
            String[] parts = time24.split(":");

            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, minute);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
                return;
            }

            Intent intent = new Intent(this, AdhanReceiver.class);
            intent.setAction("NOOR_ADHAN");

            intent.putExtra("prayer_name", prayerName);

            int requestCode = prayerName.hashCode();

            PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                    this,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT |
                    PendingIntent.FLAG_IMMUTABLE
                );

            AlarmManager alarmManager =
                (AlarmManager) getSystemService(ALARM_SERVICE);

            if (alarmManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            cal.getTimeInMillis(),
                            pendingIntent
                        );
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        cal.getTimeInMillis(),
                        pendingIntent
                    );
                }
            }

        } catch (Exception ignored) {
        }
    }


    // ===== قبلة نور الهدى =====
    void showQibla() {
        currentPage = "qibla";
        base("🕋 اتجاه القبلة");

        TextView info = new TextView(this);
        info.setText("حرّك الهاتف ببطء حتى يشير السهم نحو القبلة 🕋");
        info.setTextSize(18);
        info.setGravity(Gravity.CENTER);
        info.setPadding(20,30,20,20);
        content.addView(info);

        qiblaDirectionText = new TextView(this);
        qiblaDirectionText.setText("جارٍ تحديد اتجاه القبلة...");
        qiblaDirectionText.setTextSize(20);
        qiblaDirectionText.setGravity(Gravity.CENTER);
        qiblaDirectionText.setPadding(10,20,10,20);
        content.addView(qiblaDirectionText);

        qiblaArrow = new ImageView(this);
        qiblaArrow.setImageResource(android.R.drawable.ic_menu_compass);
        qiblaArrow.setAdjustViewBounds(true);
        qiblaArrow.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        LinearLayout.LayoutParams arrowParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 420);
        arrowParams.setMargins(20,30,20,20);
        content.addView(qiblaArrow, arrowParams);

        Button refresh = btn2("📍 تحديث الموقع", "إعادة حساب اتجاه القبلة");
        refresh.setOnClickListener(v -> startQiblaLocation());
        content.addView(refresh);

        startQiblaLocation();
    }

    void startQiblaLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, 9001);
            return;
        }

        LocationManager lm =
                (LocationManager)getSystemService(LOCATION_SERVICE);

        Location last = null;

        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER))
                last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);

            if (last == null &&
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                last = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        } catch (Exception ignored) {}

        if (last != null) {
            calculateQibla(last.getLatitude(), last.getLongitude());
        } else {
            qiblaDirectionText.setText(
                    "لم يتم الحصول على موقع الهاتف بعد.\nفعّل الموقع ثم اضغط «تحديث الموقع».");
        }

        startQiblaSensor();
    }

    void calculateQibla(double latitude, double longitude) {
        // إحداثيات الكعبة المشرفة
        double kaabaLat = Math.toRadians(21.422487);
        double kaabaLon = Math.toRadians(39.826206);

        double userLat = Math.toRadians(latitude);
        double userLon = Math.toRadians(longitude);

        double dLon = kaabaLon - userLon;

        double y = Math.sin(dLon);
        double x = Math.cos(userLat) * Math.tan(kaabaLat)
                - Math.sin(userLat) * Math.cos(dLon);

        double bearing = Math.toDegrees(Math.atan2(y, x));
        bearing = (bearing + 360.0) % 360.0;

        qiblaBearing = (float) bearing;

        if (qiblaDirectionText != null) {
            qiblaDirectionText.setText(
                    "اتجاه القبلة: " + Math.round(qiblaBearing) + "°\n"
                    + directionName(qiblaBearing));
        }
    }

    String directionName(float degrees) {
        String[] dirs = {
                "شمال", "شمال شرقي", "شرق", "جنوب شرقي",
                "جنوب", "جنوب غربي", "غرب", "شمال غربي"
        };
        int i = Math.round(degrees / 45f) % 8;
        return dirs[i];
    }

    void startQiblaSensor() {
        qiblaSensorManager =
                (SensorManager)getSystemService(SENSOR_SERVICE);

        if (qiblaSensorManager == null) return;

        qiblaRotationSensor =
                qiblaSensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);

        if (qiblaRotationSensor == null) {
            if (qiblaDirectionText != null)
                qiblaDirectionText.setText(
                        "هذا الهاتف لا يوفر مستشعر الاتجاه المطلوب للقبلة.");
            return;
        }

        qiblaSensorManager.registerListener(
                qiblaSensorListener,
                qiblaRotationSensor,
                SensorManager.SENSOR_DELAY_UI
        );
    }

    private final SensorEventListener qiblaSensorListener =
            new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() != Sensor.TYPE_ROTATION_VECTOR)
                return;

            SensorManager.getRotationMatrixFromVector(
                    qiblaRotationMatrix, event.values);

            SensorManager.getOrientation(
                    qiblaRotationMatrix, qiblaOrientation);

            float azimuth =
                    (float)Math.toDegrees(qiblaOrientation[0]);

            azimuth = (azimuth + 360f) % 360f;

            float rotation = qiblaBearing - azimuth;

            if (qiblaArrow != null)
                qiblaArrow.setRotation(rotation);
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == 9001) {
            if (grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startQiblaLocation();
            } else if (qiblaDirectionText != null) {
                qiblaDirectionText.setText(
                        "يلزم السماح بالموقع لحساب اتجاه القبلة.");
            }
        }
    }


    /*
     * تشغيل تلاوة القرآن من رابط صوتي.
     */
    /*
     * إعادة أزرار الصوت إلى حالتها الطبيعية.
     */
    private void resetQuranAudioButtons() {
        if (quranAudioButton != null) {
            quranAudioButton.setText("▶ استماع للسورة");
        }

        if (quranAyahButton != null) {
            quranAyahButton.setText(
                    selectedAyahNumber > 0
                            ? "▶ استماع للآية " + selectedAyahNumber
                            : "▶ استماع للآية المحددة"
            );
        }
    }

    /*
     * تشغيل تلاوة القرآن من رابط صوتي.
     */
    private void playQuranAudio(String audioUrl, boolean fullSurah) {

        stopQuranAudio();

        final android.media.MediaPlayer player =
                new android.media.MediaPlayer();

        quranPlayer = player;
        isSurahPlaying = fullSurah;

        try {
            player.setAudioStreamType(
                    android.media.AudioManager.STREAM_MUSIC
            );

            player.setDataSource(audioUrl);

            player.setOnPreparedListener(mp -> {
                if (quranPlayer != player) {
                    return;
                }

                player.start();

                if (fullSurah && quranAudioButton != null) {
                    quranAudioButton.setText("⏹ إيقاف التلاوة");
                } else if (!fullSurah && quranAyahButton != null) {
                    quranAyahButton.setText(
                            "⏹ إيقاف الآية " + selectedAyahNumber
                    );
                }
            });

            player.setOnCompletionListener(mp -> {
                if (quranPlayer != player) {
                    return;
                }

                quranPlayer = null;
                isSurahPlaying = false;
                resetQuranAudioButtons();
                player.release();
            });

            player.setOnErrorListener((mp, what, extra) -> {
                if (quranPlayer != player) {
                    return true;
                }

                quranPlayer = null;
                isSurahPlaying = false;
                resetQuranAudioButtons();
                player.release();

                Toast.makeText(
                        this,
                        "تعذر تشغيل التلاوة. تحقق من اتصال الإنترنت.",
                        Toast.LENGTH_LONG
                ).show();

                return true;
            });

            player.prepareAsync();

        } catch (Exception e) {
            if (quranPlayer == player) {
                quranPlayer = null;
                isSurahPlaying = false;
                player.release();
            }

            resetQuranAudioButtons();

            Toast.makeText(
                    this,
                    "تعذر تجهيز الصوت: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    /*
     * إيقاف الصوت وتحرير موارد المشغّل.
     */
    private void stopQuranAudio() {
        android.media.MediaPlayer oldPlayer = quranPlayer;

        quranPlayer = null;
        isSurahPlaying = false;
        resetQuranAudioButtons();

        if (oldPlayer == null) {
            return;
        }

        try {
            if (oldPlayer.isPlaying()) {
                oldPlayer.stop();
            }
        } catch (Exception ignored) {
        }

        oldPlayer.release();
    }


    /*
     * مكان حفظ ملفات السور داخل مساحة التطبيق الخاصة.
     */
    private java.io.File getSurahAudioFile(int surahNumber) {
        java.io.File directory = getExternalFilesDir(
                android.os.Environment.DIRECTORY_MUSIC
        );

        if (directory == null) {
            directory = getFilesDir();
        }

        directory = new java.io.File(directory, "quran_audio");

        if (!directory.exists() && !directory.mkdirs()) {
            return null;
        }

        return new java.io.File(
                directory,
                "surah_" + surahNumber + ".mp3"
        );
    }

    /*
     * تنزيل السورة وحفظها محليًا بعد اكتمال الملف.
     */
    private void downloadSurahAudio(int surahNumber) {
        final Button requestButton = quranDownloadButton;

        if (isQuranDownloadRunning) {
            Toast.makeText(
                    this,
                    "هناك تنزيل جارٍ بالفعل.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        final java.io.File targetFile = getSurahAudioFile(surahNumber);

        if (targetFile == null) {
            Toast.makeText(
                    this,
                    "تعذر إنشاء مجلد حفظ التلاوة.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (targetFile.isFile() && targetFile.length() > 0) {
            if (requestButton != null) {
                requestButton.setText("✓ السورة محمّلة");
            }

            Toast.makeText(
                    this,
                    "السورة محمّلة مسبقًا.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        isQuranDownloadRunning = true;

        if (requestButton != null) {
            requestButton.setEnabled(false);
            requestButton.setText("⏳ جاري تنزيل السورة...");
        }

        new Thread(() -> {
            java.io.File temporaryFile = new java.io.File(
                    targetFile.getParentFile(),
                    targetFile.getName() + ".part"
            );

            java.net.HttpURLConnection connection = null;
            boolean success = false;

            try {
                java.net.URL url = new java.net.URL(
                        "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/"
                                + surahNumber + ".mp3"
                );

                connection = (java.net.HttpURLConnection)
                        url.openConnection();

                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setRequestMethod("GET");
                connection.connect();

                int responseCode = connection.getResponseCode();

                if (responseCode != 200) {
                    throw new java.io.IOException(
                            "HTTP " + responseCode
                    );
                }

                int contentLength = connection.getContentLength();

                if (contentLength > 50 * 1024 * 1024) {
                    throw new java.io.IOException(
                            "حجم الملف أكبر من الحد المسموح."
                    );
                }

                long downloaded = 0;

                try (
                    java.io.InputStream input =
                            connection.getInputStream();

                    java.io.FileOutputStream output =
                            new java.io.FileOutputStream(temporaryFile)
                ) {
                    byte[] buffer = new byte[8192];
                    int count;

                    while ((count = input.read(buffer)) != -1) {
                        downloaded += count;

                        if (downloaded > 50L * 1024 * 1024) {
                            throw new java.io.IOException(
                                    "تجاوز الملف الحد المسموح."
                            );
                        }

                        output.write(buffer, 0, count);
                    }

                    output.flush();
                }

                if (!temporaryFile.isFile()
                        || temporaryFile.length() == 0) {
                    throw new java.io.IOException(
                            "الملف الذي تم تنزيله فارغ."
                    );
                }

                if (contentLength > 0
                        && temporaryFile.length() != contentLength) {
                    throw new java.io.IOException(
                            "لم يكتمل تنزيل الملف."
                    );
                }

                if (targetFile.exists() && !targetFile.delete()) {
                    throw new java.io.IOException(
                            "تعذر استبدال الملف القديم."
                    );
                }

                if (!temporaryFile.renameTo(targetFile)) {
                    throw new java.io.IOException(
                            "تعذر حفظ الملف النهائي."
                    );
                }

                success = true;

            } catch (Exception e) {
                android.util.Log.e(
                        "NoorQuranAudio",
                        "Surah download failed",
                        e
                );

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }

                if (!success && temporaryFile.exists()) {
                    temporaryFile.delete();
                }

                isQuranDownloadRunning = false;
            }

            final boolean completed = success;

            quranAudioHandler.post(() -> {
                if (quranDownloadButton == requestButton
                        && requestButton != null) {

                    requestButton.setEnabled(true);

                    requestButton.setText(
                            completed
                                    ? "✓ السورة محمّلة"
                                    : "⬇ إعادة تنزيل السورة"
                    );
                }

                Toast.makeText(
                        this,
                        completed
                                ? "تم تنزيل السورة وحفظها."
                                : "فشل التنزيل. تحقق من الإنترنت وحاول مجددًا.",
                        Toast.LENGTH_LONG
                ).show();
            });

        }).start();
    }

    /*
     * تشغيل السورة من الملف المحفوظ دون إنترنت.
     */
    private void playOfflineSurahAudio(int surahNumber) {
        final java.io.File audioFile = getSurahAudioFile(surahNumber);

        if (audioFile == null
                || !audioFile.isFile()
                || audioFile.length() == 0) {

            Toast.makeText(
                    this,
                    "السورة غير محمّلة. نزّلها أولًا.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        stopQuranAudio();

        final android.media.MediaPlayer player =
                new android.media.MediaPlayer();

        quranPlayer = player;
        isSurahPlaying = true;

        try {
            player.setAudioStreamType(
                    android.media.AudioManager.STREAM_MUSIC
            );

            player.setDataSource(audioFile.getAbsolutePath());

            player.setOnPreparedListener(mp -> {
                if (quranPlayer != player) {
                    return;
                }

                player.start();

                if (quranAudioButton != null) {
                    quranAudioButton.setText("⏹ إيقاف التلاوة");
                }
            });

            player.setOnCompletionListener(mp -> {
                if (quranPlayer != player) {
                    return;
                }

                quranPlayer = null;
                isSurahPlaying = false;
                resetQuranAudioButtons();
                player.release();
            });

            player.setOnErrorListener((mp, what, extra) -> {
                if (quranPlayer != player) {
                    return true;
                }

                quranPlayer = null;
                isSurahPlaying = false;
                resetQuranAudioButtons();
                player.release();

                Toast.makeText(
                        this,
                        "تعذر تشغيل الملف المحفوظ.",
                        Toast.LENGTH_LONG
                ).show();

                return true;
            });

            player.prepareAsync();

        } catch (Exception e) {
            if (quranPlayer == player) {
                quranPlayer = null;
                isSurahPlaying = false;
                player.release();
            }

            resetQuranAudioButtons();

            Toast.makeText(
                    this,
                    "تعذر تشغيل السورة: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        stopQuranAudio();

        if (qiblaSensorManager != null)
            qiblaSensorManager.unregisterListener(qiblaSensorListener);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if ("qibla".equals(currentPage) && qiblaSensorManager != null)
            startQiblaSensor();

        if ("settings".equals(currentPage))
            showSettings();
    }

}
