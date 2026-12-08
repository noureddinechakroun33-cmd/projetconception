package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;

@XmlRootElement(name = "meteoMaturiteSync")
@XmlAccessorType(XmlAccessType.FIELD)
public class MeteoMaturiteSync {

    @XmlElement(required = true)
    private String sourceSysteme;

    @XmlElement(required = true)
    private String dateGeneration;

    @XmlElement(name = "mesure", required = true)
    private List<Mesure> mesures = new ArrayList<>();

    public String getSourceSysteme() { return sourceSysteme; }
    public void setSourceSysteme(String sourceSysteme) { this.sourceSysteme = sourceSysteme; }

    public String getDateGeneration() { return dateGeneration; }
    public void setDateGeneration(String dateGeneration) { this.dateGeneration = dateGeneration; }

    public List<Mesure> getMesures() { return mesures; }

    @XmlAccessorType(XmlAccessType.FIELD)
    public static class Mesure {
        private String vergerId;
        private double maturitePourcent;
        private double pluieMm;
        private boolean risqueRavageur;
        private String commentaire;

        public String getVergerId() { return vergerId; }
        public void setVergerId(String vergerId) { this.vergerId = vergerId; }

        public double getMaturitePourcent() { return maturitePourcent; }
        public void setMaturitePourcent(double maturitePourcent) { this.maturitePourcent = maturitePourcent; }

        public double getPluieMm() { return pluieMm; }
        public void setPluieMm(double pluieMm) { this.pluieMm = pluieMm; }

        public boolean isRisqueRavageur() { return risqueRavageur; }
        public void setRisqueRavageur(boolean risqueRavageur) { this.risqueRavageur = risqueRavageur; }

        public String getCommentaire() { return commentaire; }
        public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
    }
}
