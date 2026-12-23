package com.example.activitestunisie.data.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class Organisation implements Serializable {
    @SerializedName("nom")
    private String nom;
    @SerializedName("type")
    private String type;
    @SerializedName("presentation")
    private String presentation;
    @SerializedName("email_pro")
    private String emailPro;
    @SerializedName("telephone_pro")
    private String telephonePro;
    @SerializedName("adresse")
    private String adresse;
    @SerializedName("gouvernorat")
    private String gouvernorat;
    @SerializedName("delegation")
    private String delegation;

    public Organisation() {}

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getPresentation() { return presentation; }
    public void setPresentation(String presentation) { this.presentation = presentation; }

    public String getEmailPro() { return emailPro; }
    public void setEmailPro(String emailPro) { this.emailPro = emailPro; }

    public String getTelephonePro() { return telephonePro; }
    public void setTelephonePro(String telephonePro) { this.telephonePro = telephonePro; }

    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }

    public String getGouvernorat() { return gouvernorat; }
    public void setGouvernorat(String gouvernorat) { this.gouvernorat = gouvernorat; }

    public String getDelegation() { return delegation; }
    public void setDelegation(String delegation) { this.delegation = delegation; }
}
