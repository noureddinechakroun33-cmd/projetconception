package tn.isims.oliveconnect.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import tn.isims.oliveconnect.dao.OliveConnectDao;
import tn.isims.oliveconnect.model.*;
import tn.isims.oliveconnect.service.SignupNotificationService;
import tn.isims.oliveconnect.service.UserDeletionService;
import tn.isims.oliveconnect.service.VergerDeletionService;
import tn.isims.oliveconnect.xml.XmlService;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@WebServlet("/app")
public class CooperativeServlet extends HttpServlet {

    private final OliveConnectDao dao = new OliveConnectDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        HttpSession session = req.getSession();
        Utilisateur currentUser = (Utilisateur) session.getAttribute("currentUser");
        if (currentUser == null) {
            resp.sendRedirect(req.getContextPath() + "/index");
            return;
        }

        String action = req.getParameter("action");
        String tab = req.getParameter("tab");
        OliveConnectData data = dao.loadData();
        String nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));

        try {
            switch (action != null ? action : "") {
                case "addVerger" -> {
                    if (!(currentUser instanceof Agriculteur ag)) {
                        throw new IllegalStateException("Seul un agriculteur peut ajouter un verger.");
                    }
                    Double latitude = parseDoubleOrNull(req.getParameter("latitude"));
                    Double longitude = parseDoubleOrNull(req.getParameter("longitude"));
                    validateGpsCoordinates(latitude, longitude);
                    String id = OliveConnectDao.nextId("V", data.getVergers().stream().map(Verger::getIdVerger).toList());
                    Verger v = new Verger(
                            id,
                            req.getParameter("nom"),
                            Double.parseDouble(req.getParameter("superficie")),
                            req.getParameter("localisation"),
                            latitude,
                            longitude,
                            req.getParameter("variete"),
                            Double.parseDouble(req.getParameter("maturite")),
                            ag
                    );
                    data.getVergers().add(v);
                    saveAndFlash(data, session, vergerSuccess(v, "ajouté"));
                }
                case "updateVerger" -> {
                    requireRole(currentUser, "AGRICULTEUR");
                    Verger v = data.findVerger(req.getParameter("vergerId"));
                    if (v == null) throw new IllegalArgumentException("Verger introuvable.");
                    requireOwnedVerger(currentUser, v);
                    v.setNom(req.getParameter("nom"));
                    v.setSuperficie(Double.parseDouble(req.getParameter("superficie")));
                    v.setLocalisation(req.getParameter("localisation"));
                    v.setVariete(req.getParameter("variete"));
                    v.setMaturite(Double.parseDouble(req.getParameter("maturite")));
                    Double latitude = parseDoubleOrNull(req.getParameter("latitude"));
                    Double longitude = parseDoubleOrNull(req.getParameter("longitude"));
                    validateGpsCoordinates(latitude, longitude);
                    v.setLatitude(latitude);
                    v.setLongitude(longitude);
                    saveAndFlash(data, session, vergerSuccess(v, "modifié"));
                }
                case "deleteVerger" -> {
                    String vId = req.getParameter("vergerId");
                    if (!(currentUser instanceof Agriculteur)) {
                        throw new IllegalStateException("Seul un agriculteur peut supprimer un verger.");
                    }
                    Verger verger = data.findVerger(vId);
                    if (verger == null) throw new IllegalArgumentException("Verger introuvable.");
                    if (verger.getProprietaireRef() == null
                            || !verger.getProprietaireRef().getId().equals(currentUser.getId())) {
                        throw new IllegalStateException("Vous ne pouvez supprimer que vos propres vergers.");
                    }
                    VergerDeletionService.deleteVergerAndRelatedData(data, vId);
                    saveAndFlash(data, session, "Le verger " + vergerLabel(verger)
                            + " et ses données associées ont été supprimés avec succès.");
                }
                case "addRecolte" -> {
                    requireRole(currentUser, "AGRICULTEUR");
                    Verger verger = data.findVerger(req.getParameter("vergerId"));
                    if (verger == null) throw new IllegalArgumentException("Verger introuvable.");
                    requireOwnedVerger(currentUser, verger);
                    if (!data.canDeclareRecolteForVerger(verger.getIdVerger())) {
                        throw new IllegalStateException("Impossible de déclarer une récolte : le statut du verger est « "
                                + data.statutRecoltePourVerger(verger.getIdVerger()) + " ».");
                    }
                    String type = req.getParameter("type");
                    if (!"planifiée".equals(type) && !"urgente".equals(type)) {
                        throw new IllegalArgumentException("Le type de récolte doit être planifiée ou urgente.");
                    }
                    double quantiteEstimee = Double.parseDouble(req.getParameter("quantiteEstimee"));
                    if (!Double.isFinite(quantiteEstimee) || quantiteEstimee <= 0) {
                        throw new IllegalArgumentException("La quantité estimée doit être supérieure à zéro.");
                    }
                    String id = OliveConnectDao.nextId("R", data.getRecoltes().stream().map(Recolte::getIdRecolte).toList());
                    Recolte r = new Recolte(
                            id,
                            LocalDate.now().toString(),
                            type,
                            quantiteEstimee,
                            0.0,
                            "En attente",
                            verger
                    );
                    data.getRecoltes().add(r);
                    saveAndFlash(data, session, vergerSuccess(verger, "récolte déclarée"));
                }
                case "modifyRecolte" -> {
                    requireRole(currentUser, "AGRICULTEUR");
                    Recolte recolte = data.findRecolte(req.getParameter("recolteId"));
                    if (recolte == null) throw new IllegalArgumentException("Récolte introuvable.");
                    if (recolte.getVergerRef() == null) throw new IllegalStateException("Verger de récolte introuvable.");
                    requireOwnedVerger(currentUser, recolte.getVergerRef());
                    if (!data.canManageRecolteBeforeTourStart(recolte.getIdRecolte())) {
                        throw new IllegalStateException("Cette récolte ne peut plus être modifiée après le démarrage de la tournée.");
                    }
                    String type = req.getParameter("type");
                    if (!"planifiée".equals(type) && !"urgente".equals(type)) {
                        throw new IllegalArgumentException("Le type de récolte doit être planifiée ou urgente.");
                    }
                    double quantiteEstimee = Double.parseDouble(req.getParameter("quantiteEstimee"));
                    if (!Double.isFinite(quantiteEstimee) || quantiteEstimee <= 0) {
                        throw new IllegalArgumentException("La quantité estimée doit être supérieure à zéro.");
                    }
                    recolte.setType(type);
                    recolte.setQuantiteEstimee(quantiteEstimee);
                    saveAndFlash(data, session, vergerSuccess(recolte.getVergerRef(), "récolte mise à jour"));
                }
                case "cancelRecolte" -> {
                    requireRole(currentUser, "AGRICULTEUR");
                    Recolte recolte = data.findRecolte(req.getParameter("recolteId"));
                    if (recolte == null) throw new IllegalArgumentException("Récolte introuvable.");
                    if (recolte.getVergerRef() == null) throw new IllegalStateException("Verger de récolte introuvable.");
                    requireOwnedVerger(currentUser, recolte.getVergerRef());
                    if (!data.canManageRecolteBeforeTourStart(recolte.getIdRecolte())) {
                        throw new IllegalStateException("Cette récolte ne peut plus être annulée après le démarrage de la tournée.");
                    }
                    for (Tournee tournee : data.getTournees()) {
                        boolean removed = tournee.getRecoltes().removeIf(assigned ->
                                assigned != null && recolte.getIdRecolte().equals(assigned.getIdRecolte()));
                        if (removed && "Planifiée".equals(tournee.getStatut()) && tournee.getRecoltes().isEmpty()) {
                            tournee.setStatut("Annulée");
                            fermerAffectations(data, tournee, "Annulée");
                        }
                    }
                    recolte.setStatut("Annulée");
                    saveAndFlash(data, session, vergerSuccess(recolte.getVergerRef(), "récolte annulée"));
                }
                case "updateRecolteStatut" -> {
                    requireRole(currentUser, "RESPONSABLE_COLLECTE");
                    Recolte r = data.findRecolte(req.getParameter("recolteId"));
                    if (r == null) throw new IllegalArgumentException("Récolte introuvable.");
                    String newStatut = req.getParameter("statut");
                    if (newStatut == null || !Set.of("Validée", "Refusée").contains(newStatut)
                            || !"En attente".equals(r.getStatut())) {
                        throw new IllegalStateException(
                                "Le responsable de collecte peut uniquement valider ou refuser une demande en attente.");
                    }
                    boolean statusChanged = !java.util.Objects.equals(r.getStatut(), newStatut);
                    r.setStatut(newStatut);
                    if (statusChanged && r.getVergerRef() != null && r.getVergerRef().getProprietaireRef() != null) {
                        addNotification(data, r.getVergerRef().getProprietaireRef(),
                                "Demande de récolte sur le verger " + r.getVergerRef().getNom()
                                        + " : " + newStatut + ".",
                                nowIso, r.getVergerRef());
                    }
                    saveAndFlash(data, session, vergerSuccess(r.getVergerRef(), "décision de récolte enregistrée"));
                }
                case "addAlerte" -> {
                    requireRole(currentUser, "AGRICULTEUR");
                    Verger verger = data.findVerger(req.getParameter("vergerId"));
                    if (verger == null) throw new IllegalArgumentException("Verger introuvable.");
                    requireOwnedVerger(currentUser, verger);
                    if (verger.getLatitude() == null || verger.getLongitude() == null) {
                        throw new IllegalStateException("Ajoutez les coordonnées GPS au verger avant de signaler une alerte.");
                    }
                    String type = req.getParameter("type");
                    if (type == null || !Set.of("maturité optimale", "pluie", "ravageurs", "autre").contains(type)) {
                        throw new IllegalArgumentException("Type d'alerte invalide.");
                    }
                    String id = OliveConnectDao.nextId("A", data.getAlertes().stream().map(Alerte::getIdAlerte).toList());
                    Alerte a = new Alerte(
                            id,
                            type,
                            req.getParameter("description"),
                            nowIso,
                            "Nouvelle",
                            verger
                    );
                    data.getAlertes().add(a);
                    saveAndFlash(data, session,
                            vergerSuccess(verger, "signalement enregistré et transmis au Responsable de collecte"));
                }
                case "updateAlerteStatut" -> {
                    requireRole(currentUser, "RESPONSABLE_COLLECTE");
                    Alerte a = data.findAlerte(req.getParameter("alerteId"));
                    if (a == null) throw new IllegalArgumentException("Alerte introuvable.");
                    String newStatut = req.getParameter("statut");
                    if (newStatut == null
                            || !Set.of("En cours de traitement", "En attente de complément", "Traitée", "Classée sans suite")
                            .contains(newStatut)) {
                        throw new IllegalArgumentException("Statut d'alerte invalide.");
                    }
                    boolean statusChanged = !java.util.Objects.equals(a.getStatut(), newStatut);
                    a.setStatut(newStatut);
                    if (statusChanged && a.getVergerRef() != null
                            && a.getVergerRef().getProprietaireRef() != null) {
                        addNotification(data, a.getVergerRef().getProprietaireRef(),
                                "Signalement sur le verger " + a.getVergerRef().getNom()
                                        + " : " + newStatut + ".", nowIso, a.getVergerRef());
                    }
                    saveAndFlash(data, session, vergerSuccess(a.getVergerRef(), "statut du signalement mis à jour"));
                }
                case "addTournee" -> {
                    requireRole(currentUser, "RESPONSABLE_COLLECTE");
                    String recolteId = req.getParameter("recolteId");
                    String alerteId = req.getParameter("alerteId");
                    boolean depuisRecolte = recolteId != null && !recolteId.isBlank();
                    boolean depuisAlerte = alerteId != null && !alerteId.isBlank();
                    if (depuisRecolte == depuisAlerte) {
                        throw new IllegalArgumentException(
                                "Choisissez une récolte validée ou une alerte de maturité optimale, pas les deux.");
                    }

                    Recolte rec = depuisRecolte ? data.findRecolte(recolteId) : null;
                    Alerte alerte = depuisAlerte ? data.findAlerte(alerteId) : null;
                    Verger verger;
                    if (depuisRecolte) {
                        if (rec == null || !"Validée".equals(rec.getStatut())
                                || data.hasRecolteInActiveTournee(rec.getIdRecolte())) {
                            throw new IllegalStateException(
                                    "Seule une récolte validée et non planifiée peut être ajoutée à une tournée.");
                        }
                        verger = rec.getVergerRef();
                        if (verger == null) {
                            throw new IllegalStateException("Verger de la récolte introuvable.");
                        }
                    } else {
                        if (alerte == null || !"maturité optimale".equals(alerte.getType())
                                || !Set.of("Nouvelle", "En cours de traitement").contains(alerte.getStatut())
                                || data.hasAlerteInTournee(alerteId)) {
                            throw new IllegalStateException(
                                    "Cette alerte de maturité optimale ne peut pas être planifiée.");
                        }
                        verger = alerte.getVergerRef();
                        if (verger == null) {
                            throw new IllegalStateException("Verger de l'alerte introuvable.");
                        }
                    }
                    if (data.hasVergerInActiveTournee(verger.getIdVerger())) {
                        throw new IllegalStateException(
                                "Une tournée est déjà active pour le verger " + verger.getNom() + ".");
                    }
                    Utilisateur sup = data.findUtilisateur(req.getParameter("superviseurId"));
                    if (sup == null) {
                        throw new IllegalArgumentException("Superviseur manquant.");
                    }
                    String[] requestedResourceIds = req.getParameterValues("ressourceIds");
                    if (requestedResourceIds == null || requestedResourceIds.length == 0) {
                        throw new IllegalArgumentException("Sélectionnez au moins une ressource disponible.");
                    }
                    String dateDebut = req.getParameter("dateDebut");
                    String dateFin = req.getParameter("dateFin");
                    validateDateRange(dateDebut, dateFin);
                    Set<String> selectedResourceIds = new HashSet<>();
                    List<Ressource> selectedResources = new ArrayList<>();
                    for (String resourceId : requestedResourceIds) {
                        if (resourceId == null || resourceId.isBlank() || !selectedResourceIds.add(resourceId)) {
                            throw new IllegalArgumentException("Sélection de ressources invalide ou en double.");
                        }
                        Ressource resource = data.findRessource(resourceId);
                        if (resource == null) {
                            throw new IllegalArgumentException("Ressource introuvable : " + resourceId);
                        }
                        if (!resource.verifierDisponibilite()
                                || data.hasRessourceInActiveTournee(resourceId)) {
                            throw new IllegalStateException("La ressource " + resource.getNom() + " n'est pas disponible.");
                        }
                        selectedResources.add(resource);
                    }
                    String tId = OliveConnectDao.nextId("T", data.getTournees().stream().map(Tournee::getIdTournee).toList());
                    Set<String> affectationIds = new HashSet<>(data.getTournees().stream()
                            .flatMap(t -> t.getAffectations().stream())
                            .map(Affectation::getIdAffectation)
                            .collect(Collectors.toSet()));

                    Tournee t = new Tournee();
                    t.setIdTournee(tId);
                    t.setDateDebut(dateDebut);
                    t.setDateFin(dateFin);
                    t.setAvancement(0);
                    t.setStatut("Planifiée");
                    t.setSuperviseurRef(sup);
                    if (rec != null) {
                        t.getRecoltes().add(rec);
                    }
                    if (alerte != null) {
                        t.setAlerteRef(alerte);
                    }
                    data.getTournees().add(t);
                    for (Ressource resource : selectedResources) {
                        String affectationId = OliveConnectDao.nextId("AF", affectationIds);
                        affectationIds.add(affectationId);
                        t.getAffectations().add(new Affectation(affectationId, t.getDateDebut(),
                                t.getDateFin(), Affectation.EN_ATTENTE_VALIDATION, resource));
                        Affectation affectation = t.getAffectations().get(t.getAffectations().size() - 1);
                        affectation.setDemandeurRef(currentUser);
                        addAffectationMessage(data, affectation, currentUser,
                                requestMessage(req.getParameter("message"), currentUser), nowIso);
                        resource.setEtat(Affectation.EN_ATTENTE_VALIDATION);
                        notifyResourceManagers(data, currentUser.getNomComplet() + " demande la ressource "
                                + resource.getNom() + " pour la tournée " + tId + ".", nowIso, verger);
                    }

                    if (rec != null) {
                        rec.setStatut("Planifiée");
                    }
                    if (alerte != null) {
                        alerte.setStatut("En cours de traitement");
                    }
                    String successMessage = tourneeSuccess(t, alerte == null
                            ? "planifiée"
                            : "planifiée depuis l'alerte de maturité optimale");
                    if (verger.getProprietaireRef() != null) {
                        addNotification(data, verger.getProprietaireRef(),
                                "Collecte planifiée sur votre verger " + verger.getNom()
                                        + " du " + t.getDateDebut() + " au " + t.getDateFin() + ".",
                                nowIso, verger);
                        successMessage += " L'agriculteur a été notifié.";
                    }
                    saveAndFlash(data, session, successMessage);
                }
                case "updateTourneeAvancement" -> {
                    requireRole(currentUser, "CHEF_EQUIPE");
                    Tournee t = data.findTournee(req.getParameter("tourneeId"));
                    if (t == null) throw new IllegalArgumentException("Tournée introuvable.");
                    if ("Terminée".equals(t.getStatut())) {
                        throw new IllegalStateException("Une tournée terminée ne peut plus être modifiée.");
                    }
                    double av = Double.parseDouble(req.getParameter("avancement"));
                    String st = Tournee.statutPourAvancement(av);
                    Map<String, Double> quantitesRecoltees = new LinkedHashMap<>();
                    Map<String, Double> anciennesQuantites = new LinkedHashMap<>();
                    Map<String, String> anciensStatuts = new LinkedHashMap<>();
                    for (Recolte recolte : t.getRecoltes()) {
                        if (recolte == null) {
                            continue;
                        }
                        anciennesQuantites.put(recolte.getIdRecolte(), recolte.getQuantiteRecoltee());
                        anciensStatuts.put(recolte.getIdRecolte(), recolte.getStatut());
                        String quantiteStr = req.getParameter("quantiteRecoltee_" + recolte.getIdRecolte());
                        if (quantiteStr != null && !quantiteStr.isBlank()) {
                            double quantite = Double.parseDouble(quantiteStr);
                            if (!Double.isFinite(quantite) || quantite < 0) {
                                throw new IllegalArgumentException(
                                        "La quantité récoltée ne peut pas être négative.");
                            }
                            quantitesRecoltees.put(recolte.getIdRecolte(), quantite);
                        }
                    }
                    boolean reprise = isTourneeCloturee(t.getStatut()) && !"Terminée".equals(st);
                    if (reprise && !"Planifiée".equals(st)) {
                        throw new IllegalStateException(
                                    "Réactivez d'abord la tournée comme planifiée, puis attendez la validation logistique.");
                    }
                    if (!"Planifiée".equals(st) && !reprise && !t.ressourcesValidees()) {
                        throw new IllegalStateException(
                                "La tournée ne peut pas démarrer avant la validation de toutes ses ressources.");
                    }
                    if (reprise) {
                        ensureRessourcesDisponiblesPourReprise(data, t);
                    }
                    boolean progressChanged = Double.compare(t.getAvancement(), av) != 0
                            || !java.util.Objects.equals(t.getStatut(), st);
                    boolean becameCompleted = !"Terminée".equals(t.getStatut()) && "Terminée".equals(st);
                    t.updateProgress(av);
                    if ("Terminée".equals(st)) {
                        fermerAffectations(data, t, "Terminée");
                    } else if (reprise) {
                        rouvrirAffectations(data, t, currentUser, nowIso);
                    }
                    if (becameCompleted) {
                        notifyPressoirManagers(data,
                                "La tournée " + t.getIdTournee()
                                        + " est terminée. Veuillez confirmer la réception des bennes.",
                                nowIso, firstTourneeVerger(t));
                    }
                    boolean harvestChanged = false;
                    boolean quantitesChanged = false;
                    for (Recolte recolte : t.getRecoltes()) {
                        if (recolte == null) {
                            continue;
                        }
                        String recolteId = recolte.getIdRecolte();
                        Double quantite = quantitesRecoltees.get(recolteId);
                        if (quantite != null) {
                            recolte.setQuantiteRecoltee(quantite);
                            if (Double.compare(anciennesQuantites.get(recolteId), quantite) != 0) {
                                quantitesChanged = true;
                                if (recolte.getVergerRef() != null
                                        && recolte.getVergerRef().getProprietaireRef() != null) {
                                    addNotification(data, recolte.getVergerRef().getProprietaireRef(),
                                            "Récolte sur le verger " + recolte.getVergerRef().getNom()
                                                    + " : " + recolte.getStatut() + ", "
                                                    + recolte.getQuantiteRecoltee() + " kg récoltés.",
                                            nowIso, recolte.getVergerRef());
                                }
                            }
                        }
                        if (!java.util.Objects.equals(anciensStatuts.get(recolteId), recolte.getStatut())
                                || Double.compare(anciennesQuantites.get(recolteId),
                                        recolte.getQuantiteRecoltee()) != 0) {
                            harvestChanged = true;
                        }
                    }
                    if (progressChanged || harvestChanged) {
                        String details = " : " + av + "% (" + st + ")";
                        if (quantitesChanged) {
                            details += ", quantités récoltées mises à jour";
                        }
                        notifyCollectionManagers(data,
                                "Le chef d'équipe " + currentUser.getNomComplet()
                                        + " a mis à jour la tournée " + t.getIdTournee() + details + ".",
                                nowIso, firstTourneeVerger(t));
                    }
                    if (progressChanged) {
                        for (Verger verger : tourneeVergers(t)) {
                            if (verger.getProprietaireRef() == null) {
                                continue;
                            }
                            addNotification(data, verger.getProprietaireRef(),
                                    "Avancement de la collecte sur le verger " + verger.getNom()
                                            + " : " + av + "% (" + st + ").", nowIso, verger);
                        }
                    }
                    saveAndFlash(data, session, tourneeSuccess(t, "avancement mis à jour"));
                }
                case "updateTournee" -> {
                    requireRole(currentUser, "RESPONSABLE_COLLECTE");
                    Tournee t = data.findTournee(req.getParameter("tourneeId"));
                    if (t == null) throw new IllegalArgumentException("Tournée introuvable.");
                    String nouveauStatut = req.getParameter("statut");
                    if (nouveauStatut == null) {
                        nouveauStatut = t.getStatut();
                    }
                    if (nouveauStatut == null
                            || !Set.of("Planifiée", "En cours", "Terminée", "Annulée").contains(nouveauStatut)) {
                        throw new IllegalArgumentException("Statut de tournée invalide.");
                    }
                    if (!java.util.Objects.equals(nouveauStatut, t.getStatut())) {
                        throw new IllegalStateException("Seul le chef d'équipe peut modifier le statut de la tournée.");
                    }
                    String dateDebut = req.getParameter("dateDebut");
                    String dateFin = req.getParameter("dateFin");
                    validateDateRange(dateDebut, dateFin);
                    boolean datesChanged = !java.util.Objects.equals(t.getDateDebut(), dateDebut)
                            || !java.util.Objects.equals(t.getDateFin(), dateFin);
                    String requestedSupervisorId = req.getParameter("superviseurId");
                    if (requestedSupervisorId != null && !requestedSupervisorId.isBlank()
                            && (t.getSuperviseurRef() == null
                            || !requestedSupervisorId.equals(t.getSuperviseurRef().getId()))) {
                        throw new IllegalStateException(
                                "Le responsable de collecte peut uniquement modifier les dates de la tournée.");
                    }
                    if (datesChanged && (!"Planifiée".equals(t.getStatut())
                            || !"Planifiée".equals(nouveauStatut))) {
                        throw new IllegalStateException("Les dates d'une tournée démarrée ne peuvent pas être modifiées.");
                    }
                    if (datesChanged && t.getAffectations().stream()
                            .anyMatch(affectation -> affectation.isChangeRequested()
                                    || affectation.isRemovalRequested()
                                    || affectation.isChangeProposed())) {
                        throw new IllegalStateException(
                                "Attendez la décision de la logistique avant de modifier les dates de la tournée.");
                    }
                    boolean etaitCloturee = isTourneeCloturee(t.getStatut());
                    boolean devientActive = !isTourneeCloturee(nouveauStatut);
                    if (etaitCloturee && "En cours".equals(nouveauStatut)) {
                        throw new IllegalStateException(
                                "Réactivez d'abord la tournée comme planifiée, puis attendez la validation logistique.");
                    }
                    if (("En cours".equals(nouveauStatut) || "Terminée".equals(nouveauStatut))
                            && !t.ressourcesValidees() && !(etaitCloturee && devientActive)) {
                        throw new IllegalStateException(
                                "La tournée ne peut pas démarrer avant la validation de toutes ses ressources.");
                    }
                    if (etaitCloturee && devientActive) {
                        ensureRessourcesDisponiblesPourReprise(data, t);
                    }
                    boolean becameCompleted = !"Terminée".equals(t.getStatut()) && "Terminée".equals(nouveauStatut);
                    t.setDateDebut(dateDebut);
                    t.setDateFin(dateFin);
                    t.setStatut(nouveauStatut);
                    if (datesChanged) {
                        for (Affectation affectation : t.getAffectations()) {
                            if (Affectation.REFUSEE.equals(affectation.getStatut())
                                    || "Annulée".equals(affectation.getStatut())) {
                                continue;
                            }
                            Ressource proposedResource = affectation.getRessourceProposeeRef();
                            affectation.setDateDebut(dateDebut);
                            affectation.setDateFin(dateFin);
                            affectation.setStatut(Affectation.EN_ATTENTE_VALIDATION);
                            affectation.setDemandeurRef(currentUser);
                            affectation.clearProposedChanges();
                            if (affectation.getRessourceRef() != null) {
                                affectation.getRessourceRef().setEtat(Affectation.EN_ATTENTE_VALIDATION);
                            }
                            affectation.clearProposedChanges();
                            releaseResourceIfUnused(data, proposedResource);
                            addAffectationMessage(data, affectation, currentUser,
                                    "Les dates de la tournée ont été modifiées et la validation logistique est de nouveau requise.",
                                    nowIso);
                            if (affectation.getRessourceRef() != null) {
                                notifyResourceManagers(data, currentUser.getNomComplet()
                                        + " a modifié les dates de la tournée " + t.getIdTournee()
                                        + " ; merci de revalider la ressource "
                                        + affectation.getRessourceRef().getNom() + ".",
                                        nowIso, firstTourneeVerger(t));
                            }
                        }
                    }
                    if (isTourneeCloturee(nouveauStatut)) {
                        fermerAffectations(data, t, nouveauStatut);
                    } else if (etaitCloturee) {
                        rouvrirAffectations(data, t, currentUser, nowIso);
                    }
                    if ("Annulée".equals(nouveauStatut)) {
                        for (Recolte recolte : t.getRecoltes()) {
                            if ("Planifiée".equals(recolte.getStatut())) recolte.setStatut("Validée");
                        }
                    } else if ("Terminée".equals(nouveauStatut)) {
                        for (Recolte recolte : t.getRecoltes()) {
                            if ("Planifiée".equals(recolte.getStatut()) || "En cours".equals(recolte.getStatut())) {
                                recolte.setStatut("Récoltée");
                            }
                        }
                    }
                    if (becameCompleted) {
                        notifyPressoirManagers(data,
                                "La tournée " + t.getIdTournee()
                                        + " est terminée. Veuillez confirmer la réception des bennes.",
                                nowIso, firstTourneeVerger(t));
                    }
                    saveAndFlash(data, session, tourneeSuccess(t, "modifiée"));
                }
                case "addAffectationToTournee" -> {
                    requireRole(currentUser, "RESPONSABLE_COLLECTE");
                    Tournee t = data.findTournee(req.getParameter("tourneeId"));
                    Ressource res = data.findRessource(req.getParameter("ressourceId"));
                    if (t == null || res == null) throw new IllegalArgumentException("Tournée ou ressource introuvable.");
                    if (!"Planifiée".equals(t.getStatut())) {
                        throw new IllegalStateException("Une ressource ne peut être demandée que pour une tournée planifiée.");
                    }
                    if (t.getAffectations().stream().anyMatch(affectation ->
                            affectation.reservesResource(res.getIdRessource()))) {
                        throw new IllegalStateException("Cette ressource est déjà affectée à la tournée.");
                    }
                    if (!res.verifierDisponibilite()
                            || data.hasRessourceInActiveTournee(res.getIdRessource())) {
                        throw new IllegalStateException("Cette ressource n'est pas disponible.");
                    }
                    String afId = OliveConnectDao.nextId("AF",
                            data.getTournees().stream().flatMap(tr -> tr.getAffectations().stream())
                                    .map(Affectation::getIdAffectation).collect(Collectors.toList()));
                    Affectation affectation = new Affectation(afId, t.getDateDebut(), t.getDateFin(),
                            Affectation.EN_ATTENTE_VALIDATION, res);
                    affectation.setDemandeurRef(currentUser);
                    addAffectationMessage(data, affectation, currentUser,
                            requestMessage(req.getParameter("message"), currentUser), nowIso);
                    t.getAffectations().add(affectation);
                    res.setEtat(Affectation.EN_ATTENTE_VALIDATION);
                    notifyResourceManagers(data, currentUser.getNomComplet() + " demande la ressource "
                            + res.getNom() + " pour la tournée " + t.getIdTournee() + ".",
                            nowIso, firstTourneeVerger(t));
                    saveAndFlash(data, session, "Demande d'affectation envoyée à la logistique.");
                }
                case "requestAffectationModification" -> {
                    requireRole(currentUser, "RESPONSABLE_COLLECTE");
                    String affectationId = req.getParameter("affectationId");
                    Tournee t = findTourneeForAffectation(data, affectationId);
                    Affectation affectation = findAffectation(data, affectationId);
                    if (t == null || affectation == null || !"Planifiée".equals(t.getStatut())
                            || !Affectation.VALIDEE.equals(affectation.getStatut())) {
                        throw new IllegalStateException(
                                "Une ressource ne peut être modifiée que sur une tournée planifiée et validée.");
                    }
                    Ressource replacement = data.findRessource(req.getParameter("ressourceId"));
                    if (replacement == null) {
                        throw new IllegalArgumentException("Ressource de remplacement introuvable.");
                    }
                    if (affectation.getRessourceRef() == null
                            || replacement.getIdRessource().equals(affectation.getRessourceRef().getIdRessource())) {
                        throw new IllegalArgumentException("Choisissez une autre ressource.");
                    }
                    if (!replacement.verifierDisponibilite()
                            || data.hasRessourceInActiveTournee(replacement.getIdRessource())) {
                        throw new IllegalStateException("La ressource de remplacement n'est pas disponible.");
                    }
                    affectation.clearProposedChanges();
                    affectation.setRessourceProposeeRef(replacement);
                    affectation.setDemandeurRef(currentUser);
                    affectation.setStatut(Affectation.MODIFICATION_DEMANDEE);
                    replacement.setEtat(Affectation.EN_ATTENTE_VALIDATION);
                    addAffectationMessage(data, affectation, currentUser,
                            "Demande de remplacement de ressource envoyée à la logistique.", nowIso);
                    notifyResourceManagers(data, currentUser.getNomComplet()
                            + " demande le remplacement de la ressource "
                            + affectation.getRessourceRef().getNom() + " pour la tournée "
                            + t.getIdTournee() + " par " + replacement.getNom() + ".",
                            nowIso, firstTourneeVerger(t));
                    saveAndFlash(data, session, "Demande de remplacement envoyée à la logistique.");
                }
                case "removeAffectation" -> {
                    requireRole(currentUser, "RESPONSABLE_COLLECTE");
                    String affectationId = req.getParameter("affectationId");
                    Tournee t = findTourneeForAffectation(data, affectationId);
                    Affectation affectation = findAffectation(data, affectationId);
                    if (t == null || affectation == null) {
                        throw new IllegalArgumentException("Affectation introuvable.");
                    }
                    affectation.setDemandeurRef(currentUser);
                    data.cancelAffectation(t, affectation);
                    addAffectationMessage(data, affectation, currentUser,
                            "Ressource désaffectée directement par " + currentUser.getNomComplet() + ".", nowIso);
                    saveAndFlash(data, session,
                            "Ressource désaffectée. Elle est disponible si aucune autre tournée ne l'utilise.");
                }
                case "reviewAffectation" -> {
                    requireRole(currentUser, "RESPONSABLE_LOGISTIQUE");
                    Tournee t = findTourneeForAffectation(data, req.getParameter("affectationId"));
                    Affectation affectation = findAffectation(data, req.getParameter("affectationId"));
                    if (t == null || affectation == null || !affectation.isAwaitingLogisticsDecision()
                            || isTourneeCloturee(t.getStatut())) {
                        throw new IllegalStateException("Cette demande d'affectation n'est plus en attente.");
                    }
                    String decision = req.getParameter("decision");
                    String note = req.getParameter("message");
                    if ("approve".equals(decision)) {
                        if (affectation.isChangeRequested()) {
                            Ressource previousResource = affectation.getRessourceRef();
                            Ressource replacement = affectation.getRessourceProposeeRef();
                            if (replacement == null) {
                                throw new IllegalStateException("La ressource de remplacement est introuvable.");
                            }
                            affectation.setRessourceRef(replacement);
                            affectation.setStatut(Affectation.VALIDEE);
                            affectation.clearProposedChanges();
                            replacement.setEtat("En mission");
                            releaseResourceIfUnused(data, previousResource);
                            addAffectationMessage(data, affectation, currentUser,
                                    actionMessage("Remplacement de ressource approuvé par la logistique.", note),
                                    nowIso);
                            notifyCollectionManager(data, affectation, "Le remplacement de ressource pour la tournée "
                                    + t.getIdTournee() + " a été approuvé par la logistique.", nowIso,
                                    firstTourneeVerger(t));
                            saveAndFlash(data, session, "Remplacement approuvé. Le responsable de collecte a été notifié.");
                        } else if (affectation.isRemovalRequested()) {
                            Ressource removedResource = affectation.getRessourceRef();
                            affectation.setStatut("Annulée");
                            affectation.clearProposedChanges();
                            releaseResourceIfUnused(data, removedResource);
                            addAffectationMessage(data, affectation, currentUser,
                                    actionMessage("Retrait de ressource approuvé par la logistique.", note), nowIso);
                            notifyCollectionManager(data, affectation, "Le retrait de la ressource "
                                    + removedResource.getNom() + " de la tournée " + t.getIdTournee()
                                    + " a été approuvé par la logistique.", nowIso, firstTourneeVerger(t));
                            saveAndFlash(data, session, "Retrait approuvé. Le responsable de collecte a été notifié.");
                        } else {
                            affectation.setStatut(Affectation.VALIDEE);
                            affectation.clearProposedChanges();
                            affectation.getRessourceRef().setEtat("En mission");
                            addAffectationMessage(data, affectation, currentUser,
                                    actionMessage("Demande approuvée par la logistique.", note), nowIso);
                            notifyCollectionManager(data, affectation, "La ressource "
                                    + affectation.getRessourceRef().getNom() + " est approuvée pour la tournée "
                                    + t.getIdTournee() + ".", nowIso, firstTourneeVerger(t));
                            saveAndFlash(data, session, "Affectation validée. Le responsable de collecte a été notifié.");
                        }
                    } else if ("reject".equals(decision)) {
                        if (affectation.isChangeRequested()) {
                            Ressource proposedResource = affectation.getRessourceProposeeRef();
                            affectation.setStatut(Affectation.VALIDEE);
                            affectation.clearProposedChanges();
                            releaseResourceIfUnused(data, proposedResource);
                            addAffectationMessage(data, affectation, currentUser,
                                    actionMessage("Remplacement de ressource refusé par la logistique.", note), nowIso);
                            notifyCollectionManager(data, affectation, "Le remplacement de ressource pour la tournée "
                                    + t.getIdTournee() + " a été refusé par la logistique.", nowIso,
                                    firstTourneeVerger(t));
                            saveAndFlash(data, session, "Remplacement refusé. Le responsable de collecte a été notifié.");
                        } else if (affectation.isRemovalRequested()) {
                            affectation.setStatut(Affectation.VALIDEE);
                            addAffectationMessage(data, affectation, currentUser,
                                    actionMessage("Retrait de ressource refusé par la logistique.", note), nowIso);
                            notifyCollectionManager(data, affectation, "Le retrait de ressource de la tournée "
                                    + t.getIdTournee() + " a été refusé par la logistique.", nowIso,
                                    firstTourneeVerger(t));
                            saveAndFlash(data, session, "Retrait refusé. Le responsable de collecte a été notifié.");
                        } else {
                            Ressource requestedResource = affectation.getRessourceRef();
                            affectation.setStatut(Affectation.REFUSEE);
                            affectation.clearProposedChanges();
                            addAffectationMessage(data, affectation, currentUser,
                                    actionMessage("Demande refusée par la logistique.", note), nowIso);
                            releaseResourceIfUnused(data, requestedResource);
                            notifyCollectionManager(data, affectation, "La demande pour la ressource "
                                    + requestedResource.getNom() + " a été refusée pour la tournée "
                                    + t.getIdTournee() + ".", nowIso, firstTourneeVerger(t));
                            saveAndFlash(data, session, "Demande refusée. Le responsable de collecte a été notifié.");
                        }
                    } else if ("propose".equals(decision)) {
                        if (!affectation.isPendingApproval()) {
                            throw new IllegalStateException(
                                    "Une proposition logistique ne peut être faite que sur une nouvelle demande.");
                        }
                        String proposedStart = req.getParameter("dateDebutProposee");
                        String proposedEnd = req.getParameter("dateFinProposee");
                        validateDateRange(proposedStart, proposedEnd);
                        boolean tourPeriodChanged = !java.util.Objects.equals(proposedStart, t.getDateDebut())
                                || !java.util.Objects.equals(proposedEnd, t.getDateFin());
                        if (tourPeriodChanged && !"Planifiée".equals(t.getStatut())) {
                            throw new IllegalStateException(
                                    "La période ne peut être modifiée que pour une tournée planifiée.");
                        }
                        String proposedResourceId = req.getParameter("ressourceProposeeId");
                        Ressource proposedResource = proposedResourceId == null || proposedResourceId.isBlank()
                                ? null : data.findRessource(proposedResourceId);
                        if (proposedResourceId != null && !proposedResourceId.isBlank() && proposedResource == null) {
                            throw new IllegalArgumentException("Ressource proposée introuvable.");
                        }
                        if (proposedResource != null
                                && !proposedResource.getIdRessource().equals(affectation.getRessourceRef().getIdRessource())
                                && (!proposedResource.verifierDisponibilite()
                                || data.hasRessourceInActiveTournee(proposedResource.getIdRessource()))) {
                            throw new IllegalStateException("La ressource proposée n'est plus disponible.");
                        }
                        if (proposedResource != null
                                && proposedResource.getIdRessource().equals(affectation.getRessourceRef().getIdRessource())) {
                            proposedResource = null;
                        }
                        if (java.util.Objects.equals(proposedStart, affectation.getDateDebut())
                                && java.util.Objects.equals(proposedEnd, affectation.getDateFin())
                                && proposedResource == null) {
                            throw new IllegalArgumentException("Proposez une nouvelle date ou une autre ressource.");
                        }
                        affectation.setDateDebutProposee(proposedStart);
                        affectation.setDateFinProposee(proposedEnd);
                        affectation.setRessourceProposeeRef(proposedResource);
                        affectation.setStatut(Affectation.MODIFICATION_PROPOSEE);
                        if (proposedResource != null) {
                            proposedResource.setEtat(Affectation.EN_ATTENTE_VALIDATION);
                        }
                        addAffectationMessage(data, affectation, currentUser,
                                actionMessage("La logistique propose une modification. Confirmez-la pour poursuivre.",
                                        note), nowIso);
                        notifyCollectionManager(data, affectation, "La logistique propose une modification pour la tournée "
                                + t.getIdTournee() + " ; votre confirmation est requise.", nowIso, firstTourneeVerger(t));
                        saveAndFlash(data, session, "Modification proposée au responsable de collecte.");
                    } else {
                        throw new IllegalArgumentException("Choisissez une décision valide.");
                    }
                }
                case "confirmAffectationProposal" -> {
                    requireRole(currentUser, "RESPONSABLE_COLLECTE");
                    Tournee t = findTourneeForAffectation(data, req.getParameter("affectationId"));
                    Affectation affectation = findAffectation(data, req.getParameter("affectationId"));
                    if (t == null || affectation == null || !affectation.isChangeProposed()
                            || isTourneeCloturee(t.getStatut())) {
                        throw new IllegalStateException("Cette proposition n'est plus en attente de confirmation.");
                    }
                    String decision = req.getParameter("decision");
                    String note = req.getParameter("message");
                    if ("confirm".equals(decision)) {
                        String confirmedStart = affectation.getDateDebutProposee();
                        String confirmedEnd = affectation.getDateFinProposee();
                        validateDateRange(confirmedStart, confirmedEnd);
                        boolean tourPeriodChanged = !java.util.Objects.equals(confirmedStart, t.getDateDebut())
                                || !java.util.Objects.equals(confirmedEnd, t.getDateFin());
                        if (tourPeriodChanged && !"Planifiée".equals(t.getStatut())) {
                            throw new IllegalStateException(
                                    "La période ne peut être modifiée que pour une tournée planifiée.");
                        }
                        if (tourPeriodChanged) {
                            List<Ressource> proposedResourcesToRelease = t.getAffectations().stream()
                                    .filter(other -> other != affectation && other.isReservationActive())
                                    .map(Affectation::getRessourceProposeeRef)
                                    .filter(java.util.Objects::nonNull)
                                    .toList();
                            List<Affectation> assignmentsToRevalidate = t.updatePeriodAfterConfirmedProposal(
                                    confirmedStart, confirmedEnd, affectation, currentUser);
                            proposedResourcesToRelease.forEach(resource -> releaseResourceIfUnused(data, resource));
                            for (Affectation other : assignmentsToRevalidate) {
                                Ressource resource = other.getRessourceRef();
                                if (resource == null) {
                                    continue;
                                }
                                resource.setEtat(Affectation.EN_ATTENTE_VALIDATION);
                                String message = "La période de la tournée " + t.getIdTournee()
                                        + " a changé du " + confirmedStart + " au " + confirmedEnd
                                        + " ; la ressource doit être revalidée.";
                                addAffectationMessage(data, other, currentUser, message, nowIso);
                                notifyResourceManagers(data, currentUser.getNomComplet()
                                        + " a modifié la période de la tournée " + t.getIdTournee()
                                        + " ; merci de revalider la ressource " + resource.getNom() + ".",
                                        nowIso, firstTourneeVerger(t));
                            }
                        }
                        Ressource oldResource = affectation.getRessourceRef();
                        if (affectation.getRessourceProposeeRef() != null) {
                            affectation.setRessourceRef(affectation.getRessourceProposeeRef());
                        }
                        affectation.setDateDebut(confirmedStart);
                        affectation.setDateFin(confirmedEnd);
                        affectation.setStatut(Affectation.VALIDEE);
                        affectation.clearProposedChanges();
                        affectation.getRessourceRef().setEtat("En mission");
                        releaseResourceIfUnused(data, oldResource);
                        addAffectationMessage(data, affectation, currentUser,
                                actionMessage("Modification confirmée par le responsable de collecte.", note), nowIso);
                        notifyResourceManagers(data, currentUser.getNomComplet()
                                + (tourPeriodChanged
                                ? " a confirmé la modification de la période de la tournée " + t.getIdTournee() + "."
                                : " a confirmé la modification de la tournée " + t.getIdTournee() + "."),
                                nowIso, firstTourneeVerger(t));
                        saveAndFlash(data, session, tourPeriodChanged
                                ? "Modification confirmée. La période de la tournée a été mise à jour ; les autres ressources doivent être revalidées."
                                : "Modification confirmée. La ressource est disponible pour la tournée.");
                    } else if ("decline".equals(decision)) {
                        Ressource proposedResource = affectation.getRessourceProposeeRef();
                        affectation.setStatut(Affectation.EN_ATTENTE_VALIDATION);
                        affectation.clearProposedChanges();
                        addAffectationMessage(data, affectation, currentUser,
                                actionMessage("Modification refusée ; la demande initiale reste en attente.", note),
                                nowIso);
                        releaseResourceIfUnused(data, proposedResource);
                        notifyResourceManagers(data, currentUser.getNomComplet()
                                + " a refusé la modification proposée pour la tournée " + t.getIdTournee()
                                + " ; la demande initiale reste en attente.", nowIso, firstTourneeVerger(t));
                        saveAndFlash(data, session, "Proposition refusée. La demande initiale reste en attente.");
                    } else {
                        throw new IllegalArgumentException("Choisissez une décision valide.");
                    }
                }
                case "sendAffectationMessage" -> {
                    requireRole(currentUser, "RESPONSABLE_COLLECTE", "RESPONSABLE_LOGISTIQUE");
                    Tournee t = findTourneeForAffectation(data, req.getParameter("affectationId"));
                    Affectation affectation = findAffectation(data, req.getParameter("affectationId"));
                    if (t == null || affectation == null || isTourneeCloturee(t.getStatut())) {
                        throw new IllegalStateException("La conversation de cette affectation n'est plus active.");
                    }
                    String message = req.getParameter("message");
                    validateMessage(message);
                    addAffectationMessage(data, affectation, currentUser, message.trim(), nowIso);
                    String notification = currentUser.getNomComplet() + " a ajouté un message sur la ressource "
                            + affectation.getRessourceRef().getNom() + " pour la tournée " + t.getIdTournee() + ".";
                    if ("RESPONSABLE_LOGISTIQUE".equals(currentUser.getRole())) {
                        notifyCollectionManager(data, affectation, notification, nowIso, firstTourneeVerger(t));
                    } else {
                        notifyResourceManagers(data, notification, nowIso, firstTourneeVerger(t));
                    }
                    saveAndFlash(data, session, "Message envoyé.");
                }
                case "addRessource" -> {
                    String id = OliveConnectDao.nextId("RES", data.getRessources().stream().map(Ressource::getIdRessource).toList());
                    String type = req.getParameter("typeRessource");
                    String nom = req.getParameter("nom");
                    Ressource res = switch (type) {
                        case "Ouvrier" -> new Ouvrier(id, nom, "Disponible");
                        case "Tracteur" -> new Tracteur(id, nom, "Disponible");
                        case "Benne" -> new Benne(id, nom, "Disponible", Double.parseDouble(req.getParameter("capacite")));
                        default -> new Materiel(id, nom, "Disponible");
                    };
                    data.getRessources().add(res);
                    saveAndFlash(data, session, "Ressource ajoutée avec succès.");
                }
                case "addReception" -> {
                    requireRole(currentUser, "RESPONSABLE_PRESSOIR");
                    Tournee t = data.findTournee(req.getParameter("tourneeId"));
                    Ressource r = data.findRessource(req.getParameter("benneId"));
                    Pressoir p = data.findPressoir(req.getParameter("pressoirId"));
                    if (t == null || !(r instanceof Benne b) || p == null) {
                        throw new IllegalArgumentException("Tournée, Benne ou Pressoir invalide.");
                    }
                    if (!"Terminée".equals(t.getStatut())) {
                        throw new IllegalStateException(
                                "Une réception ne peut être confirmée que pour une tournée terminée.");
                    }
                    if (data.hasReceptionForTournee(t.getIdTournee())) {
                        throw new IllegalStateException(
                                "La réception de cette tournée est déjà enregistrée.");
                    }
                    double poids = Double.parseDouble(req.getParameter("poids"));
                    if (!Double.isFinite(poids) || poids <= 0) {
                        throw new IllegalArgumentException("Le poids reçu doit être supérieur à zéro.");
                    }
                    double quantiteRecoltee = t.getQuantiteRecolteeTotale();
                    if (!Double.isFinite(quantiteRecoltee)) {
                        throw new IllegalStateException(
                                "La quantité récoltée déclarée pour cette tournée est invalide.");
                    }
                    if (quantiteRecoltee <= 0) {
                        throw new IllegalStateException(
                                "Aucune quantité récoltée n'a été déclarée pour cette tournée.");
                    }
                    if (!data.canConfirmReception(t, poids)) {
                        throw new IllegalStateException(
                                "Le poids reçu doit être exactement égal à la quantité déclarée par le chef d'équipe : "
                                        + quantiteRecoltee + " kg.");
                    }
                    if (poids > p.getCapaciteTraitement()) {
                        throw new IllegalStateException(
                                "Le poids reçu dépasse la capacité disponible du pressoir.");
                    }
                    String id = OliveConnectDao.nextId("REC", data.getReceptions().stream().map(Reception::getIdReception).toList());
                    Reception rec = new Reception();
                    rec.setIdReception(id);
                    rec.setDateReception(nowIso);
                    rec.setPoids(poids);
                    rec.setQualite(req.getParameter("qualite"));
                    rec.setTourneeRef(t);
                    rec.setBenneRef(b);
                    rec.setPressoirRef(p);
                    data.getReceptions().add(rec);
                    p.setCapaciteTraitement(Math.max(0, p.getCapaciteTraitement() - poids));
                    for (Recolte recolte : t.getRecoltes()) {
                        recolte.setStatut("Réceptionnée");
                    }
                    saveAndFlash(data, session, "Réception confirmée au pressoir " + p.getNom() + ".");
                }
                case "updatePressoirCapacite" -> {
                    requireRole(currentUser, "RESPONSABLE_PRESSOIR");
                    Pressoir p = data.findPressoir(req.getParameter("pressoirId"));
                    if (p == null) throw new IllegalArgumentException("Pressoir introuvable.");
                    double capacite = Double.parseDouble(req.getParameter("capaciteTraitement"));
                    if (!Double.isFinite(capacite) || capacite < 0) {
                        throw new IllegalArgumentException(
                                "La capacité de traitement doit être un nombre positif.");
                    }
                    p.setCapaciteTraitement(capacite);
                    saveAndFlash(data, session, "Capacité de traitement du pressoir mise à jour.");
                }
                case "updateRessourceEtat" -> {
                    Ressource res = data.findRessource(req.getParameter("ressourceId"));
                    if (res == null) throw new IllegalArgumentException("Ressource introuvable.");
                    res.setEtat(req.getParameter("etat"));
                    saveAndFlash(data, session, "État de la ressource mis à jour.");
                }
                case "updateRessource" -> {
                    Ressource res = data.findRessource(req.getParameter("ressourceId"));
                    if (res == null) throw new IllegalArgumentException("Ressource introuvable.");
                    res.setNom(req.getParameter("nom").trim());
                    res.setEtat(req.getParameter("etat"));
                    if (res instanceof Benne b) {
                        String cap = req.getParameter("capacite");
                        if (cap != null && !cap.isBlank()) b.setCapacite(Double.parseDouble(cap));
                    }
                    saveAndFlash(data, session, "Ressource modifiée avec succès.");
                }
                case "deleteRessource" -> {
                    String rId = req.getParameter("ressourceId");
                    boolean usedInTournee = data.getTournees().stream()
                            .flatMap(t -> t.getAffectations().stream())
                            .anyMatch(af -> af.getRessourceRef() != null && af.getRessourceRef().getIdRessource().equals(rId));
                    boolean usedInReception = data.getReceptions().stream()
                            .anyMatch(rec -> rec.getBenneRef() != null && rec.getBenneRef().getIdRessource().equals(rId));
                    if (usedInTournee || usedInReception) {
                        throw new IllegalStateException("Impossible de supprimer cette ressource : elle est liée à une tournée ou une réception.");
                    }
                    data.getRessources().removeIf(r -> r.getIdRessource().equals(rId));
                    saveAndFlash(data, session, "Ressource supprimée avec succès.");
                }
                case "addUser" -> {
                    if (!"ADMIN".equals(currentUser.getRole())) throw new IllegalStateException("Action réservée à l'administrateur.");
                    String email = req.getParameter("email").trim();
                    if (data.getUtilisateurs().stream().anyMatch(u -> u.getEmail().equalsIgnoreCase(email))) {
                        throw new IllegalArgumentException("Un utilisateur existe déjà avec cet email.");
                    }
                    String uId = OliveConnectDao.nextId("U", data.getUtilisateurs().stream().map(Utilisateur::getId).toList());
                    String role = req.getParameter("role");
                    String nom = req.getParameter("nom").trim();
                    String prenom = req.getParameter("prenom").trim();
                    String pwd = req.getParameter("motDePasse");
                    Utilisateur newUser = "AGRICULTEUR".equals(role)
                            ? new Agriculteur(uId, nom, prenom, email, pwd, req.getParameter("telephone"), req.getParameter("region"))
                            : new Utilisateur(uId, nom, prenom, email, pwd, role);
                    data.getUtilisateurs().add(newUser);
                    saveAndFlash(data, session, "Le compte de " + newUser.getNomComplet()
                            + " (rôle : " + newUser.getRole() + ") a été créé avec succès.");
                }
                case "updateUser" -> {
                    if (!"ADMIN".equals(currentUser.getRole())) throw new IllegalStateException("Action réservée à l'administrateur.");
                    Utilisateur u = data.findUtilisateur(req.getParameter("userId"));
                    if (u == null) throw new IllegalArgumentException("Utilisateur introuvable.");
                    u.setNom(req.getParameter("nom").trim());
                    u.setPrenom(req.getParameter("prenom").trim());
                    u.setEmail(req.getParameter("email").trim());
                    String newRole = req.getParameter("role");
                    if (newRole != null && !newRole.isBlank() && !(u instanceof Agriculteur)) {
                        u.setRole(newRole);
                    }
                    String pwd = req.getParameter("motDePasse");
                    if (pwd != null && !pwd.isBlank()) {
                        u.setMotDePasseHash(pwd);
                    }
                    saveAndFlash(data, session, "Le compte de " + u.getNomComplet()
                            + " (rôle : " + u.getRole() + ") a été mis à jour avec succès.");
                }
                case "deleteUser" -> {
                    if (!"ADMIN".equals(currentUser.getRole())) throw new IllegalStateException("Action réservée à l'administrateur.");
                    String uId = req.getParameter("userId");
                    if (uId == null || uId.isBlank()) {
                        throw new IllegalArgumentException("Utilisateur introuvable.");
                    }
                    if (uId.equals(currentUser.getId())) {
                        throw new IllegalStateException("Vous ne pouvez pas supprimer votre propre compte connecté.");
                    }
                    Utilisateur userToDelete = data.findUtilisateur(uId);
                    if (userToDelete == null) throw new IllegalArgumentException("Utilisateur introuvable.");
                    String deletedUserName = userToDelete.getNomComplet();
                    String deletedUserRole = userToDelete.getRole();
                    UserDeletionService.deleteUserAndRelatedData(data, uId);
                    saveAndFlash(data, session, "Le compte de " + deletedUserName
                            + " (rôle : " + deletedUserRole
                            + ") et ses données associées ont été supprimés avec succès.");
                }
                case "validerDemande" -> {
                    requireRole(currentUser, "ADMIN");
                    String dId = req.getParameter("idDemande");
                    DemandeInscription dem = data.getDemandesInscription().stream()
                            .filter(d -> d.getIdDemande().equals(dId))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("Demande d'inscription introuvable."));
                    if (!"En attente".equals(dem.getStatut())) {
                        throw new IllegalStateException("Seule une demande d'inscription en attente peut être validée.");
                    }
                    dem.setStatut("Validée");
                    String uId = OliveConnectDao.nextId("U", data.getUtilisateurs().stream().map(Utilisateur::getId).toList());
                    String nom = dem.getNom() != null && !dem.getNom().isBlank() ? dem.getNom()
                            : (dem.getNomComplet() != null && dem.getNomComplet().contains(" ")
                            ? dem.getNomComplet().substring(dem.getNomComplet().indexOf(' ') + 1) : dem.getNomComplet());
                    String prenom = dem.getPrenom() != null && !dem.getPrenom().isBlank() ? dem.getPrenom()
                            : (dem.getNomComplet() != null && dem.getNomComplet().contains(" ")
                            ? dem.getNomComplet().substring(0, dem.getNomComplet().indexOf(' ')) : "Adhérent");
                    String pwd = dem.getMotDePasse() != null && !dem.getMotDePasse().isBlank() ? dem.getMotDePasse() : "demo123";
                    Agriculteur ag = new Agriculteur(uId, nom, prenom, dem.getEmail(), pwd,
                            dem.getTelephone() != null ? dem.getTelephone() : "",
                            dem.getRegion() != null ? dem.getRegion() : "Sfax");
                    data.getUtilisateurs().add(ag);
                    SignupNotificationService.removeNotificationsForRequest(data, dId);
                    saveAndFlash(data, session, "La demande de " + ag.getNomComplet()
                            + " a été validée et son compte " + ag.getRole() + " créé avec succès.");
                }
                case "refuserDemande" -> {
                    requireRole(currentUser, "ADMIN");
                    String dId = req.getParameter("idDemande");
                    DemandeInscription dem = data.getDemandesInscription().stream()
                            .filter(d -> d.getIdDemande().equals(dId))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("Demande d'inscription introuvable."));
                    if (!"En attente".equals(dem.getStatut())) {
                        throw new IllegalStateException("Seule une demande en attente peut être refusée.");
                    }
                    dem.setStatut("Refusée");
                    SignupNotificationService.removeNotificationsForRequest(data, dId);
                    saveAndFlash(data, session, "La demande d'inscription de " + dem.getNomComplet()
                            + " a été refusée.");
                }
                case "markNotifRead" -> {
                    String nId = req.getParameter("idNotification");
                    Notification notification = data.getNotifications().stream()
                            .filter(n -> n.getIdNotification().equals(nId))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("Notification introuvable."));
                    if (notification.getDestinataireRef() == null
                            || !notification.getDestinataireRef().getId().equals(currentUser.getId())) {
                        throw new IllegalStateException("Vous ne pouvez modifier que vos propres notifications.");
                    }
                    notification.setLue(true);
                    saveAndFlash(data, session, "Notification marquée comme lue.");
                }
                default -> session.setAttribute("flashError", "Action inconnue : " + action);
            }
        } catch (Exception e) {
            session.setAttribute("flashError", "Erreur : " + e.getMessage());
        }

        String redirect = req.getContextPath() + "/dashboard" + (tab != null && !tab.isBlank() ? "?tab=" + tab : "");
        resp.sendRedirect(redirect);
    }

    private String vergerSuccess(Verger verger, String action) {
        String identity = verger == null
                ? "Verger"
                : "Verger " + vergerLabel(verger);
        return identity + " : " + action + " avec succès.";
    }

    private String vergerLabel(Verger verger) {
        return verger.getNom() + " (" + verger.getIdVerger() + ")";
    }

    private String tourneeSuccess(Tournee tournee, String action) {
        List<String> vergerLabels = tourneeVergers(tournee).stream()
                .map(this::vergerLabel)
                .toList();
        String subject;
        if (vergerLabels.isEmpty()) {
            subject = "Tournée " + tournee.getIdTournee();
        } else {
            subject = (vergerLabels.size() == 1 ? "Verger " : "Vergers ")
        + String.join(", ", vergerLabels);
        }
        return subject + " : tournée " + action + " avec succès.";
    }

    private List<Verger> tourneeVergers(Tournee tournee) {
        List<Verger> vergers = new ArrayList<>();
        Set<String> vergerIds = new HashSet<>();
        if (tournee.getAlerteRef() != null && tournee.getAlerteRef().getVergerRef() != null) {
            Verger verger = tournee.getAlerteRef().getVergerRef();
            vergers.add(verger);
            vergerIds.add(verger.getIdVerger());
        }
        for (Recolte recolte : tournee.getRecoltes()) {
            if (recolte == null || recolte.getVergerRef() == null) {
                continue;
            }
            Verger verger = recolte.getVergerRef();
            if (vergerIds.add(verger.getIdVerger())) {
                vergers.add(verger);
            }
        }
        return vergers;
    }

    private void saveAndFlash(OliveConnectData data, HttpSession session, String successMsg) {
        XmlService.ValidationResult res = dao.saveData(data);
        if (res.isValid()) {
            session.setAttribute("flashSuccess", successMsg);
        } else {
            session.setAttribute("flashError", "Validation XSD échouée : " + String.join(" | ", res.getErrors()));
        }
    }

    private boolean isTourneeCloturee(String statut) {
        return "Terminée".equals(statut) || "Annulée".equals(statut);
    }

    private void ensureRessourcesDisponiblesPourReprise(OliveConnectData data, Tournee tournee) {
        for (Affectation affectation : tournee.getAffectations()) {
            Ressource resource = affectation.getRessourceRef();
            if (resource != null && (!resource.verifierDisponibilite()
                    || data.hasRessourceInActiveTournee(resource.getIdRessource()))) {
                throw new IllegalStateException("Impossible de reprendre la tournée : une ressource est déjà mobilisée.");
            }
        }
    }

    private void fermerAffectations(OliveConnectData data, Tournee tournee, String statut) {
        for (Affectation affectation : tournee.getAffectations()) {
            Ressource assignedResource = affectation.getRessourceRef();
            Ressource proposedResource = affectation.getRessourceProposeeRef();
            affectation.setStatut(statut);
            affectation.clearProposedChanges();
            releaseResourceIfUnused(data, assignedResource);
            releaseResourceIfUnused(data, proposedResource);
        }
    }

    private void rouvrirAffectations(OliveConnectData data, Tournee tournee, Utilisateur requester,
                                     String nowIso) {
        for (Affectation affectation : tournee.getAffectations()) {
            affectation.setStatut(Affectation.EN_ATTENTE_VALIDATION);
            affectation.setDemandeurRef(requester);
            affectation.clearProposedChanges();
            Ressource resource = affectation.getRessourceRef();
            if (resource != null) {
                resource.setEtat(Affectation.EN_ATTENTE_VALIDATION);
                String message = "La tournée " + tournee.getIdTournee()
                        + " a été réactivée ; la validation de la ressource "
                        + resource.getNom() + " est de nouveau requise.";
                addAffectationMessage(data, affectation, requester, message, nowIso);
                notifyResourceManagers(data, requester.getNomComplet() + " a réactivé la tournée "
                        + tournee.getIdTournee() + " ; merci de valider la ressource "
                        + resource.getNom() + ".", nowIso, firstTourneeVerger(tournee));
            }
        }
    }

    private Affectation findAffectation(OliveConnectData data, String affectationId) {
        return data.getTournees().stream()
                .flatMap(tournee -> tournee.getAffectations().stream())
                .filter(affectation -> affectationId != null
                        && affectationId.equals(affectation.getIdAffectation()))
                .findFirst()
                .orElse(null);
    }

    private Tournee findTourneeForAffectation(OliveConnectData data, String affectationId) {
        return data.getTournees().stream()
                .filter(tournee -> tournee.getAffectations().stream()
                        .anyMatch(affectation -> affectationId != null
                                && affectationId.equals(affectation.getIdAffectation())))
                .findFirst()
                .orElse(null);
    }

    private Verger firstTourneeVerger(Tournee tournee) {
        return tourneeVergers(tournee).stream().findFirst().orElse(null);
    }

    private String requestMessage(String note, Utilisateur requester) {
        String initialMessage = "Demande créée par " + requester.getNomComplet() + ".";
        if (note == null || note.isBlank()) {
            return initialMessage;
        }
        validateMessage(note);
        return initialMessage + " " + note.trim();
    }

    private String actionMessage(String outcome, String note) {
        if (note == null || note.isBlank()) {
            return outcome;
        }
        validateMessage(note);
        return outcome + " " + note.trim();
    }

    private void addAffectationMessage(OliveConnectData data, Affectation affectation, Utilisateur author,
                                       String content, String nowIso) {
        List<String> messageIds = data.getTournees().stream()
                .flatMap(tournee -> tournee.getAffectations().stream())
                .flatMap(existing -> existing.getMessages().stream())
                .map(MessageAffectation::getIdMessage)
                .collect(Collectors.toList());
        String id = OliveConnectDao.nextId("AM", messageIds);
        affectation.getMessages().add(new MessageAffectation(
                id, nowIso, content, author.getNomComplet(), author.getRole()));
    }

    private void notifyResourceManagers(OliveConnectData data, String message, String nowIso, Verger verger) {
        data.getUtilisateurs().stream()
                .filter(user -> "RESPONSABLE_LOGISTIQUE".equals(user.getRole()))
                .forEach(user -> addNotification(data, user, message, nowIso, verger));
    }

    private void notifyPressoirManagers(OliveConnectData data, String message, String nowIso, Verger verger) {
        data.getUtilisateurs().stream()
                .filter(user -> "RESPONSABLE_PRESSOIR".equals(user.getRole()))
                .forEach(user -> addNotification(data, user, message, nowIso, verger));
    }

    private void notifyCollectionManager(OliveConnectData data, Affectation affectation, String message,
                                         String nowIso, Verger verger) {
        Utilisateur requester = affectation.getDemandeurRef();
        if (requester != null) {
            addNotification(data, requester, message, nowIso, verger);
            return;
        }
        data.getUtilisateurs().stream()
                .filter(user -> "RESPONSABLE_COLLECTE".equals(user.getRole()))
                .forEach(user -> addNotification(data, user, message, nowIso, verger));
    }

    private void notifyCollectionManagers(OliveConnectData data, String message, String nowIso, Verger verger) {
        data.getUtilisateurs().stream()
                .filter(user -> "RESPONSABLE_COLLECTE".equals(user.getRole()))
                .forEach(user -> addNotification(data, user, message, nowIso, verger));
    }

    private void releaseResourceIfUnused(OliveConnectData data, Ressource resource) {
        data.releaseResourceIfUnused(resource);
    }

    private void validateDateRange(String startValue, String endValue) {
        try {
            LocalDate start = LocalDate.parse(startValue);
            LocalDate end = LocalDate.parse(endValue);
            if (end.isBefore(start)) {
                throw new IllegalArgumentException("La date de fin doit être égale ou postérieure à la date de début.");
            }
        } catch (java.time.format.DateTimeParseException | NullPointerException exception) {
            throw new IllegalArgumentException("Les dates de début et de fin sont invalides.");
        }
    }

    private void validateMessage(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Le message ne peut pas être vide.");
        }
        if (message.length() > 2000) {
            throw new IllegalArgumentException("Le message ne peut pas dépasser 2000 caractères.");
        }
    }

    private void addNotification(OliveConnectData data, Utilisateur dest, String msg, String nowIso,
                                 Verger vergerRef) {
        String nId = OliveConnectDao.nextId("N", data.getNotifications().stream().map(Notification::getIdNotification).toList());
        data.getNotifications().add(new Notification(nId, msg, nowIso, false, dest, vergerRef));
    }

    private void requireRole(Utilisateur user, String... allowedRoles) {
        for (String allowedRole : allowedRoles) {
            if (allowedRole.equals(user.getRole())) {
                return;
            }
        }
        throw new IllegalStateException("Action non autorisée pour ce rôle.");
    }

    private void requireOwnedVerger(Utilisateur user, Verger verger) {
        if (!(user instanceof Agriculteur)
                || verger.getProprietaireRef() == null
                || !verger.getProprietaireRef().getId().equals(user.getId())) {
            throw new IllegalStateException("Vous ne pouvez agir que sur vos propres vergers.");
        }
    }

    private void validateGpsCoordinates(Double latitude, Double longitude) {
        if ((latitude == null) != (longitude == null)) {
            throw new IllegalArgumentException("La latitude et la longitude doivent être renseignées ensemble.");
        }
        if (latitude != null && (!Double.isFinite(latitude) || latitude < -90 || latitude > 90)) {
            throw new IllegalArgumentException("La latitude doit être comprise entre -90 et 90.");
        }
        if (longitude != null && (!Double.isFinite(longitude) || longitude < -180 || longitude > 180)) {
            throw new IllegalArgumentException("La longitude doit être comprise entre -180 et 180.");
        }
    }

    private Double parseDoubleOrNull(String val) {
        if (val == null || val.isBlank()) return null;
        return Double.parseDouble(val.trim());
    }
}
