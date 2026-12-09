package tn.isims.oliveconnect.dao;

import org.junit.jupiter.api.Test;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.xml.XmlService;

import java.io.IOException;
import java.net.ServerSocket;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OliveConnectDaoTest {

    @Test
    void loadingFailsWhenBaseXAndItsRestEndpointAreUnavailable() throws IOException {
        OliveConnectDao dao = daoWithUnavailableBaseX();

        IllegalStateException error = assertThrows(IllegalStateException.class, dao::loadRawXml);

        assertTrue(error.getMessage().contains("BaseX indisponible"));
        assertFalse(dao.isLastModeBaseX());
        assertTrue(dao.getLastStatusMessage().contains("BaseX indisponible"));
    }

    @Test
    void savingFailsWhenBaseXAndItsRestEndpointAreUnavailable() throws IOException {
        OliveConnectDao dao = daoWithUnavailableBaseX();
        OliveConnectData data = XmlService.unmarshal(
                XmlService.readResourceAsString("/samples/seed-oliveconnect.xml"), OliveConnectData.class);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> dao.saveData(data));

        assertTrue(error.getMessage().contains("BaseX indisponible"));
        assertFalse(dao.isLastModeBaseX());
        assertTrue(dao.getLastStatusMessage().contains("BaseX indisponible"));
    }

    private OliveConnectDao daoWithUnavailableBaseX() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            int unusedPort = socket.getLocalPort();
            return new OliveConnectDao(
                    "127.0.0.1", unusedPort, unusedPort, "test", "test", "test-database", "oliveconnect.xml");
        }
    }
}
