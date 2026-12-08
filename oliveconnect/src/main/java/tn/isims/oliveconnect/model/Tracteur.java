package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

@XmlAccessorType(XmlAccessType.FIELD)
public class Tracteur extends Ressource {
    public Tracteur() {}
    public Tracteur(String idRessource, String nom, String etat) {
        super(idRessource, nom, etat);
    }
}
