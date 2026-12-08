package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.Benne;
import tn.isims.oliveconnect.model.OliveConnectData;

public class BenneDao extends AbstractXmlEntityDao<Benne> {

    public BenneDao(OliveConnectDao store) {
        super(store, OliveConnectData::getRessources, Benne.class, Benne::getIdRessource);
    }
}
