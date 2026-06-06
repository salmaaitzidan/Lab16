package com.example.servicechronometrejava;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity implements ChronometreService.ChronoCallback {

    private TextView tvTemps;
    private TextView tvStatut;
    private Button btnStart;
    private Button btnStop;
    private Button btnReset;
    private ChronometreService chronometreService;
    private boolean isBound = false;

    // Launcher pour demander la permission notification (Android 13+)
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    demarrerService();
                }
            });

    // Connexion au service (Bound Service)
    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            ChronometreService.LocalBinder binder = (ChronometreService.LocalBinder) service;
            chronometreService = binder.getService();
            isBound = true;
            // On enregistre le callback pour recevoir les mises à jour en temps réel
            chronometreService.setCallback(MainActivity.this);
            // Mettre à jour l'UI selon l'état actuel du service
            updateButtonState(chronometreService.isRunning());
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
            chronometreService = null;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvTemps = findViewById(R.id.tvTemps);
        tvStatut = findViewById(R.id.tvStatut);
        btnStart = findViewById(R.id.btnStart);
        btnStop = findViewById(R.id.btnStop);
        btnReset = findViewById(R.id.btnReset);

        btnStart.setOnClickListener(v -> verifierEtDemarrer());
        btnStop.setOnClickListener(v -> arreterService());
        btnReset.setOnClickListener(v -> resetChrono());
    }

    @Override
    protected void onStart() {
        super.onStart();
        // On tente de se connecter au service s'il tourne déjà
        Intent intent = new Intent(this, ChronometreService.class);
        bindService(intent, connection, Context.BIND_AUTO_CREATE);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (isBound) {
            // On enlève le callback pour éviter les fuites mémoire
            if (chronometreService != null) {
                chronometreService.setCallback(null);
            }
            unbindService(connection);
            isBound = false;
        }
    }

    private void verifierEtDemarrer() {
        // Android 13+ : demander la permission POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
        }
        demarrerService();
    }

    private void demarrerService() {
        Intent intent = new Intent(this, ChronometreService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        // Bind au service pour la communication bidirectionnelle
        if (!isBound) {
            bindService(intent, connection, Context.BIND_AUTO_CREATE);
        }
        updateButtonState(true);
    }

    private void arreterService() {
        Intent intent = new Intent(this, ChronometreService.class);
        intent.setAction("STOP");
        stopService(intent);

        tvTemps.setText("00:00");
        tvStatut.setText("Service arrêté");
        updateButtonState(false);
    }

    private void resetChrono() {
        if (isBound && chronometreService != null && chronometreService.isRunning()) {
            Intent intent = new Intent(this, ChronometreService.class);
            intent.setAction("RESET");
            startService(intent);
        } else {
            tvTemps.setText("00:00");
        }
    }

    // Callback appelé depuis le service (sur le thread principal)
    @Override
    public void onTempsUpdate(int secondes) {
        if (isBound && chronometreService != null) {
            tvTemps.setText(chronometreService.formatTemps(secondes));
            tvStatut.setText("Service actif ✓");
        }
    }

    private void updateButtonState(boolean running) {
        btnStart.setEnabled(!running);
        btnStop.setEnabled(running);
        btnReset.setEnabled(running);
        btnStart.setAlpha(running ? 0.5f : 1.0f);
        btnStop.setAlpha(running ? 1.0f : 0.5f);
        if (!running) {
            tvStatut.setText("Service arrêté");
        }
    }

    @Override
    protected void onDestroy() {
        // Le unbind est déjà fait dans onStop, sécurité supplémentaire
        super.onDestroy();
    }
}
