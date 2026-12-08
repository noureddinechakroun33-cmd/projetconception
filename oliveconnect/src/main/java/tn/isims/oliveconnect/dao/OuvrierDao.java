package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Ouvrier;

public class OuvrierDao extends AbstractXmlEntityDao<Ouvrier> {

    public OuvrierDao(OliveConnectDao store) {
        super(store, OliveConnectData::getRessources, Ouvrier.class, Ouvrier::getIdRessource);
    }
}
