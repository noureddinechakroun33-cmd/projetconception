package tn.isims.oliveconnect.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tn.isims.oliveconnect.dao.OliveConnectDao;
import tn.isims.oliveconnect.model.*;
import tn.isims.oliveconnect.service.SignupNotificationService;
import tn.isims.oliveconnect.xml.XmlService;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@WebServlet(urlPatterns = {"/index", "/dashboard"})
public class DashboardServlet extends HttpServlet {

    private final OliveConnectDao dao = new OliveConnectDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        OliveConnectData data = dao.loadData();
        req.setAttribute("data", data);
        req.setAttribute("basexConnected", dao.isLastModeBaseX());
        req.setAttribute("basexStatus", dao.getLastStatusMessage());

        Utilisateur currentUser = (Utilisateur) req.getSession().getAttribute("currentUser");
        if (currentUser == null) {
            req.getRequestDispatcher("/WEB-INF/jsp/public.jsp").forward(req, resp);
            return;
        }

        if ("ADMIN".equals(currentUser.getRole())
                && SignupNotificationService.ensurePendingSignupNotifications(data)) {
            XmlService.ValidationResult saveResult = dao.saveData(data);
            if (!saveResult.isValid()) {
                req.getSession().setAttribute("flashError",
                        "Validation XSD échouée : " + String.join(" | ", saveResult.getErrors()));
            }
        }

        // Role-scoped data (security: each agriculteur sees only their own vergers/recoltes/alertes)
        boolean isAg = "AGRICULTEUR".equals(currentUser.getRole());
        List<Verger> visibleVergers = isAg
                ? data.getVergers().stream()
                    .filter(v -> v.getProprietaireRef() != null && v.getProprietaireRef().getId().equals(currentUser.getId()))
                    .toList()
                : data.getVergers();
        List<Verger> visibleVergersGeolocalises = visibleVergers.stream()
                .filter(verger -> verger.getLatitude() != null && verger.getLongitude() != null)
                .toList();
        List<Recolte> visibleRecoltes = isAg
                ? data.getRecoltes().stream()
                    .filter(r -> r.getVergerRef() != null && r.getVergerRef().getProprietaireRef() != null
                            && r.getVergerRef().getProprietaireRef().getId().equals(currentUser.getId()))
                    .toList()
                : data.getRecoltes();
        List<Alerte> visibleAlertes = isAg
                ? data.getAlertes().stream()
                    .filter(a -> a.getVergerRef() != null && a.getVergerRef().getProprietaireRef() != null
                            && a.getVergerRef().getProprietaireRef().getId().equals(currentUser.getId()))
                    .toList()
                : data.getAlertes();
        req.setAttribute("visibleVergers", visibleVergers);
        req.setAttribute("visibleVergersGeolocalises", visibleVergersGeolocalises);
        req.setAttribute("visibleRecoltes", visibleRecoltes);
        req.setAttribute("visibleAlertes", visibleAlertes);
        Map<String, String> statutRecolteParVerger = new HashMap<>();
        visibleVergers.forEach(verger -> statutRecolteParVerger.put(
                verger.getIdVerger(), data.statutRecoltePourVerger(verger.getIdVerger())));
        req.setAttribute("statutRecolteParVerger", statutRecolteParVerger);
        req.setAttribute("vergersDisponiblesPourRecolte", visibleVergers.stream()
                .filter(verger -> data.canDeclareRecolteForVerger(verger.getIdVerger()))
                .toList());
        req.setAttribute("recoltesDisponiblesPourTournee", data.getRecoltes().stream()
                .filter(recolte -> "Validée".equals(recolte.getStatut()))
                .filter(recolte -> !data.hasRecolteInActiveTournee(recolte.getIdRecolte()))
                .filter(recolte -> recolte.getVergerRef() != null
                        && !data.hasVergerInActiveTournee(recolte.getVergerRef().getIdVerger()))
                .toList());
        List<Alerte> alertesDisponiblesPourTournee = data.getAlertes().stream()
                .filter(alerte -> "maturité optimale".equals(alerte.getType()))
                .filter(alerte -> !Set.of("Traitée", "Classée sans suite").contains(alerte.getStatut()))
                .filter(alerte -> alerte.getVergerRef() != null)
                .filter(alerte -> !data.hasAlerteInTournee(alerte.getIdAlerte()))
                .filter(alerte -> !data.hasVergerInActiveTournee(alerte.getVergerRef().getIdVerger()))
                .toList();
        req.setAttribute("alertesDisponiblesPourTournee", alertesDisponiblesPourTournee);
        Map<String, Boolean> alertesPlanifiables = new HashMap<>();
        alertesDisponiblesPourTournee.forEach(alerte -> alertesPlanifiables.put(alerte.getIdAlerte(), true));
        req.setAttribute("alertesPlanifiables", alertesPlanifiables);
        String alerteTourneeSelectionnee = req.getParameter("alerteTourneeId");
        req.setAttribute("alerteTourneeSelectionnee",
                alertesPlanifiables.containsKey(alerteTourneeSelectionnee) ? alerteTourneeSelectionnee : "");
        Map<String, Boolean> recoltesModifiables = new HashMap<>();
        visibleRecoltes.forEach(recolte -> recoltesModifiables.put(recolte.getIdRecolte(),
                data.canManageRecolteBeforeTourStart(recolte.getIdRecolte())));
        req.setAttribute("recoltesModifiables", recoltesModifiables);

