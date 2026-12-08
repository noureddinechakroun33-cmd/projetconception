package tn.isims.oliveconnect.xml;

import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.model.*;

import static org.junit.jupiter.api.Assertions.*;

class XmlAndJaxbTest {

    @Test
    void seedXmlShouldValidateAndRoundTripWithJaxb() {
        String seedXml = XmlService.readResourceAsString("/samples/seed-oliveconnect.xml");
        XmlService.ValidationResult initial = XmlService.validate(seedXml, "/xsd/oliveconnect.xsd");
        assertTrue(initial.isValid(), "Seed XML must be valid: " + initial.getErrors());

        OliveConnectData data = XmlService.unmarshal(seedXml, OliveConnectData.class);
        assertEquals(7, data.getUtilisateurs().size());
        assertEquals(4, data.getVergers().size());
        assertEquals(3, data.getRecoltes().size());
        assertEquals(5, data.getRessources().size());
        assertEquals(1, data.getTournees().size());
        assertEquals(2, data.getTournees().get(0).getAffectations().size());

        // Verify @XmlIDREF resolution
        assertNotNull(data.getRecoltes().get(0).getVergerRef());
        assertEquals("V1", data.getRecoltes().get(0).getVergerRef().getIdVerger());
        // Verify inheritance
        assertTrue(data.getUtilisateurs().get(0) instanceof Agriculteur);
        assertTrue(data.getRessources().stream().anyMatch(r -> r instanceof Benne));

        String reMarshalled = XmlService.marshal(data);
        XmlService.ValidationResult roundTrip = XmlService.validate(reMarshalled, "/xsd/oliveconnect.xsd");
        assertTrue(roundTrip.isValid(), "Re-marshalled XML must remain XSD valid: " + roundTrip.getErrors());
        OliveConnectData roundTrippedData = XmlService.unmarshal(reMarshalled, OliveConnectData.class);
    }

    @Test
    void maturityAlertTourCanBeStoredWithoutCreatingAHarvest() {
        OliveConnectData data = XmlService.unmarshal(
                XmlService.readResourceAsString("/samples/seed-oliveconnect.xml"),
                OliveConnectData.class);
        Tournee tournee = new Tournee();
        tournee.setIdTournee("T_ALERT");
        tournee.setDateDebut("2026-12-07");
        tournee.setDateFin("2026-12-08");
        tournee.setAvancement(0);
        tournee.setStatut("Planifiée");
        tournee.setSuperviseurRef(data.findTournee("T1").getSuperviseurRef());
        tournee.setAlerteRef(data.findAlerte("A1"));
        tournee.getAffectations().add(new Affectation(
                "AF_ALERT", tournee.getDateDebut(), tournee.getDateFin(), "Enregistrée",
                data.findRessource("RES4")));
        data.getTournees().add(tournee);

        assertTrue(tournee.getRecoltes().isEmpty());
        String xml = XmlService.marshal(data);
        XmlService.ValidationResult validation = XmlService.validate(xml, "/xsd/oliveconnect.xsd");
        assertTrue(validation.isValid(), "Alert-based tour XML must validate: " + validation.getErrors());

        OliveConnectData roundTripped = XmlService.unmarshal(xml, OliveConnectData.class);
        Tournee restored = roundTripped.findTournee("T_ALERT");
        assertTrue(restored.getRecoltes().isEmpty());
        assertEquals("A1", restored.getAlerteRef().getIdAlerte());
        assertEquals("V2", restored.getAlerteRef().getVergerRef().getIdVerger());
    }

    @Test
    void resourceRequestChangesAndConversationSurviveXmlRoundTrip() {
        OliveConnectData data = XmlService.unmarshal(
                XmlService.readResourceAsString("/samples/seed-oliveconnect.xml"),
                OliveConnectData.class);
        Tournee tournee = data.findTournee("T1");
        Affectation affectation = tournee.getAffectations().get(0);
        affectation.setStatut(Affectation.MODIFICATION_PROPOSEE);
        affectation.setDemandeurRef(data.findUtilisateur("U3"));
        affectation.setDateDebutProposee("2026-12-08");
        affectation.setDateFinProposee("2026-12-09");
        affectation.setRessourceProposeeRef(data.findRessource("RES5"));
        affectation.getMessages().add(new MessageAffectation(
                "MSGTEST", "2026-12-07T10:00:00", "Merci de confirmer les nouvelles dates.",
                "Sami Kammoun", "RESPONSABLE_COLLECTE"));

        String xml = XmlService.marshal(data);
        XmlService.ValidationResult validation = XmlService.validate(xml, "/xsd/oliveconnect.xsd");
        assertTrue(validation.isValid(), "Resource request XML failed: " + validation.getErrors());

        Affectation restored = XmlService.unmarshal(xml, OliveConnectData.class)
                .findTournee("T1").getAffectations().get(0);
        assertEquals(Affectation.MODIFICATION_PROPOSEE, restored.getStatut());
        assertEquals("U3", restored.getDemandeurRef().getId());
        assertEquals("2026-12-08", restored.getDateDebutProposee());
        assertEquals("RES5", restored.getRessourceProposeeRef().getIdRessource());
        assertEquals("Sami Kammoun", restored.getMessages().get(0).getAuteurNom());
    }

