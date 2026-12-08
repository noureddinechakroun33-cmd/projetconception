package tn.isims.oliveconnect.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OliveConnectDataTest {

    @Test
    void detectsWhetherAVergerAlreadyHasARecolte() {
        OliveConnectData data = new OliveConnectData();
        Agriculteur farmer = new Agriculteur("U1", "Test", "Farmer", "farmer@example.test", "hash", "555", "Sfax");
        Verger harvestedVerger = new Verger("V1", "Harvested", 1, "Sfax", null, null, "Chemlali", 75, farmer);
        data.getRecoltes().add(new Recolte("R1", "2026-12-06", "planifiée", 100, 0, "En attente", harvestedVerger));

        assertTrue(data.hasRecolteForVerger("V1"));
        assertFalse(data.canDeclareRecolteForVerger("V1"));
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
}
