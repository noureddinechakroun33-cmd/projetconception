package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlID;

@XmlAccessorType(XmlAccessType.FIELD)
public class MessageAffectation {

    @XmlAttribute(required = true)
    @XmlID
    private String idMessage;

    @XmlElement(required = true)
    private String dateEnvoi;

    @XmlElement(required = true)
    private String contenu;

    @XmlElement(required = true)
    private String auteurNom;

    @XmlElement(required = true)
    private String auteurRole;

    public MessageAffectation() {}

    public MessageAffectation(String idMessage, String dateEnvoi, String contenu, String auteurNom, String auteurRole) {
        this.idMessage = idMessage;
        this.dateEnvoi = dateEnvoi;
        this.contenu = contenu;
        this.auteurNom = auteurNom;
        this.auteurRole = auteurRole;
    }

    public String getIdMessage() { return idMessage; }
    public void setIdMessage(String idMessage) { this.idMessage = idMessage; }

    public String getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(String dateEnvoi) { this.dateEnvoi = dateEnvoi; }

    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }

    public String getAuteurNom() { return auteurNom; }
    public void setAuteurNom(String auteurNom) { this.auteurNom = auteurNom; }

    public String getAuteurRole() { return auteurRole; }
    public void setAuteurRole(String auteurRole) { this.auteurRole = auteurRole; }
}
