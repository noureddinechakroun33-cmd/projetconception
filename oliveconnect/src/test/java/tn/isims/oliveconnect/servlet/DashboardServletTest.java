package tn.isims.oliveconnect.servlet;

import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.model.DemandeInscription;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardServletTest {

    @Test
    void sortsSignupRequestsByDescendingNumericId() {
        List<DemandeInscription> requests = List.of(
                request("D1"),
                request("D10"),
                request("D2"));

        List<String> sortedIds = DashboardServlet.sortSignupRequestsNewestFirst(requests).stream()
                .map(DemandeInscription::getIdDemande)
                .toList();

        assertEquals(List.of("D10", "D2", "D1"), sortedIds);
    }

    private static DemandeInscription request(String id) {
        return new DemandeInscription(id, "Test User", id + "@example.test", "2026-12-09", "En attente");
    }
}
