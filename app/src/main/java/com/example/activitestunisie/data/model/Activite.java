package com.example.activitestunisie.data.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;

public class Activite implements Serializable {
    @SerializedName("id")
    private int id;
    @SerializedName("organisation_id")
    private int organisationId;
    @SerializedName("categorie_id")
    private int categorieId;
    @SerializedName("titre")
    private String titre;
    @SerializedName("description")
    private String description;
    @SerializedName("gouvernorat_id")
    private int gouvernoratId;
    @SerializedName("delegation_id")
    private Integer delegationId;
    @SerializedName("adresse")
    private String adresse;
    @SerializedName("lien_acces")
    private String lienAcces;
    @SerializedName("date_debut")
    private String dateDebut;
    @SerializedName("date_fin")
    private String dateFin;
    @SerializedName("heure_debut")
    private String heureDebut;
    @SerializedName("duree_heures")
    private double dureeHeures;
    @SerializedName("prix")
    private double prix;
    @SerializedName("modalite_paiement")
    private String modalitePaiement;
    @SerializedName("capacite")
    private int capacite;
    @SerializedName("places_reservees")
    private int placesReservees;
    @SerializedName("places_restantes")
    private int placesRestantes;
    @SerializedName("gratuit")
    private boolean gratuit;
    @SerializedName("format")
    private String format; // "presentiel", "en_ligne", "hybride"
    @SerializedName("image")
    private String image;
    @SerializedName("latitude")
    private Double latitude;
    @SerializedName("longitude")
    private Double longitude;
    @SerializedName("statut")
    private String statut; // "brouillon", "publiee", "annulee"
    @SerializedName("statut_affiche")
    private String statutAffiche; // "brouillon", "publiee", "complete", "terminee", "annulee"
    @SerializedName("categorie")
    private String categorie;
    @SerializedName("organisateur")
    private String organisateur;
    @SerializedName("organisateur_verifie")
    private boolean organisateurVerifie;
    @SerializedName("gouvernorat")
    private String gouvernorat;
    @SerializedName("delegation")
    private String delegation;
    @SerializedName("distance_km")
    private Double distanceKm;
    @SerializedName("favori")
    private boolean favori;

    @SerializedName("images")
    private List<String> images;
    @SerializedName("organisation")
    private Organisation organisation;
    @SerializedName("ma_reservation")
    private Reservation maReservation;

    public Activite() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getOrganisationId() { return organisationId; }
    public void setOrganisationId(int organisationId) { this.organisationId = organisationId; }

    public int getCategorieId() { return categorieId; }
    public void setCategorieId(int categorieId) { this.categorieId = categorieId; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getGouvernoratId() { return gouvernoratId; }
    public void setGouvernoratId(int gouvernoratId) { this.gouvernoratId = gouvernoratId; }

    public Integer getDelegationId() { return delegationId; }
    public void setDelegationId(Integer delegationId) { this.delegationId = delegationId; }

    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }

    public String getLienAcces() { return lienAcces; }
    public void setLienAcces(String lienAcces) { this.lienAcces = lienAcces; }

    public String getDateDebut() { return dateDebut; }
    public void setDateDebut(String dateDebut) { this.dateDebut = dateDebut; }

    public String getDateFin() { return dateFin; }
    public void setDateFin(String dateFin) { this.dateFin = dateFin; }

    public String getHeureDebut() { return heureDebut; }
    public void setHeureDebut(String heureDebut) { this.heureDebut = heureDebut; }

    public double getDureeHeures() { return dureeHeures; }
    public void setDureeHeures(double dureeHeures) { this.dureeHeures = dureeHeures; }

    public double getPrix() { return prix; }
    public void setPrix(double prix) { this.prix = prix; }

    public String getModalitePaiement() { return modalitePaiement; }
    public void setModalitePaiement(String modalitePaiement) { this.modalitePaiement = modalitePaiement; }

    public int getCapacite() { return capacite; }
    public void setCapacite(int capacite) { this.capacite = capacite; }

    public int getPlacesReservees() { return placesReservees; }
    public void setPlacesReservees(int placesReservees) { this.placesReservees = placesReservees; }

    public int getPlacesRestantes() { return placesRestantes; }
    public void setPlacesRestantes(int placesRestantes) { this.placesRestantes = placesRestantes; }

    public boolean isGratuit() { return gratuit || prix == 0; }
    public void setGratuit(boolean gratuit) { this.gratuit = gratuit; }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public String getStatutAffiche() { return statutAffiche; }
    public void setStatutAffiche(String statutAffiche) { this.statutAffiche = statutAffiche; }

    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }

    public String getOrganisateur() { return organisateur; }
    public void setOrganisateur(String organisateur) { this.organisateur = organisateur; }

    public boolean isOrganisateurVerifie() { return organisateurVerifie; }
    public void setOrganisateurVerifie(boolean organisateurVerifie) { this.organisateurVerifie = organisateurVerifie; }

    public String getGouvernorat() { return gouvernorat; }
    public void setGouvernorat(String gouvernorat) { this.gouvernorat = gouvernorat; }

    public String getDelegation() { return delegation; }
    public void setDelegation(String delegation) { this.delegation = delegation; }

    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }

    public boolean isFavori() { return favori; }
    public void setFavori(boolean favori) { this.favori = favori; }

    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }

    public Organisation getOrganisation() { return organisation; }
    public void setOrganisation(Organisation organisation) { this.organisation = organisation; }

    public Reservation getMaReservation() { return maReservation; }
    public void setMaReservation(Reservation maReservation) { this.maReservation = maReservation; }
}
