package tn.isims.oliveconnect.service;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Alerte;
import tn.isims.oliveconnect.model.Affectation;
import tn.isims.oliveconnect.model.Notification;
import tn.isims.oliveconnect.model.Recolte;
import tn.isims.oliveconnect.model.Ressource;
import tn.isims.oliveconnect.model.Tournee;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public final class VergerDeletionService {

    private VergerDeletionService() {}

    public static DeletionSummary deleteVergerAndRelatedData(OliveConnectData data, String vergerId) {
        Objects.requireNonNull(data, "data");
        if (vergerId == null || vergerId.isBlank()) {
            throw new IllegalArgumentException("vergerId must not be blank");
        }
        if (data.findVerger(vergerId) == null) {
            throw new IllegalArgumentException("Verger introuvable.");
        }
        return deleteVergersAndRelatedData(data, Set.of(vergerId));
    }

    static DeletionSummary deleteVergersAndRelatedData(OliveConnectData data, Set<String> vergerIds) {
        int vergersDeletedBefore = data.getVergers().size();
        data.getVergers().removeIf(verger -> vergerIds.contains(verger.getIdVerger()));
        int vergersDeleted = vergersDeletedBefore - data.getVergers().size();

        Set<String> alerteIds = new HashSet<>();
        for (Alerte alerte : data.getAlertes()) {
            if (alerte.getVergerRef() != null
                    && vergerIds.contains(alerte.getVergerRef().getIdVerger())) {
                alerteIds.add(alerte.getIdAlerte());
            }
        }

        Set<String> recolteIds = new HashSet<>();
        for (Recolte recolte : data.getRecoltes()) {
            if (recolte.getVergerRef() != null
                    && vergerIds.contains(recolte.getVergerRef().getIdVerger())) {
                recolteIds.add(recolte.getIdRecolte());
            }
        }

        int alertesDeletedBefore = data.getAlertes().size();
        data.getAlertes().removeIf(alerte -> alerte.getVergerRef() != null
                && vergerIds.contains(alerte.getVergerRef().getIdVerger()));
        int alertesDeleted = alertesDeletedBefore - data.getAlertes().size();

        int recoltesDeletedBefore = data.getRecoltes().size();
        data.getRecoltes().removeIf(recolte -> recolteIds.contains(recolte.getIdRecolte()));
        int recoltesDeleted = recoltesDeletedBefore - data.getRecoltes().size();

        Set<String> emptyTourneeIds = new HashSet<>();
        for (Tournee tournee : data.getTournees()) {
            boolean removedRecolte = tournee.getRecoltes().removeIf(recolte ->
                    recolte != null && recolteIds.contains(recolte.getIdRecolte()));
            boolean removedAlerte = tournee.getAlerteRef() != null
                    && alerteIds.contains(tournee.getAlerteRef().getIdAlerte());
            if (removedAlerte) {
                tournee.setAlerteRef(null);
            }
            if ((removedRecolte || removedAlerte) && tournee.getRecoltes().isEmpty()
                    && tournee.getAlerteRef() == null) {
                emptyTourneeIds.add(tournee.getIdTournee());
            }
        }
        DeletionSummary tourneeDeletion = deleteTournees(data, emptyTourneeIds);

        Set<String> relatedRecordIds = new HashSet<>(alerteIds);
        relatedRecordIds.addAll(recolteIds);
        relatedRecordIds.addAll(emptyTourneeIds);
        int notificationsDeletedBefore = data.getNotifications().size();
        data.getNotifications().removeIf(notification -> notification != null
                && ((notification.getVergerRef() != null
                        && vergerIds.contains(notification.getVergerRef().getIdVerger()))
                    || referencesAnyId(notification.getMessage(), relatedRecordIds)));
        int notificationsDeleted = notificationsDeletedBefore - data.getNotifications().size();

        return new DeletionSummary(vergersDeleted, alertesDeleted, recoltesDeleted,
                tourneeDeletion.tourneesDeleted(), tourneeDeletion.receptionsDeleted(), notificationsDeleted);
    }

    private static boolean referencesAnyId(String message, Set<String> ids) {
        if (message == null || ids.isEmpty()) {
            return false;
        }
        for (String id : ids) {
            if (id == null || id.isBlank()) {
                continue;
            }
            int index = message.indexOf(id);
            while (index >= 0) {
                int end = index + id.length();
                boolean leftBoundary = index == 0 || !isIdentifierPart(message.charAt(index - 1));
                boolean rightBoundary = end == message.length() || !isIdentifierPart(message.charAt(end));
                if (leftBoundary && rightBoundary) {
                    return true;
                }
                index = message.indexOf(id, index + 1);
            }
        }
        return false;
    }

    private static boolean isIdentifierPart(char value) {
        return Character.isLetterOrDigit(value) || value == '_';
    }

    static DeletionSummary deleteTournees(OliveConnectData data, Set<String> tourneeIds) {
        Set<Ressource> assignedResources = new HashSet<>();
        for (Tournee tournee : data.getTournees()) {
            if (tourneeIds.contains(tournee.getIdTournee())) {
                for (Affectation affectation : tournee.getAffectations()) {
                    if (affectation.getRessourceRef() != null) {
                        assignedResources.add(affectation.getRessourceRef());
                    }
                }
            }
        }

        int tourneesDeletedBefore = data.getTournees().size();
        data.getTournees().removeIf(tournee -> tourneeIds.contains(tournee.getIdTournee()));
        int tourneesDeleted = tourneesDeletedBefore - data.getTournees().size();

        for (Ressource resource : assignedResources) {
            if (!data.hasRessourceInActiveTournee(resource.getIdRessource())) {
                resource.setEtat("Disponible");
            }
        }

        int receptionsDeletedBefore = data.getReceptions().size();
        data.getReceptions().removeIf(reception -> reception.getTourneeRef() != null
                && tourneeIds.contains(reception.getTourneeRef().getIdTournee()));
        int receptionsDeleted = receptionsDeletedBefore - data.getReceptions().size();

        return new DeletionSummary(0, 0, 0, tourneesDeleted, receptionsDeleted, 0);
    }

    public record DeletionSummary(
            int vergersDeleted,
            int alertesDeleted,
            int recoltesDeleted,
            int tourneesDeleted,
            int receptionsDeleted,
            int notificationsDeleted) {}
}
