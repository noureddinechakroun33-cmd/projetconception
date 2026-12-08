package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Tournee;

public class TourneeDao extends AbstractXmlEntityDao<Tournee> {

    public TourneeDao(OliveConnectDao store) {
        super(store, OliveConnectData::getTournees, Tournee.class, Tournee::getIdTournee);
    }
}
