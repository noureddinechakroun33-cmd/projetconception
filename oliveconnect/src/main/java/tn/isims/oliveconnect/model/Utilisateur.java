package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlSeeAlso({Agriculteur.class})
public class Utilisateur {

    @XmlAttribute(required = true)
    @XmlID
    private String id;

    @XmlElement(required = true)
    private String nom;

    @XmlElement(required = true)
    private String prenom;

    @XmlElement(required = true)
    private String email;

    @XmlElement(required = true)
    private String motDePasseHash;

    @XmlElement(required = true)
    private String role;

    public Utilisateur() {}

    public Utilisateur(String id, String nom, String prenom, String email, String motDePasseHash, String role) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.motDePasseHash = motDePasseHash;
        this.role = role;
    }

    public boolean authentifier(String motDePasse) {
        return this.motDePasseHash != null && this.motDePasseHash.equals(motDePasse);
    }

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMotDePasseHash() { return motDePasseHash; }
    public void setMotDePasseHash(String motDePasseHash) { this.motDePasseHash = motDePasseHash; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