    @Test
    void meteoValidAndInvalidXmlShouldBeDetectedByXsd() {
        String validXml = XmlService.readResourceAsString("/samples/meteo-maturite-valid.xml");
        XmlService.ValidationResult vrOk = XmlService.validate(validXml, "/xsd/meteo-maturite.xsd");
        assertTrue(vrOk.isValid(), "Valid meteo XML failed: " + vrOk.getErrors());

        MeteoMaturiteSync sync = XmlService.unmarshal(validXml, MeteoMaturiteSync.class);
        assertEquals(2, sync.getMesures().size());

        String invalidXml = XmlService.readResourceAsString("/samples/meteo-maturite-invalid.xml");
        XmlService.ValidationResult vrFail = XmlService.validate(invalidXml, "/xsd/meteo-maturite.xsd");
        assertFalse(vrFail.isValid(), "Invalid meteo XML should fail XSD validation");
        assertFalse(vrFail.getErrors().isEmpty());
    }

    @Test
    void pressoirSyncXmlShouldValidateAndUnmarshal() {
        String validXml = XmlService.readResourceAsString("/samples/pressoir-sync-valid.xml");
        XmlService.ValidationResult vrOk = XmlService.validate(validXml, "/xsd/pressoir-reception.xsd");
        assertTrue(vrOk.isValid(), "Valid pressoir XML failed: " + vrOk.getErrors());

        PressoirSync sync = XmlService.unmarshal(validXml, PressoirSync.class);
        assertEquals(1, sync.getPressoirUpdates().size());
        assertEquals(1, sync.getReceptionLots().size());
    }

    @Test
    void actorSchemasShouldBeSelfContainedAndValidateTheirDocumentRoots() {
        String[][] cases = {
                {"/xsd/admin.xsd", "adminDocument", "ADMIN"},
                {"/xsd/agriculteur.xsd", "agriculteurDocument", "AGRICULTEUR"},
                {"/xsd/responsable-collecte.xsd", "responsableCollecteDocument", "RESPONSABLE_COLLECTE"},
                {"/xsd/chef-equipe.xsd", "chefEquipeDocument", "CHEF_EQUIPE"},
                {"/xsd/responsable-logistique.xsd", "responsableLogistiqueDocument", "RESPONSABLE_LOGISTIQUE"},
                {"/xsd/responsable-pressoir.xsd", "responsablePressoirDocument", "RESPONSABLE_PRESSOIR"}
        };

        for (String[] schemaCase : cases) {
            String xml = "<" + schemaCase[1] + "><acteur id=\"U1\">"
                    + "<nom>Test</nom><prenom>User</prenom><email>test@example.test</email>"
                    + "<motDePasseHash>hash</motDePasseHash><role>" + schemaCase[2] + "</role>"
                    + "</acteur></" + schemaCase[1] + ">";
            XmlService.ValidationResult result = XmlService.validate(xml, schemaCase[0]);
            assertTrue(result.isValid(), schemaCase[0] + " failed: " + result.getErrors());
        }

        String farmerXml = "<agriculteurDocument><acteur id=\"U1\">"
                + "<nom>Test</nom><prenom>Farmer</prenom><email>farmer@example.test</email>"
                + "<motDePasseHash>hash</motDePasseHash><role>AGRICULTEUR</role>"
                + "</acteur><vergers><verger idVerger=\"V1\"><nom>Orchard</nom><superficie>1</superficie>"
                + "<localisation>Sfax</localisation><variete>Chemlali</variete><maturite>75</maturite>"
                + "<proprietaireRef>U1</proprietaireRef></verger></vergers>"
                + "<alertes><alerte idAlerte=\"A1\"><type>pluie</type><description>Rain</description>"
                + "<dateSignalement>2026-12-07T10:00:00</dateSignalement><statut>Nouvelle</statut>"
                + "<vergerRef>V1</vergerRef></alerte></alertes>"
                + "<recoltes><recolte idRecolte=\"R1\"><dateDeclaration>2026-12-07</dateDeclaration>"
                + "<type>planifiée</type><quantiteEstimee>500</quantiteEstimee><quantiteRecoltee>0</quantiteRecoltee>"
                + "<statut>En attente</statut><vergerRef>V1</vergerRef></recolte></recoltes></agriculteurDocument>";
        XmlService.ValidationResult farmerResult = XmlService.validate(farmerXml, "/xsd/agriculteur.xsd");
        assertTrue(farmerResult.isValid(), "Farmer orchard/alert/harvest schema failed: " + farmerResult.getErrors());
    }

    @Test
    void mainSchemaRejectsPrivateCollectionDataOutsideTheProjectScope() {
        String xml = "<oliveConnect><collectesPrivees><collectePrivee idCollectePrivee=\"CP1\"/>"
                + "</collectesPrivees></oliveConnect>";

        XmlService.ValidationResult result = XmlService.validate(xml, "/xsd/oliveconnect.xsd");

        assertFalse(result.isValid(), "The schema must reject the removed private-collection model");
    }
}
