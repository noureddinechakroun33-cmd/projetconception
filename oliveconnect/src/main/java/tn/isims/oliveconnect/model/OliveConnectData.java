package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@XmlRootElement(name = "oliveConnect")
@XmlAccessorType(XmlAccessType.FIELD)
public class OliveConnectData {

    private String dateExport;

    @XmlElementWrapper(name = "utilisateurs")
    @XmlElements({
        @XmlElement(name = "utilisateur", type = Utilisateur.class),
        @XmlElement(name = "agriculteur", type = Agriculteur.class)
    })
    private List<Utilisateur> utilisateurs = new ArrayList<>();

    @XmlElementWrapper(name = "demandesInscription")
    @XmlElement(name = "demandeInscription")
    private List<DemandeInscription> demandesInscription = new ArrayList<>();

    @XmlElementWrapper(name = "vergers")
    @XmlElement(name = "verger")
    private List<Verger> vergers = new ArrayList<>();

    @XmlElementWrapper(name = "alertes")
    @XmlElement(name = "alerte")
    private List<Alerte> alertes = new ArrayList<>();

    @XmlElementWrapper(name = "recoltes")
    @XmlElement(name = "recolte")
    private List<Recolte> recoltes = new ArrayList<>();

    @XmlElementWrapper(name = "ressources")
    @XmlElements({
        @XmlElement(name = "ouvrier", type = Ouvrier.class),
        @XmlElement(name = "tracteur", type = Tracteur.class),
        @XmlElement(name = "benne", type = Benne.class),
        @XmlElement(name = "materiel", type = Materiel.class)
    })
    private List<Ressource> ressources = new ArrayList<>();

    @XmlElementWrapper(name = "tournees")
    @XmlElement(name = "tournee")
    private List<Tournee> tournees = new ArrayList<>();

    @XmlElementWrapper(name = "pressoirs")
    @XmlElement(name = "pressoir")
    private List<Pressoir> pressoirs = new ArrayList<>();

    @XmlElementWrapper(name = "receptions")
    @XmlElement(name = "reception")
    private List<Reception> receptions = new ArrayList<>();

    @XmlElementWrapper(name = "notifications")
    @XmlElement(name = "notification")
    private List<Notification> notifications = new ArrayList<>();

    @XmlElementWrapper(name = "echangesXML")
    @XmlElement(name = "echangeXML")
    private List<EchangeXML> echangesXML = new ArrayList<>();

    public String getDateExport() { return dateExport; }
    public void setDateExport(String dateExport) { this.dateExport = dateExport; }

    public List<Utilisateur> getUtilisateurs() { return utilisateurs; }
    public List<DemandeInscription> getDemandesInscription() { return demandesInscription; }
    public List<Verger> getVergers() { return vergers; }
    public List<Alerte> getAlertes() { return alertes; }
    public List<Recolte> getRecoltes() { return recoltes; }
    public List<Ressource> getRessources() { return ressources; }
    public List<Tournee> getTournees() { return tournees; }
    public List<Pressoir> getPressoirs() { return pressoirs; }
    public List<Reception> getReceptions() { return receptions; }
    public List<Notification> getNotifications() { return notifications; }
    public List<EchangeXML> getEchangesXML() { return echangesXML; }

    // Simple lookup helpers
    public Utilisateur findUtilisateur(String id) {
        return utilisateurs.stream().filter(u -> u.getId().equals(id)).findFirst().orElse(null);
    }

    public Verger findVerger(String id) {
        return vergers.stream().filter(v -> v.getIdVerger().equals(id)).findFirst().orElse(null);
    }

    public Recolte findRecolte(String id) {
        return recoltes.stream().filter(r -> r.getIdRecolte().equals(id)).findFirst().orElse(null);
    }

    public boolean hasRecolteForVerger(String vergerId) {
        return vergerId != null && recoltes.stream()
                .anyMatch(recolte -> recolte.getVergerRef() != null
                        && !"Annulée".equals(recolte.getStatut())
                        && vergerId.equals(recolte.getVergerRef().getIdVerger()));
    }

