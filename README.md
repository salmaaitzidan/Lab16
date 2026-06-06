# ⏱ Chronomètre Service — Android (Java)

Application Android de chronomètre utilisant un **Foreground Service** avec notification persistante et communication bidirectionnelle entre le service et l'Activity via un **Bound Service**.

---

## 📱 Aperçu de l'application

| Fonctionnalité | Description |
|---|---|
| **Foreground Service** | Le chrono tourne en arrière-plan, même app fermée |
| **Notification persistante** | Affiche le temps en direct dans la barre de notifications |
| **Bound Service** | Mise à jour du TextView en temps réel |
| **Action depuis la notification** | Bouton "Arrêter" directement dans la notification |
| **Bouton Reset** | Remise à zéro sans arrêter le service |
| **Support Android 8 → 14+** | Compatible API 24 à API 34 |

---

## 🏗️ Architecture du projet

```
ServiceChronometreJava/
├── app/
│   └── src/main/
│       ├── java/com/example/servicechronometrejava/
│       │   ├── MainActivity.java         # UI + connexion au service
│       │   └── ChronometreService.java   # Foreground + Bound Service
│       ├── res/
│       │   ├── layout/activity_main.xml  # Interface utilisateur
│       │   └── values/
│       │       ├── colors.xml
│       │       ├── strings.xml
│       │       └── themes.xml
│       └── AndroidManifest.xml          # Permissions + déclaration service
├── build.gradle                         # Config projet
├── settings.gradle
└── gradle/wrapper/
    └── gradle-wrapper.properties
```

---

## 🚀 Installation et lancement

### Prérequis
- **Android Studio** Hedgehog (2023.1.1) ou plus récent
- **JDK 17** (inclus avec Android Studio)
- **SDK Android** API 24 minimum, API 34 cible

### Étapes

1. **Cloner ou extraire** le projet :
   ```bash
   git clone https://github.com/VOTRE_USERNAME/ServiceChronometreJava.git
   # ou extraire le ZIP
   ```

2. **Ouvrir dans Android Studio** :
   - `File → Open` → sélectionner le dossier `ServiceChronometreJava`
   - Attendre la synchronisation Gradle

3. **Lancer** :
   - Connecter un appareil ou démarrer un émulateur (API 26+ recommandé)
   - Cliquer sur le bouton ▶ **Run**

---

## 🧪 Tests fonctionnels

| Action | Résultat attendu |
|---|---|
| Clic **DÉMARRER** | Notification apparaît, chrono tourne, TextView se met à jour |
| Quitter l'app | Le service continue → notification toujours visible |
| Rouvrir l'app | Le temps affiché est synchronisé avec le service |
| Clic **RÉINITIALISER** | Le chrono repart de 00:00 |
| Clic **ARRÊTER** | Service arrêté, notification supprimée, affichage 00:00 |
| Clic "Arrêter" dans la notification | Même résultat que le bouton ARRÊTER |

---

## 📖 Concepts clés expliqués

### Foreground Service
Obligatoire depuis Android 8.0 (API 26) pour les services longue durée. Il doit afficher une notification persistante visible par l'utilisateur.

```java
startForeground(NOTIFICATION_ID, creerNotification());
```

### Bound Service
Permet à l'Activity de récupérer l'instance du service et d'appeler ses méthodes directement. Utilise un `Binder` et une `ServiceConnection`.

```java
ChronometreService.LocalBinder binder = (ChronometreService.LocalBinder) service;
chronometreService = binder.getService();
```

### START_STICKY
Le service redémarre automatiquement si le système Android le tue pour libérer de la mémoire.

### Callback d'interface
Permet de mettre à jour le `TextView` en temps réel depuis le thread du service vers le thread principal :

```java
mainHandler.post(() -> callback.onTempsUpdate(secondes));
```

---

## ⚠️ Points importants Android

| Problème | Solution appliquée |
|---|---|
| Android 8+ : Foreground obligatoire | `startForegroundService()` + `startForeground()` |
| Android 13+ : Permission notification | `POST_NOTIFICATIONS` demandée au runtime |
| Android 14+ : Type de service requis | `foregroundServiceType="dataSync"` dans le manifest |
| Fuite mémoire | `unbindService()` dans `onStop()`, callback mis à null |

---

## 📦 APK

Pour générer l'APK vous-même :
```
Build → Build Bundle(s) / APK(s) → Build APK(s)
```
L'APK sera dans : `app/build/outputs/apk/debug/app-debug.apk`

---

