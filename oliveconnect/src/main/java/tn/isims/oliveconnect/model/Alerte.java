package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
public class Alerte {

    @XmlAttribute(required = true)
    @XmlID
    private String idAlerte;

    @XmlElement(required = true)
    private String type;

    @XmlElement(required = true)
    private String description;

    @XmlElement(required = true)
    private String dateSignalement;

    @XmlElement(required = true)
    private String statut;

    @XmlIDREF
    @XmlElement(required = true)
    private Verger vergerRef;

    public Alerte() {}

    public Alerte(String idAlerte, String type, String description, String dateSignalement, String statut, Verger vergerRef) {
        this.idAlerte = idAlerte;
        this.type = type;
        this.description = description;
        this.dateSignalement = dateSignalement;
        this.statut = statut;
        this.vergerRef = vergerRef;
    }

    public String getIdAlerte() { return idAlerte; }
    public void setIdAlerte(String idAlerte) { this.idAlerte = idAlerte; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDateSignalement() { return dateSignalement; }
    public void setDateSignalement(String dateSignalement) { this.dateSignalement = dateSignalement; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public Verger getVergerRef() { return vergerRef; }
    public void setVergerRef(Verger vergerRef) { this.vergerRef = vergerRef; }
}