    public boolean canDeclareRecolteForVerger(String vergerId) {
        return vergerId != null && !vergerId.isBlank()
                && "Non récolté".equals(statutRecoltePourVerger(vergerId));
    }

    public boolean hasRecolteInActiveTournee(String recolteId) {
        return recolteId != null && tournees.stream()
                .filter(tournee -> !"Terminée".equals(tournee.getStatut())
                        && !"Annulée".equals(tournee.getStatut()))
                .anyMatch(tournee -> tournee.getRecoltes().stream()
                        .anyMatch(recolte -> recolte != null && recolteId.equals(recolte.getIdRecolte())));
    }

    public boolean hasAlerteInTournee(String alerteId) {
        return alerteId != null && tournees.stream()
                .anyMatch(tournee -> tournee.getAlerteRef() != null
                        && alerteId.equals(tournee.getAlerteRef().getIdAlerte()));
    }

    public boolean hasVergerInActiveTournee(String vergerId) {
        return vergerId != null && tournees.stream()
                .filter(tournee -> !"Terminée".equals(tournee.getStatut())
                        && !"Annulée".equals(tournee.getStatut()))
                .anyMatch(tournee -> tourneeContainsVerger(tournee, vergerId));
    }

    public String statutRecoltePourVerger(String vergerId) {
        if (vergerId == null || vergerId.isBlank()) {
            return "Non récolté";
        }
        boolean tourneeEnCours = tournees.stream()
                .filter(tournee -> !"Terminée".equals(tournee.getStatut())
                        && !"Annulée".equals(tournee.getStatut()))
                .filter(tournee -> tournee.getAvancement() > 0 && tournee.getAvancement() < 100)
                .anyMatch(tournee -> tourneeContainsVerger(tournee, vergerId));
        if (tourneeEnCours) {
            return "En cours de récolte (en tournée)";
        }
        boolean tourneePlanifiee = tournees.stream()
                .filter(tournee -> !"Terminée".equals(tournee.getStatut())
                        && !"Annulée".equals(tournee.getStatut()))
                .filter(tournee -> tournee.getAvancement() == 0)
                .anyMatch(tournee -> tourneeContainsVerger(tournee, vergerId));
        if (tourneePlanifiee) {
            return "Collecte planifiée";
        }
        boolean recolteTerminee = recoltes.stream()
                .anyMatch(recolte -> recolte != null && recolte.getVergerRef() != null
                        && vergerId.equals(recolte.getVergerRef().getIdVerger())
                        && "Récoltée".equals(recolte.getStatut()))
                || tournees.stream()
                .filter(tournee -> !"Annulée".equals(tournee.getStatut()))
                .filter(tournee -> tournee.getAvancement() >= 100)
                .anyMatch(tournee -> tourneeContainsVerger(tournee, vergerId));
        return recolteTerminee ? "Déjà récolté" : "Non récolté";
    }

    public boolean canManageRecolteBeforeTourStart(String recolteId) {
        Recolte recolte = findRecolte(recolteId);
        if (recolte == null || !Set.of("En attente", "Validée", "Planifiée").contains(recolte.getStatut())) {
            return false;
        }
        return tournees.stream()
                .filter(tournee -> tournee.getRecoltes().stream()
                        .anyMatch(assigned -> assigned != null
                                && recolteId.equals(assigned.getIdRecolte())))
                .noneMatch(tournee -> "En cours".equals(tournee.getStatut())
                        || "Terminée".equals(tournee.getStatut()));
    }

    public boolean hasRessourceInActiveTournee(String resourceId) {
        return resourceId != null && tournees.stream()
                .filter(tournee -> !"Terminée".equals(tournee.getStatut())
                        && !"Annulée".equals(tournee.getStatut()))
                .anyMatch(tournee -> tournee.getAffectations().stream()
                        .anyMatch(affectation -> affectation.reservesResource(resourceId)));
    }

