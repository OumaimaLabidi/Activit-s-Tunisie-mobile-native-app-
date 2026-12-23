<?php
// API JSON : api.php?action=NOM  (GET ou POST, corps JSON ou formulaire)
require __DIR__ . '/config.php';
session_start();
header('Content-Type: application/json; charset=utf-8');

$in = array_merge($_GET, $_POST, json_decode(file_get_contents('php://input'), true) ?: []);
$action = $in['action'] ?? '';

function out($data, int $code = 200) { http_response_code($code); echo json_encode($data, JSON_UNESCAPED_UNICODE); exit; }
function fail(string $msg, int $code = 400) { out(['ok' => false, 'erreur' => $msg], $code); }
function user(): ?array {
    if (empty($_SESSION['uid'])) return null;
    $s = db()->prepare('SELECT id, nom_complet, email, telephone, role, photo FROM users WHERE id=?');
    $s->execute([$_SESSION['uid']]);
    return $s->fetch() ?: null;
}
function need(?string $role = null): array {
    $u = user();
    if (!$u) fail('Connexion requise', 401);
    if ($role && $u['role'] !== $role && $u['role'] !== 'admin') fail('Accès refusé pour ce rôle', 403);
    return $u;
}
function q(string $sql, array $p = []): PDOStatement { $s = db()->prepare($sql); $s->execute($p); return $s; }
function notif(int $uid, string $type, string $msg, ?int $aid = null) {
    q('INSERT INTO notifications (user_id,type,message,activite_id) VALUES (?,?,?,?)', [$uid, $type, $msg, $aid]);
}
function orgId(array $u): int {
    $id = q('SELECT id FROM organisations WHERE user_id=?', [$u['id']])->fetchColumn();
    if (!$id) fail('Aucune organisation liée à ce compte', 403);
    return (int)$id;
}
// Statut affiché : brouillon / publiee / complete / terminee / annulee
const STATUT_SQL = "CASE WHEN a.statut IN ('brouillon','annulee') THEN a.statut
  WHEN a.date_fin < CURDATE() THEN 'terminee'
  WHEN a.places_reservees >= a.capacite THEN 'complete' ELSE 'publiee' END";
const SELECT_ACT = "SELECT a.*, (a.capacite - a.places_reservees) AS places_restantes, (a.prix = 0) AS gratuit,
  " . STATUT_SQL . " AS statut_affiche, c.nom AS categorie, o.nom AS organisateur, o.verifie AS organisateur_verifie,
  g.nom AS gouvernorat, d.nom AS delegation
  FROM activites a JOIN categories c ON c.id=a.categorie_id JOIN organisations o ON o.id=a.organisation_id
  JOIN gouvernorats g ON g.id=a.gouvernorat_id LEFT JOIN delegations d ON d.id=a.delegation_id";

function debutActivite(array $a): int { return strtotime($a['date_debut'] . ' ' . $a['heure_debut']); }
function tropTard(array $a): bool { return debutActivite($a) - time() < DELAI_MODIF_HEURES * 3600; }

