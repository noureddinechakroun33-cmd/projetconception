package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class Tournee {

    @XmlAttribute(required = true)
    @XmlID
    private String idTournee;

    @XmlElement(required = true)
    private String dateDebut;

    @XmlElement(required = true)
    private String dateFin;

    private double avancement;

    @XmlElement(required = true)
    private String statut;

    @XmlIDREF
    @XmlElement(required = true)
    private Utilisateur superviseurRef;

    @XmlIDREF
    @XmlElement
    private Alerte alerteRef;

    @XmlElementWrapper(name = "recoltesRefs", required = true)
    @XmlElement(name = "recolteRef")
    @XmlIDREF
    private List<Recolte> recoltes = new ArrayList<>();

    @XmlElementWrapper(name = "affectations", required = true)
    @XmlElement(name = "affectation")
    private List<Affectation> affectations = new ArrayList<>();

    public Tournee() {}

    public String getIdTournee() { return idTournee; }
    public void setIdTournee(String idTournee) { this.idTournee = idTournee; }

    public String getDateDebut() { return dateDebut; }
    public void setDateDebut(String dateDebut) { this.dateDebut = dateDebut; }

    public String getDateFin() { return dateFin; }
    public void setDateFin(String dateFin) { this.dateFin = dateFin; }

    public double getAvancement() { return avancement; }
    public void setAvancement(double avancement) { this.avancement = avancement; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public static String statutPourAvancement(double avancement) {
        if (!Double.isFinite(avancement) || avancement < 0 || avancement > 100) {
            throw new IllegalArgumentException("L'avancement doit être compris entre 0 et 100 %.");
        }
        if (avancement == 0) {
            return "Planifiée";
        }
        return avancement == 100 ? "Terminée" : "En cours";
    }

    public void updateProgress(double avancement) {
        String nouveauStatut = statutPourAvancement(avancement);
        this.avancement = avancement;
        this.statut = nouveauStatut;

        if (recoltes == null) {
            return;
        }
        String statutRecolte = "Terminée".equals(nouveauStatut) ? "Récoltée" : nouveauStatut;
        for (Recolte recolte : recoltes) {
            if (recolte != null && ("Planifiée".equals(recolte.getStatut())
                    || "En cours".equals(recolte.getStatut()))) {
                recolte.setStatut(statutRecolte);
            }
        }
    }

    public Utilisateur getSuperviseurRef() { return superviseurRef; }
    public void setSuperviseurRef(Utilisateur superviseurRef) { this.superviseurRef = superviseurRef; }

    public Alerte getAlerteRef() { return alerteRef; }
    public void setAlerteRef(Alerte alerteRef) { this.alerteRef = alerteRef; }

    public List<Recolte> getRecoltes() { return recoltes; }
    public void setRecoltes(List<Recolte> recoltes) { this.recoltes = recoltes; }

    public double getQuantiteRecolteeTotale() {
        BigDecimal total = BigDecimal.ZERO;
        if (recoltes == null) {
            return 0;
        }
        for (Recolte recolte : recoltes) {
            if (recolte == null) {
                continue;
            }
            double quantite = recolte.getQuantiteRecoltee();
            if (!Double.isFinite(quantite) || quantite < 0) {
                throw new IllegalStateException("Une quantité récoltée de la tournée est invalide.");
            }
            total = total.add(BigDecimal.valueOf(quantite));
        }
        return total.doubleValue();
    }

    public List<Affectation> getAffectations() { return affectations; }
    public void setAffectations(List<Affectation> affectations) { this.affectations = affectations; }

    public boolean ressourcesValidees() {
        return affectations != null
                && affectations.stream().anyMatch(Affectation::isReservationActive)
                && affectations.stream().filter(Affectation::isReservationActive)
                .allMatch(Affectation::isValidatedForUse);
    }

    public List<Affectation> updatePeriodAfterConfirmedProposal(String start, String end,
                                                                Affectation confirmed,
                                                                Utilisateur requester) {
        dateDebut = start;
        dateFin = end;
        List<Affectation> assignmentsToRevalidate = new ArrayList<>();
        for (Affectation affectation : affectations) {
            if (affectation == confirmed || !affectation.isReservationActive()) {
                continue;
            }
            affectation.setDateDebut(start);
            affectation.setDateFin(end);
            affectation.setStatut(Affectation.EN_ATTENTE_VALIDATION);
            affectation.setDemandeurRef(requester);
            affectation.clearProposedChanges();
            assignmentsToRevalidate.add(affectation);
        }
        return assignmentsToRevalidate;
    }

    public boolean hasRessource(String resourceId) {
        return resourceId != null && affectations != null && affectations.stream()
                .anyMatch(affectation -> affectation.getRessourceRef() != null
                        && resourceId.equals(affectation.getRessourceRef().getIdRessource()));
    }
}