    public void cancelAffectation(Tournee tournee, Affectation affectation) {
        if (tournee == null || affectation == null || !tournee.getAffectations().contains(affectation)) {
            throw new IllegalArgumentException("Affectation introuvable pour cette tournée.");
        }
        if (!"Planifiée".equals(tournee.getStatut()) || !affectation.isReservationActive()
                || affectation.getRessourceRef() == null) {
            throw new IllegalStateException("Seule une ressource active d'une tournée planifiée peut être désaffectée.");
        }
        Ressource assignedResource = affectation.getRessourceRef();
        Ressource proposedResource = affectation.getRessourceProposeeRef();
        affectation.setStatut("Annulée");
        affectation.clearProposedChanges();
        releaseResourceIfUnused(assignedResource);
        releaseResourceIfUnused(proposedResource);
    }

    public void releaseResourceIfUnused(Ressource resource) {
        if (resource != null && !hasRessourceInActiveTournee(resource.getIdRessource())) {
            resource.setEtat("Disponible");
        }
    }

    private boolean tourneeContainsVerger(Tournee tournee, String vergerId) {
        return (tournee.getAlerteRef() != null && tournee.getAlerteRef().getVergerRef() != null
                && vergerId.equals(tournee.getAlerteRef().getVergerRef().getIdVerger()))
                || tournee.getRecoltes().stream()
                .anyMatch(recolte -> recolte != null && recolte.getVergerRef() != null
                        && vergerId.equals(recolte.getVergerRef().getIdVerger()));
    }

    public Ressource findRessource(String id) {
        return ressources.stream().filter(r -> r.getIdRessource().equals(id)).findFirst().orElse(null);
    }

    public Tournee findTournee(String id) {
        return tournees.stream().filter(t -> t.getIdTournee().equals(id)).findFirst().orElse(null);
    }

    public Pressoir findPressoir(String id) {
        return pressoirs.stream().filter(p -> p.getIdPressoir().equals(id)).findFirst().orElse(null);
    }

    public Alerte findAlerte(String id) {
        return alertes.stream().filter(a -> a.getIdAlerte().equals(id)).findFirst().orElse(null);
    }

    public boolean isBenneAssignedToTournee(String tourneeId, String benneId) {
        if (tourneeId == null || benneId == null) {
            return false;
        }
        Tournee tournee = findTournee(tourneeId);
        return tournee != null && tournee.getAffectations().stream()
                .anyMatch(affectation -> affectation.getRessourceRef() instanceof Benne benne
                        && benneId.equals(benne.getIdRessource()));
    }

    public boolean hasReceptionForTourneeAndBenne(String tourneeId, String benneId) {
        if (tourneeId == null || benneId == null) {
            return false;
        }
        return receptions.stream().anyMatch(reception ->
                reception.getTourneeRef() != null
                        && reception.getBenneRef() != null
                        && tourneeId.equals(reception.getTourneeRef().getIdTournee())
                        && benneId.equals(reception.getBenneRef().getIdRessource()));
    }

    public boolean hasReceptionForTournee(String tourneeId) {
        if (tourneeId == null) {
            return false;
        }
        return receptions.stream().anyMatch(reception ->
                reception.getTourneeRef() != null
                        && tourneeId.equals(reception.getTourneeRef().getIdTournee()));
    }

    public boolean canConfirmReception(Tournee tournee, double poids) {
        if (tournee == null || tournee.getIdTournee() == null
                || !Double.isFinite(poids) || poids <= 0
                || hasReceptionForTournee(tournee.getIdTournee())) {
            return false;
        }
        double quantiteRecoltee = tournee.getQuantiteRecolteeTotale();
        if (!Double.isFinite(quantiteRecoltee) || quantiteRecoltee <= 0) {
            return false;
        }
        return BigDecimal.valueOf(poids)
                .compareTo(BigDecimal.valueOf(quantiteRecoltee)) == 0;
    }
}
