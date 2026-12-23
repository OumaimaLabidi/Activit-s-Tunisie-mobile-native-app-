package com.example.activitestunisie.data.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class Reservation implements Serializable {
    @SerializedName("id")
    private int id;
    @SerializedName("activite_id")
    private int activiteId;
    @SerializedName("user_id")
    private int userId;
    @SerializedName("nb_places")
    private int nbPlaces;
    @SerializedName("statut")
    private String statut; // "confirmee", "annulee"
    @SerializedName("statut_paiement")
    private String statutPaiement; // "non_applicable", "en_attente", "paye"
    @SerializedName("created_at")
    private String createdAt;

    // Additional fields returned by my_reservations
    @SerializedName("titre")
    private String titre;
    @SerializedName("date_debut")
    private String dateDebut;
    @SerializedName("heure_debut")
    private String heureDebut;
    @SerializedName("prix")
    private double prix;
    @SerializedName("gouvernorat")
    private String gouvernorat;
    @SerializedName("organisateur")
    private String organisateur;

    public Reservation() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getActiviteId() { return activiteId; }
    public void setActiviteId(int activiteId) { this.activiteId = activiteId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getNbPlaces() { return nbPlaces; }
    public void setNbPlaces(int nbPlaces) { this.nbPlaces = nbPlaces; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public String getStatutPaiement() { return statutPaiement; }
    public void setStatutPaiement(String statutPaiement) { this.statutPaiement = statutPaiement; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getDateDebut() { return dateDebut; }
    public void setDateDebut(String dateDebut) { this.dateDebut = dateDebut; }

    public String getHeureDebut() { return heureDebut; }
    public void setHeureDebut(String heureDebut) { this.heureDebut = heureDebut; }

    public double getPrix() { return prix; }
    public void setPrix(double prix) { this.prix = prix; }

    public String getGouvernorat() { return gouvernorat; }
    public void setGouvernorat(String gouvernorat) { this.gouvernorat = gouvernorat; }

    public String getOrganisateur() { return organisateur; }
    public void setOrganisateur(String organisateur) { this.organisateur = organisateur; }
}
