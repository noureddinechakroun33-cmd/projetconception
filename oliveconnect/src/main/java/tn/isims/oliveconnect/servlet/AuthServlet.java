package tn.isims.oliveconnect.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import tn.isims.oliveconnect.dao.OliveConnectDao;
import tn.isims.oliveconnect.model.DemandeInscription;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Utilisateur;
import tn.isims.oliveconnect.service.SignupNotificationService;

import java.io.IOException;
import java.time.LocalDate;
import java.util.stream.Collectors;

@WebServlet(urlPatterns = {"/auth", "/login", "/signup"})
public class AuthServlet extends HttpServlet {

    private final OliveConnectDao dao = new OliveConnectDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        OliveConnectData data = dao.loadData();
        req.setAttribute("data", data);
        req.setAttribute("basexConnected", dao.isLastModeBaseX());
        req.setAttribute("basexStatus", dao.getLastStatusMessage());

        if ("/signup".equals(path)) {
            req.getRequestDispatcher("/WEB-INF/jsp/signup.jsp").forward(req, resp);
        } else {
            req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getParameter("action");
        HttpSession session = req.getSession();

        if ("logout".equals(action)) {
            session.invalidate();
            resp.sendRedirect(req.getContextPath() + "/index");
            return;
        }

        OliveConnectData data = dao.loadData();

        if ("login".equals(action)) {
            String email = req.getParameter("email");
            String password = req.getParameter("password");
            String quickId = req.getParameter("quickUserId");

            Utilisateur found = null;
            if (quickId != null && !quickId.isBlank()) {
                found = data.findUtilisateur(quickId);
            } else if (email != null) {
                found = data.getUtilisateurs().stream()
                        .filter(u -> u.getEmail().equalsIgnoreCase(email.trim()) && u.authentifier(password))
                        .findFirst()
                        .orElse(null);
            }

            if (found != null) {
                session.setAttribute("currentUser", found);
                session.setAttribute("flashSuccess", "Bienvenue, " + found.getNomComplet() + " (" + found.getRole() + ")");
                resp.sendRedirect(req.getContextPath() + "/dashboard");
            } else {
                session.setAttribute("flashError", "Identifiants incorrects.");
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }

        if ("register".equals(action)) {
            String nom = req.getParameter("nom");
            String prenom = req.getParameter("prenom");
            String nomComplet = req.getParameter("nomComplet");
            if ((nomComplet == null || nomComplet.isBlank()) && nom != null && prenom != null) {
                nomComplet = prenom.trim() + " " + nom.trim();
            }
            String email = req.getParameter("email");
            if (email != null && !email.isBlank()) {
                boolean exists = data.getUtilisateurs().stream().anyMatch(u -> u.getEmail().equalsIgnoreCase(email.trim()));
                if (exists) {
                    session.setAttribute("flashError", "Un compte existe déjà avec cet email.");
                    resp.sendRedirect(req.getContextPath() + "/signup");
                    return;
                }
                String newId = OliveConnectDao.nextId("D",
                        data.getDemandesInscription().stream().map(DemandeInscription::getIdDemande).collect(Collectors.toList()));
                DemandeInscription demande = new DemandeInscription(
                        newId,
                        nomComplet != null ? nomComplet.trim() : "",
                        email.trim(),
                        LocalDate.now().toString(),
                        "En attente"
                );
                demande.setNom(nom != null ? nom.trim() : "");
                demande.setPrenom(prenom != null ? prenom.trim() : "");
                demande.setTelephone(req.getParameter("telephone"));
                demande.setRegion(req.getParameter("region"));
                String pwd = req.getParameter("motDePasse");
                demande.setMotDePasse(pwd != null && !pwd.isBlank() ? pwd : "demo123");

                data.getDemandesInscription().add(demande);
                SignupNotificationService.ensurePendingSignupNotifications(data);
                dao.saveData(data);
                session.setAttribute("flashSuccess", "Demande d'inscription " + newId + " enregistrée dans BaseX ! Un administrateur la validera prochainement.");
            }
            resp.sendRedirect(req.getContextPath() + "/index");
        }
    }
}
