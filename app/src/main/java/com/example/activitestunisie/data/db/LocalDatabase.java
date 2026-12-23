package com.example.activitestunisie.data.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Base de données 100 % locale (SQLite) de l'application Activités Tunisie.
 * Version 3 : Référentiel complet des 24 gouvernorats avec 4 à 5 délégations par gouvernorat.
 */
public class LocalDatabase extends SQLiteOpenHelper {
    /**
     * true  : charge les données de démonstration (organisations, activités, réservations...).
     * false : charge seulement les référentiels (gouvernorats, délégations, catégories).
     */
    private static final boolean SEED_DEMO_DATA = true;

    private static final String NAME = "activites_tunisie_sqlite.db";
    private static final int VERSION = 3; // v3 : 4 à 5 délégations par gouvernorat
    private static LocalDatabase instance;

    public static synchronized LocalDatabase getInstance(Context context) {
        if (instance == null) instance = new LocalDatabase(context.getApplicationContext());
        return instance;
    }

    private LocalDatabase(Context context) {
        super(context, NAME, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    // ---------------------------------------------------------------- mots de passe
    public static String hashPassword(String password) {
        byte[] salt = new byte[8];
        new SecureRandom().nextBytes(salt);
        String saltHex = toHex(salt);
        return saltHex + "$" + sha256(saltHex + password);
    }

    public static boolean verifyPassword(String password, String stored) {
        if (stored == null || !stored.contains("$")) return false;
        String[] parts = stored.split("\\$", 2);
        return sha256(parts[0] + password).equals(parts[1]);
    }

    private static String sha256(String s) {
        try {
            return toHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8")));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static String toHex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    // ---------------------------------------------------------------- schéma
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE gouvernorats (id INTEGER PRIMARY KEY, nom TEXT NOT NULL UNIQUE, latitude REAL NOT NULL, longitude REAL NOT NULL)");
        db.execSQL("CREATE TABLE delegations (id INTEGER PRIMARY KEY, gouvernorat_id INTEGER NOT NULL REFERENCES gouvernorats(id), nom TEXT NOT NULL)");
        db.execSQL("CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT, nom TEXT NOT NULL UNIQUE, description TEXT)");
        db.execSQL("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, nom_complet TEXT NOT NULL, email TEXT NOT NULL UNIQUE, " +
                "password_hash TEXT NOT NULL, telephone TEXT NOT NULL, role TEXT NOT NULL, photo TEXT)");
        db.execSQL("CREATE TABLE organisations (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE, " +
                "nom TEXT NOT NULL, type TEXT NOT NULL, presentation TEXT, email_pro TEXT NOT NULL, telephone_pro TEXT NOT NULL, adresse TEXT NOT NULL, " +
                "gouvernorat_id INTEGER NOT NULL REFERENCES gouvernorats(id), delegation_id INTEGER, latitude REAL, longitude REAL, " +
                "logo TEXT, verifie INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE activites (id INTEGER PRIMARY KEY AUTOINCREMENT, organisation_id INTEGER NOT NULL REFERENCES organisations(id) ON DELETE CASCADE, " +
                "categorie_id INTEGER NOT NULL REFERENCES categories(id), titre TEXT NOT NULL, description TEXT, gouvernorat_id INTEGER NOT NULL REFERENCES gouvernorats(id), " +
                "delegation_id INTEGER, adresse TEXT, lien_acces TEXT, date_debut TEXT, date_fin TEXT, heure_debut TEXT, duree_heures REAL DEFAULT 1, " +
                "prix REAL NOT NULL DEFAULT 0, modalite_paiement TEXT, capacite INTEGER NOT NULL DEFAULT 1, places_reservees INTEGER NOT NULL DEFAULT 0, " +
                "format TEXT NOT NULL DEFAULT 'presentiel', image TEXT, latitude REAL, longitude REAL, statut TEXT NOT NULL DEFAULT 'brouillon', " +
                "created_at TEXT, CHECK (places_reservees <= capacite))");
        db.execSQL("CREATE TABLE activite_images (id INTEGER PRIMARY KEY AUTOINCREMENT, activite_id INTEGER NOT NULL REFERENCES activites(id) ON DELETE CASCADE, url TEXT NOT NULL)");
        db.execSQL("CREATE TABLE favoris (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, " +
                "activite_id INTEGER NOT NULL REFERENCES activites(id) ON DELETE CASCADE, UNIQUE(user_id, activite_id))");
        db.execSQL("CREATE TABLE reservations (id INTEGER PRIMARY KEY AUTOINCREMENT, activite_id INTEGER NOT NULL REFERENCES activites(id) ON DELETE CASCADE, " +
                "user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, nb_places INTEGER NOT NULL DEFAULT 1 CHECK (nb_places >= 1), " +
                "statut TEXT NOT NULL DEFAULT 'confirmee', statut_paiement TEXT NOT NULL DEFAULT 'non_applicable', created_at TEXT)");
        db.execSQL("CREATE UNIQUE INDEX uq_resa_active ON reservations(activite_id, user_id) WHERE statut = 'confirmee'");
        db.execSQL("CREATE TABLE notifications (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, " +
                "type TEXT NOT NULL, message TEXT NOT NULL, activite_id INTEGER, lue INTEGER NOT NULL DEFAULT 0, created_at TEXT)");
        seed(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        String[] tables = {"notifications", "reservations", "favoris", "activite_images", "activites", "organisations", "users", "categories", "delegations", "gouvernorats"};
        for (String t : tables) db.execSQL("DROP TABLE IF EXISTS " + t);
        onCreate(db);
    }

    // ---------------------------------------------------------------- données de départ
    private static void ins(SQLiteDatabase db, String table, Object... kv) {
        ContentValues cv = new ContentValues();
        for (int i = 0; i < kv.length; i += 2) {
            String k = (String) kv[i];
            Object v = kv[i + 1];
            if (v == null) cv.putNull(k);
            else if (v instanceof Integer) cv.put(k, (Integer) v);
            else if (v instanceof Double) cv.put(k, (Double) v);
            else cv.put(k, v.toString());
        }
        db.insertOrThrow(table, null, cv);
    }

    private static String day(int offset) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, offset);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    private static String nowStr() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Calendar.getInstance().getTime());
    }

    private static final Object[][] ORGS = {
            {1, 2, "Centre InnoForm", "centre", "Centre de formation en informatique et gestion.", "contact@innoform.tn", "71000001", "12 Rue de la Liberté, Tunis", 1, 1, 36.8019, 10.1789},
            {2, 3, "Association Les Arts du Sud", "association", "Association culturelle et artistique du sud.", "arts@sud.tn", "74000002", "Avenue Habib Bourguiba, Sfax", 15, 71, 34.7398, 10.7600},
            {3, 4, "Club Sport et Santé Sousse", "club", "Club de sport, yoga et danse à Sousse.", "club@sportsante.tn", "73000003", "Boulevard de la Corniche, Sousse", 12, 56, 35.8288, 10.6405},
            {4, 5, "Heritage Tours Kairouan", "agence", "Agence de visites culturelles à Kairouan.", "info@heritage.tn", "77000004", "Place de la Grande Mosquée, Kairouan", 16, 76, 35.6820, 10.0993},
            {5, 9, "Agence Digital Ariana", "agence", "Formations en marketing digital.", "contact@digital-ariana.tn", "71000005", "Avenue de la République, Ariana", 2, 6, 36.8601, 10.1934},
            {6, 10, "Association Oasis et Patrimoine", "association", "Valorisation du patrimoine de Tozeur.", "oasis@tozeur.tn", "76000006", "Avenue Abou El Kacem Chebbi, Tozeur", 23, 111, 33.9197, 8.1335},
            {7, 11, "Association Patrimoine de Djerba", "association", "Expositions et traditions de l'île de Djerba.", "contact@djerba-patrimoine.tn", "75000007", "Place Farhat Hached, Houmt Souk, Djerba", 20, 96, 33.8756, 10.8575},
            {8, 12, "Hammamet Événements", "agence", "Rencontres et journées associatives.", "info@hammamet-events.tn", "72000008", "Avenue des Nations Unies, Hammamet", 5, 22, 36.4000, 10.6167},
            {9, 13, "Club Randonnée Zaghouan", "club", "Randonnées guidées autour de Zaghouan.", "club@rando-zaghouan.tn", "72000009", "Place du village, Zaghouan", 6, 26, 36.4029, 10.1429},
            {10, 14, "Association Jeunes Entrepreneurs", "association", "Conférences et rencontres sur l'entrepreneuriat.", "contact@jeunes-entrepreneurs.tn", "71000010", "Avenue Habib Bourguiba, La Marsa", 1, 3, 36.8782, 10.3247}
    };

    private static void act(SQLiteDatabase db, int id, int orgId, int cat, String titre, String desc, String lien,
                            int startOff, int endOff, String heure, double dureeH, double prix, String modalite,
                            int cap, String format, String statut) {
        Object[] o = ORGS[orgId - 1];
        boolean enLigne = "en_ligne".equals(format);
        ins(db, "activites", "id", id, "organisation_id", orgId, "categorie_id", cat, "titre", titre, "description", desc,
                "gouvernorat_id", o[8], "delegation_id", o[9], "adresse", enLigne ? null : o[7], "lien_acces", lien,
                "date_debut", day(startOff), "date_fin", day(endOff), "heure_debut", heure, "duree_heures", dureeH,
                "prix", prix, "modalite_paiement", modalite, "capacite", cap, "places_reservees", 0, "format", format,
                "latitude", enLigne ? null : o[10], "longitude", enLigne ? null : o[11], "statut", statut, "created_at", nowStr());
    }

    private void seed(SQLiteDatabase db) {
        // ---- 24 Gouvernorats de Tunisie ----
        Object[][] g = {
                {1, "Tunis", 36.8065, 10.1815}, {2, "Ariana", 36.8665, 10.1647}, {3, "Ben Arous", 36.7531, 10.2189},
                {4, "Manouba", 36.8101, 10.0863}, {5, "Nabeul", 36.4561, 10.7376}, {6, "Zaghouan", 36.4029, 10.1429},
                {7, "Bizerte", 37.2744, 9.8739}, {8, "Béja", 36.7256, 9.1817}, {9, "Jendouba", 36.5011, 8.7802},
                {10, "Le Kef", 36.1822, 8.7148}, {11, "Siliana", 36.0850, 9.3708}, {12, "Sousse", 35.8256, 10.6084},
                {13, "Monastir", 35.7643, 10.8113}, {14, "Mahdia", 35.5047, 11.0622}, {15, "Sfax", 34.7406, 10.7603},
                {16, "Kairouan", 35.6781, 10.0963}, {17, "Kasserine", 35.1676, 8.8365}, {18, "Sidi Bouzid", 35.0382, 9.4849},
                {19, "Gabès", 33.8815, 10.0982}, {20, "Médenine", 33.3549, 10.5055}, {21, "Tataouine", 32.9297, 10.4518},
                {22, "Gafsa", 34.4250, 8.7842}, {23, "Tozeur", 33.9197, 8.1335}, {24, "Kébili", 33.7044, 8.9690}};
        for (Object[] r : g) ins(db, "gouvernorats", "id", r[0], "nom", r[1], "latitude", r[2], "longitude", r[3]);

        // ---- 4 à 5 Délégations par Gouvernorat (120 délégations réelles) ----
        Object[][] d = {
                // 1. Tunis
                {1, 1, "Tunis Médina"}, {2, 1, "Le Bardo"}, {3, 1, "La Marsa"}, {4, 1, "El Menzah"}, {5, 1, "Carthage"},
                // 2. Ariana
                {6, 2, "Ariana Ville"}, {7, 2, "Raoued"}, {8, 2, "La Soukra"}, {9, 2, "Mnihla"}, {10, 2, "Kalâat el-Andalous"},
                // 3. Ben Arous
                {11, 3, "Ben Arous"}, {12, 3, "Radès"}, {13, 3, "Ezzahra"}, {14, 3, "Hammam Lif"}, {15, 3, "Mégrine"},
                // 4. Manouba
                {16, 4, "Manouba"}, {17, 4, "Den Den"}, {18, 4, "Oued Ellil"}, {19, 4, "Tébourba"}, {20, 4, "Mornaguia"},
                // 5. Nabeul
                {21, 5, "Nabeul"}, {22, 5, "Hammamet"}, {23, 5, "Kélibia"}, {24, 5, "Grombalia"}, {25, 5, "Korba"},
                // 6. Zaghouan
                {26, 6, "Zaghouan"}, {27, 6, "Zriba"}, {28, 6, "El Fahs"}, {29, 6, "Nadhour"}, {30, 6, "Bir Mcherga"},
                // 7. Bizerte
                {31, 7, "Bizerte Nord"}, {32, 7, "Bizerte Sud"}, {33, 7, "Menzel Bourguiba"}, {34, 7, "Ras Jebel"}, {35, 7, "Ghar El Melh"},
                // 8. Béja
                {36, 8, "Béja Nord"}, {37, 8, "Béja Sud"}, {38, 8, "Testour"}, {39, 8, "Medjez El Bab"}, {40, 8, "Amdoun"},
                // 9. Jendouba
                {41, 9, "Jendouba"}, {42, 9, "Tabarka"}, {43, 9, "Aïn Draham"}, {44, 9, "Ghardimaou"}, {45, 9, "Bou Salem"},
                // 10. Le Kef
                {46, 10, "Le Kef Est"}, {47, 10, "Le Kef Ouest"}, {48, 10, "Dahmani"}, {49, 10, "Tajerouine"}, {50, 10, "Sakiet Sidi Youssef"},
                // 11. Siliana
                {51, 11, "Siliana Nord"}, {52, 11, "Siliana Sud"}, {53, 11, "Bou Arada"}, {54, 11, "Makthar"}, {55, 11, "Gaâfour"},
                // 12. Sousse
                {56, 12, "Sousse Médina"}, {57, 12, "Hammam Sousse"}, {58, 12, "Sousse Riadh"}, {59, 12, "Sousse Jaouhara"}, {60, 12, "Akouda"},
                // 13. Monastir
                {61, 13, "Monastir"}, {62, 13, "Ksar Hellal"}, {63, 13, "Moknine"}, {64, 13, "Téboulba"}, {65, 13, "Jemmal"},
                // 14. Mahdia
                {66, 14, "Mahdia"}, {67, 14, "Ksour Essef"}, {68, 14, "El Jem"}, {69, 14, "Chebba"}, {70, 14, "Bou Merdes"},
                // 15. Sfax
                {71, 15, "Sfax Ville"}, {72, 15, "Sfax Sud"}, {73, 15, "Sfax Nord"}, {74, 15, "Sakiet Ezzit"}, {75, 15, "Sakiet Eddaïer"},
                // 16. Kairouan
                {76, 16, "Kairouan Nord"}, {77, 16, "Kairouan Sud"}, {78, 16, "Bou Hajla"}, {79, 16, "Sbikha"}, {80, 16, "Haffouz"},
                // 17. Kasserine
                {81, 17, "Kasserine Nord"}, {82, 17, "Kasserine Sud"}, {83, 17, "Sbeïtla"}, {84, 17, "Thala"}, {85, 17, "Fériana"},
                // 18. Sidi Bouzid
                {86, 18, "Sidi Bouzid Est"}, {87, 18, "Sidi Bouzid Ouest"}, {88, 18, "Regueb"}, {89, 18, "Meknassy"}, {90, 18, "Jilma"},
                // 19. Gabès
                {91, 19, "Gabès Ville"}, {92, 19, "Gabès Sud"}, {93, 19, "Gabès Ouest"}, {94, 19, "El Hamma"}, {95, 19, "Matmata"},
                // 20. Médenine
                {96, 20, "Djerba Houmt Souk"}, {97, 20, "Djerba Midoun"}, {98, 20, "Médenine Nord"}, {99, 20, "Zarzis"}, {100, 20, "Ben Guerdane"},
                // 21. Tataouine
                {101, 21, "Tataouine Nord"}, {102, 21, "Tataouine Sud"}, {103, 21, "Ghomrassen"}, {104, 21, "Remada"}, {105, 21, "Smâr"},
                // 22. Gafsa
                {106, 22, "Gafsa Nord"}, {107, 22, "Gafsa Sud"}, {108, 22, "El Ksar"}, {109, 22, "Métlaoui"}, {110, 22, "Redeyef"},
                // 23. Tozeur
                {111, 23, "Tozeur"}, {112, 23, "Nefta"}, {113, 23, "Degache"}, {114, 23, "Hazoua"}, {115, 23, "Tameghza"},
                // 24. Kébili
                {116, 24, "Kébili Nord"}, {117, 24, "Kébili Sud"}, {118, 24, "Douz Nord"}, {119, 24, "Douz Sud"}, {120, 24, "Souk Lahad"}
        };
        for (Object[] r : d) ins(db, "delegations", "id", r[0], "gouvernorat_id", r[1], "nom", r[2]);

        // ---- Catégories ----
        ins(db, "categories", "id", 1, "nom", "Formations professionnelles", "description", "Informatique, gestion, marketing, entrepreneuriat, langues");
        ins(db, "categories", "id", 2, "nom", "Art et artisanat", "description", "Calligraphie, peinture, poterie, photographie, couture");
        ins(db, "categories", "id", 3, "nom", "Loisirs et divertissement", "description", "Échecs, jeux de société, clubs de lecture, ateliers culinaires");
        ins(db, "categories", "id", 4, "nom", "Culture et patrimoine", "description", "Visites culturelles, histoire, expositions, traditions");
        ins(db, "categories", "id", 5, "nom", "Sport et bien-être", "description", "Yoga, fitness, randonnée, danse");
        ins(db, "categories", "id", 6, "nom", "Événements et rencontres", "description", "Conférences, séminaires, portes ouvertes");

        if (!SEED_DEMO_DATA) return;

        // ---- Comptes de démonstration (mot de passe Test1234!) ----
        String[][] users = {
                {"2", "Sami Ben Ali", "org1@activites.tn", "21111111", "organisateur"},
                {"3", "Leila Trabelsi", "org2@activites.tn", "22222222", "organisateur"},
                {"4", "Karim Jaziri", "org3@activites.tn", "23333333", "organisateur"},
                {"5", "Nour Hamdi", "org4@activites.tn", "24444444", "organisateur"},
                {"6", "Amine Gharbi", "amine@test.tn", "25555555", "participant"},
                {"7", "Salma Mejri", "salma@test.tn", "26666666", "participant"},
                {"8", "Yassine Kooli", "yassine@test.tn", "27777777", "participant"},
                {"9", "Rania Cherif", "org5@activites.tn", "28888881", "organisateur"},
                {"10", "Mehdi Naceur", "org6@activites.tn", "28888882", "organisateur"},
                {"11", "Hela Zouari", "org7@activites.tn", "28888883", "organisateur"},
                {"12", "Walid Ferchichi", "org8@activites.tn", "28888884", "organisateur"},
                {"13", "Ines Bouzid", "org9@activites.tn", "28888885", "organisateur"},
                {"14", "Omar Ben Salah", "org10@activites.tn", "28888886", "organisateur"}};
        for (String[] u : users) {
            ins(db, "users", "id", Integer.parseInt(u[0]), "nom_complet", u[1], "email", u[2],
                    "password_hash", hashPassword("Test1234!"), "telephone", u[3], "role", u[4]);
        }

        for (Object[] o : ORGS) {
            ins(db, "organisations", "id", o[0], "user_id", o[1], "nom", o[2], "type", o[3], "presentation", o[4],
                    "email_pro", o[5], "telephone_pro", o[6], "adresse", o[7], "gouvernorat_id", o[8], "delegation_id", o[9],
                    "latitude", o[10], "longitude", o[11], "verifie", 1);
        }

        // ---- 21 activités : chacune est à l'adresse de son organisation ----
        String sur = "Paiement sur place";
        act(db, 1, 1, 1, "Développement web avec HTML, CSS et JavaScript", "Formation intensive pour créer un site web complet.", null, 10, 12, "09:00:00", 21, 150, "Paiement sur place en espèces", 25, "presentiel", "publiee");
        act(db, 2, 1, 1, "Introduction à Python et analyse de données", "Bases de Python, pandas et visualisation.", "https://meet.example.com/python", 18, 20, "14:00:00", 15, 120, sur, 20, "hybride", "publiee");
        act(db, 3, 1, 1, "Comptabilité pour entrepreneurs", "Comprendre les bases de la comptabilité d'une PME.", "https://meet.example.com/compta", 32, 32, "18:00:00", 3, 0, null, 50, "en_ligne", "publiee");
        act(db, 4, 5, 1, "Marketing digital et réseaux sociaux", "Stratégie de contenu et publicité en ligne.", null, 39, 41, "09:30:00", 18, 180, sur, 15, "presentiel", "publiee");
        act(db, 5, 1, 1, "Atelier CV et entretien d'embauche (complet)", "Préparer son CV et réussir ses entretiens.", null, 24, 24, "10:00:00", 3, 0, null, 20, "presentiel", "publiee");
        act(db, 6, 2, 2, "Calligraphie arabe pour débutants", "Initiation aux styles Naskh et Thuluth.", null, 14, 35, "16:00:00", 12, 60, sur, 12, "presentiel", "publiee");
        act(db, 7, 2, 2, "Atelier de poterie traditionnelle", "Modelage et cuisson de pièces en argile.", null, 43, 43, "10:00:00", 4, 40, sur, 10, "presentiel", "publiee");
        act(db, 8, 2, 2, "Photographie de rue", "Sortie photo et techniques de composition.", null, 29, 29, "08:30:00", 5, 25, sur, 15, "presentiel", "publiee");
        act(db, 9, 2, 3, "Club de lecture : romans maghrébins", "Rencontre mensuelle autour d'un roman.", null, 49, 49, "17:00:00", 2, 0, null, 30, "presentiel", "publiee");
        act(db, 10, 2, 3, "Tournoi d'échecs amical", "Tournoi ouvert à tous les niveaux.", null, 63, 63, "09:00:00", 7, 10, sur, 40, "presentiel", "publiee");
        act(db, 11, 3, 5, "Yoga au lever du soleil", "Séance de yoga face à la mer.", null, 17, 17, "07:00:00", 2, 15, sur, 20, "presentiel", "publiee");
        act(db, 12, 9, 5, "Randonnée au Jebel Zaghouan", "Randonnée guidée de niveau intermédiaire.", null, 36, 36, "07:30:00", 6, 20, sur, 25, "presentiel", "publiee");
        act(db, 13, 3, 5, "Cours de danse orientale", "Cours collectif pour débutantes et débutants.", null, 26, 85, "19:00:00", 16, 80, sur, 18, "presentiel", "publiee");
        act(db, 14, 3, 5, "Fitness en ligne : séance découverte", "Séance de remise en forme à la maison.", "https://meet.example.com/fitness", 21, 21, "18:30:00", 1, 0, null, 100, "en_ligne", "publiee");
        act(db, 15, 4, 4, "Visite guidée de la Grande Mosquée de Kairouan", "Histoire et architecture du monument.", null, 30, 30, "10:00:00", 3, 10, sur, 30, "presentiel", "publiee");
        act(db, 16, 6, 4, "Découverte des traditions de Tozeur", "Journée patrimoine : médina, oasis et artisanat.", null, 48, 49, "08:00:00", 16, 90, sur, 20, "presentiel", "publiee");
        act(db, 17, 7, 4, "Exposition sur le patrimoine de Djerba", "Exposition de photos et d'objets anciens.", null, 58, 67, "10:00:00", 40, 0, null, 200, "presentiel", "publiee");
        act(db, 18, 10, 6, "Conférence : Jeunes et entrepreneuriat", "Conférence avec des entrepreneurs tunisiens.", "https://meet.example.com/conference", 56, 56, "15:00:00", 3, 0, null, 150, "hybride", "publiee");
        act(db, 19, 8, 6, "Journée portes ouvertes des associations", "Rencontre entre associations et public.", null, 84, 84, "09:00:00", 8, 0, null, 300, "presentiel", "publiee");
        act(db, 20, 1, 1, "Initiation à Excel (terminée)", "Session passée, sert à tester le statut « terminée ».", null, -40, -40, "09:00:00", 6, 30, sur, 20, "presentiel", "publiee");
        act(db, 21, 2, 2, "Brouillon : atelier de couture", "Activité non publiée, sert à tester le brouillon.", null, 100, 100, "10:00:00", 4, 30, sur, 10, "presentiel", "brouillon");

        Object[][] r = {
                {1, 6, 2, "confirmee", "en_attente"}, {1, 7, 1, "confirmee", "paye"}, {3, 6, 1, "confirmee", "non_applicable"},
                {5, 6, 1, "confirmee", "non_applicable"}, {5, 7, 1, "confirmee", "non_applicable"}, {6, 8, 1, "confirmee", "en_attente"},
                {11, 7, 2, "confirmee", "en_attente"}, {15, 8, 1, "annulee", "en_attente"}, {20, 6, 1, "confirmee", "paye"}};
        for (Object[] x : r) {
            ins(db, "reservations", "activite_id", x[0], "user_id", x[1], "nb_places", x[2], "statut", x[3], "statut_paiement", x[4], "created_at", nowStr());
        }
        db.execSQL("UPDATE activites SET places_reservees = COALESCE((SELECT SUM(nb_places) FROM reservations r " +
                "WHERE r.activite_id = activites.id AND r.statut = 'confirmee'), 0)");

        ins(db, "favoris", "user_id", 6, "activite_id", 6);
        ins(db, "favoris", "user_id", 6, "activite_id", 15);
        ins(db, "favoris", "user_id", 7, "activite_id", 1);
        ins(db, "favoris", "user_id", 8, "activite_id", 11);

        ins(db, "notifications", "user_id", 6, "type", "confirmation", "message", "Votre réservation pour « Développement web avec HTML, CSS et JavaScript » est confirmée.", "activite_id", 1, "created_at", nowStr());
        ins(db, "notifications", "user_id", 2, "type", "nouvelle_reservation", "message", "Nouvelle réservation (2 places) pour « Développement web avec HTML, CSS et JavaScript ».", "activite_id", 1, "created_at", nowStr());
    }
}
