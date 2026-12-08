package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;

@XmlRootElement(name = "pressoirSync")
@XmlAccessorType(XmlAccessType.FIELD)
public class PressoirSync {

    @XmlElement(required = true)
    private String sourceSysteme;

    @XmlElement(required = true)
    private String dateSynchronisation;

    @XmlElement(name = "pressoirUpdate")
    private List<PressoirUpdate> pressoirUpdates = new ArrayList<>();

    @XmlElement(name = "receptionLot")
    private List<ReceptionLot> receptionLots = new ArrayList<>();

    public String getSourceSysteme() { return sourceSysteme; }
    public void setSourceSysteme(String sourceSysteme) { this.sourceSysteme = sourceSysteme; }

    public String getDateSynchronisation() { return dateSynchronisation; }
    public void setDateSynchronisation(String dateSynchronisation) { this.dateSynchronisation = dateSynchronisation; }

    public List<PressoirUpdate> getPressoirUpdates() { return pressoirUpdates; }
    public List<ReceptionLot> getReceptionLots() { return receptionLots; }

    @XmlAccessorType(XmlAccessType.FIELD)
    public static class PressoirUpdate {
        private String pressoirId;
        private double capaciteTraitement;

        public String getPressoirId() { return pressoirId; }
        public void setPressoirId(String pressoirId) { this.pressoirId = pressoirId; }

        public double getCapaciteTraitement() { return capaciteTraitement; }
        public void setCapaciteTraitement(double capaciteTraitement) { this.capaciteTraitement = capaciteTraitement; }
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ReceptionLot {
        private String tourneeId;
        private String benneId;
        private String pressoirId;
        private double poidsKg;
        private String qualite;

        public String getTourneeId() { return tourneeId; }
        public void setTourneeId(String tourneeId) { this.tourneeId = tourneeId; }

        public String getBenneId() { return benneId; }
        public void setBenneId(String benneId) { this.benneId = benneId; }

        public String getPressoirId() { return pressoirId; }
        public void setPressoirId(String pressoirId) { this.pressoirId = pressoirId; }

        public double getPoidsKg() { return poidsKg; }
        public void setPoidsKg(double poidsKg) { this.poidsKg = poidsKg; }

        public String getQualite() { return qualite; }
        public void setQualite(String qualite) { this.qualite = qualite; }
    }
}
