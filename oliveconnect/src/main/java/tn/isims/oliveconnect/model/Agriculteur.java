package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;

@XmlAccessorType(XmlAccessType.FIELD)
public class Agriculteur extends Utilisateur {

    private String telephone;
    private String region;

    public Agriculteur() {}

    public Agriculteur(String id, String nom, String prenom, String email, String motDePasseHash, String telephone, String region) {
        super(id, nom, prenom, email, motDePasseHash, "AGRICULTEUR");
        this.telephone = telephone;
        this.region = region;
    }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
}
