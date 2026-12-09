package tn.isims.oliveconnect.dao;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Client léger pour BaseX Server (protocole socket standard port 1984).
 */
public class BaseXClient implements Closeable {

    private final Socket socket;
    private final BufferedInputStream in;
    private final OutputStream out;
    private String info = "";

    public BaseXClient(String host, int port, String username, String password) throws IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 400);
        socket.setSoTimeout(1500);
        in = new BufferedInputStream(socket.getInputStream());
        out = socket.getOutputStream();

        String[] challenge = receive().split(":");
        if (challenge.length < 2) {
            throw new IOException("Défi d'authentification BaseX invalide");
        }
        String nonce = challenge[1];
        send(username);
        send("");

        int marker = in.read();
        if (marker < 0) {
            throw new IOException("Connexion BaseX interrompue pendant l'authentification");
        }
        String[] parameters = marker > 1
                ? ((char) marker + receive()).split(":")
                : new String[0];
        if (parameters.length < 2) {
            throw new IOException("Le serveur BaseX doit prendre en charge l'authentification salée (BaseX 13+)");
        }
        send(sha256(sha256(parameters[1] + password) + nonce));
        if (!ok()) {
            throw new IOException("Authentification BaseX refusée pour l'utilisateur " + username);
        }
    }

    public String execute(String command) throws IOException {
        send(command);
        String result = receive();
        info = receive();
        if (!ok()) {
            throw new IOException("Erreur BaseX [" + command + "] : " + info);
        }
        return result;
    }

    public void create(String name, InputStream input) throws IOException {
        out.write(8); // CREATE
        send(name);
        sendStream(input);
    }

    public void replace(String path, InputStream input) throws IOException {
        out.write(12); // REPLACE
        send(path);
        sendStream(input);
    }

    public String getInfo() {
        return info;
    }

    private void sendStream(InputStream input) throws IOException {
        byte[] buffer = new byte[4096];
        int read;
        while ((read = input.read(buffer)) != -1) {
            for (int i = 0; i < read; i++) {
                byte b = buffer[i];
                if (b == 0 || b == -1) {
                    out.write(-1);
                }
                out.write(b);
            }
        }
        out.write(0);
        out.flush();
        info = receive();
        if (!ok()) {
            throw new IOException("Erreur BaseX stream : " + info);
        }
    }

    private void send(String s) throws IOException {
        out.write(s.getBytes(StandardCharsets.UTF_8));
        out.write(0);
        out.flush();
    }

    private String receive() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) > 0) {
            baos.write(b);
        }
        return baos.toString(StandardCharsets.UTF_8);
    }

    private boolean ok() throws IOException {
        return in.read() == 0;
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void close() throws IOException {
        try {
            send("exit");
        } catch (IOException ignored) {
        }
        socket.close();
    }
}
