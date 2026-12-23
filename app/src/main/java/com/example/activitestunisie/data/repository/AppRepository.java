package com.example.activitestunisie.data.repository;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import com.example.activitestunisie.data.api.ApiClient;
import com.example.activitestunisie.data.api.ApiService;
import com.example.activitestunisie.data.db.LocalDatabase;
import com.example.activitestunisie.data.model.Activite;
import com.example.activitestunisie.data.model.Category;
import com.example.activitestunisie.data.model.Delegation;
import com.example.activitestunisie.data.model.Gouvernorat;
import com.example.activitestunisie.data.model.NotificationItem;
import com.example.activitestunisie.data.model.OrgDashboard;
import com.example.activitestunisie.data.model.OrgParticipant;
import com.example.activitestunisie.data.model.Organisation;
import com.example.activitestunisie.data.model.Reservation;
import com.example.activitestunisie.data.model.User;
import com.example.activitestunisie.util.FormatUtils;
import com.example.activitestunisie.util.GsonProvider;
import com.example.activitestunisie.util.SessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Repository Hybride : Synchronisation Réseau (PHP/MySQL) <-> Base de données Locale (SQLite).
 * Tente d'abord de communiquer avec le backend via Retrofit (api.php).
 * En cas de succès : met à jour la base SQLite locale.
 * En cas d'échec réseau : bascule de manière fluide sur la base SQLite locale (mode hors ligne).
 */
public class AppRepository {
    private static final int DELAI_MODIF_HEURES = 24;
    private static AppRepository instance;

    private final Context context;
    private final LocalDatabase helper;
    private final SessionManager session;
    private final Gson gson;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private AppRepository(Context context) {
        this.context = context.getApplicationContext();
        this.helper = LocalDatabase.getInstance(this.context);
        this.session = SessionManager.getInstance(this.context);
        this.gson = GsonProvider.getGson();
    }

    public static synchronized AppRepository getInstance(Context context) {
        if (instance == null) instance = new AppRepository(context.getApplicationContext());
        return instance;
    }

    private ApiService getApi() {
        return ApiClient.getApiService(context);
    }

    // ================================================================ infrastructure
    private interface Task<T> {
        T run() throws Exception;
    }

    private static class AppException extends Exception {
        AppException(String message) {
            super(message);
        }
    }

    private <T> void async(Task<T> task, ResultCallback<T> cb) {
        executor.execute(() -> {
            try {
                T result = task.run();
                main.post(() -> deliverSuccess(cb, result));
            } catch (AppException e) {
                String msg = e.getMessage();
                main.post(() -> deliverError(cb, msg));
            } catch (Exception e) {
                Log.e("AppRepository", "Erreur interne", e);
                String msg = "Erreur interne : " + e.getMessage();
                main.post(() -> deliverError(cb, msg));
            }
        });
    }

    private <T> void deliverSuccess(ResultCallback<T> cb, T result) {
        try {
            cb.onSuccess(result);
        } catch (RuntimeException e) {
            Log.w("AppRepository", "Callback ignorée (écran détruit) : " + e);
        }
    }

    private void deliverError(ResultCallback<?> cb, String msg) {
        try {
            cb.onError(msg);
        } catch (RuntimeException e) {
            Log.w("AppRepository", "Callback ignorée (écran détruit) : " + e);
        }
    }

    private User need(String role) throws AppException {
        User u = session.getUser();
        if (u == null) throw new AppException("Connexion requise");
        if (role != null && !role.equals(u.getRole()) && !"admin".equals(u.getRole())) {
            throw new AppException("Accès refusé pour ce rôle");
        }
        return u;
    }

    private static String cs(Cursor c, String col) {
        int i = c.getColumnIndexOrThrow(col);
        return c.isNull(i) ? null : c.getString(i);
    }

    private static int ci(Cursor c, String col) {
        return c.getInt(c.getColumnIndexOrThrow(col));
    }

    private static double cd(Cursor c, String col) {
        return c.getDouble(c.getColumnIndexOrThrow(col));
    }

    private static boolean cn(Cursor c, String col) {
        return c.isNull(c.getColumnIndexOrThrow(col));
    }

    private static String ms(Map<String, Object> m, String k) {
        Object o = m.get(k);
        if (o == null) return null;
        String s = o.toString().trim();
        return s.isEmpty() ? null : s;
    }

