# 🇹🇳 Application Android « Activités Tunisie »

> **Projet Universitaire de Programmation Mobile Android**  
> Application native en **Java + XML** (Android Studio)  
> **Thématique** : Marketplace d'activités, formations, ateliers, loisirs, culture, sport et événements dans les 24 gouvernorats de Tunisie.

---

## 📌 1. Présentation du Projet

**« Activités Tunisie »** est une plateforme mobile mettant en relation des **organisateurs** (associations, centres de formation, clubs, agences) et des **participants** à travers les 24 gouvernorats et 120 délégations de Tunisie.

### 🛠️ Fiche Technique & Technologies Utilisées
- **Langage & UI** : Java 17 + XML (aucun Kotlin, aucun Jetpack Compose).
- **Compatibilité** : `minSdk 24` (Android 7.0) | `targetSdk 35` / `compileSdk 35` (Android 15).
- **Architecture** : MVVM léger avec ViewBinding, Repository central et callbacks asynchrones.
- **Reseau & Backend** : Retrofit 2 + OkHttp 4 avec `CookieJar` persistant (`PHPSESSID`) vers backend PHP/MySQL (`api.php`).
- **Base de Données Locale** : SQLite (`LocalDatabase.java` v3 - `activites_tunisie_sqlite.db`) avec chiffrement des mots de passe (SHA-256 + sel).
- **Services Google & AndroidX** :
  - **GPS & Géolocalisation** : Google Play Services Location (`FusedLocationProviderClient`).
  - **Chargement d'images** : Glide 4.
  - **Tâches d'arrière-plan** : AndroidX WorkManager (`NotificationWorker`) pour les rappels automatiques.
  - **Material Design 3** : Thème DayNight (Mode Clair et Sombre), `MaterialCardView`, `LinearProgressIndicator`, `CircularProgressIndicator`, `MaterialDatePicker`, `MaterialTimePicker`.

---

## 🔄 2. Mode de Fonctionnement Hybride (Online & Offline Sync)

L'application repose sur une **architecture hybride résiliente** (`AppRepository.java`) :

1. **Mode Connecté (Online - Backend PHP/MySQL distant)** :
   - Les requêtes sont transmises au serveur distant `api.php` via Retrofit.
   - Les réponses réussies mettent à jour en arrière-plan la base de données locale SQLite.
   - La session utilisateur (`PHPSESSID`) est conservée de manière transparente à travers l'application.

2. **Mode Hors Ligne (Offline - Base SQLite Locale)** :
   - En cas d'absence de réseau ou d'indisponibilité du serveur, l'application bascule automatiquement et de façon transparente sur la base SQLite locale.
   - **Règle de cohérence « Une adresse par organisation »** : Chaque organisation possède une adresse unique (gouvernorat, délégation, adresse, coordonnées GPS). Toutes ses activités en présentiel ou hybride en héritent automatiquement.

---

## 👥 3. Comptes de Test Pré-Configurés (Mot de passe pour tous : `Test1234!`)

| Rôle | Adresse E-mail | Organisation / Description |
|---|---|---|
| **Participant** | `amine@test.tn` | Compte participant avec réservations et favoris |
| **Participant** | `salma@test.tn` | Compte participant secondaire |
| **Participant** | `yassine@test.tn` | Compte participant tertiaire |
| **Organisateur** | `org1@activites.tn` | Centre InnoForm (Tunis) |
| **Organisateur** | `org2@activites.tn` | Association Les Arts du Sud (Sfax) |
| **Organisateur** | `org3@activites.tn` | Club Sport et Santé (Sousse) |
| **Organisateur** | `org4@activites.tn` | Heritage Tours Kairouan (Kairouan) |
| **Organisateurs** | `org5@activites.tn` à `org10@activites.tn` | Agences, clubs et associations diverses |
| **Administrateur** | `admin@activites.tn` | Administrateur système (Gestion des catégories) |

---

## 💯 4. Grille d'Évaluation & Barème Détaillé (`progmob.pdf`)

L'application respecte la totalité des exigences du barème (**100 points essentiels + 20 points bonus = 120 / 120**) :

