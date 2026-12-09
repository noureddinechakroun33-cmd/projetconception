package tn.isims.oliveconnect.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OliveConnectDataTest {

    @Test
    void allowsSeveralHarvestDeclarationsForTheSameOrchard() {
        OliveConnectData data = new OliveConnectData();
        Agriculteur farmer = new Agriculteur("U1", "Test", "Farmer", "farmer@example.test", "hash", "555", "Sfax");
        Verger harvestedVerger = new Verger("V1", "Harvested", 1, "Sfax", null, null, "Chemlali", 75, farmer);
        data.getRecoltes().add(new Recolte("R1", "2026-12-06", "planifiée", 100, 0, "En attente", harvestedVerger));

        assertTrue(data.hasRecolteForVerger("V1"));
        assertTrue(data.canDeclareRecolteForVerger("V1"));
        data.getRecoltes().add(new Recolte("R2", "2026-12-07", "urgente", 50, 0, "En attente", harvestedVerger));
        assertEquals(2, data.getRecoltes().stream()
                .filter(recolte -> "V1".equals(recolte.getVergerRef().getIdVerger()))
                .count());
        assertTrue(data.canDeclareRecolteForVerger("V1"));
        assertFalse(data.hasRecolteForVerger("V2"));
        assertFalse(data.hasRecolteForVerger(null));
    }

    @Test
    void cancelledHarvestFreesItsOrchardForAReplacementDeclaration() {
        OliveConnectData data = new OliveConnectData();
        Agriculteur farmer = new Agriculteur("U1", "Test", "Farmer", "farmer@example.test", "hash", "555", "Sfax");
        Verger verger = new Verger("V1", "Harvested", 1, "Sfax", null, null, "Chemlali", 75, farmer);
        data.getRecoltes().add(new Recolte("R1", "2026-12-06", "planifiée", 100, 0, "Annulée", verger));

        assertFalse(data.hasRecolteForVerger("V1"));
        assertTrue(data.canDeclareRecolteForVerger("V1"));
    }

    @Test
    void farmerCanManageAValidatedHarvestUntilItsTourStarts() {
        OliveConnectData data = new OliveConnectData();
        Agriculteur farmer = new Agriculteur("U1", "Test", "Farmer", "farmer@example.test", "hash", "555", "Sfax");
        Verger verger = new Verger("V1", "Harvested", 1, "Sfax", null, null, "Chemlali", 75, farmer);
        Recolte recolte = new Recolte("R1", "2026-12-06", "planifiée", 100, 0, "Validée", verger);
        data.getRecoltes().add(recolte);

        assertTrue(data.canManageRecolteBeforeTourStart("R1"));
        Tournee tournee = new Tournee();
        tournee.setStatut("Planifiée");
        tournee.getRecoltes().add(recolte);
        data.getTournees().add(tournee);
        assertTrue(data.canManageRecolteBeforeTourStart("R1"));

        tournee.setStatut("En cours");
        assertFalse(data.canManageRecolteBeforeTourStart("R1"));
    }

    @Test
    void maturityAlertCanScheduleAnOrchardWithoutAHarvestDeclaration() {
        OliveConnectData data = new OliveConnectData();
        Agriculteur farmer = new Agriculteur("U1", "Test", "Farmer", "farmer@example.test", "hash", "555", "Sfax");
        Verger verger = new Verger("V1", "Harvested", 1, "Sfax", null, null, "Chemlali", 95, farmer);
        Alerte alerte = new Alerte("A1", "maturité optimale", "Ready", "2026-12-07T10:00:00",
                "En cours de traitement", verger);
        Tournee tournee = new Tournee();
        tournee.setAlerteRef(alerte);
        tournee.setStatut("Planifiée");
        data.getTournees().add(tournee);

        assertTrue(tournee.getRecoltes().isEmpty());
        assertTrue(data.hasAlerteInTournee("A1"));
        assertTrue(data.hasVergerInActiveTournee("V1"));
        assertFalse(data.canDeclareRecolteForVerger("V1"));

        tournee.setStatut("Terminée");
        assertFalse(data.hasVergerInActiveTournee("V1"));
        assertTrue(data.hasAlerteInTournee("A1"));
    }

    @Test
    void orchardHarvestStatusFollowsItsTourProgressAutomatically() {
        OliveConnectData data = new OliveConnectData();
        Agriculteur farmer = new Agriculteur("U1", "Test", "Farmer", "farmer@example.test", "hash", "555", "Sfax");
        Verger verger = new Verger("V1", "Harvested", 1, "Sfax", null, null, "Chemlali", 95, farmer);
        Alerte alerte = new Alerte("A1", "maturité optimale", "Ready", "2026-12-07T10:00:00",
                "En cours de traitement", verger);

        assertEquals("Non récolté", data.statutRecoltePourVerger("V1"));
        assertTrue(data.canDeclareRecolteForVerger("V1"));

        Tournee tournee = new Tournee();
        tournee.setAlerteRef(alerte);
        tournee.setStatut("Planifiée");
        data.getTournees().add(tournee);
        assertEquals("Collecte planifiée", data.statutRecoltePourVerger("V1"));
        assertFalse(data.canDeclareRecolteForVerger("V1"));

        tournee.setAvancement(40);
        tournee.setStatut("En cours");
        assertEquals("En cours de récolte (en tournée)", data.statutRecoltePourVerger("V1"));
        assertFalse(data.canDeclareRecolteForVerger("V1"));

        tournee.setAvancement(100);
        tournee.setStatut("Terminée");
        assertEquals("Déjà récolté", data.statutRecoltePourVerger("V1"));
        assertFalse(data.canDeclareRecolteForVerger("V1"));
    }

    @Test
    void completedTourReceptionIsMatchedToAssignedBenne() {
        OliveConnectData data = new OliveConnectData();
        Benne benne = new Benne("RES1", "Benne 1", "Disponible", 5000);
        Tournee tournee = new Tournee();
        tournee.setIdTournee("T1");
        tournee.setStatut("Terminée");
        tournee.getAffectations().add(new Affectation("A1", "2026-12-01", "2026-12-02",
                "Terminée", benne));
        data.getRessources().add(benne);
        data.getTournees().add(tournee);

        assertTrue(data.isBenneAssignedToTournee("T1", "RES1"));
        assertFalse(data.hasReceptionForTourneeAndBenne("T1", "RES1"));
        assertFalse(data.hasReceptionForTournee("T1"));

        Reception reception = new Reception();
        reception.setIdReception("REC1");
        reception.setTourneeRef(tournee);
        reception.setBenneRef(benne);
        data.getReceptions().add(reception);

        assertTrue(data.hasReceptionForTourneeAndBenne("T1", "RES1"));
        assertTrue(data.hasReceptionForTournee("T1"));
    }

    @Test
    void receptionWeightMustMatchTheHarvestDeclaredForItsTour() {
        OliveConnectData data = new OliveConnectData();
        Tournee tournee = new Tournee();
        tournee.setIdTournee("T1");
        tournee.getRecoltes().add(new Recolte("R1", "2026-12-06", "planifiée", 2400, 2400, "Récoltée", null));
        tournee.getRecoltes().add(new Recolte("R2", "2026-12-06", "urgente", 2100, 2100, "Récoltée", null));
        data.getTournees().add(tournee);

        assertEquals(4500, tournee.getQuantiteRecolteeTotale());
        assertTrue(data.canConfirmReception(tournee, 4500));
        assertFalse(data.canConfirmReception(tournee, 4499.9));
        assertFalse(data.canConfirmReception(tournee, 4500.1));

        Reception reception = new Reception();
        reception.setTourneeRef(tournee);
        reception.setPoids(500);
        data.getReceptions().add(reception);

        assertFalse(data.canConfirmReception(tournee, 4500));
    }

    @Test
    void deallocatingAPlannedAssignmentMakesItsResourceAvailable() {
        OliveConnectData data = new OliveConnectData();
        Benne benne = new Benne("RES1", "Benne 1", "En mission", 5000);
        Tournee tournee = new Tournee();
        tournee.setIdTournee("T1");
        tournee.setStatut("Planifiée");
        Affectation affectation = new Affectation("AF1", "2026-12-09", "2026-12-10",
                Affectation.VALIDEE, benne);
        tournee.getAffectations().add(affectation);
        data.getTournees().add(tournee);

        assertTrue(data.hasRessourceInActiveTournee("RES1"));

        data.cancelAffectation(tournee, affectation);

        assertEquals("Annulée", affectation.getStatut());
        assertEquals("Disponible", benne.getEtat());
        assertFalse(data.hasRessourceInActiveTournee("RES1"));
    }
}
