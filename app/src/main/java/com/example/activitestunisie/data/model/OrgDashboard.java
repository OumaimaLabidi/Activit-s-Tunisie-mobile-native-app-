package com.example.activitestunisie.data.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class OrgDashboard implements Serializable {
    @SerializedName("activites_publiees")
    private int activitesPubliees;
    @SerializedName("a_venir")
    private int aVenir;
    @SerializedName("terminees")
    private int terminees;
    @SerializedName("completes")
    private int completes;
    @SerializedName("places_reservees")
    private int placesReservees;
    @SerializedName("places_disponibles")
    private int placesDisponibles;
    @SerializedName("inscriptions")
    private int inscriptions;

    public OrgDashboard() {}

    public int getActivitesPubliees() { return activitesPubliees; }
    public void setActivitesPubliees(int activitesPubliees) { this.activitesPubliees = activitesPubliees; }

    public int getAVenir() { return aVenir; }
    public void setAVenir(int aVenir) { this.aVenir = aVenir; }

    public int getTerminees() { return terminees; }
    public void setTerminees(int terminees) { this.terminees = terminees; }

    public int getCompletes() { return completes; }
    public void setCompletes(int completes) { this.completes = completes; }

    public int getPlacesReservees() { return placesReservees; }
    public void setPlacesReservees(int placesReservees) { this.placesReservees = placesReservees; }

    public int getPlacesDisponibles() { return placesDisponibles; }
    public void setPlacesDisponibles(int placesDisponibles) { this.placesDisponibles = placesDisponibles; }

    public int getInscriptions() { return inscriptions; }
    public void setInscriptions(int inscriptions) { this.inscriptions = inscriptions; }
}
