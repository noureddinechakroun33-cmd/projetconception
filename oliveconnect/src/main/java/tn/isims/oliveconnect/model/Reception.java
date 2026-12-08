package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
public class Reception {

    @XmlAttribute(required = true)
    @XmlID
    private String idReception;

    @XmlElement(required = true)
    private String dateReception;

    @XmlElement(required = true)
    private double poids;

    @XmlElement(required = true)
    private String qualite;

    @XmlIDREF
    @XmlElement(required = true)
    private Tournee tourneeRef;

    @XmlIDREF
    @XmlElement(required = true)
    private Benne benneRef;

    @XmlIDREF
    @XmlElement(required = true)
    private Pressoir pressoirRef;

    public Reception() {}

    public String getIdReception() { return idReception; }
    public void setIdReception(String idReception) { this.idReception = idReception; }

    public String getDateReception() { return dateReception; }
    public void setDateReception(String dateReception) { this.dateReception = dateReception; }

    public double getPoids() { return poids; }
    public void setPoids(double poids) { this.poids = poids; }

    public String getQualite() { return qualite; }
    public void setQualite(String qualite) { this.qualite = qualite; }

    public Tournee getTourneeRef() { return tourneeRef; }
    public void setTourneeRef(Tournee tourneeRef) { this.tourneeRef = tourneeRef; }

    public Benne getBenneRef() { return benneRef; }
    public void setBenneRef(Benne benneRef) { this.benneRef = benneRef; }

    public Pressoir getPressoirRef() { return pressoirRef; }
    public void setPressoirRef(Pressoir pressoirRef) { this.pressoirRef = pressoirRef; }
}
