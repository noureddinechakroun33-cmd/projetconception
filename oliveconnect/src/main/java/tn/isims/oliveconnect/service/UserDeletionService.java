package tn.isims.oliveconnect.service;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Tournee;
import tn.isims.oliveconnect.model.Utilisateur;
import tn.isims.oliveconnect.model.Verger;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public final class UserDeletionService {

    private UserDeletionService() {}

    public static DeletionSummary deleteUserAndRelatedData(OliveConnectData data, String userId) {
        Objects.requireNonNull(data, "data");
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId must not be blank");
        }
        Utilisateur user = data.findUtilisateur(userId);
        if (user == null) {
            throw new IllegalArgumentException("Utilisateur introuvable.");
        }

        Set<String> vergerIds = new HashSet<>();
        for (Verger verger : data.getVergers()) {
            if (verger.getProprietaireRef() != null
                    && Objects.equals(userId, verger.getProprietaireRef().getId())) {
                vergerIds.add(verger.getIdVerger());
            }
        }
        VergerDeletionService.DeletionSummary orchardDeletion =
                VergerDeletionService.deleteVergersAndRelatedData(data, vergerIds);

        Set<String> tourneeIds = new HashSet<>();
        for (Tournee tournee : data.getTournees()) {
            boolean supervisedByUser = tournee.getSuperviseurRef() != null
                    && Objects.equals(userId, tournee.getSuperviseurRef().getId());
            if (supervisedByUser) {
                tourneeIds.add(tournee.getIdTournee());
            }
        }
        VergerDeletionService.DeletionSummary supervisedTourDeletion =
                VergerDeletionService.deleteTournees(data, tourneeIds);

        int notificationsDeletedBefore = data.getNotifications().size();
        data.getNotifications().removeIf(notification -> notification.getDestinataireRef() != null
                && Objects.equals(userId, notification.getDestinataireRef().getId()));
        int notificationsDeleted = notificationsDeletedBefore - data.getNotifications().size();

        data.getEchangesXML().stream()
                .filter(exchange -> exchange.getSuperviseurRef() != null
                        && Objects.equals(userId, exchange.getSuperviseurRef().getId()))
                .forEach(exchange -> exchange.setSuperviseurRef(null));

        data.getUtilisateurs().removeIf(existing -> Objects.equals(userId, existing.getId()));

        return new DeletionSummary(orchardDeletion.vergersDeleted(), orchardDeletion.alertesDeleted(),
                orchardDeletion.recoltesDeleted(),
                orchardDeletion.tourneesDeleted() + supervisedTourDeletion.tourneesDeleted(),
                orchardDeletion.receptionsDeleted() + supervisedTourDeletion.receptionsDeleted(),
                notificationsDeleted + orchardDeletion.notificationsDeleted());
    }

    public record DeletionSummary(
            int vergersDeleted,
            int alertesDeleted,
            int recoltesDeleted,
            int tourneesDeleted,
            int receptionsDeleted,
            int notificationsDeleted) {}
}