### 1. Fonctionnalités Essentielles (100 Points)

| Critère du Barème | Pts | Statut | Détails de l'Implémentation |
|---|:---:|:---:|---|
| **1.1 Environnement & Projet** | **5** | | |
| • Installation & Configuration de l'environnement | 2 | **RÉALISÉ** | Projet configuré sous Android Studio avec Java 17 + Gradle. |
| • Arborescence du projet | 3 | **RÉALISÉ** | Organisation stricte par couches (`ui/`, `data/api`, `data/db`, `data/model`, `data/repository`, `util`). |
| **1.2 Interfaces & Navigation** | **20** | | |
| • Structure des interfaces & Layouts | 10 | **RÉALISÉ** | Utilisation de `ConstraintLayout`, `CoordinatorLayout`, `NestedScrollView`, `MaterialCardView`, `RecyclerView`, `TabLayout`. |
| • Navigation fluide & Logique entre écrans | 5 | **RÉALISÉ** | Navigation par `BottomNavigationView` adaptatif selon le rôle. Protection du cycle de vie via `isViewAvailable()`. |
| • Connexion & Inscription fonctionnelles | 5 | **RÉALISÉ** | `AuthActivity` avec sélecteur de rôle (Participant / Organisateur), champs d'organisation dynamiques et jauge de mot de passe. |
| **1.3 Fonctionnalités Principales** | **25** | | |
| • Implémentation des fonctionnalités métier | 15 | **RÉALISÉ** | Marketplace : consultation catalogue, recherche, fiche détail, réservation de places, publication et gestion d'activités. |
| • Gestion des rôles et privilèges | 5 | **RÉALISÉ** | Distinctions strictes entre `participant`, `organisateur` et `admin` (menus, privilèges et écrans personnalisés). |
| • Persistance des données SQLite | 5 | **RÉALISÉ** | `LocalDatabase.java` v3 (24 gouvernorats, 120 délégations, catégories, utilisateurs, activités, favoris, réservations). |
| **1.4 Widgets Spéciaux** | **20** | | |
| • Utilisation correcte et fonctionnelle du Timer | 10 | **RÉALISÉ** | `CountDownTimer` dynamique sur la fiche détail, décompte temps réel 1s dans *Mes Réservations*, `Handler` répétitif 60s dans `MainActivity`. |
| • ProgressBar & Visualisation de progrès | 10 | **RÉALISÉ** | `pbLoading` sur tous les écrans, `LinearProgressIndicator` pour la force du mot de passe et le taux de remplissage des places, `CircularProgressIndicator` pour le tableau de bord organisateur. |
| **1.5 Backend Distant & Synchronisation** | **20** | | |
| • Connexion Backend PHP/MySQL | 10 | **RÉALISÉ** | Retrofit 2 + OkHttp 4 (`ApiClient.java`) communiquant avec `api.php`, avec gestion des cookies de session `PHPSESSID`. |
| • Synchronisation Réseau / SQLite local | 10 | **RÉALISÉ** | Mode hybride dans `AppRepository.java` : requêtes en priorité vers `api.php`, mise à jour SQLite locale et secours hors ligne. |
| **1.6 Données Utilisateur** | **10** | | |
| • Stockage & Récupération des données profil | 5 | **RÉALISÉ** | `ProfilFragment.java` (modification profil, changement mot de passe, préférence Mode Sombre, photo de profil, `SessionManager`). |
| • Présentation organisée (Tri & Filtres) | 5 | **RÉALISÉ** | `FilterBottomSheetFragment` (filtrage par prix, format, gouvernorat, délégation, places disponibles, tri par date/prix/distance). |

---

### 2. Fonctionnalités Avancées (Bonus : 20 Points)

