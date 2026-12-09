package tn.isims.oliveconnect.service;

import tn.isims.oliveconnect.dao.OliveConnectDao;
import tn.isims.oliveconnect.model.DemandeInscription;
import tn.isims.oliveconnect.model.Notification;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Utilisateur;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class SignupNotificationService {

    private SignupNotificationService() {}

    public static boolean ensurePendingSignupNotifications(OliveConnectData data) {
        List<Utilisateur> admins = data.getUtilisateurs().stream()
                .filter(user -> "ADMIN".equals(user.getRole()))
                .toList();
        if (admins.isEmpty()) {
            return false;
        }

        String dateEnvoi = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        boolean added = false;
        for (DemandeInscription request : data.getDemandesInscription()) {
            if (!"En attente".equals(request.getStatut())
                    || request.getIdDemande() == null
                    || request.getIdDemande().isBlank()) {
                continue;
            }
            String marker = "[" + request.getIdDemande() + "]";
            boolean alreadyNotified = data.getNotifications().stream()
                    .anyMatch(notification -> notification.getMessage() != null
                            && notification.getMessage().contains(marker));
            if (alreadyNotified) {
                continue;
            }

            for (Utilisateur admin : admins) {
                String notificationId = OliveConnectDao.nextId("N",
                        data.getNotifications().stream()
                                .map(Notification::getIdNotification)
                                .toList());
                data.getNotifications().add(new Notification(
                        notificationId,
                        "Nouvelle demande d'inscription " + marker + " : "
                                + request.getNomComplet() + " (" + request.getEmail() + ").",
                        dateEnvoi,
                        false,
                        admin));
                added = true;
            }
        }
        return added;
    }

    public static void removeNotificationsForRequest(OliveConnectData data, String requestId) {
        if (requestId == null || requestId.isBlank()) {
            return;
        }
        String marker = "[" + requestId + "]";
        data.getNotifications().removeIf(notification -> notification.getMessage() != null
                && notification.getMessage().contains(marker));
    }
}
