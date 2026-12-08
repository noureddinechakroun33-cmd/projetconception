package tn.isims.oliveconnect.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AffectationTest {

    @Test
    void requestedReplacementReservesBothResourcesUntilLogisticsApproves() {
        Ressource current = new Ouvrier("O1", "Équipe actuelle", "En mission");
        Ressource replacement = new Ouvrier("O2", "Équipe proposée", Affectation.EN_ATTENTE_VALIDATION);
        Affectation affectation = new Affectation("AF1", "2026-12-08", "2026-12-09",
                Affectation.MODIFICATION_DEMANDEE, current);
        affectation.setRessourceProposeeRef(replacement);

        assertTrue(affectation.isAwaitingLogisticsDecision());
        assertTrue(affectation.reservesResource(current.getIdRessource()));
        assertTrue(affectation.reservesResource(replacement.getIdRessource()));

        affectation.setRessourceRef(replacement);
        affectation.setStatut(Affectation.VALIDEE);
        affectation.clearProposedChanges();

        assertTrue(affectation.reservesResource(replacement.getIdRessource()));
        assertFalse(affectation.reservesResource(current.getIdRessource()));
    }

    @Test
    void removalRequestKeepsResourceReservedUntilLogisticsApproves() {
        Ressource resource = new Ouvrier("O1", "Équipe actuelle", "En mission");
        Affectation affectation = new Affectation("AF1", "2026-12-08", "2026-12-09",
                Affectation.SUPPRESSION_DEMANDEE, resource);

        assertTrue(affectation.isAwaitingLogisticsDecision());
        assertTrue(affectation.isReservationActive());
        assertTrue(affectation.reservesResource(resource.getIdRessource()));

        affectation.setStatut("Annulée");

        assertFalse(affectation.isReservationActive());
        assertFalse(affectation.reservesResource(resource.getIdRessource()));
    }
}