| Critère Bonus | Pts | Statut | Détails de l'Implémentation |
|---|:---:|:---:|---|
| **2.1 Fonctionnalités Supplémentaires** | **10** | | |
| • Géolocalisation GPS | 5 | **RÉALISÉ** | `FusedLocationProviderClient`, switch « Autour de moi », slider de rayon (km), calcul de distance Haversine en km et tri par proximité. |
| • Intents Implicites | 5 | **RÉALISÉ** | Appeler (`ACTION_DIAL`), E-mail (`ACTION_SENDTO`), Itinéraire Google Maps (`geo:`), Cours en ligne (`ACTION_VIEW`), Partager (`ACTION_SEND`). |
| **2.2 Multimédia & Notifications** | **10** | | |
| • Fonctionnalités Multimédias | 5 | **RÉALISÉ** | Choix d'illustration d'activité ou photo de profil via **Galerie** (`GetContent`) ou prise directe avec **Caméra** (`TakePicture` avec `FileProvider`). |
| • Notifications Locales & Rappels | 5 | **RÉALISÉ** | Canal de notification Android 13+ (`POST_NOTIFICATIONS`), rappels 24 h avant événement et alertes système gérés par `WorkManager` (`NotificationWorker.java`). |

---

## 📂 5. Arborescence du Code Source

```
app/src/main/java/com/example/activitestunisie/
 ├── data/
 │    ├── api/
 │    │    ├── ApiClient.java               # Configuration Retrofit + OkHttp
 │    │    ├── ApiService.java              # Interface de l'API PHP (api.php)
 │    │    └── PersistentCookieJar.java     # Gestionnaire de cookies de session
 │    ├── db/
 │    │    └── LocalDatabase.java           # Base SQLite locale v3 (Référentiel 120 délégations + Seed)
 │    ├── model/                            # Modèles de données (User, Activite, Organisation, etc.)
 │    └── repository/
 │         ├── AppRepository.java           # Repository Hybride (Online Retrofit / Offline SQLite)
 │         └── ResultCallback.java          # Callback asynchrone générique
 ├── ui/
 │    ├── admin/ (AdminActivity.java)
 │    ├── auth/ (SplashActivity.java, AuthActivity.java)
 │    ├── catalogue/ (CatalogueFragment.java, FilterBottomSheetFragment.java, Adapters)
 │    ├── detail/ (DetailActivity.java)
 │    ├── favoris/ (FavorisFragment.java)
 │    ├── notifications/ (NotificationsFragment.java, NotificationAdapter.java)
 │    ├── organisateur/ (OrgDashboardFragment, OrgActivitesFragment, OrgSaveActiviteActivity, OrgParticipantsActivity)
 │    ├── profil/ (ProfilFragment.java)
 │    └── reservations/ (ReservationsFragment.java, ReservationAdapter.java)
 ├── util/
 │    ├── FormatUtils.java                  # Formattage dates, prix, durées et compte à rebours
 │    ├── GsonProvider.java                 # Parser Gson tolérant (booleans, dates, nulls)
 │    ├── NotificationWorker.java           # Worker d'arrière-plan pour les rappels 24 h
 │    └── SessionManager.java               # Gestionnaire de session SharedPreferences
 └── MainActivity.java                      # Activité principale et conteneur de navigation
```

---

## 🚀 6. Installation & Configuration

### A. Backend PHP / MySQL (Optionnel si exécuté en réseau)
1. Copier le contenu du dossier `backend/` dans le répertoire web local XAMPP/WAMP (ex: `C:\xampp\htdocs\activities_tunisie\`).
2. Importer le fichier `backend/database.sql` dans phpMyAdmin.
3. Vérifier l'adresse IP de votre ordinateur avec `ipconfig` (ex: `192.168.1.15`).

### B. Projet Android Studio
1. Ouvrir le projet dans Android Studio.
2. Dans `app/build.gradle.kts`, vérifier/adapter la variable `BASE_URL` :
   - Émulateur Android Studio : `"http://10.0.2.2/activities_tunisie/"`
   - Téléphone Physique (Wi-Fi) : `"http://<IP_DE_VOTRE_PC>/activities_tunisie/"`
3. Compiler et exécuter l'application (`Build > Rebuild Project` ou `Build APK`).

---

## 📍 7. Emplacement du fichier APK généré
Après compilation, le fichier APK exécutable se trouve sous :
```
app/build/outputs/apk/debug/app-debug.apk
```
