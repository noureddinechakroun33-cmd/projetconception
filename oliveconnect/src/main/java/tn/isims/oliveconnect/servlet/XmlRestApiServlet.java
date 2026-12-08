package tn.isims.oliveconnect.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import tn.isims.oliveconnect.dao.OliveConnectDao;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Utilisateur;
import tn.isims.oliveconnect.xml.SyncService;
import tn.isims.oliveconnect.xml.XmlService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Service web REST échangeant des documents XML (interopérabilité avec systèmes simulés).
 */
@WebServlet("/api/xml/*")
public class XmlRestApiServlet extends HttpServlet {

    private final OliveConnectDao dao = new OliveConnectDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getPathInfo() != null ? req.getPathInfo() : "/all";
        if ("/admin/export/all".equals(path)) {
            Utilisateur actor = requireAdminActor(req, resp);
            if (actor == null) {
                return;
            }
            exportAllData(resp, actor);
            return;
        }

        resp.setContentType("application/xml; charset=UTF-8");
        OliveConnectData data = dao.loadData();
        switch (path) {
            case "/vergers" -> {
                OliveConnectData subset = new OliveConnectData();
                subset.setDateExport(data.getDateExport());
                subset.getUtilisateurs().addAll(data.getUtilisateurs());
                subset.getVergers().addAll(data.getVergers());
                resp.getWriter().write(XmlService.marshal(subset));
            }
            case "/tournees" -> {
                OliveConnectData subset = new OliveConnectData();
                subset.setDateExport(data.getDateExport());
                subset.getUtilisateurs().addAll(data.getUtilisateurs());
                subset.getRessources().addAll(data.getRessources());
                subset.getRecoltes().addAll(data.getRecoltes());
                subset.getTournees().addAll(data.getTournees());
                resp.getWriter().write(XmlService.marshal(subset));
            }
            default -> resp.getWriter().write(XmlService.marshal(data));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/xml; charset=UTF-8");
        String path = req.getPathInfo() != null ? req.getPathInfo() : "";
        Utilisateur actor = null;
        boolean adminRoute = false;
        if (path.startsWith("/admin/")) {
            actor = requireAdminActor(req, resp);
            if (actor == null) {
                return;
            }
            path = path.substring("/admin".length());
            adminRoute = true;
        }
        String body = new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        SyncService.SyncOutcome outcome;
        if ("/sync-meteo".equals(path)) {
            outcome = SyncService.applyMeteoSync(dao, body, actor);
        } else if ("/sync-pressoir".equals(path)) {
            outcome = SyncService.applyPressoirSync(dao, body, actor);
        } else if ("/import-referentiels".equals(path)) {
            outcome = SyncService.applyReferentielsImport(dao, body, actor);
        } else if (adminRoute && "/import-ressources".equals(path)) {
            outcome = SyncService.applyRessourcesImport(dao, body, actor);
        } else if ("/validate-meteo".equals(path)) {
            writeValidationResult(resp, SyncService.validateDocument(
                    dao, body, "/xsd/meteo-maturite.xsd", "METEO", actor));
            return;
        } else if ("/validate-pressoir".equals(path)) {
            writeValidationResult(resp, SyncService.validateDocument(
                    dao, body, "/xsd/pressoir-reception.xsd", "PRESSOIR", actor));
            return;
        } else if ("/validate-oliveconnect".equals(path)) {
            writeValidationResult(resp, SyncService.validateDocument(
                    dao, body, "/xsd/oliveconnect.xsd", "OLIVECONNECT", actor));
            return;
        } else if (adminRoute && "/validate-ressources".equals(path)) {
            writeValidationResult(resp, SyncService.validateDocument(
                    dao, body, "/xsd/oliveconnect.xsd", "RESSOURCES", actor));
            return;
        } else {
            writeError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint inconnu : " + path);
            return;
        }

        if (outcome.success) {
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write("<syncResponse status=\"OK\"><message>" + escapeXml(String.join("; ", outcome.messages)) + "</message></syncResponse>");
        } else {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            StringBuilder sb = new StringBuilder("<syncResponse status=\"ERROR\">");
            for (String err : outcome.messages) {
                sb.append("<error>").append(escapeXml(err)).append("</error>");
            }
            sb.append("</syncResponse>");
            resp.getWriter().write(sb.toString());
        }
    }

    private Utilisateur requireAdminActor(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        Object currentUser = session != null ? session.getAttribute("currentUser") : null;
        if (!(currentUser instanceof Utilisateur sessionUser) || !"ADMIN".equals(sessionUser.getRole())) {
            writeError(resp, HttpServletResponse.SC_FORBIDDEN, "Accès réservé à l'administrateur.");
            return null;
        }
        Utilisateur actor = dao.loadData().findUtilisateur(sessionUser.getId());
        if (actor == null || !"ADMIN".equals(actor.getRole())) {
            writeError(resp, HttpServletResponse.SC_FORBIDDEN, "Compte administrateur introuvable.");
            return null;
        }
        return actor;
    }

    private void exportAllData(HttpServletResponse resp, Utilisateur actor) throws IOException {
        OliveConnectData data = dao.loadData();
        String xml = XmlService.marshal(data);
        XmlService.ValidationResult validation = XmlService.validate(xml, "/xsd/oliveconnect.xsd");
        String status = validation.isValid() ? "VALIDE_XSD" : "ECHEC_XSD";
        String details = validation.isValid()
                ? "Export complet conforme au schéma XSD oliveconnect.xsd"
                : String.join(" ; ", validation.getErrors());
        String nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        SyncService.logExchange(data, "EXPORT_OLIVECONNECT", status, details, actor, nowIso);
        XmlService.ValidationResult saveResult = dao.saveData(data);
        if (!saveResult.isValid()) {
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Impossible d'enregistrer l'historique de l'export : "
                            + String.join(" ; ", saveResult.getErrors()));
            return;
        }
        if (!validation.isValid()) {
            writeValidationResult(resp, validation);
            return;
        }
        resp.setContentType("application/xml; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"oliveconnect.xml\"");
        resp.getWriter().write(xml);
    }

    private void writeValidationResult(HttpServletResponse resp, XmlService.ValidationResult validation)
            throws IOException {
        resp.setContentType("application/xml; charset=UTF-8");
        resp.setStatus(validation.isValid() ? HttpServletResponse.SC_OK : HttpServletResponse.SC_BAD_REQUEST);
        StringBuilder sb = new StringBuilder("<validationResponse status=\"")
                .append(validation.isValid() ? "VALID" : "INVALID").append("\">");
        if (validation.isValid()) {
            sb.append("<message>Document XML valide pour le schéma XSD.</message>");
        } else {
            for (String error : validation.getErrors()) {
                sb.append("<error>").append(escapeXml(error)).append("</error>");
            }
        }
        sb.append("</validationResponse>");
        resp.getWriter().write(sb.toString());
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/xml; charset=UTF-8");
        resp.getWriter().write("<syncResponse status=\"ERROR\"><error>" + escapeXml(message) + "</error></syncResponse>");
    }

    private String escapeXml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
