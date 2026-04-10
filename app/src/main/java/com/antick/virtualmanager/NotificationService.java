package com.antick.virtualmanager;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

public class NotificationService extends NotificationListenerService {

    private TextToSpeech tts;

    @Override
    public void onCreate() {
        super.onCreate();

        tts = new TextToSpeech(getApplicationContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
            }
        });
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {

        if (!MainActivity.isAssistantActive) return;

        String packageName = sbn.getPackageName();

        if (packageName.contains("whatsapp") ||
                packageName.contains("instagram") ||
                packageName.contains("messenger")) {

            CharSequence title = sbn.getNotification().extras.getCharSequence("android.title");

            String message = "";

            if (title != null) {
                if (packageName.contains("whatsapp")) {
                    message = title.toString() + " sent a WhatsApp message";
                } else if (packageName.contains("instagram")) {
                    message = title.toString() + " sent an Instagram message";
                } else {
                    message = title.toString() + " sent a message";
                }
            }

            speak(message);
        }
    }

    private void speak(String msg) {
        if (tts != null && msg != null) {
            tts.speak(msg, TextToSpeech.QUEUE_FLUSH, null, null);
        }
    }
}