try {
switch ($action) {

/* ---------- RÉFÉRENTIELS (publics) ---------- */
case 'categories': out(['ok'=>true,'data'=>q('SELECT * FROM categories ORDER BY nom')->fetchAll()]);
case 'gouvernorats': out(['ok'=>true,'data'=>q('SELECT * FROM gouvernorats ORDER BY id')->fetchAll()]);
case 'delegations':
    out(['ok'=>true,'data'=>q('SELECT * FROM delegations WHERE gouvernorat_id=? ORDER BY nom', [(int)($in['gouvernorat_id'] ?? 0)])->fetchAll()]);

/* ---------- AUTHENTIFICATION ---------- */
case 'register':
    $role = $in['role'] ?? '';
    if (!in_array($role, ['participant','organisateur'], true)) fail('Rôle invalide');
    foreach (['nom_complet','email','password','telephone'] as $f) if (empty(trim($in[$f] ?? ''))) fail("Champ obligatoire : $f");
    if (!filter_var($in['email'], FILTER_VALIDATE_EMAIL)) fail('E-mail invalide');
    if (strlen($in['password']) < 6) fail('Mot de passe : 6 caractères minimum');
    if (!preg_match('/^[0-9+ ]{8,15}$/', $in['telephone'])) fail('Téléphone invalide');
    if (q('SELECT 1 FROM users WHERE email=?', [$in['email']])->fetch()) fail('Cette adresse e-mail est déjà utilisée');
    if ($role === 'organisateur') {
        foreach (['org_nom','org_type','org_email','org_telephone','org_adresse','org_gouvernorat_id'] as $f) if (empty(trim($in[$f] ?? ''))) fail("Champ organisateur obligatoire : $f");
    }
    db()->beginTransaction();
    q('INSERT INTO users (nom_complet,email,password_hash,telephone,role,photo) VALUES (?,?,?,?,?,?)',
      [trim($in['nom_complet']), $in['email'], password_hash($in['password'], PASSWORD_DEFAULT), $in['telephone'], $role, $in['photo'] ?? null]);
    $uid = (int)db()->lastInsertId();
    if ($role === 'organisateur') {
        q('INSERT INTO organisations (user_id,nom,type,email_pro,telephone_pro,adresse,gouvernorat_id,delegation_id,logo) VALUES (?,?,?,?,?,?,?,?,?)',
          [$uid, $in['org_nom'], $in['org_type'], $in['org_email'], $in['org_telephone'], $in['org_adresse'], (int)$in['org_gouvernorat_id'],
           ($in['org_delegation_id'] ?? '') !== '' ? (int)$in['org_delegation_id'] : null, $in['org_logo'] ?? null]);
    }
    db()->commit();
    $_SESSION['uid'] = $uid;
    out(['ok'=>true,'user'=>user()]);

case 'login':
    $s = q('SELECT id, password_hash FROM users WHERE email=?', [$in['email'] ?? '']);
    $u = $s->fetch();
    if (!$u || !password_verify($in['password'] ?? '', $u['password_hash'])) fail('E-mail ou mot de passe incorrect', 401);
    session_regenerate_id(true);
    $_SESSION['uid'] = (int)$u['id'];
    out(['ok'=>true,'user'=>user()]);

case 'logout': session_destroy(); out(['ok'=>true]);
case 'me': out(['ok'=>true,'user'=>user()]);

case 'update_profile':
    $u = need();
    if (!empty($in['email']) && !filter_var($in['email'], FILTER_VALIDATE_EMAIL)) fail('E-mail invalide');
    if (!empty($in['email']) && q('SELECT 1 FROM users WHERE email=? AND id<>?', [$in['email'], $u['id']])->fetch()) fail('E-mail déjà utilisé');
    q('UPDATE users SET nom_complet=?, email=?, telephone=?, photo=? WHERE id=?',
      [$in['nom_complet'] ?? $u['nom_complet'], $in['email'] ?? $u['email'], $in['telephone'] ?? $u['telephone'], $in['photo'] ?? $u['photo'], $u['id']]);
    out(['ok'=>true,'user'=>user()]);

case 'change_password':
    $u = need();
    $h = q('SELECT password_hash FROM users WHERE id=?', [$u['id']])->fetchColumn();
    if (!password_verify($in['ancien'] ?? '', $h)) fail('Ancien mot de passe incorrect');
    if (strlen($in['nouveau'] ?? '') < 6) fail('Nouveau mot de passe : 6 caractères minimum');
    q('UPDATE users SET password_hash=? WHERE id=?', [password_hash($in['nouveau'], PASSWORD_DEFAULT), $u['id']]);
    out(['ok'=>true]);

/* ---------- CATALOGUE (public, sans filtre obligatoire, sans GPS) ---------- */
case 'catalogue':
    $w = ["a.statut='publiee'", "a.date_fin >= CURDATE()"]; $p = [];
    if (!empty($in['q'])) {
        $w[] = '(a.titre LIKE ? OR a.description LIKE ? OR c.nom LIKE ? OR o.nom LIKE ?)';
        array_push($p, ...array_fill(0, 4, '%' . $in['q'] . '%'));
    }
    if (!empty($in['categorie_id'])) { $w[] = 'a.categorie_id=?'; $p[] = (int)$in['categorie_id']; }
    if (!empty($in['gouvernorat_id'])) { $w[] = 'a.gouvernorat_id=?'; $p[] = (int)$in['gouvernorat_id']; }
    if (!empty($in['delegation_id'])) { $w[] = 'a.delegation_id=?'; $p[] = (int)$in['delegation_id']; }
    if (($in['prix'] ?? '') === 'gratuit') $w[] = 'a.prix=0';
    if (($in['prix'] ?? '') === 'payant') $w[] = 'a.prix>0';
    if (in_array($in['format'] ?? '', ['presentiel','en_ligne','hybride'], true)) { $w[] = 'a.format=?'; $p[] = $in['format']; }
    if (!empty($in['disponible'])) $w[] = 'a.places_reservees < a.capacite';
    $per = $in['periode'] ?? '';
    if ($per === 'aujourdhui') $w[] = 'CURDATE() BETWEEN a.date_debut AND a.date_fin';
    if ($per === 'semaine') $w[] = 'a.date_debut <= DATE_ADD(CURDATE(), INTERVAL 7 DAY) AND a.date_fin >= CURDATE()';
    if (!empty($in['date_min'])) { $w[] = 'a.date_fin >= ?'; $p[] = $in['date_min']; }
    if (!empty($in['date_max'])) { $w[] = 'a.date_debut <= ?'; $p[] = $in['date_max']; }
    $sql = SELECT_ACT; $order = 'a.date_debut, a.heure_debut';
    if (isset($in['lat'], $in['lng']) && $in['lat'] !== '' && $in['lng'] !== '') {
        $dist = '(6371 * ACOS(LEAST(1, COS(RADIANS(?)) * COS(RADIANS(COALESCE(a.latitude,g.latitude))) * COS(RADIANS(COALESCE(a.longitude,g.longitude)) - RADIANS(?)) + SIN(RADIANS(?)) * SIN(RADIANS(COALESCE(a.latitude,g.latitude))))))';
        $sql = str_replace('SELECT a.*,', "SELECT a.*, $dist AS distance_km,", $sql);
        $pre = [(float)$in['lat'], (float)$in['lng'], (float)$in['lat']];
        if (!empty($in['rayon_km'])) { $w[] = "$dist <= ?"; array_push($p, ...$pre); $p[] = (float)$in['rayon_km']; }
        $p = array_merge($pre, $p);
        if (($in['tri'] ?? '') === 'distance') $order = 'distance_km';
    }
    if (($in['tri'] ?? '') === 'prix') $order = 'a.prix';
    $rows = q("$sql WHERE " . implode(' AND ', $w) . " ORDER BY $order", $p)->fetchAll();
    if ($u = user()) {
        $fav = q('SELECT activite_id FROM favoris WHERE user_id=?', [$u['id']])->fetchAll(PDO::FETCH_COLUMN);
        foreach ($rows as &$r) $r['favori'] = in_array($r['id'], $fav);
    }
    out(['ok'=>true,'total'=>count($rows),'data'=>$rows]);

case 'activite':
    $s = q(SELECT_ACT . ' WHERE a.id=?', [(int)($in['id'] ?? 0)]);
    $a = $s->fetch();
    $u = user();
    $estProprio = $u && $u['role'] === 'organisateur' && $a && (int)q('SELECT user_id FROM organisations WHERE id=?', [$a['organisation_id']])->fetchColumn() === (int)$u['id'];
    if (!$a || ($a['statut'] === 'brouillon' && !$estProprio && ($u['role'] ?? '') !== 'admin')) fail('Activité introuvable', 404);
    $a['images'] = q('SELECT url FROM activite_images WHERE activite_id=?', [$a['id']])->fetchAll(PDO::FETCH_COLUMN);
    $a['organisation'] = q('SELECT nom,type,presentation,email_pro,telephone_pro,adresse FROM organisations WHERE id=?', [$a['organisation_id']])->fetch();
    if ($u) {
        $a['favori'] = (bool)q('SELECT 1 FROM favoris WHERE user_id=? AND activite_id=?', [$u['id'], $a['id']])->fetch();
        $a['ma_reservation'] = q("SELECT * FROM reservations WHERE user_id=? AND activite_id=? AND statut='confirmee'", [$u['id'], $a['id']])->fetch() ?: null;
    }
    out(['ok'=>true,'data'=>$a]);

/* ---------- FAVORIS ---------- */
case 'fav_toggle':
    $u = need('participant'); $aid = (int)($in['activite_id'] ?? 0);
    if (!q('SELECT 1 FROM activites WHERE id=? AND statut=\'publiee\'', [$aid])->fetch()) fail('Activité introuvable', 404);
    if (q('DELETE FROM favoris WHERE user_id=? AND activite_id=?', [$u['id'], $aid])->rowCount()) out(['ok'=>true,'favori'=>false]);
    q('INSERT IGNORE INTO favoris (user_id,activite_id) VALUES (?,?)', [$u['id'], $aid]);
    out(['ok'=>true,'favori'=>true]);

case 'fav_list':
    $u = need('participant');
    out(['ok'=>true,'data'=>q(SELECT_ACT . ' JOIN favoris f ON f.activite_id=a.id WHERE f.user_id=? ORDER BY f.created_at DESC', [$u['id']])->fetchAll()]);

/* ---------- RÉSERVATIONS ---------- */
case 'reserve':
    $u = need('participant'); $aid = (int)($in['activite_id'] ?? 0); $n = max(1, (int)($in['nb_places'] ?? 1));
    db()->beginTransaction();
    $a = q('SELECT * FROM activites WHERE id=? FOR UPDATE', [$aid])->fetch();
    if (!$a || $a['statut'] !== 'publiee') { db()->rollBack(); fail('Activité non disponible'); }
    if ($a['date_fin'] < date('Y-m-d')) { db()->rollBack(); fail('Cette activité est terminée'); }
    $reste = $a['capacite'] - $a['places_reservees'];
    if ($reste <= 0) { db()->rollBack(); fail('Activité complète'); }
    if ($n > $reste) { db()->rollBack(); fail("Seulement $reste place(s) restante(s)"); }
    if (q("SELECT 1 FROM reservations WHERE activite_id=? AND user_id=? AND statut='confirmee'", [$aid, $u['id']])->fetch()) { db()->rollBack(); fail('Vous avez déjà une réservation pour cette activité'); }
    q('INSERT INTO reservations (activite_id,user_id,nb_places,statut_paiement) VALUES (?,?,?,?)', [$aid, $u['id'], $n, $a['prix'] > 0 ? 'en_attente' : 'non_applicable']);
    q('UPDATE activites SET places_reservees = places_reservees + ? WHERE id=?', [$n, $aid]);
    $orgUser = (int)q('SELECT user_id FROM organisations WHERE id=?', [$a['organisation_id']])->fetchColumn();
    notif($u['id'], 'confirmation', "Votre réservation ($n place(s)) pour « {$a['titre']} » est confirmée.", $aid);
    notif($orgUser, 'nouvelle_reservation', "{$u['nom_complet']} a réservé $n place(s) pour « {$a['titre']} ». Places restantes : " . ($reste - $n) . '.', $aid);
    if ($reste - $n === 0) notif($orgUser, 'activite_complete', "« {$a['titre']} » est complète.", $aid);
    db()->commit();
    out(['ok'=>true,'places_restantes'=>$reste - $n]);

case 'cancel_reservation':
    $u = need('participant');
    db()->beginTransaction();
    $r = q('SELECT * FROM reservations WHERE id=? AND user_id=? FOR UPDATE', [(int)($in['reservation_id'] ?? 0), $u['id']])->fetch();
    if (!$r || $r['statut'] !== 'confirmee') { db()->rollBack(); fail('Réservation introuvable ou déjà annulée', 404); }
    $a = q('SELECT * FROM activites WHERE id=? FOR UPDATE', [$r['activite_id']])->fetch();
    if (tropTard($a)) { db()->rollBack(); fail('Annulation impossible moins de ' . DELAI_MODIF_HEURES . 'h avant le début'); }
    q("UPDATE reservations SET statut='annulee' WHERE id=?", [$r['id']]);
    q('UPDATE activites SET places_reservees = places_reservees - ? WHERE id=?', [$r['nb_places'], $a['id']]);
    $orgUser = (int)q('SELECT user_id FROM organisations WHERE id=?', [$a['organisation_id']])->fetchColumn();
    notif($orgUser, 'annulation_reservation', "{$u['nom_complet']} a annulé sa réservation pour « {$a['titre']} ».", $a['id']);
    db()->commit();
    out(['ok'=>true]);

case 'my_reservations':
    $u = need('participant');
    out(['ok'=>true,'data'=>q("SELECT r.*, a.titre, a.date_debut, a.heure_debut, a.prix, g.nom AS gouvernorat, o.nom AS organisateur
        FROM reservations r JOIN activites a ON a.id=r.activite_id JOIN gouvernorats g ON g.id=a.gouvernorat_id
        JOIN organisations o ON o.id=a.organisation_id WHERE r.user_id=? ORDER BY r.created_at DESC", [$u['id']])->fetchAll()]);

/* ---------- ESPACE ORGANISATEUR ---------- */
case 'my_organisation':
    $u = need('organisateur'); $oid = orgId($u);
    $org = q("SELECT o.*, g.nom AS gouv_nom, d.nom AS deleg_nom FROM organisations o
        JOIN gouvernorats g ON g.id=o.gouvernorat_id LEFT JOIN delegations d ON d.id=o.delegation_id
        WHERE o.id=?", [$oid])->fetch();
    out(['ok'=>true,'data'=>$org]);

case 'org_dashboard':
    $u = need('organisateur'); $oid = orgId($u);
    $d = q("SELECT
        SUM(a.statut='publiee') AS activites_publiees,
        SUM(a.statut='publiee' AND a.date_fin>=CURDATE()) AS a_venir,
        SUM(a.statut='publiee' AND a.date_fin<CURDATE()) AS terminees,
        SUM(a.statut='publiee' AND a.date_fin>=CURDATE() AND a.places_reservees>=a.capacite) AS completes,
        COALESCE(SUM(a.places_reservees),0) AS places_reservees,
        COALESCE(SUM(CASE WHEN a.statut='publiee' THEN a.capacite-a.places_reservees END),0) AS places_disponibles
        FROM activites a WHERE a.organisation_id=?", [$oid])->fetch();
    $d['inscriptions'] = (int)q("SELECT COUNT(*) FROM reservations r JOIN activites a ON a.id=r.activite_id WHERE a.organisation_id=? AND r.statut='confirmee'", [$oid])->fetchColumn();
    out(['ok'=>true,'data'=>$d]);

case 'org_activites':
    $u = need('organisateur'); $oid = orgId($u);
    out(['ok'=>true,'data'=>q("SELECT a.id,a.titre,a.date_debut,a.prix,a.capacite,a.places_reservees,(a.capacite-a.places_reservees) AS places_restantes,
        ROUND(100*a.places_reservees/a.capacite) AS taux_remplissage, c.nom AS categorie, " . STATUT_SQL . " AS statut_affiche
        FROM activites a JOIN categories c ON c.id=a.categorie_id WHERE a.organisation_id=? ORDER BY a.date_debut DESC", [$oid])->fetchAll()]);

case 'org_save_activite':
    $u = need('organisateur'); $oid = orgId($u);
    $id = (int)($in['id'] ?? 0); $publier = !empty($in['publier']);
    $old = null;
    if ($id) {
        $old = q('SELECT * FROM activites WHERE id=? AND organisation_id=?', [$id, $oid])->fetch();
        if (!$old) fail('Activité introuvable ou appartenant à un autre organisateur', 403);
        if ($old['statut'] === 'annulee') fail('Une activité annulée ne peut plus être modifiée');
        if ($old['statut'] === 'publiee' && tropTard($old)) fail('Modification impossible moins de ' . DELAI_MODIF_HEURES . 'h avant le début');
    }
    // Règle d'or : une activité hérite du lieu et des coordonnées de son organisation
    $org = q('SELECT adresse, gouvernorat_id, delegation_id, latitude, longitude FROM organisations WHERE id=?', [$oid])->fetch();
    $format = $in['format'] ?? 'presentiel';
    $enLigne = $format === 'en_ligne';
    $gouv_id = (int)$org['gouvernorat_id'];
    $deleg_id = $org['delegation_id'] ? (int)$org['delegation_id'] : null;
    $adresse = $enLigne ? null : $org['adresse'];
    $lat = $enLigne ? null : $org['latitude'];
    $lng = $enLigne ? null : $org['longitude'];

    $req = ['titre','description','categorie_id','date_debut','date_fin','heure_debut','duree_heures','prix','capacite','format'];
    $manque = [];
    foreach ($req as $f) if (!isset($in[$f]) || trim((string)$in[$f]) === '') $manque[] = $f;
    if ($enLigne && empty(trim($in['lien_acces'] ?? ''))) $manque[] = 'lien_acces';
    if ($manque && ($publier || ($old && $old['statut'] === 'publiee'))) fail('Champs obligatoires manquants : ' . implode(', ', $manque));
    if (empty(trim($in['titre'] ?? ''))) fail('Le titre est obligatoire même pour un brouillon');
    if (!in_array($format, ['presentiel','en_ligne','hybride'], true)) fail('Format invalide');
    if (!empty($in['date_debut']) && !empty($in['date_fin']) && $in['date_fin'] < $in['date_debut']) fail('La date de fin précède la date de début');
    if ((float)($in['prix'] ?? 0) < 0 || (int)($in['capacite'] ?? 1) < 1 || (float)($in['duree_heures'] ?? 1) <= 0) fail('Prix, capacité ou durée incohérents');
    if ($old && (int)$in['capacite'] < $old['places_reservees']) fail("La capacité ne peut pas être inférieure aux places déjà réservées ({$old['places_reservees']})");
    $nv = function($k) use ($in) { return isset($in[$k]) && $in[$k] !== '' ? $in[$k] : null; };
    $statut = $publier ? 'publiee' : ($old['statut'] ?? 'brouillon');
    $vals = [$nv('categorie_id') ?? 1, $in['titre'], $in['description'] ?? '', $gouv_id, $deleg_id, $adresse, $nv('lien_acces'),
        $nv('date_debut') ?? date('Y-m-d'), $nv('date_fin') ?? date('Y-m-d'), $nv('heure_debut') ?? '09:00', $nv('duree_heures') ?? 1, $nv('prix') ?? 0,
        $nv('modalite_paiement'), $nv('capacite') ?? 1, $format, $nv('image'), $lat, $lng, $statut];
    if ($id) {
        q('UPDATE activites SET categorie_id=?,titre=?,description=?,gouvernorat_id=?,delegation_id=?,adresse=?,lien_acces=?,date_debut=?,date_fin=?,heure_debut=?,duree_heures=?,prix=?,modalite_paiement=?,capacite=?,format=?,image=?,latitude=?,longitude=?,statut=? WHERE id=?', [...$vals, $id]);
        if ($old['statut'] === 'publiee') {
            $chg = [];
            foreach (['titre','date_debut','date_fin','heure_debut','prix','format','lien_acces'] as $k) if ((string)$old[$k] !== (string)($in[$k] ?? $old[$k])) $chg[] = "$k : {$old[$k]} → {$in[$k]}";
            if ($chg) foreach (q("SELECT user_id FROM reservations WHERE activite_id=? AND statut='confirmee'", [$id])->fetchAll(PDO::FETCH_COLUMN) as $pid)
                notif((int)$pid, 'modification_activite', "« {$old['titre']} » a été modifiée. " . implode(' ; ', $chg), $id);
        }
    } else {
        q('INSERT INTO activites (categorie_id,titre,description,gouvernorat_id,delegation_id,adresse,lien_acces,date_debut,date_fin,heure_debut,duree_heures,prix,modalite_paiement,capacite,format,image,latitude,longitude,statut,organisation_id) VALUES (' . implode(',', array_fill(0, 20, '?')) . ')', [...$vals, $oid]);
        $id = (int)db()->lastInsertId();
    }
    foreach ((array)($in['images'] ?? []) as $url) if ($url) q('INSERT INTO activite_images (activite_id,url) VALUES (?,?)', [$id, $url]);
    out(['ok'=>true,'id'=>$id,'statut'=>$statut]);

case 'org_set_statut':
    $u = need('organisateur'); $oid = orgId($u);
    $a = q('SELECT * FROM activites WHERE id=? AND organisation_id=?', [(int)($in['id'] ?? 0), $oid])->fetch();
    if (!$a) fail('Activité introuvable ou appartenant à un autre organisateur', 403);
    $act = $in['statut_action'] ?? '';
    if ($act === 'annuler') {
        if ($a['statut'] === 'annulee') fail('Déjà annulée');
        if ($a['statut'] === 'publiee' && tropTard($a)) fail('Annulation impossible moins de ' . DELAI_MODIF_HEURES . 'h avant le début');
        q("UPDATE activites SET statut='annulee' WHERE id=?", [$a['id']]);
        foreach (q("SELECT user_id FROM reservations WHERE activite_id=? AND statut='confirmee'", [$a['id']])->fetchAll(PDO::FETCH_COLUMN) as $pid)
            notif((int)$pid, 'annulation_activite', "L'activité « {$a['titre']} » a été annulée par l'organisateur.", $a['id']);
    } elseif ($act === 'publier') {
        foreach (['description','categorie_id','date_debut','heure_debut','duree_heures','capacite'] as $f) if (empty($a[$f])) fail("Complétez d'abord : $f");
        if ($a['format'] !== 'en_ligne' && !$a['adresse']) fail('Adresse obligatoire');
        q("UPDATE activites SET statut='publiee' WHERE id=? AND statut='brouillon'", [$a['id']]);
    } elseif ($act === 'depublier') {
        if ($a['places_reservees'] > 0) fail('Des participants sont inscrits : annulez l\'activité plutôt que la dépublier');
        q("UPDATE activites SET statut='brouillon' WHERE id=?", [$a['id']]);
    } else fail('statut_action invalide (publier, depublier, annuler)');
    out(['ok'=>true]);

case 'org_participants':
    $u = need('organisateur'); $oid = orgId($u);
    $a = q('SELECT id,titre,capacite,places_reservees,prix FROM activites WHERE id=? AND organisation_id=?', [(int)($in['activite_id'] ?? 0), $oid])->fetch();
    if (!$a) fail("Vous n'avez pas accès à cette activité", 403);
    $p = q("SELECT r.id AS reservation_id, u.nom_complet, u.email, u.telephone, r.nb_places, r.created_at AS date_inscription, r.statut, r.statut_paiement
        FROM reservations r JOIN users u ON u.id=r.user_id WHERE r.activite_id=? ORDER BY r.created_at", [$a['id']])->fetchAll();
    out(['ok'=>true,'activite'=>$a,'total_participants'=>count(array_filter($p, fn($x) => $x['statut']==='confirmee')),'data'=>$p]);

case 'org_update_paiement':
    $u = need('organisateur'); $oid = orgId($u);
    if (!in_array($in['statut_paiement'] ?? '', ['en_attente','paye'], true)) fail('Statut de paiement invalide');
    $ok = q('UPDATE reservations r JOIN activites a ON a.id=r.activite_id SET r.statut_paiement=? WHERE r.id=? AND a.organisation_id=? AND a.prix>0',
            [$in['statut_paiement'], (int)($in['reservation_id'] ?? 0), $oid])->rowCount();
    if (!$ok) fail('Réservation introuvable, déjà à ce statut, ou activité gratuite', 404);
    out(['ok'=>true]);

/* ---------- NOTIFICATIONS ---------- */
case 'notifs':
    $u = need();
    $rows = q('SELECT * FROM notifications WHERE user_id=? ORDER BY created_at DESC, id DESC LIMIT 50', [$u['id']])->fetchAll();
    out(['ok'=>true,'non_lues'=>(int)q('SELECT COUNT(*) FROM notifications WHERE user_id=? AND lue=0', [$u['id']])->fetchColumn(),'data'=>$rows]);
case 'notif_read':
    $u = need();
    q('UPDATE notifications SET lue=1 WHERE user_id=?' . (!empty($in['id']) ? ' AND id=' . (int)$in['id'] : ''), [$u['id']]);
    out(['ok'=>true]);

case 'rappels':
    $n = 0;
    $rows = q("SELECT r.user_id, a.id, a.titre, a.date_debut, a.heure_debut FROM reservations r JOIN activites a ON a.id=r.activite_id
        WHERE r.statut='confirmee' AND a.statut='publiee' AND TIMESTAMP(a.date_debut,a.heure_debut) BETWEEN NOW() AND DATE_ADD(NOW(), INTERVAL 24 HOUR)
        AND NOT EXISTS (SELECT 1 FROM notifications n WHERE n.user_id=r.user_id AND n.activite_id=a.id AND n.type='rappel')")->fetchAll();
    foreach ($rows as $r) { notif((int)$r['user_id'], 'rappel', "Rappel : « {$r['titre']} » commence le {$r['date_debut']} à {$r['heure_debut']}.", (int)$r['id']); $n++; }
    out(['ok'=>true,'rappels_crees'=>$n]);

/* ---------- ADMIN ---------- */
case 'admin_categorie_add':
    need('admin');
    if (empty(trim($in['nom'] ?? ''))) fail('Nom obligatoire');
    q('INSERT INTO categories (nom,description) VALUES (?,?)', [trim($in['nom']), $in['description'] ?? null]);
    out(['ok'=>true,'id'=>(int)db()->lastInsertId()]);
case 'admin_verifier_organisation':
    need('admin');
    q('UPDATE organisations SET verifie=? WHERE id=?', [empty($in['verifie']) ? 0 : 1, (int)($in['organisation_id'] ?? 0)]);
    out(['ok'=>true]);

default: fail('Action inconnue : ' . $action, 404);
}
} catch (PDOException $e) {
    if (db()->inTransaction()) db()->rollBack();
    $dup = $e->errorInfo[1] ?? 0;
    fail($dup === 1062 ? 'Doublon détecté (réservation ou favori déjà existant)' : 'Erreur base de données : ' . $e->getMessage(), $dup === 1062 ? 409 : 500);
}
