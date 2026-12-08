package tn.isims.oliveconnect.service;

import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.model.Affectation;
import tn.isims.oliveconnect.model.Notification;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Tournee;
import tn.isims.oliveconnect.model.Verger;
import tn.isims.oliveconnect.xml.XmlService;

import static org.junit.jupiter.api.Assertions.*;

class VergerDeletionServiceTest {

    @Test
    void deletingOrchardRemovesRelatedDataAndKeepsXmlValid() {
        OliveConnectData data = loadSeed();
        var resource = data.findTournee("T1").getAffectations().get(0).getRessourceRef();

        VergerDeletionService.DeletionSummary result =
                VergerDeletionService.deleteVergerAndRelatedData(data, "V1");

        assertNull(data.findVerger("V1"));
        assertEquals(1, result.vergersDeleted());
        assertEquals(1, result.alertesDeleted());
        assertEquals(1, result.recoltesDeleted());
        assertEquals(1, result.tourneesDeleted());
        assertEquals(1, result.receptionsDeleted());
        assertTrue(resource.verifierDisponibilite());
        assertValidXml(data);
    }

    @Test
    void deletingOneOrchardKeepsTourAndReceptionWhenOtherHarvestsRemain() {
        OliveConnectData data = loadSeed();
        data.findTournee("T1").getRecoltes().add(data.findRecolte("R3"));
        Verger verger = data.findVerger("V1");
        data.getNotifications().add(new Notification(
                "NTEST1", "Avancement de la collecte sur votre verger", "2026-12-06T12:00:00", false,
                verger.getProprietaireRef(), verger));

        VergerDeletionService.DeletionSummary result =
                VergerDeletionService.deleteVergerAndRelatedData(data, "V1");

        assertEquals(0, result.tourneesDeleted());
        assertEquals(0, result.receptionsDeleted());
        assertEquals(1, data.getTournees().size());
        assertEquals("R3", data.getTournees().get(0).getRecoltes().get(0).getIdRecolte());
        assertEquals(1, data.getReceptions().size());
        assertFalse(data.getNotifications().stream().anyMatch(notification ->
                "NTEST1".equals(notification.getIdNotification())));
        assertValidXml(data);
    }

    @Test
    void deletingOrchardRemovesTourScheduledFromItsMaturityAlert() {
        OliveConnectData data = loadSeed();
        Tournee alertTour = new Tournee();
        alertTour.setIdTournee("T_ALERT");
        alertTour.setDateDebut("2026-12-07");
        alertTour.setDateFin("2026-12-08");
        alertTour.setAvancement(0);
        alertTour.setStatut("Planifiée");
        alertTour.setSuperviseurRef(data.findTournee("T1").getSuperviseurRef());
        alertTour.setAlerteRef(data.findAlerte("A1"));
        alertTour.getAffectations().add(new Affectation(
                "AF_ALERT", alertTour.getDateDebut(), alertTour.getDateFin(), "Enregistrée",
                data.findRessource("RES4")));
        data.getTournees().add(alertTour);
        assertValidXml(data);

        VergerDeletionService.DeletionSummary result =
                VergerDeletionService.deleteVergerAndRelatedData(data, "V2");

        assertEquals(1, result.tourneesDeleted());
        assertEquals(1, data.getTournees().size());
        assertNull(data.findVerger("V2"));
        assertTrue(data.findRessource("RES4").verifierDisponibilite());
        assertValidXml(data);
    }

    @Test
    void deletingOrchardRemovesRelatedNotificationsButKeepsUnrelatedNotifications() {
        OliveConnectData data = loadSeed();
        Verger verger = data.findVerger("V1");
        data.getNotifications().add(new Notification(
                "NTEST1", "Récolte R1 mise à jour", "2026-12-06T12:00:00", false,
                verger.getProprietaireRef(), verger));
        data.getNotifications().add(new Notification(
                "NTEST2", "Votre alerte A2 est maintenant traitée", "2026-12-06T12:01:00", false,
                verger.getProprietaireRef()));
        data.getNotifications().add(new Notification(
                "NTEST3", "Récolte R10 mise à jour", "2026-12-06T12:02:00", false,
                verger.getProprietaireRef()));
        assertValidXml(data);

        VergerDeletionService.deleteVergerAndRelatedData(data, "V1");

        assertFalse(data.getNotifications().stream().anyMatch(notification ->
                "NTEST1".equals(notification.getIdNotification())), "Orchard-linked notification remained");
        assertFalse(data.getNotifications().stream().anyMatch(notification ->
                "NTEST2".equals(notification.getIdNotification())), "Legacy alert notification remained");
        assertTrue(data.getNotifications().stream().anyMatch(notification ->
                "NTEST3".equals(notification.getIdNotification())));
        assertValidXml(data);
    }

    private static OliveConnectData loadSeed() {
        return XmlService.unmarshal(
                XmlService.readResourceAsString("/samples/seed-oliveconnect.xml"),
                OliveConnectData.class);
    }

    private static void assertValidXml(OliveConnectData data) {
        XmlService.ValidationResult validation = XmlService.validate(
                XmlService.marshal(data), "/xsd/oliveconnect.xsd");
        assertTrue(validation.isValid(), "Cascade deletion left invalid XML: " + validation.getErrors());
    }
}
