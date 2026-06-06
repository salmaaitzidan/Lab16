package com.example.servicechronometrejava;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ChronometreService extends Service {

    // Binder pour permettre à l'Activity de se connecter au service
    private final IBinder binder = new LocalBinder();

    private int secondes = 0;                    // temps écoulé
    private boolean isRunning = false;           // état du chrono
    private ScheduledExecutorService executor;   // pour incrémenter chaque seconde
    private static final int NOTIFICATION_ID = 1001;
    private static final String CHANNEL_ID = "chrono_channel";
    private NotificationManager notificationManager;

    // Interface de callback pour mettre à jour l'UI en temps réel
    public interface ChronoCallback {
        void onTempsUpdate(int secondes);
    }

    private ChronoCallback callback;

    // Handler sur le thread principal pour les mises à jour UI
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // Classe interne qui permet à l'Activity de récupérer l'instance du service
    public class LocalBinder extends Binder {
        public ChronometreService getService() {
            return ChronometreService.this;
        }
    }

    public void setCallback(ChronoCallback callback) {
        this.callback = callback;
        // Si le service tourne déjà, on envoie le temps actuel immédiatement
        if (isRunning && callback != null) {
            callback.onTempsUpdate(secondes);
        }
    }

    public int getSecondes() {
        return secondes;
    }

    public boolean isRunning() {
        return isRunning;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        creerNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = (intent != null) ? intent.getAction() : null;

        // Action "STOP" permet d'arrêter proprement le service depuis l'Activity
        if ("STOP".equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        // Action "RESET" pour remettre à zéro
        if ("RESET".equals(action)) {
            secondes = 0;
            updateNotification();
            if (callback != null) {
                mainHandler.post(() -> callback.onTempsUpdate(secondes));
            }
            return START_STICKY;
        }

        // Si le service n'est pas déjà lancé, on le démarre en mode Foreground
        if (!isRunning) {
            isRunning = true;
            startForeground(NOTIFICATION_ID, creerNotification());
            demarrerChronometre();
        }
        return START_STICKY;
    }

    private void demarrerChronometre() {
        executor = Executors.newSingleThreadScheduledExecutor();
        executor.scheduleAtFixedRate(() -> {
            secondes++;
            updateNotification();
            // Mise à jour UI sur le thread principal
            if (callback != null) {
                mainHandler.post(() -> callback.onTempsUpdate(secondes));
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    private void creerNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Chronomètre Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Canal pour le chronomètre en arrière-plan");
            channel.setShowBadge(false);
            notificationManager.createNotificationChannel(channel);
        }
    }

    private Notification creerNotification() {
        // Intent pour rouvrir l'app en tapant sur la notification
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Intent pour arrêter depuis la notification
        Intent stopIntent = new Intent(this, ChronometreService.class);
        stopIntent.setAction("STOP");
        PendingIntent stopPendingIntent = PendingIntent.getService(
                this, 1, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("⏱ Chronomètre en cours")
                .setContentText("Temps écoulé : " + formatTemps(secondes))
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(pendingIntent)
                .addAction(android.R.drawable.ic_media_pause, "Arrêter", stopPendingIntent)
                .build();
    }

    private void updateNotification() {
        notificationManager.notify(NOTIFICATION_ID, creerNotification());
    }

    public String formatTemps(int sec) {
        int heures = sec / 3600;
        int minutes = (sec % 3600) / 60;
        int secondesRest = sec % 60;
        if (heures > 0) {
            return String.format("%02d:%02d:%02d", heures, minutes, secondesRest);
        }
        return String.format("%02d:%02d", minutes, secondesRest);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onDestroy() {
        isRunning = false;
        if (executor != null) {
            executor.shutdownNow();
        }
        stopForeground(true);
        super.onDestroy();
    }
}
