package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.xml.XmlService;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
    private static final Path FALLBACK_FILE = Path.of(System.getProperty("java.io.tmpdir"), "oliveconnect-fallback.xml");

    private static volatile String cachedRawXml;
    private static volatile OliveConnectData cachedData;
    private static volatile boolean cachedModeBaseX = false;
    private static volatile String cachedStatusMessage = "";
    private static volatile long lastBaseXRetryAt = 0;

    private final String host;
    private final int port;
    private final int httpPort;
    private final String user;
    private final String password;
    private final String database;
    private final String documentName;
    private final ModelDaos modelDaos;

    public OliveConnectDao() {
        Properties props = new Properties();
        try (InputStream is = OliveConnectDao.class.getResourceAsStream("/basex.properties")) {
            if (is != null) props.load(is);
        } catch (IOException ignored) {}
        this.host = props.getProperty("basex.host", "localhost");
        this.port = Integer.parseInt(props.getProperty("basex.port", "1984"));
        this.httpPort = Integer.parseInt(props.getProperty("basex.httpPort", "8984"));
        this.user = props.getProperty("basex.user", "admin");
        this.password = props.getProperty("basex.password", "admin");
        this.database = props.getProperty("basex.database", "oliveconnect");
        this.documentName = props.getProperty("basex.document", "oliveconnect.xml");
        this.modelDaos = new ModelDaos(this);
    }

    public synchronized String loadRawXml() {
        if (cachedRawXml != null) {
            return cachedRawXml;
        }
        long now = System.currentTimeMillis();
        if (now - lastBaseXRetryAt > 30_000) {
            lastBaseXRetryAt = now;
            try (BaseXClient client = new BaseXClient(host, port, user, password)) {
                ensureDatabaseAndSeed(client);
                cachedRawXml = client.execute("XQUERY doc('" + database + "/" + documentName + "')");
                cachedModeBaseX = true;
                cachedStatusMessage = "Connecté à BaseX (" + host + ":" + port + "/" + database + ")";
                return cachedRawXml;
            } catch (Exception e) {
                try {
                    cachedRawXml = loadViaHttp();
                    cachedModeBaseX = true;
                    cachedStatusMessage = "Connecté à BaseX REST (" + host + ":" + httpPort + "/" + database + ")";
                    return cachedRawXml;
                } catch (Exception httpEx) {
                    cachedModeBaseX = false;
                    cachedStatusMessage = "Mode local (BaseX : " + e.getMessage() + ")";
                }
            }
        }
        cachedRawXml = loadFromFallback();
        return cachedRawXml;
    }

    public synchronized OliveConnectData loadData() {
        if (cachedData == null) {
            cachedData = XmlService.unmarshal(loadRawXml(), OliveConnectData.class);
        }
        return cachedData;
    }

    public synchronized XmlService.ValidationResult saveData(OliveConnectData data) {
        data.setDateExport(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        String xml = XmlService.marshal(data);
        XmlService.ValidationResult validation = XmlService.validate(xml, XSD_MAIN);
        if (!validation.isValid()) {
            return validation;
        }
        cachedRawXml = xml;
        cachedData = data;
        saveToFallback(xml);

        long now = System.currentTimeMillis();
        if (cachedModeBaseX || (now - lastBaseXRetryAt > 30_000)) {
            lastBaseXRetryAt = now;
            try (BaseXClient client = new BaseXClient(host, port, user, password)) {
                ensureDatabaseExists(client);
                client.execute("OPEN " + database);
                client.replace(documentName, new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
                cachedModeBaseX = true;
                cachedStatusMessage = "Synchronisé avec BaseX (" + database + "/" + documentName + ")";
            } catch (Exception e) {
                try {
                    saveViaHttp(xml);
                    cachedModeBaseX = true;
                    cachedStatusMessage = "Synchronisé avec BaseX REST (" + database + "/" + documentName + ")";
                } catch (Exception httpEx) {
                    cachedModeBaseX = false;
                    cachedStatusMessage = "Mode local (" + e.getMessage() + ")";
                }
            }
        }
        return validation;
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

    private String loadFromFallback() {
        try {
            if (!Files.exists(FALLBACK_FILE)) {
                String seed = XmlService.readResourceAsString(SEED_XML);
                Files.writeString(FALLBACK_FILE, seed, StandardCharsets.UTF_8);
            }
            return Files.readString(FALLBACK_FILE, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return XmlService.readResourceAsString(SEED_XML);
        }
    }

    private void saveToFallback(String xml) {
        try {
            Files.writeString(FALLBACK_FILE, xml, StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }

    public boolean isLastModeBaseX() { return cachedModeBaseX; }
    public String getLastStatusMessage() { return cachedStatusMessage; }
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
