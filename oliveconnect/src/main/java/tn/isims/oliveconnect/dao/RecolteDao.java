package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Recolte;

public class RecolteDao extends AbstractXmlEntityDao<Recolte> {

    public RecolteDao(OliveConnectDao store) {
        super(store, OliveConnectData::getRecoltes, Recolte.class, Recolte::getIdRecolte);
    }
}
