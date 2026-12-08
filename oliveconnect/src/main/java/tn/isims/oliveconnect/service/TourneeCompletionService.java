package tn.isims.oliveconnect.service;

import tn.isims.oliveconnect.model.Affectation;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Recolte;
import tn.isims.oliveconnect.model.Ressource;
import tn.isims.oliveconnect.model.Tournee;

import java.util.Objects;

public final class TourneeCompletionService {

    private TourneeCompletionService() {}

    public static int completeToursForHarvest(OliveConnectData data, String recolteId) {
        Objects.requireNonNull(data, "data");
        if (recolteId == null || recolteId.isBlank()) {
            throw new IllegalArgumentException("recolteId must not be blank");
        }

        int completedTours = 0;
        for (Tournee tournee : data.getTournees()) {
            boolean containsHarvest = tournee.getRecoltes().stream()
                    .anyMatch(recolte -> recolte != null && recolteId.equals(recolte.getIdRecolte()));
            if (!containsHarvest || "Terminée".equals(tournee.getStatut())
                    || "Annulée".equals(tournee.getStatut()) || !tournee.ressourcesValidees()) {
                continue;
            }

            boolean allHarvestsCompleted = !tournee.getRecoltes().isEmpty()
                    && tournee.getRecoltes().stream()
                    .allMatch(recolte -> recolte != null && "Récoltée".equals(recolte.getStatut()));
            if (!allHarvestsCompleted) {
                continue;
            }

            tournee.setStatut("Terminée");
            tournee.setAvancement(100);
            for (Affectation affectation : tournee.getAffectations()) {
                affectation.setStatut("Terminée");
                Ressource ressource = affectation.getRessourceRef();
                if (ressource != null && !data.hasRessourceInActiveTournee(ressource.getIdRessource())) {
                    ressource.setEtat("Disponible");
                }
            }
            completedTours++;
        }
        return completedTours;
    }
}
