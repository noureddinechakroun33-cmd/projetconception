package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class Affectation {

    public static final String EN_ATTENTE_VALIDATION = "En attente de validation";
    public static final String VALIDEE = "Validée";
    public static final String MODIFICATION_PROPOSEE = "Modification proposée";
    public static final String MODIFICATION_DEMANDEE = "Modification demandée";
    public static final String SUPPRESSION_DEMANDEE = "Suppression demandée";
    public static final String REFUSEE = "Refusée";

    @XmlAttribute(required = true)
    @XmlID
    private String idAffectation;

    @XmlElement(required = true)
    private String dateDebut;

    @XmlElement(required = true)
    private String dateFin;

    @XmlElement(required = true)
    private String statut;

    @XmlIDREF
    @XmlElement(required = true)
    private Ressource ressourceRef;

    @XmlIDREF
    @XmlElement
    private Utilisateur demandeurRef;

    @XmlElement
    private String dateDebutProposee;

    @XmlElement
    private String dateFinProposee;

    @XmlIDREF
    @XmlElement
    private Ressource ressourceProposeeRef;

    @XmlElementWrapper(name = "messages")
    @XmlElement(name = "message")
    private List<MessageAffectation> messages = new ArrayList<>();

    public Affectation() {}

    public Affectation(String idAffectation, String dateDebut, String dateFin, String statut, Ressource ressourceRef) {
        this.idAffectation = idAffectation;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.statut = statut;
        this.ressourceRef = ressourceRef;
    }

    public String getIdAffectation() { return idAffectation; }
    public void setIdAffectation(String idAffectation) { this.idAffectation = idAffectation; }

    public String getDateDebut() { return dateDebut; }
    public void setDateDebut(String dateDebut) { this.dateDebut = dateDebut; }

    public String getDateFin() { return dateFin; }
    public void setDateFin(String dateFin) { this.dateFin = dateFin; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public Ressource getRessourceRef() { return ressourceRef; }
    public void setRessourceRef(Ressource ressourceRef) { this.ressourceRef = ressourceRef; }

    public Utilisateur getDemandeurRef() { return demandeurRef; }
    public void setDemandeurRef(Utilisateur demandeurRef) { this.demandeurRef = demandeurRef; }

    public String getDateDebutProposee() { return dateDebutProposee; }
    public void setDateDebutProposee(String dateDebutProposee) { this.dateDebutProposee = dateDebutProposee; }

    public String getDateFinProposee() { return dateFinProposee; }
    public void setDateFinProposee(String dateFinProposee) { this.dateFinProposee = dateFinProposee; }

    public Ressource getRessourceProposeeRef() { return ressourceProposeeRef; }
    public void setRessourceProposeeRef(Ressource ressourceProposeeRef) { this.ressourceProposeeRef = ressourceProposeeRef; }

    public List<MessageAffectation> getMessages() { return messages; }
    public void setMessages(List<MessageAffectation> messages) { this.messages = messages; }

    public boolean isValidatedForUse() {
        return VALIDEE.equals(statut) || "Enregistrée".equals(statut) || "En cours".equals(statut);
    }

    public boolean isPendingApproval() {
        return EN_ATTENTE_VALIDATION.equals(statut);
    }

    public boolean isChangeProposed() {
        return MODIFICATION_PROPOSEE.equals(statut);
    }

    public boolean isChangeRequested() {
        return MODIFICATION_DEMANDEE.equals(statut);
    }

    public boolean isRemovalRequested() {
        return SUPPRESSION_DEMANDEE.equals(statut);
    }

    public boolean isAwaitingLogisticsDecision() {
        return isPendingApproval() || isChangeRequested() || isRemovalRequested();
    }

    public boolean isReservationActive() {
        return !REFUSEE.equals(statut) && !"Annulée".equals(statut) && !"Terminée".equals(statut);
    }

    public boolean reservesResource(String resourceId) {
        if (resourceId == null || !isReservationActive()) {
            return false;
        }
        return (ressourceRef != null && resourceId.equals(ressourceRef.getIdRessource()))
                || ((isChangeProposed() || isChangeRequested()) && ressourceProposeeRef != null
                && resourceId.equals(ressourceProposeeRef.getIdRessource()));
    }

    public void clearProposedChanges() {
        dateDebutProposee = null;
        dateFinProposee = null;
        ressourceProposeeRef = null;
    }
}
