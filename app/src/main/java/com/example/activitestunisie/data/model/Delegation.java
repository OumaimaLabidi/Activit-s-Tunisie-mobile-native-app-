package com.example.activitestunisie.data.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class Delegation implements Serializable {
    @SerializedName("id")
    private int id;
    @SerializedName("gouvernorat_id")
    private int gouvernoratId;
    @SerializedName("nom")
    private String nom;

    public Delegation() {}

    public Delegation(int id, int gouvernoratId, String nom) {
        this.id = id;
        this.gouvernoratId = gouvernoratId;
        this.nom = nom;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getGouvernoratId() { return gouvernoratId; }
    public void setGouvernoratId(int gouvernoratId) { this.gouvernoratId = gouvernoratId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    @Override
    public String toString() {
        return nom != null ? nom : "";
    }
}