    private static Integer mi(Map<String, Object> m, String k) {
        Object o = m.get(k);
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).intValue();
        try {
            String s = o.toString().trim();
            return s.isEmpty() ? null : (int) Double.parseDouble(s.replace(',', '.'));
        } catch (Exception e) {
            return null;
        }
    }

    private static Double md(Map<String, Object> m, String k) {
        Object o = m.get(k);
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).doubleValue();
        try {
            String s = o.toString().trim();
            return s.isEmpty() ? null : Double.parseDouble(s.replace(',', '.'));
        } catch (Exception e) {
            return null;
        }
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().getTime());
    }

    private static String todayPlus(int days) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, days);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    private static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Calendar.getInstance().getTime());
    }

    private static boolean tooLate(String dateDebut, String heureDebut) {
        long start = FormatUtils.getStartTimestamp(dateDebut, heureDebut);
        return start - System.currentTimeMillis() < DELAI_MODIF_HEURES * 3600L * 1000L;
    }

    private static String statutAffiche(String statut, String dateFin, int cap, int res) {
        if ("brouillon".equals(statut) || "annulee".equals(statut)) return statut;
        if (dateFin != null && dateFin.compareTo(today()) < 0) return "terminee";
        if (res >= cap) return "complete";
        return "publiee";
    }

    private static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static int scalar(SQLiteDatabase db, String sql, String... args) {
        try (Cursor c = db.rawQuery(sql, args)) {
            return c.moveToFirst() && !c.isNull(0) ? c.getInt(0) : 0;
        }
    }

    private static void notif(SQLiteDatabase db, int userId, String type, String message, Integer activiteId) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("type", type);
        cv.put("message", message);
        if (activiteId == null) cv.putNull("activite_id");
        else cv.put("activite_id", activiteId);
        cv.put("lue", 0);
        cv.put("created_at", now());
        db.insert("notifications", null, cv);
    }

    private static int orgId(SQLiteDatabase db, int userId) throws AppException {
        try (Cursor c = db.rawQuery("SELECT id FROM organisations WHERE user_id=?", new String[]{String.valueOf(userId)})) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        throw new AppException("Aucune organisation liée à ce compte");
    }

    private static int orgUserId(SQLiteDatabase db, int organisationId) {
        return scalar(db, "SELECT user_id FROM organisations WHERE id=?", String.valueOf(organisationId));
    }

    private static final String SELECT_ACT =
            "SELECT a.*, c.nom AS categorie_nom, o.nom AS organisateur_nom, o.verifie AS org_verifie, " +
                    "g.nom AS gouv_nom, g.latitude AS g_lat, g.longitude AS g_lng, d.nom AS deleg_nom " +
                    "FROM activites a JOIN categories c ON c.id=a.categorie_id JOIN organisations o ON o.id=a.organisation_id " +
                    "JOIN gouvernorats g ON g.id=a.gouvernorat_id LEFT JOIN delegations d ON d.id=a.delegation_id";

    private static Activite mapActivite(Cursor c) {
        Activite a = new Activite();
        a.setId(ci(c, "id"));
        a.setOrganisationId(ci(c, "organisation_id"));
        a.setCategorieId(ci(c, "categorie_id"));
        a.setTitre(cs(c, "titre"));
        a.setDescription(cs(c, "description"));
        a.setGouvernoratId(ci(c, "gouvernorat_id"));
        a.setDelegationId(cn(c, "delegation_id") ? null : ci(c, "delegation_id"));
        a.setAdresse(cs(c, "adresse"));
        a.setLienAcces(cs(c, "lien_acces"));
        a.setDateDebut(cs(c, "date_debut"));
        a.setDateFin(cs(c, "date_fin"));
        a.setHeureDebut(cs(c, "heure_debut"));
        a.setDureeHeures(cd(c, "duree_heures"));
        double prix = cd(c, "prix");
        a.setPrix(prix);
        a.setGratuit(prix == 0);
        a.setModalitePaiement(cs(c, "modalite_paiement"));
        int cap = ci(c, "capacite");
        int res = ci(c, "places_reservees");
        a.setCapacite(cap);
        a.setPlacesReservees(res);
        a.setPlacesRestantes(Math.max(0, cap - res));
        a.setFormat(cs(c, "format"));
        a.setImage(cs(c, "image"));
        a.setLatitude(cn(c, "latitude") ? null : cd(c, "latitude"));
        a.setLongitude(cn(c, "longitude") ? null : cd(c, "longitude"));
        a.setStatut(cs(c, "statut"));
        a.setStatutAffiche(statutAffiche(cs(c, "statut"), cs(c, "date_fin"), cap, res));
        a.setCategorie(cs(c, "categorie_nom"));
        a.setOrganisateur(cs(c, "organisateur_nom"));
        a.setOrganisateurVerifie(ci(c, "org_verifie") == 1);
        a.setGouvernorat(cs(c, "gouv_nom"));
        a.setDelegation(cs(c, "deleg_nom"));
        return a;
    }

    private static User mapUser(Cursor c) {
        return new User(ci(c, "id"), cs(c, "nom_complet"), cs(c, "email"), cs(c, "telephone"), cs(c, "role"), cs(c, "photo"));
    }

    private static Reservation mapReservation(Cursor c) {
        Reservation r = new Reservation();
        r.setId(ci(c, "id"));
        r.setActiviteId(ci(c, "activite_id"));
        r.setUserId(ci(c, "user_id"));
        r.setNbPlaces(ci(c, "nb_places"));
        r.setStatut(cs(c, "statut"));
        r.setStatutPaiement(cs(c, "statut_paiement"));
        r.setCreatedAt(cs(c, "created_at"));
        return r;
    }

    private static Set<Integer> favorisOf(SQLiteDatabase db, int userId) {
        Set<Integer> set = new HashSet<>();
        try (Cursor c = db.rawQuery("SELECT activite_id FROM favoris WHERE user_id=?", new String[]{String.valueOf(userId)})) {
            while (c.moveToNext()) set.add(c.getInt(0));
        }
        return set;
    }

    // ================================================================ RÉFÉRENTIELS (Réseau + Local)
    public void getCategories(ResultCallback<List<Category>> cb) {
        Map<String, Object> params = new HashMap<>();
        params.put("action", "categories");
        getApi().postAction(params).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null && response.body().has("data")) {
                    try {
                        List<Category> list = new ArrayList<>();
                        JsonArray arr = response.body().getAsJsonArray("data");
                        for (JsonElement elem : arr) {
                            list.add(gson.fromJson(elem, Category.class));
                        }
                        deliverSuccess(cb, list);
                        return;
                    } catch (Exception ignored) {}
                }
                loadLocalCategories(cb);
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                loadLocalCategories(cb);
            }
        });
    }

    private void loadLocalCategories(ResultCallback<List<Category>> cb) {
        async(() -> {
            List<Category> list = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM categories ORDER BY nom", null)) {
                while (c.moveToNext()) list.add(new Category(ci(c, "id"), cs(c, "nom"), cs(c, "description")));
            }
            return list;
        }, cb);
    }

    public void getGouvernorats(ResultCallback<List<Gouvernorat>> cb) {
        Map<String, Object> params = new HashMap<>();
        params.put("action", "gouvernorats");
        getApi().postAction(params).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null && response.body().has("data")) {
                    try {
                        List<Gouvernorat> list = new ArrayList<>();
                        JsonArray arr = response.body().getAsJsonArray("data");
                        for (JsonElement elem : arr) {
                            list.add(gson.fromJson(elem, Gouvernorat.class));
                        }
                        deliverSuccess(cb, list);
                        return;
                    } catch (Exception ignored) {}
                }
                loadLocalGouvernorats(cb);
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                loadLocalGouvernorats(cb);
            }
        });
    }

    private void loadLocalGouvernorats(ResultCallback<List<Gouvernorat>> cb) {
        async(() -> {
            List<Gouvernorat> list = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM gouvernorats ORDER BY id", null)) {
                while (c.moveToNext()) list.add(new Gouvernorat(ci(c, "id"), cs(c, "nom"), cd(c, "latitude"), cd(c, "longitude")));
            }
            return list;
        }, cb);
    }

    public void getDelegations(int gouvernoratId, ResultCallback<List<Delegation>> cb) {
        Map<String, Object> params = new HashMap<>();
        params.put("action", "delegations");
        params.put("gouvernorat_id", gouvernoratId);
        getApi().postAction(params).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null && response.body().has("data")) {
                    try {
                        List<Delegation> list = new ArrayList<>();
                        JsonArray arr = response.body().getAsJsonArray("data");
                        for (JsonElement elem : arr) {
                            list.add(gson.fromJson(elem, Delegation.class));
                        }
                        deliverSuccess(cb, list);
                        return;
                    } catch (Exception ignored) {}
                }
                loadLocalDelegations(gouvernoratId, cb);
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                loadLocalDelegations(gouvernoratId, cb);
            }
        });
    }

    private void loadLocalDelegations(int gouvernoratId, ResultCallback<List<Delegation>> cb) {
        async(() -> {
            List<Delegation> list = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM delegations WHERE gouvernorat_id=? ORDER BY nom",
                    new String[]{String.valueOf(gouvernoratId)})) {
                while (c.moveToNext()) list.add(new Delegation(ci(c, "id"), ci(c, "gouvernorat_id"), cs(c, "nom")));
            }
            return list;
        }, cb);
    }

    // ================================================================ AUTHENTIFICATION
    public void login(String email, String password, ResultCallback<User> cb) {
        Map<String, Object> params = new HashMap<>();
        params.put("action", "login");
        params.put("email", email);
        params.put("password", password);

        getApi().postAction(params).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null && response.body().has("user")) {
                    try {
                        User user = gson.fromJson(response.body().get("user"), User.class);
                        session.saveUser(user);
                        deliverSuccess(cb, user);
                        return;
                    } catch (Exception ignored) {}
                }
                localLogin(email, password, cb);
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                localLogin(email, password, cb);
            }
        });
    }

    private void localLogin(String email, String password, ResultCallback<User> cb) {
        async(() -> {
            SQLiteDatabase db = helper.getReadableDatabase();
            try (Cursor c = db.rawQuery("SELECT * FROM users WHERE email=?", new String[]{email == null ? "" : email.trim()})) {
                if (c.moveToFirst() && LocalDatabase.verifyPassword(password == null ? "" : password, cs(c, "password_hash"))) {
                    User u = mapUser(c);
                    session.saveUser(u);
                    return u;
                }
            }
            throw new AppException("E-mail ou mot de passe incorrect");
        }, cb);
    }

    public void register(Map<String, Object> p, ResultCallback<User> cb) {
        p.put("action", "register");
        getApi().postAction(p).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null && response.body().has("user")) {
                    try {
                        User user = gson.fromJson(response.body().get("user"), User.class);
                        session.saveUser(user);
                        saveUserAndOrgToLocalDb(user, p);
                        deliverSuccess(cb, user);
                        return;
                    } catch (Exception ignored) {}
                }
                localRegister(p, cb);
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                localRegister(p, cb);
            }
        });
    }

    private void saveUserAndOrgToLocalDb(User user, Map<String, Object> p) {
        if (user == null) return;
        executor.execute(() -> {
            try {
                SQLiteDatabase db = helper.getWritableDatabase();
                db.beginTransaction();
                try {
                    ContentValues cv = new ContentValues();
                    cv.put("id", user.getId());
                    cv.put("nom_complet", user.getNomComplet());
                    cv.put("email", user.getEmail());
                    cv.put("password_hash", LocalDatabase.hashPassword("dummy"));
                    cv.put("telephone", user.getTelephone() != null ? user.getTelephone() : "");
                    cv.put("role", user.getRole());
                    if (user.getPhoto() != null) cv.put("photo", user.getPhoto());
                    db.insertWithOnConflict("users", null, cv, SQLiteDatabase.CONFLICT_REPLACE);

                    if ("organisateur".equals(user.getRole()) && ms(p, "org_nom") != null) {
                        ContentValues o = new ContentValues();
                        o.put("user_id", user.getId());
                        o.put("nom", ms(p, "org_nom"));
                        o.put("type", ms(p, "org_type") != null ? ms(p, "org_type") : "autre");
                        o.put("email_pro", ms(p, "org_email") != null ? ms(p, "org_email") : user.getEmail());
                        o.put("telephone_pro", ms(p, "org_telephone") != null ? ms(p, "org_telephone") : user.getTelephone());
                        o.put("adresse", ms(p, "org_adresse") != null ? ms(p, "org_adresse") : "");
                        o.put("gouvernorat_id", mi(p, "org_gouvernorat_id") != null ? mi(p, "org_gouvernorat_id") : 1);
                        Integer del = mi(p, "org_delegation_id");
                        if (del == null) o.putNull("delegation_id");
                        else o.put("delegation_id", del);
                        o.put("verifie", 0);
                        db.insertWithOnConflict("organisations", null, o, SQLiteDatabase.CONFLICT_REPLACE);
                    }
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                }
            } catch (Exception ignored) {}
        });
    }

    private void localRegister(Map<String, Object> p, ResultCallback<User> cb) {
        async(() -> {
            String role = ms(p, "role");
            if (!"participant".equals(role) && !"organisateur".equals(role)) throw new AppException("Rôle invalide");
            String nom = ms(p, "nom_complet"), email = ms(p, "email"), pwd = ms(p, "password"), tel = ms(p, "telephone");
            if (nom == null) throw new AppException("Champ obligatoire : nom complet");
            if (email == null) throw new AppException("Champ obligatoire : e-mail");
            if (pwd == null) throw new AppException("Champ obligatoire : mot de passe");
            if (tel == null) throw new AppException("Champ obligatoire : téléphone");
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) throw new AppException("E-mail invalide");
            if (pwd.length() < 6) throw new AppException("Mot de passe : 6 caractères minimum");
            if (!tel.matches("^[0-9+ ]{8,15}$")) throw new AppException("Téléphone invalide");

            SQLiteDatabase db = helper.getWritableDatabase();
            if (scalar(db, "SELECT COUNT(*) FROM users WHERE email=?", email) > 0) {
                throw new AppException("Cette adresse e-mail est déjà utilisée");
            }
            if ("organisateur".equals(role)) {
                String[] req = {"org_nom", "org_type", "org_email", "org_telephone", "org_adresse"};
                for (String k : req) if (ms(p, k) == null) throw new AppException("Champ organisateur obligatoire : " + k);
                if (mi(p, "org_gouvernorat_id") == null) throw new AppException("Champ organisateur obligatoire : gouvernorat");
            }

            db.beginTransaction();
            try {
                ContentValues cv = new ContentValues();
                cv.put("nom_complet", nom);
                cv.put("email", email);
                cv.put("password_hash", LocalDatabase.hashPassword(pwd));
                cv.put("telephone", tel);
                cv.put("role", role);
                long uid = db.insertOrThrow("users", null, cv);
                if ("organisateur".equals(role)) {
                    ContentValues o = new ContentValues();
                    o.put("user_id", uid);
                    o.put("nom", ms(p, "org_nom"));
                    o.put("type", ms(p, "org_type"));
                    o.put("email_pro", ms(p, "org_email"));
                    o.put("telephone_pro", ms(p, "org_telephone"));
                    o.put("adresse", ms(p, "org_adresse"));
                    o.put("gouvernorat_id", mi(p, "org_gouvernorat_id"));
                    Integer del = mi(p, "org_delegation_id");
                    if (del == null) o.putNull("delegation_id");
                    else o.put("delegation_id", del);
                    o.put("verifie", 0);
                    db.insertOrThrow("organisations", null, o);
                }
                db.setTransactionSuccessful();
                User u = new User((int) uid, nom, email, tel, role, null);
                session.saveUser(u);
                return u;
            } catch (SQLiteConstraintException e) {
                throw new AppException("Cette adresse e-mail est déjà utilisée");
            } finally {
                db.endTransaction();
            }
        }, cb);
    }

    public void logout(ResultCallback<Boolean> cb) {
        session.logout();
        if (ApiClient.getCookieJar() != null) {
            ApiClient.getCookieJar().clear();
        }
        cb.onSuccess(true);
    }

    public void checkMe(ResultCallback<User> cb) {
        async(() -> {
            User saved = session.getUser();
            if (saved == null) return null;
            try (Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM users WHERE id=?", new String[]{String.valueOf(saved.getId())})) {
                if (c.moveToFirst()) {
                    User u = mapUser(c);
                    session.saveUser(u);
                    return u;
                }
            }
            session.logout();
            return null;
        }, cb);
    }

    public void updateProfile(String nomComplet, String email, String phone, String photo, ResultCallback<User> cb) {
        async(() -> {
            User u = need(null);
            if (nomComplet == null || nomComplet.trim().isEmpty() || email == null || phone == null) {
                throw new AppException("Veuillez remplir tous les champs.");
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) throw new AppException("E-mail invalide");
            SQLiteDatabase db = helper.getWritableDatabase();
            if (scalar(db, "SELECT COUNT(*) FROM users WHERE email=? AND id<>?", email.trim(), String.valueOf(u.getId())) > 0) {
                throw new AppException("E-mail déjà utilisé");
            }
            ContentValues cv = new ContentValues();
            cv.put("nom_complet", nomComplet.trim());
            cv.put("email", email.trim());
            cv.put("telephone", phone.trim());
            if (photo != null) cv.put("photo", photo);
            db.update("users", cv, "id=?", new String[]{String.valueOf(u.getId())});
            try (Cursor c = db.rawQuery("SELECT * FROM users WHERE id=?", new String[]{String.valueOf(u.getId())})) {
                c.moveToFirst();
                User updated = mapUser(c);
                session.saveUser(updated);
                return updated;
            }
        }, cb);
    }

    public void changePassword(String ancien, String nouveau, ResultCallback<Boolean> cb) {
        async(() -> {
            User u = need(null);
            SQLiteDatabase db = helper.getWritableDatabase();
            String stored = null;
            try (Cursor c = db.rawQuery("SELECT password_hash FROM users WHERE id=?", new String[]{String.valueOf(u.getId())})) {
                if (c.moveToFirst()) stored = c.getString(0);
            }
            if (!LocalDatabase.verifyPassword(ancien == null ? "" : ancien, stored)) throw new AppException("Ancien mot de passe incorrect");
            if (nouveau == null || nouveau.length() < 6) throw new AppException("Nouveau mot de passe : 6 caractères minimum");
            ContentValues cv = new ContentValues();
            cv.put("password_hash", LocalDatabase.hashPassword(nouveau));
            db.update("users", cv, "id=?", new String[]{String.valueOf(u.getId())});
            return true;
        }, cb);
    }

    // ================================================================ CATALOGUE (Réseau + Local)
    public void getCatalogue(Map<String, Object> p, ResultCallback<List<Activite>> cb) {
        Map<String, Object> req = new HashMap<>(p);
        req.put("action", "catalogue");

        getApi().postAction(req).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null && response.body().has("data")) {
                    try {
                        List<Activite> list = new ArrayList<>();
                        JsonArray arr = response.body().getAsJsonArray("data");
                        for (JsonElement elem : arr) {
                            list.add(gson.fromJson(elem, Activite.class));
                        }
                        deliverSuccess(cb, list);
                        return;
                    } catch (Exception ignored) {}
                }
                loadLocalCatalogue(p, cb);
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                loadLocalCatalogue(p, cb);
            }
        });
    }

    private void loadLocalCatalogue(Map<String, Object> p, ResultCallback<List<Activite>> cb) {
        async(() -> {
            SQLiteDatabase db = helper.getReadableDatabase();
            List<String> w = new ArrayList<>();
            List<String> args = new ArrayList<>();
            w.add("a.statut='publiee'");
            w.add("a.date_fin >= ?");
            args.add(today());

            String q = ms(p, "q");
            if (q != null) {
                w.add("(a.titre LIKE ? OR a.description LIKE ? OR c.nom LIKE ? OR o.nom LIKE ?)");
                for (int i = 0; i < 4; i++) args.add("%" + q + "%");
            }
            Integer cat = mi(p, "categorie_id");
            if (cat != null && cat > 0) {
                w.add("a.categorie_id=?");
                args.add(String.valueOf(cat));
            }
            Integer gov = mi(p, "gouvernorat_id");
            if (gov != null && gov > 0) {
                w.add("a.gouvernorat_id=?");
                args.add(String.valueOf(gov));
            }
            Integer del = mi(p, "delegation_id");
            if (del != null && del > 0) {
                w.add("a.delegation_id=?");
                args.add(String.valueOf(del));
            }
            String prix = ms(p, "prix");
            if ("gratuit".equals(prix)) w.add("a.prix=0");
            if ("payant".equals(prix)) w.add("a.prix>0");
            String format = ms(p, "format");
            if (format != null) {
                w.add("a.format=?");
                args.add(format);
            }
            if (mi(p, "disponible") != null && mi(p, "disponible") == 1) w.add("a.places_reservees < a.capacite");
            String periode = ms(p, "periode");
            if ("aujourdhui".equals(periode)) {
                w.add("? BETWEEN a.date_debut AND a.date_fin");
                args.add(today());
            }
            if ("semaine".equals(periode)) {
                w.add("a.date_debut <= ? AND a.date_fin >= ?");
                args.add(todayPlus(7));
                args.add(today());
            }
            if (ms(p, "date_min") != null) {
                w.add("a.date_fin >= ?");
                args.add(ms(p, "date_min"));
            }
            if (ms(p, "date_max") != null) {
                w.add("a.date_debut <= ?");
                args.add(ms(p, "date_max"));
            }

            String tri = ms(p, "tri");
            String order = "prix".equals(tri) ? "a.prix, a.date_debut" : "a.date_debut, a.heure_debut";

            Double lat = md(p, "lat"), lng = md(p, "lng"), rayon = md(p, "rayon_km");
            User u = session.getUser();
            Set<Integer> favs = u != null ? favorisOf(db, u.getId()) : Collections.<Integer>emptySet();

            List<Activite> list = new ArrayList<>();
            String sql = SELECT_ACT + " WHERE " + TextUtils.join(" AND ", w) + " ORDER BY " + order;
            try (Cursor c = db.rawQuery(sql, args.toArray(new String[0]))) {
                while (c.moveToNext()) {
                    Activite a = mapActivite(c);
                    a.setFavori(favs.contains(a.getId()));
                    if (lat != null && lng != null) {
                        double aLat = cn(c, "latitude") ? cd(c, "g_lat") : cd(c, "latitude");
                        double aLng = cn(c, "longitude") ? cd(c, "g_lng") : cd(c, "longitude");
                        double dist = haversine(lat, lng, aLat, aLng);
                        if (rayon != null && rayon > 0 && dist > rayon) continue;
                        a.setDistanceKm(dist);
                    }
                    list.add(a);
                }
            }
            if (lat != null && lng != null && "distance".equals(tri)) {
                Collections.sort(list, (x, y) -> Double.compare(x.getDistanceKm(), y.getDistanceKm()));
            }
            return list;
        }, cb);
    }

    public void getActiviteDetails(int id, ResultCallback<Activite> cb) {
        async(() -> {
            SQLiteDatabase db = helper.getReadableDatabase();
            User u = session.getUser();
            Activite a;
            try (Cursor c = db.rawQuery(SELECT_ACT + " WHERE a.id=?", new String[]{String.valueOf(id)})) {
                if (!c.moveToFirst()) throw new AppException("Activité introuvable");
                a = mapActivite(c);
            }
            boolean proprio = u != null && orgUserId(db, a.getOrganisationId()) == u.getId();
            if ("brouillon".equals(a.getStatut()) && !proprio && (u == null || !u.isAdmin())) {
                throw new AppException("Activité introuvable");
            }
            List<String> images = new ArrayList<>();
            try (Cursor c = db.rawQuery("SELECT url FROM activite_images WHERE activite_id=?", new String[]{String.valueOf(id)})) {
                while (c.moveToNext()) images.add(c.getString(0));
            }
            a.setImages(images);
            try (Cursor c = db.rawQuery("SELECT * FROM organisations WHERE id=?", new String[]{String.valueOf(a.getOrganisationId())})) {
                if (c.moveToFirst()) {
                    Organisation o = new Organisation();
                    o.setNom(cs(c, "nom"));
                    o.setType(cs(c, "type"));
                    o.setPresentation(cs(c, "presentation"));
                    o.setEmailPro(cs(c, "email_pro"));
                    o.setTelephonePro(cs(c, "telephone_pro"));
                    o.setAdresse(cs(c, "adresse"));
                    a.setOrganisation(o);
                }
            }
            if (u != null) {
                a.setFavori(favorisOf(db, u.getId()).contains(id));
                try (Cursor c = db.rawQuery("SELECT * FROM reservations WHERE user_id=? AND activite_id=? AND statut='confirmee'",
                        new String[]{String.valueOf(u.getId()), String.valueOf(id)})) {
                    if (c.moveToFirst()) a.setMaReservation(mapReservation(c));
                }
            }
            return a;
        }, cb);
    }

    // ================================================================ FAVORIS
    public void toggleFavorite(int activiteId, ResultCallback<Boolean> cb) {
        async(() -> {
            User u = need("participant");
            SQLiteDatabase db = helper.getWritableDatabase();
            if (scalar(db, "SELECT COUNT(*) FROM activites WHERE id=? AND statut='publiee'", String.valueOf(activiteId)) == 0) {
                throw new AppException("Activité introuvable");
            }
            int deleted = db.delete("favoris", "user_id=? AND activite_id=?", new String[]{String.valueOf(u.getId()), String.valueOf(activiteId)});
            if (deleted > 0) return false;
            ContentValues cv = new ContentValues();
            cv.put("user_id", u.getId());
            cv.put("activite_id", activiteId);
            db.insertWithOnConflict("favoris", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
            return true;
        }, cb);
    }

    public void getFavorites(ResultCallback<List<Activite>> cb) {
        async(() -> {
            User u = need("participant");
            List<Activite> list = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().rawQuery(
                    SELECT_ACT + " JOIN favoris f ON f.activite_id=a.id WHERE f.user_id=? ORDER BY f.id DESC",
                    new String[]{String.valueOf(u.getId())})) {
                while (c.moveToNext()) {
                    Activite a = mapActivite(c);
                    a.setFavori(true);
                    list.add(a);
                }
            }
            return list;
        }, cb);
    }

    // ================================================================ RÉSERVATIONS
    public void reserve(int activiteId, int nbPlaces, ResultCallback<Integer> cb) {
        async(() -> {
            User u = need("participant");
            int n = Math.max(1, nbPlaces);
            SQLiteDatabase db = helper.getWritableDatabase();
            db.beginTransaction();
            try {
                String titre, statut, dateFin;
                int cap, res, orgId;
                double prix;
                try (Cursor c = db.rawQuery("SELECT titre, statut, date_fin, capacite, places_reservees, prix, organisation_id FROM activites WHERE id=?",
                        new String[]{String.valueOf(activiteId)})) {
                    if (!c.moveToFirst()) throw new AppException("Activité non disponible");
                    titre = cs(c, "titre");
                    statut = cs(c, "statut");
                    dateFin = cs(c, "date_fin");
                    cap = ci(c, "capacite");
                    res = ci(c, "places_reservees");
                    prix = cd(c, "prix");
                    orgId = ci(c, "organisation_id");
                }
                if (!"publiee".equals(statut)) throw new AppException("Activité non disponible");
                if (dateFin != null && dateFin.compareTo(today()) < 0) throw new AppException("Cette activité est terminée");
                int reste = cap - res;
                if (reste <= 0) throw new AppException("Activité complète");
                if (n > reste) throw new AppException("Seulement " + reste + " place(s) restante(s)");
                if (scalar(db, "SELECT COUNT(*) FROM reservations WHERE activite_id=? AND user_id=? AND statut='confirmee'",
                        String.valueOf(activiteId), String.valueOf(u.getId())) > 0) {
                    throw new AppException("Vous avez déjà une réservation pour cette activité");
                }
                ContentValues cv = new ContentValues();
                cv.put("activite_id", activiteId);
                cv.put("user_id", u.getId());
                cv.put("nb_places", n);
                cv.put("statut", "confirmee");
                cv.put("statut_paiement", prix > 0 ? "en_attente" : "non_applicable");
                cv.put("created_at", now());
                db.insertOrThrow("reservations", null, cv);
                db.execSQL("UPDATE activites SET places_reservees = places_reservees + ? WHERE id=?", new Object[]{n, activiteId});

                int orgUser = orgUserId(db, orgId);
                notif(db, u.getId(), "confirmation", "Votre réservation (" + n + " place(s)) pour « " + titre + " » est confirmée.", activiteId);
                notif(db, orgUser, "nouvelle_reservation", u.getNomComplet() + " a réservé " + n + " place(s) pour « " + titre + " ». Places restantes : " + (reste - n) + ".", activiteId);
                if (reste - n == 0) notif(db, orgUser, "activite_complete", "« " + titre + " » est complète.", activiteId);
                db.setTransactionSuccessful();
                return reste - n;
            } finally {
                db.endTransaction();
            }
        }, cb);
    }

    public void cancelReservation(int reservationId, ResultCallback<Boolean> cb) {
        async(() -> {
            User u = need("participant");
            SQLiteDatabase db = helper.getWritableDatabase();
            db.beginTransaction();
            try {
                int activiteId, nb;
                try (Cursor c = db.rawQuery("SELECT activite_id, nb_places, statut FROM reservations WHERE id=? AND user_id=?",
                        new String[]{String.valueOf(reservationId), String.valueOf(u.getId())})) {
                    if (!c.moveToFirst() || !"confirmee".equals(cs(c, "statut"))) throw new AppException("Réservation introuvable ou déjà annulée");
                    activiteId = ci(c, "activite_id");
                    nb = ci(c, "nb_places");
                }
                String titre, dateDebut, heure;
                int orgId;
                try (Cursor c = db.rawQuery("SELECT titre, date_debut, heure_debut, organisation_id FROM activites WHERE id=?", new String[]{String.valueOf(activiteId)})) {
                    c.moveToFirst();
                    titre = cs(c, "titre");
                    dateDebut = cs(c, "date_debut");
                    heure = cs(c, "heure_debut");
                    orgId = ci(c, "organisation_id");
                }
                if (tooLate(dateDebut, heure)) throw new AppException("Annulation impossible moins de " + DELAI_MODIF_HEURES + "h avant le début");
                db.execSQL("UPDATE reservations SET statut='annulee' WHERE id=?", new Object[]{reservationId});
                db.execSQL("UPDATE activites SET places_reservees = places_reservees - ? WHERE id=?", new Object[]{nb, activiteId});
                notif(db, orgUserId(db, orgId), "annulation_reservation", u.getNomComplet() + " a annulé sa réservation pour « " + titre + " ».", activiteId);
                db.setTransactionSuccessful();
                return true;
            } finally {
                db.endTransaction();
            }
        }, cb);
    }

    public void getMyReservations(ResultCallback<List<Reservation>> cb) {
        async(() -> {
            User u = need("participant");
            List<Reservation> list = new ArrayList<>();
            String sql = "SELECT r.*, a.titre, a.date_debut, a.heure_debut, a.prix, g.nom AS gouv_nom, o.nom AS org_nom " +
                    "FROM reservations r JOIN activites a ON a.id=r.activite_id JOIN gouvernorats g ON g.id=a.gouvernorat_id " +
                    "JOIN organisations o ON o.id=a.organisation_id WHERE r.user_id=? ORDER BY r.id DESC";
            try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(u.getId())})) {
                while (c.moveToNext()) {
                    Reservation r = mapReservation(c);
                    r.setTitre(cs(c, "titre"));
                    r.setDateDebut(cs(c, "date_debut"));
                    r.setHeureDebut(cs(c, "heure_debut"));
                    r.setPrix(cd(c, "prix"));
                    r.setGouvernorat(cs(c, "gouv_nom"));
                    r.setOrganisateur(cs(c, "org_nom"));
                    list.add(r);
                }
            }
            return list;
        }, cb);
    }

    // ================================================================ ESPACE ORGANISATEUR
    public void getMyOrganisation(ResultCallback<Organisation> cb) {
        Map<String, Object> params = new HashMap<>();
        params.put("action", "my_organisation");
        getApi().postAction(params).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (response.isSuccessful() && response.body() != null && response.body().has("data") && !response.body().get("data").isJsonNull()) {
                    try {
                        Organisation org = gson.fromJson(response.body().get("data").toString(), Organisation.class);
                        saveOrganisationToLocalDb(org);
                        deliverSuccess(cb, org);
                        return;
                    } catch (Exception ignored) {}
                }
                loadLocalOrganisation(cb);
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                loadLocalOrganisation(cb);
            }
        });
    }

    private void saveOrganisationToLocalDb(Organisation org) {
        if (org == null) return;
        User u = session.getUser();
        if (u == null) return;
        executor.execute(() -> {
            try {
                SQLiteDatabase db = helper.getWritableDatabase();
                ContentValues cv = new ContentValues();
                cv.put("user_id", u.getId());
                cv.put("nom", org.getNom() != null ? org.getNom() : "");
                cv.put("type", org.getType() != null ? org.getType() : "autre");
                cv.put("email_pro", org.getEmailPro() != null ? org.getEmailPro() : "");
                cv.put("telephone_pro", org.getTelephonePro() != null ? org.getTelephonePro() : "");
                cv.put("adresse", org.getAdresse() != null ? org.getAdresse() : "");
                if (org.getPresentation() != null) cv.put("presentation", org.getPresentation());
                db.insertWithOnConflict("organisations", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
            } catch (Exception ignored) {}
        });
    }

    private void loadLocalOrganisation(ResultCallback<Organisation> cb) {
        async(() -> {
            User u = need("organisateur");
            SQLiteDatabase db = helper.getReadableDatabase();
            String sql = "SELECT o.*, g.nom AS gouv_nom, d.nom AS deleg_nom FROM organisations o " +
                    "JOIN gouvernorats g ON g.id=o.gouvernorat_id LEFT JOIN delegations d ON d.id=o.delegation_id " +
                    "WHERE o.user_id=?";
            try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(u.getId())})) {
                if (c.moveToFirst()) {
                    Organisation o = new Organisation();
                    o.setNom(cs(c, "nom"));
                    o.setType(cs(c, "type"));
                    o.setPresentation(cs(c, "presentation"));
                    o.setEmailPro(cs(c, "email_pro"));
                    o.setTelephonePro(cs(c, "telephone_pro"));
                    o.setAdresse(cs(c, "adresse"));
                    o.setGouvernorat(cs(c, "gouv_nom"));
                    o.setDelegation(cs(c, "deleg_nom"));
                    return o;
                }
            }
            throw new AppException("Organisation introuvable");
        }, cb);
    }

    public void getOrgDashboard(ResultCallback<OrgDashboard> cb) {
        async(() -> {
            User u = need("organisateur");
            SQLiteDatabase db = helper.getReadableDatabase();
            String org = String.valueOf(orgId(db, u.getId()));
            String t = today();
            OrgDashboard d = new OrgDashboard();
            d.setActivitesPubliees(scalar(db, "SELECT COUNT(*) FROM activites WHERE organisation_id=? AND statut='publiee'", org));
            d.setAVenir(scalar(db, "SELECT COUNT(*) FROM activites WHERE organisation_id=? AND statut='publiee' AND date_fin>=?", org, t));
            d.setTerminees(scalar(db, "SELECT COUNT(*) FROM activites WHERE organisation_id=? AND statut='publiee' AND date_fin<?", org, t));
            d.setCompletes(scalar(db, "SELECT COUNT(*) FROM activites WHERE organisation_id=? AND statut='publiee' AND date_fin>=? AND places_reservees>=capacite", org, t));
            d.setPlacesReservees(scalar(db, "SELECT COALESCE(SUM(places_reservees),0) FROM activites WHERE organisation_id=?", org));
            d.setPlacesDisponibles(scalar(db, "SELECT COALESCE(SUM(capacite-places_reservees),0) FROM activites WHERE organisation_id=? AND statut='publiee'", org));
            d.setInscriptions(scalar(db, "SELECT COUNT(*) FROM reservations r JOIN activites a ON a.id=r.activite_id WHERE a.organisation_id=? AND r.statut='confirmee'", org));
            return d;
        }, cb);
    }

    public void getOrgActivites(ResultCallback<List<Activite>> cb) {
        async(() -> {
            User u = need("organisateur");
            SQLiteDatabase db = helper.getReadableDatabase();
            int org = orgId(db, u.getId());
            List<Activite> list = new ArrayList<>();
            try (Cursor c = db.rawQuery(SELECT_ACT + " WHERE a.organisation_id=? ORDER BY a.date_debut DESC", new String[]{String.valueOf(org)})) {
                while (c.moveToNext()) list.add(mapActivite(c));
            }
            return list;
        }, cb);
    }

    public void saveOrgActivite(Map<String, Object> p, ResultCallback<Boolean> cb) {
        async(() -> {
            User u = need("organisateur");
            SQLiteDatabase db = helper.getWritableDatabase();
            int oid = orgId(db, u.getId());
            Integer idObj = mi(p, "id");
            int id = idObj == null ? 0 : idObj;
            boolean publier = Boolean.TRUE.equals(p.get("publier"));

            String oldStatut = null, oldTitre = null, oldDebut = null, oldFin = null, oldHeure = null, oldAdresse = null, oldFormat = null, oldLien = null;
            double oldPrix = 0;
            int oldReservees = 0;
            if (id > 0) {
                try (Cursor c = db.rawQuery("SELECT * FROM activites WHERE id=? AND organisation_id=?", new String[]{String.valueOf(id), String.valueOf(oid)})) {
                    if (!c.moveToFirst()) throw new AppException("Activité introuvable ou appartenant à un autre organisateur");
                    oldStatut = cs(c, "statut");
                    oldTitre = cs(c, "titre");
                    oldDebut = cs(c, "date_debut");
                    oldFin = cs(c, "date_fin");
                    oldHeure = cs(c, "heure_debut");
                    oldAdresse = cs(c, "adresse");
                    oldFormat = cs(c, "format");
                    oldLien = cs(c, "lien_acces");
                    oldPrix = cd(c, "prix");
                    oldReservees = ci(c, "places_reservees");
                }
                if ("annulee".equals(oldStatut)) throw new AppException("Une activité annulée ne peut plus être modifiée");
                if ("publiee".equals(oldStatut) && tooLate(oldDebut, oldHeure)) {
                    throw new AppException("Modification impossible moins de " + DELAI_MODIF_HEURES + "h avant le début");
                }
            }

            String titre = ms(p, "titre");
            if (titre == null) throw new AppException("Le titre est obligatoire, même pour un brouillon");
            String format = ms(p, "format") != null ? ms(p, "format") : "presentiel";
            if (!format.equals("presentiel") && !format.equals("en_ligne") && !format.equals("hybride")) throw new AppException("Format invalide");
            String lien = ms(p, "lien_acces");

            String orgAdresse;
            int orgGov;
            Integer orgDel;
            Double orgLat, orgLng;
            try (Cursor oc = db.rawQuery("SELECT adresse, gouvernorat_id, delegation_id, latitude, longitude FROM organisations WHERE id=?",
                    new String[]{String.valueOf(oid)})) {
                oc.moveToFirst();
                orgAdresse = cs(oc, "adresse");
                orgGov = ci(oc, "gouvernorat_id");
                orgDel = cn(oc, "delegation_id") ? null : ci(oc, "delegation_id");
                orgLat = cn(oc, "latitude") ? null : cd(oc, "latitude");
                orgLng = cn(oc, "longitude") ? null : cd(oc, "longitude");
            }
            boolean enLigne = "en_ligne".equals(format);
            String adresse = enLigne ? null : orgAdresse;
            String dateDebut = ms(p, "date_debut"), dateFin = ms(p, "date_fin"), heure = ms(p, "heure_debut");
            Double duree = md(p, "duree_heures"), prix = md(p, "prix");
            Integer cap = mi(p, "capacite");

            boolean strict = publier || "publiee".equals(oldStatut);
            if (strict) {
                List<String> manque = new ArrayList<>();
                if (ms(p, "description") == null) manque.add("description");
                if (mi(p, "categorie_id") == null) manque.add("catégorie");
                if (dateDebut == null) manque.add("date de début");
                if (dateFin == null) manque.add("date de fin");
                if (heure == null) manque.add("heure de début");
                if (duree == null) manque.add("durée");
                if (prix == null) manque.add("prix");
                if (cap == null) manque.add("capacité");
                if (!"en_ligne".equals(format) && adresse == null) manque.add("adresse");
                if ("en_ligne".equals(format) && lien == null) manque.add("lien d'accès");
                if (!manque.isEmpty()) throw new AppException("Champs obligatoires manquants : " + TextUtils.join(", ", manque));
            }
            if (dateDebut != null && dateFin != null && dateFin.compareTo(dateDebut) < 0) throw new AppException("La date de fin précède la date de début");
            if ((prix != null && prix < 0) || (cap != null && cap < 1) || (duree != null && duree <= 0)) throw new AppException("Prix, capacité ou durée incohérents");
            if (id > 0 && cap != null && cap < oldReservees) {
                throw new AppException("La capacité ne peut pas être inférieure aux places déjà réservées (" + oldReservees + ")");
            }

            String statut = publier ? "publiee" : (oldStatut != null ? oldStatut : "brouillon");
            ContentValues cv = new ContentValues();
            cv.put("categorie_id", mi(p, "categorie_id") != null ? mi(p, "categorie_id") : 1);
            cv.put("titre", titre);
            cv.put("description", ms(p, "description") != null ? ms(p, "description") : "");
            cv.put("gouvernorat_id", orgGov);
            if (orgDel == null) cv.putNull("delegation_id");
            else cv.put("delegation_id", orgDel);
            if (adresse == null) cv.putNull("adresse");
            else cv.put("adresse", adresse);
            cv.put("lien_acces", lien);
            cv.put("date_debut", dateDebut != null ? dateDebut : today());
            cv.put("date_fin", dateFin != null ? dateFin : (dateDebut != null ? dateDebut : today()));
            cv.put("heure_debut", heure != null ? heure : "09:00:00");
            cv.put("duree_heures", duree != null ? duree : 1.0);
            cv.put("prix", prix != null ? prix : 0.0);
            cv.put("modalite_paiement", ms(p, "modalite_paiement"));
            cv.put("capacite", cap != null ? cap : 1);
            cv.put("format", format);
            cv.put("image", ms(p, "image"));
            if (enLigne || orgLat == null) cv.putNull("latitude");
            else cv.put("latitude", orgLat);
            if (enLigne || orgLng == null) cv.putNull("longitude");
            else cv.put("longitude", orgLng);
            cv.put("statut", statut);

            db.beginTransaction();
            try {
                if (id > 0) {
                    db.update("activites", cv, "id=?", new String[]{String.valueOf(id)});
                    if ("publiee".equals(oldStatut)) {
                        List<String> chg = new ArrayList<>();
                        if (!titre.equals(oldTitre)) chg.add("titre : " + oldTitre + " → " + titre);
                        if (!cv.getAsString("date_debut").equals(oldDebut)) chg.add("début : " + oldDebut + " → " + cv.getAsString("date_debut"));
                        if (!cv.getAsString("date_fin").equals(oldFin)) chg.add("fin : " + oldFin + " → " + cv.getAsString("date_fin"));
                        if (!cv.getAsString("heure_debut").equals(oldHeure)) chg.add("heure : " + oldHeure + " → " + cv.getAsString("heure_debut"));
                        if (adresse != null && !adresse.equals(oldAdresse)) chg.add("adresse : " + (oldAdresse == null ? "-" : oldAdresse) + " → " + adresse);
                        if (lien != null && !lien.equals(oldLien)) chg.add("lien d'accès modifié");
                        if (!format.equals(oldFormat)) chg.add("format : " + oldFormat + " → " + format);
                        if (Double.compare(cv.getAsDouble("prix"), oldPrix) != 0) chg.add("prix : " + oldPrix + " → " + cv.getAsDouble("prix") + " DT");
                        if (!chg.isEmpty()) {
                            String msg = "« " + oldTitre + " » a été modifiée. " + TextUtils.join(" ; ", chg);
                            try (Cursor c = db.rawQuery("SELECT user_id FROM reservations WHERE activite_id=? AND statut='confirmee'", new String[]{String.valueOf(id)})) {
                                while (c.moveToNext()) notif(db, c.getInt(0), "modification_activite", msg, id);
                            }
                        }
                    }
                } else {
                    cv.put("organisation_id", oid);
                    cv.put("places_reservees", 0);
                    cv.put("created_at", now());
                    id = (int) db.insertOrThrow("activites", null, cv);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            return true;
        }, cb);
    }

    public void setOrgStatut(int id, String statutAction, ResultCallback<Boolean> cb) {
        async(() -> {
            User u = need("organisateur");
            SQLiteDatabase db = helper.getWritableDatabase();
            int oid = orgId(db, u.getId());
            String titre, statut, dateDebut, heure, description, adresse, format;
            int reservees;
            try (Cursor c = db.rawQuery("SELECT * FROM activites WHERE id=? AND organisation_id=?", new String[]{String.valueOf(id), String.valueOf(oid)})) {
                if (!c.moveToFirst()) throw new AppException("Activité introuvable ou appartenant à un autre organisateur");
                titre = cs(c, "titre");
                statut = cs(c, "statut");
                dateDebut = cs(c, "date_debut");
                heure = cs(c, "heure_debut");
                description = cs(c, "description");
                adresse = cs(c, "adresse");
                format = cs(c, "format");
                reservees = ci(c, "places_reservees");
            }
            String action = statutAction == null ? "" : statutAction;
            switch (action) {
                case "annuler": {
                    if ("annulee".equals(statut)) throw new AppException("Déjà annulée");
                    if ("publiee".equals(statut) && tooLate(dateDebut, heure)) {
                        throw new AppException("Annulation impossible moins de " + DELAI_MODIF_HEURES + "h avant le début");
                    }
                    db.beginTransaction();
                    try {
                        db.execSQL("UPDATE activites SET statut='annulee' WHERE id=?", new Object[]{id});
                        try (Cursor c = db.rawQuery("SELECT user_id FROM reservations WHERE activite_id=? AND statut='confirmee'", new String[]{String.valueOf(id)})) {
                            while (c.moveToNext()) {
                                notif(db, c.getInt(0), "annulation_activite", "L'activité « " + titre + " » a été annulée par l'organisateur.", id);
                            }
                        }
                        db.setTransactionSuccessful();
                    } finally {
                        db.endTransaction();
                    }
                    break;
                }
                case "publier": {
                    if (description == null || description.trim().isEmpty() || dateDebut == null) {
                        throw new AppException("Complétez d'abord la description et les dates");
                    }
                    if (!"en_ligne".equals(format) && (adresse == null || adresse.trim().isEmpty())) throw new AppException("Adresse obligatoire");
                    db.execSQL("UPDATE activites SET statut='publiee' WHERE id=? AND statut='brouillon'", new Object[]{id});
                    break;
                }
                case "depublier": {
                    if (reservees > 0) throw new AppException("Des participants sont inscrits : annulez l'activité plutôt que la dépublier");
                    db.execSQL("UPDATE activites SET statut='brouillon' WHERE id=?", new Object[]{id});
                    break;
                }
                default:
                    throw new AppException("Action invalide (publier, depublier, annuler)");
            }
            return true;
        }, cb);
    }

    public void getOrgParticipants(int activiteId, ResultCallback<List<OrgParticipant>> cb) {
        async(() -> {
            User u = need("organisateur");
            SQLiteDatabase db = helper.getReadableDatabase();
            int oid = orgId(db, u.getId());
            if (scalar(db, "SELECT COUNT(*) FROM activites WHERE id=? AND organisation_id=?", String.valueOf(activiteId), String.valueOf(oid)) == 0) {
                throw new AppException("Vous n'avez pas accès à cette activité");
            }
            List<OrgParticipant> list = new ArrayList<>();
            String sql = "SELECT r.id AS reservation_id, u.nom_complet, u.email, u.telephone, r.nb_places, r.created_at, r.statut, r.statut_paiement " +
                    "FROM reservations r JOIN users u ON u.id=r.user_id WHERE r.activite_id=? ORDER BY r.id";
            try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(activiteId)})) {
                while (c.moveToNext()) {
                    OrgParticipant p = new OrgParticipant();
                    p.setReservationId(ci(c, "reservation_id"));
                    p.setNomComplet(cs(c, "nom_complet"));
                    p.setEmail(cs(c, "email"));
                    p.setTelephone(cs(c, "telephone"));
                    p.setNbPlaces(ci(c, "nb_places"));
                    p.setDateInscription(cs(c, "created_at"));
                    p.setStatut(cs(c, "statut"));
                    p.setStatutPaiement(cs(c, "statut_paiement"));
                    list.add(p);
                }
            }
            return list;
        }, cb);
    }

    public void updateOrgPaiement(int reservationId, String statutPaiement, ResultCallback<Boolean> cb) {
        async(() -> {
            User u = need("organisateur");
            SQLiteDatabase db = helper.getWritableDatabase();
            int oid = orgId(db, u.getId());
            if (!"en_attente".equals(statutPaiement) && !"paye".equals(statutPaiement)) throw new AppException("Statut de paiement invalide");
            SQLiteStatement st = db.compileStatement("UPDATE reservations SET statut_paiement=? WHERE id=? AND activite_id IN " +
                    "(SELECT id FROM activites WHERE organisation_id=? AND prix>0)");
            st.bindString(1, statutPaiement);
            st.bindLong(2, reservationId);
            st.bindLong(3, oid);
            if (st.executeUpdateDelete() == 0) throw new AppException("Réservation introuvable ou activité gratuite");
            return true;
        }, cb);
    }

    // ================================================================ NOTIFICATIONS
    public void getNotifications(ResultCallback<List<NotificationItem>> cb) {
        async(() -> {
            User u = need(null);
            List<NotificationItem> list = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().rawQuery("SELECT * FROM notifications WHERE user_id=? ORDER BY id DESC LIMIT 50",
                    new String[]{String.valueOf(u.getId())})) {
                while (c.moveToNext()) {
                    NotificationItem n = new NotificationItem();
                    n.setId(ci(c, "id"));
                    n.setUserId(ci(c, "user_id"));
                    n.setType(cs(c, "type"));
                    n.setMessage(cs(c, "message"));
                    n.setActiviteId(cn(c, "activite_id") ? null : ci(c, "activite_id"));
                    n.setLue(ci(c, "lue") == 1);
                    n.setCreatedAt(cs(c, "created_at"));
                    list.add(n);
                }
            }
            return list;
        }, cb);
    }

    public void markNotificationRead(Integer id, ResultCallback<Boolean> cb) {
        async(() -> {
            User u = need(null);
            SQLiteDatabase db = helper.getWritableDatabase();
            if (id == null) db.execSQL("UPDATE notifications SET lue=1 WHERE user_id=?", new Object[]{u.getId()});
            else db.execSQL("UPDATE notifications SET lue=1 WHERE user_id=? AND id=?", new Object[]{u.getId(), id});
            return true;
        }, cb);
    }

    public void triggerRappels(ResultCallback<Integer> cb) {
        async(() -> {
            User u = session.getUser();
            if (u == null) return 0;
            SQLiteDatabase db = helper.getWritableDatabase();
            int created = 0;
            String sql = "SELECT a.id, a.titre, a.date_debut, a.heure_debut FROM reservations r JOIN activites a ON a.id=r.activite_id " +
                    "WHERE r.user_id=? AND r.statut='confirmee' AND a.statut='publiee' AND a.date_debut>=? AND a.date_debut<=?";
            List<Object[]> todo = new ArrayList<>();
            try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(u.getId()), today(), todayPlus(1)})) {
                while (c.moveToNext()) todo.add(new Object[]{ci(c, "id"), cs(c, "titre"), cs(c, "date_debut"), cs(c, "heure_debut")});
            }
            long nowMs = System.currentTimeMillis();
            for (Object[] t : todo) {
                long start = FormatUtils.getStartTimestamp((String) t[2], (String) t[3]);
                if (start < nowMs || start - nowMs > 24L * 3600 * 1000) continue;
                if (scalar(db, "SELECT COUNT(*) FROM notifications WHERE user_id=? AND activite_id=? AND type='rappel'",
                        String.valueOf(u.getId()), String.valueOf(t[0])) > 0) continue;
                notif(db, u.getId(), "rappel", "Rappel : « " + t[1] + " » commence le " + t[2] + " à " + t[3] + ".", (Integer) t[0]);
                created++;
            }
            return created;
        }, cb);
    }

    // ================================================================ ADMINISTRATION
    public void addCategoryAdmin(String nom, String description, ResultCallback<Boolean> cb) {
        async(() -> {
            need("admin");
            if (nom == null || nom.trim().isEmpty()) throw new AppException("Nom obligatoire");
            ContentValues cv = new ContentValues();
            cv.put("nom", nom.trim());
            if (description != null && !description.trim().isEmpty()) cv.put("description", description.trim());
            try {
                helper.getWritableDatabase().insertOrThrow("categories", null, cv);
            } catch (SQLiteConstraintException e) {
                throw new AppException("Cette catégorie existe déjà");
            }
            return true;
        }, cb);
    }

    public void syncPendingActions() {
    }
}
