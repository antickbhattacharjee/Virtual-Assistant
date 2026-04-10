package com.antick.virtualmanager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.ContactsContract;
import android.speech.tts.TextToSpeech;
import android.telephony.TelephonyManager;

import java.util.Locale;

public class CallReceiver extends BroadcastReceiver {

    private static TextToSpeech tts;

    @Override
    public void onReceive(Context context, Intent intent) {

        // Check persistent state
        SharedPreferences prefs = context.getSharedPreferences("AssistantPrefs", Context.MODE_PRIVATE);
        boolean isActive = prefs.getBoolean("is_active", false);

        if (!isActive) return;

        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);

        if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)) {

            String incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);

            if (tts == null) {
                tts = new TextToSpeech(context.getApplicationContext(), status -> {
                    if (status == TextToSpeech.SUCCESS) {
                        tts.setLanguage(Locale.US);
                    }
                });
            }

            String name = getContactName(context, incomingNumber);

            String message;

            if (name != null) {
                message = "Incoming call from " + name;
            } else if (incomingNumber != null && !incomingNumber.isEmpty()) {
                message = "Incoming call from " + incomingNumber;
            } else {
                message = "Incoming call from an unknown number";
            }

            // Small delay to ensure TTS is ready or wait for system sound to settle
            if (tts != null) {
                tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "call_announcement");
            }
        }
    }

    private String getContactName(Context context, String number) {
        if (number == null || number.isEmpty()) return null;

        Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number));
        String[] projection = new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME};

        try (Cursor cursor = context.getContentResolver().query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }
}