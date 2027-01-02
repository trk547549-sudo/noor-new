package com.noornew.app;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;
import java.util.Random;

public class DhikrFloatingService extends Service {

    private static final String CHANNEL_ID = "noor_dhikr_service";
    public static final String ACTION_UPDATE_INTERVAL =
            "com.noornew.app.ACTION_UPDATE_DHIKR_INTERVAL";
    private static final int NOTIFICATION_ID = 7301;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private WindowManager windowManager;
    private View floatingCard;
    private TextToSpeech textToSpeech;

    private boolean ttsReady = false;
    private boolean overlayAdded = false;
    private final Runnable hideCardRunnable = this::hideFloatingCard;

    private final Random random = new Random();

    private final String[] adhkar = {
            "اللهم صل وسلم على نبينا محمد",
            "سبحان الله",
            "الحمد لله",
            "الله أكبر",
            "لا إله إلا الله",
            "أستغفر الله وأتوب إليه",
            "سبحان الله وبحمده",
            "سبحان الله العظيم",
            "لا حول ولا قوة إلا بالله",
            "حسبي الله ونعم الوكيل",
            "اللهم اغفر لي وارحمني",
            "رب اغفر لي وتب علي",
            "اللهم أعني على ذكرك وشكرك وحسن عبادتك",
            "اللهم اهدني وسددني",
            "اللهم ارزقني علما نافعا",
            "رضيت بالله ربا وبالإسلام دينا وبمحمد نبيا",
            "اللهم إنك عفو تحب العفو فاعف عني",
            "اللهم صل على محمد وعلى آل محمد"
    };

    private final Runnable reminderRunnable = new Runnable() {
        @Override
        public void run() {
            showRandomDhikr();

            int minutes = getSharedPreferences(
                    "noor_settings",
                    MODE_PRIVATE
            ).getInt("dhikr_interval_minutes", 15);

            handler.postDelayed(
                    this,
                    Math.max(1, minutes) * 60L * 1000L
            );
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();

        windowManager = (WindowManager)
                getSystemService(WINDOW_SERVICE);

        createNotificationChannel();
        startForeground(NOTIFICATION_ID, buildNotification());

        textToSpeech = new TextToSpeech(
                getApplicationContext(),
                status -> {
                    if (status == TextToSpeech.SUCCESS) {
                        int result = textToSpeech.setLanguage(
                                new Locale("ar")
                        );

                        ttsReady =
                                result != TextToSpeech.LANG_MISSING_DATA
                                && result != TextToSpeech.LANG_NOT_SUPPORTED;
                    }
                }
        );

        scheduleNextReminder();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null &&
                ACTION_UPDATE_INTERVAL.equals(intent.getAction())) {
            scheduleNextReminder();
        }

        return START_STICKY;
    }

    private void scheduleNextReminder() {
        handler.removeCallbacks(reminderRunnable);

        int minutes = getSharedPreferences(
                "noor_settings",
                MODE_PRIVATE
        ).getInt("dhikr_interval_minutes", 15);

        handler.postDelayed(
                reminderRunnable,
                Math.max(1, minutes) * 60L * 1000L
        );
    }

    private void showRandomDhikr() {
        if (Build.VERSION.SDK_INT >= 23
                && !android.provider.Settings.canDrawOverlays(this)) {
            return;
        }

        hideFloatingCard();

        String dhikr = adhkar[random.nextInt(adhkar.length)];

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(22, 16, 22, 16);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.rgb(12, 75, 51));
        background.setCornerRadius(24);
        background.setStroke(3, Color.rgb(220, 181, 85));

        card.setBackground(background);
        card.setElevation(12);

        TextView title = new TextView(this);
        title.setText("☾ نور الهدى ☽");
        title.setTextColor(Color.rgb(245, 210, 120));
        title.setTextSize(13);
        title.setGravity(Gravity.CENTER);

        TextView message = new TextView(this);
        message.setText(dhikr);
        message.setTextColor(Color.WHITE);
        message.setTextSize(19);
        message.setTypeface(null, Typeface.BOLD);
        message.setGravity(Gravity.CENTER);
        message.setPadding(8, 12, 8, 12);

        TextView hint = new TextView(this);
        hint.setText("اضغط لإغلاق الذكر");
        hint.setTextColor(Color.rgb(225, 220, 200));
        hint.setTextSize(11);
        hint.setGravity(Gravity.CENTER);

        card.addView(title);
        card.addView(message);
        card.addView(hint);

        WindowManager.LayoutParams params =
                new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.WRAP_CONTENT,
                        WindowManager.LayoutParams.WRAP_CONTENT,
                        Build.VERSION.SDK_INT >= 26
                                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                                : WindowManager.LayoutParams.TYPE_PHONE,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                        PixelFormat.TRANSLUCENT
                );

        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.x = 0;
        params.y = 180;

        attachDragAndTap(card, params);

        try {
            windowManager.addView(card, params);
            floatingCard = card;
            overlayAdded = true;

            if (ttsReady && textToSpeech != null) {
                textToSpeech.speak(
                        dhikr,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "noor_dhikr"
                );
            }

            handler.removeCallbacks(hideCardRunnable);
            handler.postDelayed(hideCardRunnable, 10_000);

        } catch (Exception ignored) {
            hideFloatingCard();
        }
    }

    private void attachDragAndTap(
            View card,
            WindowManager.LayoutParams params
    ) {
        card.setOnTouchListener(new View.OnTouchListener() {

            private int startX;
            private int startY;
            private float touchX;
            private float touchY;
            private boolean moved;

            @Override
            public boolean onTouch(View view, MotionEvent event) {

                switch (event.getAction()) {

                    case MotionEvent.ACTION_DOWN:
                        startX = params.x;
                        startY = params.y;
                        touchX = event.getRawX();
                        touchY = event.getRawY();
                        moved = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (event.getRawX() - touchX);
                        int dy = (int) (event.getRawY() - touchY);

                        if (Math.abs(dx) > 8 || Math.abs(dy) > 8) {
                            moved = true;
                        }

                        if (moved) {
                            params.x = startX + dx;
                            params.y = startY + dy;

                            try {
                                windowManager.updateViewLayout(
                                        card,
                                        params
                                );
                            } catch (Exception ignored) {
                            }
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            hideFloatingCard();
                        }
                        return true;
                }

                return true;
            }
        });
    }

    private void hideFloatingCard() {
        handler.removeCallbacks(hideCardRunnable);

        if (textToSpeech != null) {
            textToSpeech.stop();
        }

        if (floatingCard != null && overlayAdded) {
            try {
                windowManager.removeView(floatingCard);
            } catch (Exception ignored) {
            }
        }

        floatingCard = null;
        overlayAdded = false;
    }

    private Notification buildNotification() {
        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }
        return builder
                .setSmallIcon(R.drawable.ic_noor)
                .setContentTitle("نور الهدى")
                .setContentText("خدمة التذكير بالأذكار تعمل")
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "التذكير بالأذكار",
                            NotificationManager.IMPORTANCE_LOW
                    );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        hideFloatingCard();

        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
            textToSpeech = null;
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
