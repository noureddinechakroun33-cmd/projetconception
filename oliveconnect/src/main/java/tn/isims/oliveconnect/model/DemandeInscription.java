package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
public class DemandeInscription {

    @XmlAttribute(required = true)
    @XmlID
    private String idDemande;

    private String nomComplet;
    private String nom;
    private String prenom;

    @XmlElement(required = true)
    private String email;

    private String telephone;
    private String region;
    private String motDePasse;

    @XmlElement(required = true)
    private String dateDemande;

    @XmlElement(required = true)
    private String statut;

    public DemandeInscription() {}

    public DemandeInscription(String idDemande, String nomComplet, String email, String dateDemande, String statut) {
        this.idDemande = idDemande;
        this.nomComplet = nomComplet;
        this.email = email;
        this.dateDemande = dateDemande;
        this.statut = statut;
    }

    public String getIdDemande() { return idDemande; }
    public void setIdDemande(String idDemande) { this.idDemande = idDemande; }

    public String getNomComplet() { return nomComplet; }
    public void setNomComplet(String nomComplet) { this.nomComplet = nomComplet; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }

    public String getDateDemande() { return dateDemande; }
    public void setDateDemande(String dateDemande) { this.dateDemande = dateDemande; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}
