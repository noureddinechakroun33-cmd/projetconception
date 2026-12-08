package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

@XmlAccessorType(XmlAccessType.FIELD)
public class Benne extends Ressource {
    private double capacite;

    public Benne() {}
    public Benne(String idRessource, String nom, String etat, double capacite) {
        super(idRessource, nom, etat);
        this.capacite = capacite;
    }

    public double getCapacite() { return capacite; }
    public void setCapacite(double capacite) { this.capacite = capacite; }
}
