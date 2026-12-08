package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.Alerte;
import tn.isims.oliveconnect.model.OliveConnectData;

public class AlerteDao extends AbstractXmlEntityDao<Alerte> {

    public AlerteDao(OliveConnectDao store) {
        super(store, OliveConnectData::getAlertes, Alerte.class, Alerte::getIdAlerte);
    }
}
