package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.DemandeInscription;
import tn.isims.oliveconnect.model.OliveConnectData;

public class DemandeInscriptionDao extends AbstractXmlEntityDao<DemandeInscription> {

    public DemandeInscriptionDao(OliveConnectDao store) {
        super(store, OliveConnectData::getDemandesInscription, DemandeInscription.class, DemandeInscription::getIdDemande);
    }
}
