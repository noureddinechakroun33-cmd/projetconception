package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.Agriculteur;
import tn.isims.oliveconnect.model.OliveConnectData;

public class AgriculteurDao extends AbstractXmlEntityDao<Agriculteur> {

    public AgriculteurDao(OliveConnectDao store) {
        super(store, OliveConnectData::getUtilisateurs, Agriculteur.class, Agriculteur::getId);
    }
}
