package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
public class EchangeXML {

    @XmlAttribute(required = true)
    @XmlID
    private String idEchange;

    @XmlElement(required = true)
    private String dateEchange;

    @XmlElement(required = true)
    private String typeFlux;

    @XmlElement(required = true)
    private String statut;

    private String details;

    @XmlIDREF
    private Utilisateur superviseurRef;

    public EchangeXML() {}

    public EchangeXML(String idEchange, String dateEchange, String typeFlux, String statut, String details, Utilisateur superviseurRef) {
        this.idEchange = idEchange;
        this.dateEchange = dateEchange;
        this.typeFlux = typeFlux;
        this.statut = statut;
        this.details = details;
        this.superviseurRef = superviseurRef;
    }

    public String getIdEchange() { return idEchange; }
    public void setIdEchange(String idEchange) { this.idEchange = idEchange; }

    public String getDateEchange() { return dateEchange; }
    public void setDateEchange(String dateEchange) { this.dateEchange = dateEchange; }

    public String getTypeFlux() { return typeFlux; }
    public void setTypeFlux(String typeFlux) { this.typeFlux = typeFlux; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public Utilisateur getSuperviseurRef() { return superviseurRef; }
    public void setSuperviseurRef(Utilisateur superviseurRef) { this.superviseurRef = superviseurRef; }
}
