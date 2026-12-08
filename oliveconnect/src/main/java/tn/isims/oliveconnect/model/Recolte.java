package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
public class Recolte {

    @XmlAttribute(required = true)
    @XmlID
    private String idRecolte;

    @XmlElement(required = true)
    private String dateDeclaration;

    @XmlElement(required = true)
    private String type; // planifiée | urgente

    @XmlElement(required = true)
    private double quantiteEstimee;

    private double quantiteRecoltee;

    @XmlElement(required = true)
    private String statut;

    @XmlIDREF
    @XmlElement(required = true)
    private Verger vergerRef;

    public Recolte() {}

    public Recolte(String idRecolte, String dateDeclaration, String type, double quantiteEstimee, double quantiteRecoltee, String statut, Verger vergerRef) {
        this.idRecolte = idRecolte;
        this.dateDeclaration = dateDeclaration;
        this.type = type;
        this.quantiteEstimee = quantiteEstimee;
        this.quantiteRecoltee = quantiteRecoltee;
        this.statut = statut;
        this.vergerRef = vergerRef;
    }

    public String getIdRecolte() { return idRecolte; }
    public void setIdRecolte(String idRecolte) { this.idRecolte = idRecolte; }

    public String getDateDeclaration() { return dateDeclaration; }
    public void setDateDeclaration(String dateDeclaration) { this.dateDeclaration = dateDeclaration; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public double getQuantiteEstimee() { return quantiteEstimee; }
    public void setQuantiteEstimee(double quantiteEstimee) { this.quantiteEstimee = quantiteEstimee; }

    public double getQuantiteRecoltee() { return quantiteRecoltee; }
    public void setQuantiteRecoltee(double quantiteRecoltee) { this.quantiteRecoltee = quantiteRecoltee; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public Verger getVergerRef() { return vergerRef; }
    public void setVergerRef(Verger vergerRef) { this.vergerRef = vergerRef; }
}
