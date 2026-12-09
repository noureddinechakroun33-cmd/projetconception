package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.xml.XmlService;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Properties;

/**
 * Stockage partagé assurant la persistance et la synchronisation XML avec BaseX 'oliveconnect'.
 */
public class OliveConnectDao {

    private static final String XSD_MAIN = "/xsd/oliveconnect.xsd";
    private static final String SEED_XML = "/samples/seed-oliveconnect.xml";

    private final String host;
    private final int port;
    private final int httpPort;
    private final String user;
    private final String password;
    private final String database;
    private final String documentName;
    private final ModelDaos modelDaos;
    private volatile boolean lastModeBaseX;
    private volatile String lastStatusMessage = "BaseX non connecté";

    public OliveConnectDao() {
        this(loadProperties());
    }

    private OliveConnectDao(Properties props) {
        this(props.getProperty("basex.host", "localhost"),
                Integer.parseInt(props.getProperty("basex.port", "1984")),
                Integer.parseInt(props.getProperty("basex.httpPort", "8984")),
                props.getProperty("basex.user", "admin"),
                props.getProperty("basex.password", "admin"),
                props.getProperty("basex.database", "oliveconnect"),
                props.getProperty("basex.document", "oliveconnect.xml"));
    }

    OliveConnectDao(String host, int port, int httpPort, String user, String password,
                    String database, String documentName) {
        this.host = host;
        this.port = port;
        this.httpPort = httpPort;
        this.user = user;
        this.password = password;
        this.database = database;
        this.documentName = documentName;
        this.modelDaos = new ModelDaos(this);
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream is = OliveConnectDao.class.getResourceAsStream("/basex.properties")) {
            if (is != null) props.load(is);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire basex.properties.", e);
        }
        return props;
    }

    public synchronized String loadRawXml() {
        try (BaseXClient client = new BaseXClient(host, port, user, password)) {
            ensureDatabaseAndSeed(client);
            String xml = client.execute("XQUERY doc('" + database + "/" + documentName + "')");
            lastModeBaseX = true;
            lastStatusMessage = "Connecté à BaseX (" + host + ":" + port + "/" + database + ")";
            return xml;
        } catch (Exception e) {
            try {
                String xml = loadViaHttp();
                lastModeBaseX = true;
                lastStatusMessage = "Connecté à BaseX REST (" + host + ":" + httpPort + "/" + database + ")";
                return xml;
            } catch (Exception httpEx) {
                throw baseXUnavailable("lire les données", e, httpEx);
            }
        }
    }

    public synchronized OliveConnectData loadData() {
        return XmlService.unmarshal(loadRawXml(), OliveConnectData.class);
    }

    public synchronized XmlService.ValidationResult saveData(OliveConnectData data) {
        data.setDateExport(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        String xml = XmlService.marshal(data);
        XmlService.ValidationResult validation = XmlService.validate(xml, XSD_MAIN);
        if (!validation.isValid()) {
            return validation;
        }

        try (BaseXClient client = new BaseXClient(host, port, user, password)) {
            ensureDatabaseExists(client);
            client.execute("OPEN " + database);
            client.replace(documentName, new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            lastModeBaseX = true;
            lastStatusMessage = "Synchronisé avec BaseX (" + database + "/" + documentName + ")";
        } catch (Exception e) {
            try {
                saveViaHttp(xml);
                lastModeBaseX = true;
                lastStatusMessage = "Synchronisé avec BaseX REST (" + database + "/" + documentName + ")";
            } catch (Exception httpEx) {
                throw baseXUnavailable("enregistrer les données", e, httpEx);
            }
        }
        return validation;
    }

    private IllegalStateException baseXUnavailable(String operation, Exception tcpFailure, Exception httpFailure) {
        httpFailure.addSuppressed(tcpFailure);
        lastModeBaseX = false;
        lastStatusMessage = "BaseX indisponible. TCP : " + tcpFailure.getMessage()
                + " ; REST : " + httpFailure.getMessage();
        return new IllegalStateException("Impossible de " + operation + " : " + lastStatusMessage, httpFailure);
    }

    private String loadViaHttp() throws Exception {
        String url = "http://" + host + ":" + httpPort + "/rest/" + database + "/" + documentName;
        String auth = java.util.Base64.getEncoder().encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
        var client = java.net.http.HttpClient.newHttpClient();
        var req = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url))
                .header("Authorization", "Basic " + auth)
                .GET().build();
        var resp = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() == 404) {
            String seed = XmlService.readResourceAsString(SEED_XML);
            saveViaHttp(seed);
            return seed;
        }
        if (resp.statusCode() >= 400) {
            throw new IOException("BaseX HTTP " + resp.statusCode());
        }
        return resp.body();
    }

    private void saveViaHttp(String xml) throws Exception {
        String url = "http://" + host + ":" + httpPort + "/rest/" + database + "/" + documentName;
        String auth = java.util.Base64.getEncoder().encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
        var client = java.net.http.HttpClient.newHttpClient();
        var req = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url))
                .header("Authorization", "Basic " + auth)
                .header("Content-Type", "application/xml")
                .PUT(java.net.http.HttpRequest.BodyPublishers.ofString(xml, StandardCharsets.UTF_8))
                .build();
        var resp = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() >= 400) {
            throw new IOException("BaseX HTTP PUT " + resp.statusCode());
        }
    }

    private void ensureDatabaseExists(BaseXClient client) throws IOException {
        try {
            client.execute("OPEN " + database);
        } catch (IOException notFound) {
            String seedXml = XmlService.readResourceAsString(SEED_XML);
            client.create(database, new ByteArrayInputStream(seedXml.getBytes(StandardCharsets.UTF_8)));
        }
    }

    private void ensureDatabaseAndSeed(BaseXClient client) throws IOException {
        ensureDatabaseExists(client);
        client.execute("OPEN " + database);
        String exists = client.execute("XQUERY exists(doc('" + database + "/" + documentName + "'))");
        if (!"true".equalsIgnoreCase(exists.trim())) {
            String seedXml = XmlService.readResourceAsString(SEED_XML);
            client.replace(documentName, new ByteArrayInputStream(seedXml.getBytes(StandardCharsets.UTF_8)));
        }
    }

    public boolean isLastModeBaseX() { return lastModeBaseX; }
    public String getLastStatusMessage() { return lastStatusMessage; }
    public ModelDaos models() { return modelDaos; }

    public static String nextId(String prefix, Collection<String> existingIds) {
        int max = 0;
        for (String id : existingIds) {
            if (id != null && id.startsWith(prefix)) {
                try {
                    int n = Integer.parseInt(id.substring(prefix.length()));
                    if (n > max) max = n;
                } catch (NumberFormatException ignored) {}
            }
        }
        return prefix + (max + 1);
    }
}
