package tn.isims.oliveconnect.xml;

import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.dao.OliveConnectDao;
import tn.isims.oliveconnect.model.Agriculteur;
import tn.isims.oliveconnect.model.Benne;
import tn.isims.oliveconnect.model.EchangeXML;
import tn.isims.oliveconnect.model.OliveConnectData;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SyncServiceTest {

    @Test
    void referentialsAndMeteoImportsApplyToTheSameUnharvestedOrchard() {
        OliveConnectData data = new OliveConnectData();
        Agriculteur owner = new Agriculteur("U8", "Test", "Test", "test@example.test", "hash", null, null);
        data.getUtilisateurs().add(owner);
        InMemoryOliveConnectDao dao = new InMemoryOliveConnectDao(data);
        String referentialsXml = """
                <oliveConnect>
                    <utilisateurs>
                        <agriculteur id="U8">
                            <nom>Test</nom><prenom>Test</prenom><email>test@example.test</email>
                            <motDePasseHash>not-used-by-import</motDePasseHash><role>AGRICULTEUR</role>
                        </agriculteur>
                    </utilisateurs>
                    <vergers>
                        <verger idVerger="V3">
                            <nom>Demo orchard</nom><superficie>5.0</superficie><localisation>Sfax</localisation>
                            <latitude>34.8</latitude><longitude>10.7</longitude><variete>Chemlali</variete>
                            <maturite>40.0</maturite><proprietaireRef>U8</proprietaireRef>
                        </verger>
                    </vergers>
                </oliveConnect>
                """;

        SyncService.SyncOutcome referentialsOutcome =
                SyncService.applyReferentielsImport(dao, referentialsXml, owner);

        assertTrue(referentialsOutcome.success);
        assertEquals(1, data.getVergers().size());
        assertSame(owner, data.findVerger("V3").getProprietaireRef());

        String meteoXml = """
                <meteoMaturiteSync>
                    <sourceSysteme>Demo</sourceSysteme>
                    <dateGeneration>2026-12-08T11:00:00</dateGeneration>
                    <mesure>
                        <vergerId>V3</vergerId><maturitePourcent>95.0</maturitePourcent>
                        <pluieMm>2.0</pluieMm><risqueRavageur>false</risqueRavageur>
                        <commentaire>Demo</commentaire>
                    </mesure>
                </meteoMaturiteSync>
                """;

        SyncService.SyncOutcome meteoOutcome = SyncService.applyMeteoSync(dao, meteoXml, owner);

        assertTrue(meteoOutcome.success);
        assertEquals(95.0, data.findVerger("V3").getMaturite());
        assertEquals("Non récolté", data.statutRecoltePourVerger("V3"));
        assertEquals(1, data.getAlertes().size());
        assertTrue(meteoOutcome.messages.get(0).contains("Vergers mis à jour=1"));
    }

    @Test
    void referentialsImportReportsUnknownOrchardOwnerWithoutAddingTheOrchard() {
        OliveConnectData data = new OliveConnectData();
        InMemoryOliveConnectDao dao = new InMemoryOliveConnectDao(data);
        String xml = """
                <oliveConnect>
                    <utilisateurs>
                        <agriculteur id="U9">
                            <nom>Unknown</nom><prenom>Owner</prenom><email>owner@example.test</email>
                            <motDePasseHash>hash</motDePasseHash><role>AGRICULTEUR</role>
                        </agriculteur>
                    </utilisateurs>
                    <vergers>
                        <verger idVerger="V9">
                            <nom>Demo orchard</nom><superficie>1.0</superficie><localisation>Sfax</localisation>
                            <variete>Chemlali</variete><maturite>40.0</maturite><proprietaireRef>U9</proprietaireRef>
                        </verger>
                    </vergers>
                </oliveConnect>
                """;

        SyncService.SyncOutcome outcome = SyncService.applyReferentielsImport(dao, xml, null);

        assertFalse(outcome.success);
        assertTrue(outcome.messages.get(0).contains("ID=U9"));
        assertNull(data.findVerger("V9"));
    }

    @Test
    void logisticsResourceImportAddsOnlyNewResources() {
        OliveConnectData data = new OliveConnectData();
        data.getRessources().add(new Benne("RES1", "Existing", "Disponible", 1000));
        InMemoryOliveConnectDao dao = new InMemoryOliveConnectDao(data);
        String xml = """
                <oliveConnect>
                    <ressources>
                        <benne idRessource="RES1">
                            <nom>Existing</nom><etat>Disponible</etat><capacite>1000</capacite>
                        </benne>
                        <benne idRessource="RES2">
                            <nom>New demo bin</nom><etat>Disponible</etat><capacite>4500</capacite>
                        </benne>
                    </ressources>
                </oliveConnect>
                """;

        SyncService.SyncOutcome outcome = SyncService.applyRessourcesImport(dao, xml, null);

        assertTrue(outcome.success);
        assertEquals(2, data.getRessources().size());
        assertEquals("New demo bin", data.findRessource("RES2").getNom());
        assertEquals("Import ressources : ajoutées=1, déjà présentes=1", outcome.messages.get(0));
    }

    @Test
    void validationOnlyLogsValidAndInvalidDocuments() {
        OliveConnectData data = new OliveConnectData();
        InMemoryOliveConnectDao dao = new InMemoryOliveConnectDao(data);
        String validXml = XmlService.readResourceAsString("/samples/meteo-maturite-valid.xml");
        String invalidXml = XmlService.readResourceAsString("/samples/meteo-maturite-invalid.xml");

        XmlService.ValidationResult valid = SyncService.validateDocument(
                dao, validXml, "/xsd/meteo-maturite.xsd", "METEO", null);
        XmlService.ValidationResult invalid = SyncService.validateDocument(
                dao, invalidXml, "/xsd/meteo-maturite.xsd", "METEO", null);

        assertTrue(valid.isValid());
        assertFalse(invalid.isValid());
        assertEquals(2, data.getEchangesXML().size());

        EchangeXML validExchange = data.getEchangesXML().get(0);
        assertEquals("VALIDATION_METEO", validExchange.getTypeFlux());
        assertEquals("VALIDE_XSD", validExchange.getStatut());

        EchangeXML invalidExchange = data.getEchangesXML().get(1);
        assertEquals("VALIDATION_METEO", invalidExchange.getTypeFlux());
        assertEquals("ECHEC_XSD", invalidExchange.getStatut());
        assertFalse(invalidExchange.getDetails().isBlank());
    }

    private static final class InMemoryOliveConnectDao extends OliveConnectDao {
        private final OliveConnectData data;

        private InMemoryOliveConnectDao(OliveConnectData data) {
            this.data = data;
        }

        @Override
        public synchronized OliveConnectData loadData() {
            return data;
        }

        @Override
        public synchronized XmlService.ValidationResult saveData(OliveConnectData updated) {
            assertSame(data, updated);
            return new XmlService.ValidationResult(true, List.of());
        }
    }
}
