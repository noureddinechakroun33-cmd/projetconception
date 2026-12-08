package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
public class Pressoir {

    @XmlAttribute(required = true)
    @XmlID
    private String idPressoir;

    @XmlElement(required = true)
    private String nom;

    @XmlElement(required = true)
    private double capaciteTraitement;

    public Pressoir() {}

    public Pressoir(String idPressoir, String nom, double capaciteTraitement) {
        this.idPressoir = idPressoir;
        this.nom = nom;
        this.capaciteTraitement = capaciteTraitement;
    }

    public String getIdPressoir() { return idPressoir; }
    public void setIdPressoir(String idPressoir) { this.idPressoir = idPressoir; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public double getCapaciteTraitement() { return capaciteTraitement; }
    public void setCapaciteTraitement(double capaciteTraitement) { this.capaciteTraitement = capaciteTraitement; }
}
