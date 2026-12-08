package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Verger;

public class VergerDao extends AbstractXmlEntityDao<Verger> {

    public VergerDao(OliveConnectDao store) {
        super(store, OliveConnectData::getVergers, Verger.class, Verger::getIdVerger);
    }
}
