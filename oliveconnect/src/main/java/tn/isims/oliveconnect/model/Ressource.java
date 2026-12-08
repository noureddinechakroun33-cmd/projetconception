package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlSeeAlso({Ouvrier.class, Tracteur.class, Benne.class, Materiel.class})
public abstract class Ressource {

    @XmlAttribute(required = true)
    @XmlID
    private String idRessource;

    @XmlElement(required = true)
    private String nom;

    @XmlElement(required = true)
    private String etat;

    public Ressource() {}

    public Ressource(String idRessource, String nom, String etat) {
        this.idRessource = idRessource;
        this.nom = nom;
        this.etat = etat;
    }

    public boolean verifierDisponibilite() {
        return "Disponible".equalsIgnoreCase(this.etat);
    }

    public String getTypeRessource() {
        return this.getClass().getSimpleName();
    }

    public String getIdRessource() { return idRessource; }
    public void setIdRessource(String idRessource) { this.idRessource = idRessource; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getEtat() { return etat; }
    public void setEtat(String etat) { this.etat = etat; }
}