        req.setAttribute("ressourcesDisponiblesPourTournee", data.getRessources().stream()
                .filter(Ressource::verifierDisponibilite)
                .filter(ressource -> !data.hasRessourceInActiveTournee(ressource.getIdRessource()))
                .toList());
        LocalDate dateDebutDefaut = LocalDate.now();
        req.setAttribute("dateDebutTourneeDefaut", dateDebutDefaut.toString());
        req.setAttribute("dateFinTourneeDefaut", dateDebutDefaut.plusDays(1).toString());
        Map<String, List<Ressource>> ressourcesAjoutablesParTournee = new HashMap<>();
        for (Tournee tournee : data.getTournees()) {
            if (!"Planifiée".equals(tournee.getStatut())) {
                ressourcesAjoutablesParTournee.put(tournee.getIdTournee(), List.of());
                continue;
            }
            Set<String> resourceIdsAlreadyAssigned = new HashSet<>();
            tournee.getAffectations().stream()
                    .filter(Affectation::isReservationActive)
                    .filter(affectation -> affectation.getRessourceRef() != null)
                    .forEach(affectation -> resourceIdsAlreadyAssigned.add(
                            affectation.getRessourceRef().getIdRessource()));
            ressourcesAjoutablesParTournee.put(tournee.getIdTournee(), data.getRessources().stream()
                    .filter(Ressource::verifierDisponibilite)
                    .filter(ressource -> !data.hasRessourceInActiveTournee(ressource.getIdRessource()))
                    .filter(ressource -> !resourceIdsAlreadyAssigned.contains(ressource.getIdRessource()))
                    .toList());
        }
        req.setAttribute("ressourcesAjoutablesParTournee", ressourcesAjoutablesParTournee);

        Map<String, Tournee> tourneeParRecolte = new HashMap<>();
        if (isAg) {
            Set<String> visibleRecolteIds = new HashSet<>();
            visibleRecoltes.forEach(recolte -> visibleRecolteIds.add(recolte.getIdRecolte()));
            for (Tournee tournee : data.getTournees()) {
                if ("Annulée".equals(tournee.getStatut())) {
                    continue;
                }
                for (Recolte recolte : tournee.getRecoltes()) {
                    if (recolte != null && visibleRecolteIds.contains(recolte.getIdRecolte())) {
                        tourneeParRecolte.putIfAbsent(recolte.getIdRecolte(), tournee);
                    }
                }
            }
        }
        req.setAttribute("tourneeParRecolte", tourneeParRecolte);

        List<Notification> mesNotifications = data.getNotifications().stream()
                .filter(n -> n.getDestinataireRef() != null && n.getDestinataireRef().getId().equals(currentUser.getId()))
                .sorted(Comparator.comparing(Notification::getDateEnvoi).reversed())
                .toList();
        long notificationsNonLues = mesNotifications.stream().filter(notification -> !notification.isLue()).count();
        req.setAttribute("mesNotifications", mesNotifications);
        req.setAttribute("notificationsNonLues", notificationsNonLues);

        long alertesOuvertes = visibleAlertes.stream()
                .filter(a -> !"Traitée".equals(a.getStatut()) && !"Classée sans suite".equals(a.getStatut()))
                .count();
        double totalRecolteKg = visibleRecoltes.stream()
                .mapToDouble(Recolte::getQuantiteRecoltee)
                .sum();
        double totalEstimeKg = visibleRecoltes.stream()
                .mapToDouble(Recolte::getQuantiteEstimee)
                .sum();
        double capacitePressoirs = data.getPressoirs().stream()
                .mapToDouble(Pressoir::getCapaciteTraitement)
                .sum();
        long demandesRessourcesEnAttente = data.getTournees().stream()
                .flatMap(tournee -> tournee.getAffectations().stream())
                .filter(Affectation::isAwaitingLogisticsDecision)
                .count();

        req.setAttribute("alertesOuvertes", alertesOuvertes);
        req.setAttribute("totalRecolteKg", totalRecolteKg);
        req.setAttribute("totalEstimeKg", totalEstimeKg);
        req.setAttribute("capacitePressoirs", capacitePressoirs);
        req.setAttribute("demandesRessourcesEnAttente", demandesRessourcesEnAttente);

        List<Tournee> tourneesTermineesPourReception = data.getTournees().stream()
                .filter(tournee -> "Terminée".equals(tournee.getStatut()))
                .filter(tournee -> !data.hasReceptionForTournee(tournee.getIdTournee()))
                .filter(tournee -> tournee.getQuantiteRecolteeTotale() > 0)
                .toList();
        req.setAttribute("tourneesTermineesPourReception", tourneesTermineesPourReception);

        List<Ressource> bennesDisponiblesPourReception = data.getRessources().stream()
                .filter(resource -> resource instanceof Benne)
                .toList();
        req.setAttribute("bennesDisponiblesPourReception", bennesDisponiblesPourReception);
        req.setAttribute("recentSignupRequests", sortSignupRequestsNewestFirst(data.getDemandesInscription()));

        String tab = req.getParameter("tab");
        if (tab == null || tab.isBlank()) {
            tab = "overview";
        }
        req.setAttribute("activeTab", tab);

        req.getRequestDispatcher("/WEB-INF/jsp/dashboard.jsp").forward(req, resp);
    }

    static List<DemandeInscription> sortSignupRequestsNewestFirst(List<DemandeInscription> requests) {
        return requests.stream()
                .sorted(Comparator.comparingInt(
                        (DemandeInscription request) -> signupRequestNumber(request.getIdDemande())).reversed())
                .toList();
    }

    private static int signupRequestNumber(String requestId) {
        if (requestId == null || !requestId.startsWith("D")) {
            return Integer.MIN_VALUE;
        }
        try {
            return Integer.parseInt(requestId.substring(1));
        } catch (NumberFormatException ignored) {
            return Integer.MIN_VALUE;
        }
    }
}
