package tn.isims.oliveconnect.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TourneeTest {

    @Test
    void tourCanStartOnlyAfterEveryResourceAssignmentIsApproved() {
        Tournee tournee = new Tournee();
        Affectation pending = new Affectation("AF1", "2026-12-07", "2026-12-08",
                Affectation.EN_ATTENTE_VALIDATION, new Tracteur("RES1", "Tracteur", "En attente de validation"));
        Affectation approved = new Affectation("AF2", "2026-12-07", "2026-12-08",
                Affectation.VALIDEE, new Benne("RES2", "Benne", "En mission", 1000));
        tournee.getAffectations().add(pending);
        tournee.getAffectations().add(approved);

        assertFalse(tournee.ressourcesValidees());
        pending.setStatut(Affectation.VALIDEE);
        assertTrue(tournee.ressourcesValidees());

        pending.setStatut(Affectation.REFUSEE);
        assertTrue(tournee.ressourcesValidees());
        approved.setStatut(Affectation.EN_ATTENTE_VALIDATION);
        assertFalse(tournee.ressourcesValidees());
    }

    @Test
    void proposedReplacementResourceRemainsReservedUntilCollectionConfirms() {
        OliveConnectData data = new OliveConnectData();
        Tracteur requested = new Tracteur("RES1", "Requested", "En attente de validation");
        Tracteur proposed = new Tracteur("RES2", "Proposed", "En attente de validation");
        Affectation affectation = new Affectation("AF1", "2026-12-07", "2026-12-08",
                Affectation.MODIFICATION_PROPOSEE, requested);
        affectation.setRessourceProposeeRef(proposed);
        Tournee tournee = new Tournee();
        tournee.setStatut("Planifiée");
        tournee.getAffectations().add(affectation);
        data.getTournees().add(tournee);

        assertTrue(data.hasRessourceInActiveTournee("RES1"));
        assertTrue(data.hasRessourceInActiveTournee("RES2"));

        affectation.setStatut(Affectation.REFUSEE);
        assertFalse(data.hasRessourceInActiveTournee("RES1"));
        assertFalse(data.hasRessourceInActiveTournee("RES2"));
    }

    @Test
    void confirmedDateProposalUpdatesTourPeriodAndRevalidatesOtherAssignments() {
        Tournee tournee = new Tournee();
        tournee.setDateDebut("2026-12-07");
        tournee.setDateFin("2026-12-09");
        Affectation confirmed = new Affectation("AF1", "2026-12-07", "2026-12-09",
                Affectation.MODIFICATION_PROPOSEE, new Tracteur("RES1", "Tracteur", "En attente"));
        Affectation other = new Affectation("AF2", "2026-12-07", "2026-12-09",
                Affectation.VALIDEE, new Benne("RES2", "Benne", "En mission", 1000));
        Ressource proposedResource = new Ouvrier("RES3", "Worker", "En attente");
        other.setRessourceProposeeRef(proposedResource);
        other.setStatut(Affectation.MODIFICATION_PROPOSEE);
        Affectation rejected = new Affectation("AF3", "2026-12-07", "2026-12-09",
                Affectation.REFUSEE, new Ouvrier("RES4", "Rejected", "Disponible"));
        tournee.getAffectations().addAll(java.util.List.of(confirmed, other, rejected));
        Utilisateur requester = new Utilisateur("U1", "Sami", "Kammoun", "sami@example.test",
                "password", "RESPONSABLE_COLLECTE");

        java.util.List<Affectation> toRevalidate = tournee.updatePeriodAfterConfirmedProposal(
                "2026-12-07", "2026-12-12", confirmed, requester);

        assertEquals("2026-12-12", tournee.getDateFin());
        assertEquals("2026-12-12", other.getDateFin());
        assertEquals(Affectation.EN_ATTENTE_VALIDATION, other.getStatut());
        assertSame(requester, other.getDemandeurRef());
        assertNull(other.getRessourceProposeeRef());
        assertEquals("2026-12-09", rejected.getDateFin());
        assertEquals(Affectation.REFUSEE, rejected.getStatut());
        assertEquals(java.util.List.of(other), toRevalidate);
    }

    @Test
    void derivesStatusFromProgressIncludingBoundaries() {
        assertEquals("Planifiée", Tournee.statutPourAvancement(0));
        assertEquals("En cours", Tournee.statutPourAvancement(0.1));
        assertEquals("En cours", Tournee.statutPourAvancement(99.9));
        assertEquals("Terminée", Tournee.statutPourAvancement(100));
    }

    @Test
    void updatesAssignedHarvestStatusesAutomaticallyFromProgress() {
        Tournee tournee = new Tournee();
        Recolte planned = new Recolte("R1", "2026-12-07", "planifiée", 100, 0, "Planifiée", null);
        Recolte underway = new Recolte("R2", "2026-12-07", "urgente", 100, 10, "En cours", null);
        Recolte completed = new Recolte("R3", "2026-12-07", "planifiée", 100, 100, "Récoltée", null);
        Recolte refused = new Recolte("R4", "2026-12-07", "planifiée", 100, 0, "Refusée", null);
        tournee.getRecoltes().addAll(java.util.List.of(planned, underway, completed, refused));

        tournee.updateProgress(12.5);
        assertEquals("En cours", tournee.getStatut());
        assertEquals("En cours", planned.getStatut());
        assertEquals("En cours", underway.getStatut());

        tournee.updateProgress(0);
        assertEquals("Planifiée", planned.getStatut());
        assertEquals("Planifiée", underway.getStatut());

        tournee.updateProgress(100);
        assertEquals("Terminée", tournee.getStatut());
        assertEquals("Récoltée", planned.getStatut());
        assertEquals("Récoltée", underway.getStatut());
        assertEquals("Récoltée", completed.getStatut());
        assertEquals("Refusée", refused.getStatut());
    }

    @Test
    void rejectsProgressOutsideTheAllowedRange() {
        assertThrows(IllegalArgumentException.class, () -> Tournee.statutPourAvancement(-0.1));
        assertThrows(IllegalArgumentException.class, () -> Tournee.statutPourAvancement(100.1));
    }

    @Test
    void detectsWhetherAResourceIsAlreadyAssignedToTheTour() {
        Tournee tournee = new Tournee();
        Ressource worker = new Ouvrier("RES1", "Worker", "En mission");
        tournee.getAffectations().add(
                new Affectation("AF1", "2026-12-06", "2026-12-07", "Enregistrée", worker));

        assertTrue(tournee.hasRessource("RES1"));
        assertFalse(tournee.hasRessource("RES2"));
        assertFalse(tournee.hasRessource(null));
    }

    @Test
    void onlyActiveTourneesKeepAResourceMobilized() {
        OliveConnectData data = new OliveConnectData();
        Tournee tournee = new Tournee();
        tournee.setStatut("Planifiée");
        tournee.getAffectations().add(new Affectation("AF1", "2026-12-06", "2026-12-07",
                "Enregistrée", new Ouvrier("RES1", "Worker", "En mission")));
        data.getTournees().add(tournee);

        assertTrue(data.hasRessourceInActiveTournee("RES1"));
        tournee.setStatut("Terminée");
        assertFalse(data.hasRessourceInActiveTournee("RES1"));
        assertFalse(data.hasRessourceInActiveTournee(null));
    }
}
