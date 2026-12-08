package tn.isims.oliveconnect.service;

import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.xml.XmlService;

import static org.junit.jupiter.api.Assertions.*;

class UserDeletionServiceTest {

    @Test
    void deletingFarmerRemovesDependentDataAndLeavesValidXml() {
        OliveConnectData data = XmlService.unmarshal(
                XmlService.readResourceAsString("/samples/seed-oliveconnect.xml"),
                OliveConnectData.class);

        UserDeletionService.DeletionSummary result =
                UserDeletionService.deleteUserAndRelatedData(data, "U1");

        assertNull(data.findUtilisateur("U1"));
        assertEquals(2, result.vergersDeleted());
        assertEquals(2, result.alertesDeleted());
        assertEquals(2, result.recoltesDeleted());
        assertEquals(1, result.tourneesDeleted());
        assertEquals(1, result.receptionsDeleted());
        assertEquals(1, result.notificationsDeleted());

        XmlService.ValidationResult validation = XmlService.validate(
                XmlService.marshal(data), "/xsd/oliveconnect.xsd");
        assertTrue(validation.isValid(), "Cascade deletion left invalid XML: " + validation.getErrors());
    }

    @Test
    void deletingTourSupervisorRemovesTheirToursAndReceptionsButKeepsFarmerData() {
        OliveConnectData data = XmlService.unmarshal(
                XmlService.readResourceAsString("/samples/seed-oliveconnect.xml"),
                OliveConnectData.class);

        UserDeletionService.DeletionSummary result =
                UserDeletionService.deleteUserAndRelatedData(data, "U4");

        assertNull(data.findUtilisateur("U4"));
        assertEquals(0, result.vergersDeleted());
        assertEquals(0, result.recoltesDeleted());
        assertEquals(1, result.tourneesDeleted());
        assertEquals(1, result.receptionsDeleted());
        assertEquals(4, data.getVergers().size());
        assertEquals(3, data.getRecoltes().size());

        XmlService.ValidationResult validation = XmlService.validate(
                XmlService.marshal(data), "/xsd/oliveconnect.xsd");
        assertTrue(validation.isValid(), "Cascade deletion left invalid XML: " + validation.getErrors());
    }
}
