package tn.isims.oliveconnect.dao;

import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.model.Agriculteur;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Utilisateur;
import tn.isims.oliveconnect.model.Verger;
import tn.isims.oliveconnect.xml.XmlService;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ModelDaoTest {

    @Test
    void modelDaosReadCreateUpdateAndDeleteWithinTheirModelCollections() {
        OliveConnectData data = new OliveConnectData();
        data.getUtilisateurs().add(new Utilisateur("U1", "One", "User", "one@example.test", "hash", "ADMIN"));
        data.getUtilisateurs().add(new Agriculteur("U2", "Two", "Farmer", "two@example.test", "hash", "555", "Sfax"));
        Agriculteur farmer = (Agriculteur) data.getUtilisateurs().get(1);
        Verger verger = new Verger("V1", "Test", 1, "Sfax", null, null, "Chemlali", 75, farmer);
        data.getVergers().add(verger);
        InMemoryOliveConnectDao store = new InMemoryOliveConnectDao(data);
        ModelDaos daos = store.models();

        assertEquals(2, daos.utilisateurs().findAll().size());
        assertEquals(1, daos.agriculteurs().findAll().size());
        assertTrue(daos.agriculteurs().findById("U1").isEmpty());
        XmlService.ValidationResult created = daos.utilisateurs().save(
                new Utilisateur("U3", "Three", "User", "three@example.test", "hash", "ADMIN"));
        assertTrue(created.isValid());
        assertEquals("Three", daos.utilisateurs().findById("U3").orElseThrow().getNom());

        XmlService.ValidationResult updated = daos.utilisateurs().save(
                new Utilisateur("U3", "Updated", "User", "three@example.test", "hash", "ADMIN"));
        assertTrue(updated.isValid());
        assertEquals("Updated", daos.utilisateurs().findById("U3").orElseThrow().getNom());

        XmlService.ValidationResult deleted = daos.utilisateurs().deleteById("U3");
        assertTrue(deleted.isValid());
        assertEquals(Optional.empty(), daos.utilisateurs().findById("U3"));
        assertEquals(List.of("U1", "U2"), daos.utilisateurs().findAll().stream().map(Utilisateur::getId).toList());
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
