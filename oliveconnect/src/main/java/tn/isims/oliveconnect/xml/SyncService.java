package tn.isims.oliveconnect.xml;

import tn.isims.oliveconnect.dao.OliveConnectDao;
import tn.isims.oliveconnect.model.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Logique métier partagée pour les scénarios de désérialisation/synchronisation XML (Météo & Pressoir).
 */
public class SyncService {

    public static class SyncOutcome {
        public final boolean success;
        public final List<String> messages = new ArrayList<>();

        public SyncOutcome(boolean success) {
            this.success = success;
        }
    }

    public static SyncOutcome applyMeteoSync(OliveConnectDao dao, String xmlContent, Utilisateur actor) {
        XmlService.ValidationResult vr = XmlService.validate(xmlContent, "/xsd/meteo-maturite.xsd");
        OliveConnectData data = dao.loadData();
        String nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));

        if (!vr.isValid()) {
            logExchange(data, "IMPORT_METEO", "ECHEC_XSD", String.join(" ; ", vr.getErrors()), actor, nowIso);
            dao.saveData(data);
            SyncOutcome fail = new SyncOutcome(false);
            fail.messages.addAll(vr.getErrors());
            return fail;
        }

        MeteoMaturiteSync sync = XmlService.unmarshal(xmlContent, MeteoMaturiteSync.class);
        SyncOutcome ok = new SyncOutcome(true);
        int updated = 0;
        int alertsCreated = 0;

        for (MeteoMaturiteSync.Mesure m : sync.getMesures()) {
            Verger v = data.findVerger(m.getVergerId());
            if (v != null) {
                v.setMaturite(m.getMaturitePourcent());
                updated++;
                if (m.getMaturitePourcent() >= 90 || m.getPluieMm() >= 20 || m.isRisqueRavageur()) {
                    String typeAlerte = m.isRisqueRavageur() ? "ravageurs"
                            : (m.getPluieMm() >= 20 ? "pluie" : "maturité optimale");
                    String aId = OliveConnectDao.nextId("A", data.getAlertes().stream().map(Alerte::getIdAlerte).toList());
                    String desc = "[Capteur " + sync.getSourceSysteme() + "] Maturité=" + m.getMaturitePourcent()
                            + "%, Pluie=" + m.getPluieMm() + "mm"
                            + (m.getCommentaire() != null ? " — " + m.getCommentaire() : "");
                    data.getAlertes().add(new Alerte(aId, typeAlerte, desc, nowIso, "Nouvelle", v));
                    alertsCreated++;
                }
            }
        }

        String summary = "Source=" + sync.getSourceSysteme() + " | Vergers mis à jour=" + updated + " | Alertes générées=" + alertsCreated;
        logExchange(data, "IMPORT_METEO", "VALIDE_XSD", summary, actor, nowIso);
        dao.saveData(data);
        ok.messages.add(summary);
        return ok;
    }

    public static SyncOutcome applyPressoirSync(OliveConnectDao dao, String xmlContent, Utilisateur actor) {
        XmlService.ValidationResult vr = XmlService.validate(xmlContent, "/xsd/pressoir-reception.xsd");
        OliveConnectData data = dao.loadData();
        String nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));

        if (!vr.isValid()) {
            logExchange(data, "IMPORT_PRESSOIR", "ECHEC_XSD", String.join(" ; ", vr.getErrors()), actor, nowIso);
            dao.saveData(data);
            SyncOutcome fail = new SyncOutcome(false);
            fail.messages.addAll(vr.getErrors());
            return fail;
        }

        PressoirSync sync = XmlService.unmarshal(xmlContent, PressoirSync.class);
        SyncOutcome ok = new SyncOutcome(true);
        int pressoirsUpdated = 0;
        int receptionsAdded = 0;

        for (PressoirSync.PressoirUpdate pu : sync.getPressoirUpdates()) {
            Pressoir p = data.findPressoir(pu.getPressoirId());
            if (p != null) {
                p.setCapaciteTraitement(pu.getCapaciteTraitement());
                pressoirsUpdated++;
            }
        }

        for (PressoirSync.ReceptionLot lot : sync.getReceptionLots()) {
            Tournee t = data.findTournee(lot.getTourneeId());
            Ressource res = data.findRessource(lot.getBenneId());
            Pressoir p = data.findPressoir(lot.getPressoirId());
            if (t != null && res instanceof Benne b && p != null) {
                String recId = OliveConnectDao.nextId("REC", data.getReceptions().stream().map(Reception::getIdReception).toList());
                Reception rec = new Reception();
                rec.setIdReception(recId);
                rec.setDateReception(nowIso);
                rec.setPoids(lot.getPoidsKg());
                rec.setQualite(lot.getQualite());
                rec.setTourneeRef(t);
                rec.setBenneRef(b);
                rec.setPressoirRef(p);
                data.getReceptions().add(rec);
                receptionsAdded++;
            }
        }

        String summary = "Source=" + sync.getSourceSysteme() + " | Pressoirs maj=" + pressoirsUpdated + " | Réceptions ajoutées=" + receptionsAdded;
        logExchange(data, "IMPORT_PRESSOIR", "VALIDE_XSD", summary, actor, nowIso);
        dao.saveData(data);
        ok.messages.add(summary);
        return ok;
    }

    public static SyncOutcome applyReferentielsImport(OliveConnectDao dao, String xmlContent, Utilisateur actor) {
        XmlService.ValidationResult vr = XmlService.validate(xmlContent, "/xsd/oliveconnect.xsd");
        OliveConnectData data = dao.loadData();
        String nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));

        if (!vr.isValid()) {
            logExchange(data, "IMPORT_REFERENTIELS", "ECHEC_XSD", String.join(" ; ", vr.getErrors()), actor, nowIso);
            dao.saveData(data);
            SyncOutcome fail = new SyncOutcome(false);
            fail.messages.addAll(vr.getErrors());
            return fail;
        }

        OliveConnectData incoming = XmlService.unmarshal(xmlContent, OliveConnectData.class);
        List<Verger> vergersToAdd = new ArrayList<>();
        List<Agriculteur> owners = new ArrayList<>();
        List<String> ownerErrors = new ArrayList<>();
        int existingVergers = 0;
        int existingResources = 0;

        for (Verger verger : incoming.getVergers()) {
            if (data.findVerger(verger.getIdVerger()) != null) {
                existingVergers++;
                continue;
            }
            String ownerId = verger.getProprietaireRef() != null
                    ? verger.getProprietaireRef().getId()
                    : null;
            Utilisateur owner = ownerId != null ? data.findUtilisateur(ownerId) : null;
            if (!(owner instanceof Agriculteur agriculteur)) {
                ownerErrors.add("Verger " + verger.getIdVerger()
                        + " ignoré : agriculteur propriétaire introuvable ou invalide (ID="
                        + (ownerId != null ? ownerId : "absent") + ").");
                continue;
            }
            vergersToAdd.add(verger);
            owners.add(agriculteur);
        }

        if (!ownerErrors.isEmpty()) {
            String details = String.join(" ", ownerErrors);
            logExchange(data, "IMPORT_REFERENTIELS", "ECHEC_IMPORT", details, actor, nowIso);
            dao.saveData(data);
            SyncOutcome fail = new SyncOutcome(false);
            fail.messages.addAll(ownerErrors);
            return fail;
        }

        int vergersAdded = 0;
        int ressourcesAdded = 0;
        for (int i = 0; i < vergersToAdd.size(); i++) {
            Verger verger = vergersToAdd.get(i);
            verger.setProprietaireRef(owners.get(i));
            data.getVergers().add(verger);
            vergersAdded++;
        }
        for (Ressource resource : incoming.getRessources()) {
            if (data.findRessource(resource.getIdRessource()) == null) {
                data.getRessources().add(resource);
                ressourcesAdded++;
            } else {
                existingResources++;
            }
        }

        String summary = "Référentiels importés : Vergers ajoutés=" + vergersAdded
                + ", déjà présents=" + existingVergers
                + " | Ressources ajoutées=" + ressourcesAdded
                + ", déjà présentes=" + existingResources;
        logExchange(data, "IMPORT_REFERENTIELS", "VALIDE_XSD", summary, actor, nowIso);
        dao.saveData(data);
        SyncOutcome ok = new SyncOutcome(true);
        ok.messages.add(summary);
        return ok;
    }

    public static SyncOutcome applyRessourcesImport(OliveConnectDao dao, String xmlContent, Utilisateur actor) {
        XmlService.ValidationResult vr = XmlService.validate(xmlContent, "/xsd/oliveconnect.xsd");
        OliveConnectData data = dao.loadData();
        String nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));

        if (!vr.isValid()) {
            logExchange(data, "IMPORT_RESSOURCES", "ECHEC_XSD", String.join(" ; ", vr.getErrors()), actor, nowIso);
            dao.saveData(data);
            SyncOutcome fail = new SyncOutcome(false);
            fail.messages.addAll(vr.getErrors());
            return fail;
        }

        OliveConnectData incoming = XmlService.unmarshal(xmlContent, OliveConnectData.class);
        int added = 0;
        int existing = 0;
        for (Ressource resource : incoming.getRessources()) {
            if (data.findRessource(resource.getIdRessource()) == null) {
                data.getRessources().add(resource);
                added++;
            } else {
                existing++;
            }
        }

        String summary = "Import ressources : ajoutées=" + added + ", déjà présentes=" + existing;
        logExchange(data, "IMPORT_RESSOURCES", "VALIDE_XSD", summary, actor, nowIso);
        dao.saveData(data);
        SyncOutcome ok = new SyncOutcome(true);
        ok.messages.add(summary);
        return ok;
    }

    public static XmlService.ValidationResult validateDocument(
            OliveConnectDao dao, String xmlContent, String xsdResourcePath, String flux, Utilisateur actor) {
        XmlService.ValidationResult validation = XmlService.validate(xmlContent, xsdResourcePath);
        OliveConnectData data = dao.loadData();
        String nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        String status = validation.isValid() ? "VALIDE_XSD" : "ECHEC_XSD";
        String details = validation.isValid()
                ? "Document conforme au schéma " + xsdResourcePath
                : String.join(" ; ", validation.getErrors());
        logExchange(data, "VALIDATION_" + flux, status, details, actor, nowIso);
        XmlService.ValidationResult saveResult = dao.saveData(data);
        if (!saveResult.isValid()) {
            throw new IllegalStateException(
                    "Impossible d'enregistrer l'historique de validation : " + String.join(" ; ", saveResult.getErrors()));
        }
        return validation;
    }

    public static void logExchange(OliveConnectData data, String typeFlux, String statut, String details, Utilisateur actor, String nowIso) {
        String id = OliveConnectDao.nextId("EX", data.getEchangesXML().stream().map(EchangeXML::getIdEchange).toList());
        data.getEchangesXML().add(new EchangeXML(id, nowIso, typeFlux, statut, details, actor));
    }
}
