-- ============================================================
-- Activités Tunisie : base de données MySQL / MariaDB
-- Import : phpMyAdmin > Importer, ou : mysql -u root < database.sql
-- Comptes de test : mot de passe "Test1234!" pour tous
-- ============================================================
DROP DATABASE IF EXISTS activites_tunisie;
CREATE DATABASE activites_tunisie CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE activites_tunisie;

CREATE TABLE gouvernorats (
  id TINYINT UNSIGNED PRIMARY KEY,
  nom VARCHAR(50) NOT NULL UNIQUE,
  latitude DECIMAL(9,6) NOT NULL,
  longitude DECIMAL(9,6) NOT NULL   -- centre du gouvernorat, sert au calcul de distance si l'activité n'a pas de GPS
);

CREATE TABLE delegations (
  id SMALLINT UNSIGNED PRIMARY KEY,
  gouvernorat_id TINYINT UNSIGNED NOT NULL,
  nom VARCHAR(80) NOT NULL,
  FOREIGN KEY (gouvernorat_id) REFERENCES gouvernorats(id)
);

CREATE TABLE categories (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(80) NOT NULL UNIQUE,
  description VARCHAR(255) NULL
);

CREATE TABLE users (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nom_complet VARCHAR(100) NOT NULL,
  email VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  telephone VARCHAR(20) NOT NULL,
  role ENUM('participant','organisateur','admin') NOT NULL,
  photo VARCHAR(255) NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE organisations (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id INT UNSIGNED NOT NULL UNIQUE,
  nom VARCHAR(120) NOT NULL,
  type ENUM('association','centre','agence','independant','club','autre') NOT NULL,
  presentation TEXT NULL,
  email_pro VARCHAR(120) NOT NULL,
  telephone_pro VARCHAR(20) NOT NULL,
  adresse VARCHAR(255) NOT NULL,
  gouvernorat_id TINYINT UNSIGNED NOT NULL,
  delegation_id SMALLINT UNSIGNED NULL,
  logo VARCHAR(255) NULL,
  verifie TINYINT(1) NOT NULL DEFAULT 0,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (gouvernorat_id) REFERENCES gouvernorats(id),
  FOREIGN KEY (delegation_id) REFERENCES delegations(id)
);

CREATE TABLE activites (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  organisation_id INT UNSIGNED NOT NULL,
  categorie_id INT UNSIGNED NOT NULL,
  titre VARCHAR(150) NOT NULL,
  description TEXT NOT NULL,
  gouvernorat_id TINYINT UNSIGNED NOT NULL,
  delegation_id SMALLINT UNSIGNED NULL,
  adresse VARCHAR(255) NULL,
  lien_acces VARCHAR(255) NULL,            -- pour les activités en ligne
  date_debut DATE NOT NULL,
  date_fin DATE NOT NULL,
  heure_debut TIME NOT NULL,
  duree_heures DECIMAL(6,1) NOT NULL,
  prix DECIMAL(8,2) NOT NULL DEFAULT 0,    -- 0 = gratuit
  modalite_paiement VARCHAR(120) NULL,
  capacite INT UNSIGNED NOT NULL,
  places_reservees INT UNSIGNED NOT NULL DEFAULT 0,
  format ENUM('presentiel','en_ligne','hybride') NOT NULL,
  image VARCHAR(255) NULL,
  latitude DECIMAL(9,6) NULL,
  longitude DECIMAL(9,6) NULL,
  statut ENUM('brouillon','publiee','annulee') NOT NULL DEFAULT 'brouillon',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_capacite CHECK (places_reservees <= capacite),
  CONSTRAINT chk_dates CHECK (date_fin >= date_debut),
  FOREIGN KEY (organisation_id) REFERENCES organisations(id) ON DELETE CASCADE,
  FOREIGN KEY (categorie_id) REFERENCES categories(id),
  FOREIGN KEY (gouvernorat_id) REFERENCES gouvernorats(id),
  FOREIGN KEY (delegation_id) REFERENCES delegations(id),
  INDEX idx_filtre (statut, date_debut, gouvernorat_id, categorie_id)
);

CREATE TABLE activite_images (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  activite_id INT UNSIGNED NOT NULL,
  url VARCHAR(255) NOT NULL,
  FOREIGN KEY (activite_id) REFERENCES activites(id) ON DELETE CASCADE
);

CREATE TABLE favoris (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id INT UNSIGNED NOT NULL,
  activite_id INT UNSIGNED NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_favori (user_id, activite_id),     -- jamais deux fois le même favori
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (activite_id) REFERENCES activites(id) ON DELETE CASCADE
);

CREATE TABLE reservations (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  activite_id INT UNSIGNED NOT NULL,
  user_id INT UNSIGNED NOT NULL,
  nb_places INT UNSIGNED NOT NULL DEFAULT 1,
  statut ENUM('confirmee','annulee') NOT NULL DEFAULT 'confirmee',
  statut_paiement ENUM('non_applicable','en_attente','paye') NOT NULL DEFAULT 'non_applicable',
  -- 1 si la réservation est active, NULL sinon : l'unicité ne porte que sur les actives
  actif TINYINT AS (IF(statut='confirmee', 1, NULL)) STORED,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_nb CHECK (nb_places >= 1),
  UNIQUE KEY uq_reservation_active (activite_id, user_id, actif),
  FOREIGN KEY (activite_id) REFERENCES activites(id) ON DELETE CASCADE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE notifications (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id INT UNSIGNED NOT NULL,
  type VARCHAR(40) NOT NULL,   -- confirmation, annulation_activite, modification_activite, rappel, nouvelle_reservation, annulation_reservation, activite_complete
  message VARCHAR(500) NOT NULL,
  activite_id INT UNSIGNED NULL,
  lue TINYINT(1) NOT NULL DEFAULT 0,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_user (user_id, lue)
);

-- ===================== DONNÉES DE RÉFÉRENCE =====================
INSERT INTO gouvernorats (id, nom, latitude, longitude) VALUES
(1,'Tunis',36.8065,10.1815),
(2,'Ariana',36.8665,10.1647),
(3,'Ben Arous',36.7531,10.2189),
(4,'Manouba',36.8101,10.0863),
(5,'Nabeul',36.4561,10.7376),
(6,'Zaghouan',36.4029,10.1429),
(7,'Bizerte',37.2744,9.8739),
(8,'Béja',36.7256,9.1817),
(9,'Jendouba',36.5011,8.7802),
(10,'Le Kef',36.1822,8.7148),
(11,'Siliana',36.085,9.3708),
(12,'Sousse',35.8256,10.6084),
(13,'Monastir',35.7643,10.8113),
(14,'Mahdia',35.5047,11.0622),
(15,'Sfax',34.7406,10.7603),
(16,'Kairouan',35.6781,10.0963),
(17,'Kasserine',35.1676,8.8365),
(18,'Sidi Bouzid',35.0382,9.4849),
(19,'Gabès',33.8815,10.0982),
(20,'Médenine',33.3549,10.5055),
(21,'Tataouine',32.9297,10.4518),
(22,'Gafsa',34.425,8.7842),
(23,'Tozeur',33.9197,8.1335),
(24,'Kébili',33.7044,8.969);

INSERT INTO delegations (id, gouvernorat_id, nom) VALUES
(1,1,'Tunis Médina'),(2,1,'Le Bardo'),(3,1,'La Marsa'),(4,2,'Ariana Ville'),(5,2,'Raoued'),
(6,3,'Ben Arous'),(7,3,'Radès'),(8,4,'Manouba'),(9,5,'Nabeul'),(10,5,'Hammamet'),
(11,12,'Sousse Médina'),(12,12,'Hammam Sousse'),(13,13,'Monastir'),(14,15,'Sfax Ville'),
(15,15,'Sfax Sud'),(16,16,'Kairouan Nord'),(17,23,'Tozeur'),(18,20,'Djerba Houmt Souk'),
(19,7,'Bizerte Nord'),(20,19,'Gabès Ville'),(21,22,'Gafsa Nord'),(22,14,'Mahdia');

INSERT INTO categories (id, nom, description) VALUES
(1,'Formations professionnelles','Informatique, gestion, marketing, entrepreneuriat, langues'),
(2,'Art et artisanat','Calligraphie, peinture, poterie, photographie, couture'),
(3,'Loisirs et divertissement','Échecs, jeux de société, clubs de lecture, ateliers culinaires'),
(4,'Culture et patrimoine','Visites culturelles, histoire, expositions, traditions'),
(5,'Sport et bien-être','Yoga, fitness, randonnée, danse'),
(6,'Événements et rencontres','Conférences, séminaires, portes ouvertes');

-- ===================== COMPTES DE TEST (mot de passe : Test1234!) =====================
INSERT INTO users (id, nom_complet, email, password_hash, telephone, role) VALUES
(1,'Administrateur','admin@activites.tn','$2y$10$sXePB8uG1DkPtYuuGUgdsOVvvNEIjdHRQg1cNHwIcxEII6sCbr.j6','20000000','admin'),
(2,'Sami Ben Ali','org1@activites.tn','$2y$10$sXePB8uG1DkPtYuuGUgdsOVvvNEIjdHRQg1cNHwIcxEII6sCbr.j6','21111111','organisateur'),
(3,'Leila Trabelsi','org2@activites.tn','$2y$10$sXePB8uG1DkPtYuuGUgdsOVvvNEIjdHRQg1cNHwIcxEII6sCbr.j6','22222222','organisateur'),
(4,'Karim Jaziri','org3@activites.tn','$2y$10$sXePB8uG1DkPtYuuGUgdsOVvvNEIjdHRQg1cNHwIcxEII6sCbr.j6','23333333','organisateur'),
(5,'Nour Hamdi','org4@activites.tn','$2y$10$sXePB8uG1DkPtYuuGUgdsOVvvNEIjdHRQg1cNHwIcxEII6sCbr.j6','24444444','organisateur'),
(6,'Amine Gharbi','amine@test.tn','$2y$10$sXePB8uG1DkPtYuuGUgdsOVvvNEIjdHRQg1cNHwIcxEII6sCbr.j6','25555555','participant'),
(7,'Salma Mejri','salma@test.tn','$2y$10$sXePB8uG1DkPtYuuGUgdsOVvvNEIjdHRQg1cNHwIcxEII6sCbr.j6','26666666','participant'),
(8,'Yassine Kooli','yassine@test.tn','$2y$10$sXePB8uG1DkPtYuuGUgdsOVvvNEIjdHRQg1cNHwIcxEII6sCbr.j6','27777777','participant');

INSERT INTO organisations (id, user_id, nom, type, presentation, email_pro, telephone_pro, adresse, gouvernorat_id, delegation_id, verifie) VALUES
(1,2,'Centre InnoForm','centre','Centre de formation en informatique et gestion.','contact@innoform.tn','71000001','12 Rue de la Liberté, Tunis',1,1,1),
(2,3,'Association Les Arts du Sud','association','Association culturelle et artistique du sud.','arts@sud.tn','74000002','Avenue Habib Bourguiba, Sfax',15,14,1),
(3,4,'Club Sport et Santé Sousse','club','Club de sport, yoga et randonnée.','club@sportsante.tn','73000003','Boulevard de la Corniche, Sousse',12,11,1),
(4,5,'Heritage Tours Tunisie','agence','Agence de visites culturelles et événements.','info@heritage.tn','77000004','Place de la Grande Mosquée, Kairouan',16,16,1);

-- ===================== 20 ACTIVITÉS DE BASE =====================
INSERT INTO activites (id, organisation_id, categorie_id, titre, description, gouvernorat_id, delegation_id, adresse, lien_acces, date_debut, date_fin, heure_debut, duree_heures, prix, modalite_paiement, capacite, format, latitude, longitude, statut) VALUES
(1,1,1,'Développement web avec HTML, CSS et JavaScript','Formation intensive pour créer un site web complet.',1,1,'12 Rue de la Liberté, Tunis',NULL,'2027-01-12','2027-01-14','09:00:00',21,150,'Paiement sur place en espèces',25,'presentiel',36.800000,10.180000,'publiee'),
(2,1,1,'Introduction à Python et analyse de données','Bases de Python, pandas et visualisation.',1,2,'Le Bardo, Tunis',NULL,'2027-01-20','2027-01-22','14:00:00',15,120,'Paiement sur place',20,'hybride',NULL,NULL,'publiee'),
(3,1,1,'Comptabilité pour entrepreneurs','Comprendre les bases de la comptabilité d''une PME.',1,1,NULL,'https://meet.example.com/compta','2027-02-03','2027-02-03','18:00:00',3,0,NULL,50,'en_ligne',NULL,NULL,'publiee'),
(4,1,1,'Marketing digital et réseaux sociaux','Stratégie de contenu et publicité en ligne.',2,4,'Ariana Ville',NULL,'2027-02-10','2027-02-12','09:30:00',18,180,'Paiement sur place',15,'presentiel',NULL,NULL,'publiee'),
(5,1,1,'Atelier CV et entretien d''embauche (complet)','Préparer son CV et réussir ses entretiens.',1,1,'12 Rue de la Liberté, Tunis',NULL,'2027-01-25','2027-01-25','10:00:00',3,0,NULL,2,'presentiel',NULL,NULL,'publiee'),
(6,2,2,'Calligraphie arabe pour débutants','Initiation aux styles Naskh et Thuluth.',15,14,'Avenue Habib Bourguiba, Sfax',NULL,'2027-01-15','2027-02-05','16:00:00',12,60,'Paiement sur place',12,'presentiel',34.740000,10.760000,'publiee'),
(7,2,2,'Atelier de poterie traditionnelle','Modelage et cuisson de pièces en argile.',15,15,'Sfax Sud',NULL,'2027-02-14','2027-02-14','10:00:00',4,40,'Paiement sur place',10,'presentiel',NULL,NULL,'publiee'),
(8,2,2,'Photographie de rue','Sortie photo et techniques de composition.',15,14,'Médina de Sfax',NULL,'2027-01-30','2027-01-30','08:30:00',5,25,'Paiement sur place',15,'presentiel',NULL,NULL,'publiee'),
(9,2,3,'Club de lecture : romans maghrébins','Rencontre mensuelle autour d''un roman.',15,14,'Café culturel, Sfax',NULL,'2027-02-20','2027-02-20','17:00:00',2,0,NULL,30,'presentiel',NULL,NULL,'publiee'),
(10,2,3,'Tournoi d''échecs amical','Tournoi ouvert à tous les niveaux.',15,14,'Maison de la culture, Sfax',NULL,'2027-03-06','2027-03-06','09:00:00',7,10,'Paiement sur place',40,'presentiel',NULL,NULL,'publiee'),
(11,3,5,'Yoga au lever du soleil','Séance de yoga face à la mer.',12,11,'Corniche de Sousse',NULL,'2027-01-18','2027-01-18','07:00:00',2,15,'Paiement sur place',20,'presentiel',35.830000,10.640000,'publiee'),
(12,3,5,'Randonnée au Jebel Zaghouan','Randonnée guidée de niveau intermédiaire.',6,NULL,'Départ place du village',NULL,'2027-02-07','2027-02-07','07:30:00',6,20,'Paiement sur place',25,'presentiel',NULL,NULL,'publiee'),
(13,3,5,'Cours de danse orientale','Cours collectif pour débutantes et débutants.',12,12,'Hammam Sousse',NULL,'2027-01-27','2027-03-17','19:00:00',16,80,'Paiement sur place',18,'presentiel',NULL,NULL,'publiee'),
(14,3,5,'Fitness en ligne : séance découverte','Séance de remise en forme à la maison.',12,11,NULL,'https://meet.example.com/fitness','2027-01-22','2027-01-22','18:30:00',1,0,NULL,100,'en_ligne',NULL,NULL,'publiee'),
(15,4,4,'Visite guidée de la Grande Mosquée de Kairouan','Histoire et architecture du monument.',16,16,'Grande Mosquée, Kairouan',NULL,'2027-01-31','2027-01-31','10:00:00',3,10,'Paiement sur place',30,'presentiel',35.680000,10.100000,'publiee'),
(16,4,4,'Découverte des traditions de Tozeur','Journée patrimoine : médina, oasis et artisanat.',23,17,'Médina de Tozeur',NULL,'2027-02-18','2027-02-19','08:00:00',16,90,'Paiement sur place',20,'presentiel',33.920000,8.130000,'publiee'),
(17,4,4,'Exposition sur le patrimoine de Djerba','Exposition de photos et d''objets anciens.',20,18,'Houmt Souk, Djerba',NULL,'2027-03-01','2027-03-10','10:00:00',40,0,NULL,200,'presentiel',NULL,NULL,'publiee'),
(18,4,6,'Conférence : Jeunes et entrepreneuriat','Conférence avec des entrepreneurs tunisiens.',1,3,'La Marsa, Tunis',NULL,'2027-02-25','2027-02-25','15:00:00',3,0,NULL,150,'hybride',NULL,NULL,'publiee'),
(19,4,6,'Journée portes ouvertes des associations','Rencontre entre associations et public.',5,10,'Hammamet',NULL,'2027-03-13','2027-03-13','09:00:00',8,0,NULL,300,'presentiel',NULL,NULL,'publiee'),
(20,1,1,'Initiation à Excel (terminée)','Session passée, sert à tester le statut « terminée ».',1,1,'12 Rue de la Liberté, Tunis',NULL,'2026-11-10','2026-11-10','09:00:00',6,30,'Paiement sur place',20,'presentiel',NULL,NULL,'publiee'),
(21,2,2,'Brouillon : atelier de couture','Activité non publiée, sert à tester le brouillon.',15,14,'Sfax',NULL,'2027-04-01','2027-04-01','10:00:00',4,30,'Paiement sur place',10,'presentiel',NULL,NULL,'brouillon');

INSERT INTO reservations (activite_id, user_id, nb_places, statut, statut_paiement) VALUES
(1,6,2,'confirmee','en_attente'),
(1,7,1,'confirmee','paye'),
(3,6,1,'confirmee','non_applicable'),
(5,6,1,'confirmee','non_applicable'),
(5,7,1,'confirmee','non_applicable'),
(6,8,1,'confirmee','en_attente'),
(11,7,2,'confirmee','en_attente'),
(15,8,1,'annulee','en_attente'),
(20,6,1,'confirmee','paye');

-- Places réservées recalculées à partir des réservations actives
UPDATE activites a SET places_reservees = COALESCE(
  (SELECT SUM(nb_places) FROM reservations r WHERE r.activite_id = a.id AND r.statut = 'confirmee'), 0);

INSERT INTO favoris (user_id, activite_id) VALUES (6,6),(6,15),(7,1),(8,11);

INSERT INTO notifications (user_id, type, message, activite_id) VALUES
(6,'confirmation','Votre réservation pour « Développement web avec HTML, CSS et JavaScript » est confirmée.',1),
(2,'nouvelle_reservation','Nouvelle réservation (2 places) pour « Développement web avec HTML, CSS et JavaScript ».',1);
