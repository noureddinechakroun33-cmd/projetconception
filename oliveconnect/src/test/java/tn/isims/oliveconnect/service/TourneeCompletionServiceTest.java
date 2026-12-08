package tn.isims.oliveconnect.service;

import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.model.Affectation;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Recolte;
import tn.isims.oliveconnect.model.Tournee;
import tn.isims.oliveconnect.xml.XmlService;

import static org.junit.jupiter.api.Assertions.*;

class TourneeCompletionServiceTest {

    @Test
    void completingTheLastHarvestReleasesTourResources() {
        OliveConnectData data = loadSeed();
        Recolte recolte = data.findRecolte("R1");
        Tournee tournee = data.findTournee("T1");
        recolte.setStatut("Récoltée");

        int completedTours = TourneeCompletionService.completeToursForHarvest(data, recolte.getIdRecolte());

        assertEquals(1, completedTours);
        assertEquals("Terminée", tournee.getStatut());
        assertEquals(100, tournee.getAvancement());
        assertFalse(tournee.getAffectations().isEmpty());
        tournee.getAffectations().forEach(affectation -> {
            assertEquals("Terminée", affectation.getStatut());
            assertTrue(affectation.getRessourceRef().verifierDisponibilite());
        });
        assertFalse(data.hasRessourceInActiveTournee(
                tournee.getAffectations().get(0).getRessourceRef().getIdRessource()));
    }

    @Test
    void keepsTourResourcesAssignedWhileAnotherHarvestIsNotComplete() {
        OliveConnectData data = loadSeed();
        Recolte completedHarvest = data.findRecolte("R1");
        Tournee tournee = data.findTournee("T1");
        String originalTourStatus = tournee.getStatut();
        tournee.getRecoltes().add(new Recolte(
                "RTEST", "2026-12-06", "planifiée", 100, 0, "Planifiée",
                completedHarvest.getVergerRef()));
        completedHarvest.setStatut("Récoltée");

        int completedTours = TourneeCompletionService.completeToursForHarvest(
                data, completedHarvest.getIdRecolte());

        assertEquals(0, completedTours);
        assertEquals(originalTourStatus, tournee.getStatut());
        assertTrue(tournee.getAffectations().stream()
                .allMatch(affectation -> "En mission".equals(affectation.getRessourceRef().getEtat())));
    }

    @Test
    void doesNotCompleteHarvestTourWhileResourceApprovalIsPending() {
        OliveConnectData data = loadSeed();
        Recolte recolte = data.findRecolte("R1");
        Tournee tournee = data.findTournee("T1");
        String originalTourStatus = tournee.getStatut();
        double originalAvancement = tournee.getAvancement();
        tournee.getAffectations().get(0).setStatut(Affectation.EN_ATTENTE_VALIDATION);
        recolte.setStatut("Récoltée");

        int completedTours = TourneeCompletionService.completeToursForHarvest(data, recolte.getIdRecolte());

        assertEquals(0, completedTours);
        assertEquals(originalTourStatus, tournee.getStatut());
        assertEquals(originalAvancement, tournee.getAvancement());
        assertEquals(Affectation.EN_ATTENTE_VALIDATION, tournee.getAffectations().get(0).getStatut());
    }

    private static OliveConnectData loadSeed() {
        return XmlService.unmarshal(
                XmlService.readResourceAsString("/samples/seed-oliveconnect.xml"),
                OliveConnectData.class);
    }
}
