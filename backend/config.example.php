<?php
// Paramètres XAMPP / WAMP par défaut. Adapter si besoin.
const DB_HOST = 'localhost';
const DB_NAME = 'activites_tunisie';
const DB_USER = 'root';
const DB_PASS = '';
const DELAI_MODIF_HEURES = 24; // pas de modification / annulation moins de 24h avant l'activité

function db(): PDO {
    static $pdo = null;
    if (!$pdo) {
        $pdo = new PDO('mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4', DB_USER, DB_PASS, [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
        ]);
    }
    return $pdo;
}
