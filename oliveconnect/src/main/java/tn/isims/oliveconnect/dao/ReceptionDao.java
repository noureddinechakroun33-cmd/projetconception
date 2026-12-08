package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Reception;

public class ReceptionDao extends AbstractXmlEntityDao<Reception> {

    public ReceptionDao(OliveConnectDao store) {
        super(store, OliveConnectData::getReceptions, Reception.class, Reception::getIdReception);
    }
}
