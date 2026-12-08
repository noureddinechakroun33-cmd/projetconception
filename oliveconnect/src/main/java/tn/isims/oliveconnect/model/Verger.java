package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
public class Verger {

    @XmlAttribute(required = true)
    @XmlID
    private String idVerger;

    private String nom;

    @XmlElement(required = true)
    private double superficie;

    @XmlElement(required = true)
    private String localisation;

    private Double latitude;
    private Double longitude;

    @XmlElement(required = true)
    private String variete;

    @XmlElement(required = true)
    private double maturite;

    @XmlIDREF
    @XmlElement(required = true)
    private Agriculteur proprietaireRef;

    public Verger() {}

    public Verger(String idVerger, String nom, double superficie, String localisation, Double latitude, Double longitude, String variete, double maturite, Agriculteur proprietaireRef) {
        this.idVerger = idVerger;
        this.nom = nom;
        this.superficie = superficie;
        this.localisation = localisation;
        this.latitude = latitude;
        this.longitude = longitude;
        this.variete = variete;
        this.maturite = maturite;
        this.proprietaireRef = proprietaireRef;
    }

    public String getIdVerger() { return idVerger; }
    public void setIdVerger(String idVerger) { this.idVerger = idVerger; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public double getSuperficie() { return superficie; }
    public void setSuperficie(double superficie) { this.superficie = superficie; }

    public String getLocalisation() { return localisation; }
    public void setLocalisation(String localisation) { this.localisation = localisation; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getVariete() { return variete; }
    public void setVariete(String variete) { this.variete = variete; }

    public double getMaturite() { return maturite; }
    public void setMaturite(double maturite) { this.maturite = maturite; }

    public Agriculteur getProprietaireRef() { return proprietaireRef; }
    public void setProprietaireRef(Agriculteur proprietaireRef) { this.proprietaireRef = proprietaireRef; }
}
