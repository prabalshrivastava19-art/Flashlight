
package com.ronex.jarvis;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;
import java.util.Locale;

public class VoiceService extends Service {

    private SpeechRecognizer recognizer;
    private CameraManager cameraManager;
    private String cameraId;
    private Handler handler;
    private boolean running = false;

    private final Runnable restartListening = () -> {
        if (running) startListening();
    };

    @Override
    public void onCreate() {
        super.onCreate();

        handler = new Handler(Looper.getMainLooper());
        cameraManager = (CameraManager) getSystemService(CAMERA_SERVICE);

        try {
            for (String id : cameraManager.getCameraIdList()) {
                Boolean flash = cameraManager.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);

                if (Boolean.TRUE.equals(flash)) {
                    cameraId = id;
                    break;
                }
            }
        } catch (Exception e) {
            cameraId = null;
        }

        createNotification();

        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(listener);
        }
    }

    private void createNotification() {
        String channelId = "ronex_voice";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                channelId,
                "RONEX JARVIS",
                NotificationManager.IMPORTANCE_LOW
            );

            getSystemService(NotificationManager.class)
                .createNotificationChannel(channel);
        }

        Notification notification = new Notification.Builder(this, channelId)
            .setContentTitle("RONEX JARVIS")
            .setContentText("Voice system is active")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build();

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } else {
            startForeground(1, notification);
        }
    }

    private void startListening() {
        if (!running || recognizer == null) return;

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);

        try {
            recognizer.startListening(intent);
        } catch (Exception e) {
            handler.postDelayed(restartListening, 1500);
        }
    }

    private final RecognitionListener listener = new RecognitionListener() {
        @Override
        public void onReadyForSpeech(android.os.Bundle params) {}

        @Override
        public void onBeginningOfSpeech() {}

        @Override
        public void onRmsChanged(float rmsdB) {}

        @Override
        public void onBufferReceived(byte[] buffer) {}

        @Override
        public void onEndOfSpeech() {}

        @Override
        public void onError(int error) {
            if (running) {
                handler.postDelayed(restartListening, 1200);
            }
        }

        @Override
        public void onResults(android.os.Bundle results) {
            ArrayList<String> matches = results.getStringArrayList(
                SpeechRecognizer.RESULTS_RECOGNITION
            );

            if (matches != null && !matches.isEmpty()) {
                processCommand(matches.get(0).toLowerCase(Locale.ROOT));
            }

            if (running) {
                handler.postDelayed(restartListening, 500);
            }
        }

        @Override
        public void onPartialResults(android.os.Bundle results) {}

        @Override
        public void onEvent(int eventType, android.os.Bundle params) {}
    };

    private void processCommand(String command) {
        if (command.contains("flashlight on") ||
            command.contains("flashlight chalu") ||
            command.contains("flashlight चालू") ||
            command.contains("torch on")) {
            setFlash(true);
        }

        else if (command.contains("flashlight off") ||
                 command.contains("flashlight band") ||
                 command.contains("flashlight बंद") ||
                 command.contains("torch off")) {
            setFlash(false);
        }
    }

    private void setFlash(boolean enabled) {
        if (cameraId == null ||
            checkSelfPermission(android.Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        try {
            cameraManager.setTorchMode(cameraId, enabled);
        } catch (Exception e) {
            // Camera unavailable
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        running = true;
        startListening();
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;

        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }

        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
