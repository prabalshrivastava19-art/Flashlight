
package com.ronex.jarvis;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private boolean systemOn = false;
    private TextView status;
    private Button powerButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(30, 30, 30, 30);
        layout.setBackgroundColor(Color.rgb(12, 12, 18));

        TextView title = new TextView(this);
        title.setText("RONEX JARVIS");
        title.setTextSize(28);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        status = new TextView(this);
        status.setText("SYSTEM OFF");
        status.setTextSize(20);
        status.setTextColor(Color.LTGRAY);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 50, 0, 35);
        layout.addView(status);

        powerButton = new Button(this);
        powerButton.setText("TURN ON");
        layout.addView(powerButton);

        powerButton.setOnClickListener(v -> toggleSystem());

        setContentView(layout);
    }

    private void toggleSystem() {
        if (systemOn) {
            stopService(new Intent(this, VoiceService.class));
            systemOn = false;
            updateUI();
            return;
        }

        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                    new String[]{
                        Manifest.permission.RECORD_AUDIO,
                        Manifest.permission.CAMERA
                    }, 101
                );
                return;
            }
        }

        startVoiceService();
    }

    private void startVoiceService() {
        Intent intent = new Intent(this, VoiceService.class);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }

        systemOn = true;
        updateUI();
    }

    private void updateUI() {
        if (systemOn) {
            status.setText("SYSTEM ON\nListening...");
            powerButton.setText("TURN OFF");
        } else {
            status.setText("SYSTEM OFF");
            powerButton.setText("TURN ON");
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] results) {

        super.onRequestPermissionsResult(
            requestCode, permissions, results
        );

        if (requestCode == 101 &&
            results.length >= 2 &&
            results[0] == PackageManager.PERMISSION_GRANTED &&
            results[1] == PackageManager.PERMISSION_GRANTED) {

            startVoiceService();
        }
    }
}
