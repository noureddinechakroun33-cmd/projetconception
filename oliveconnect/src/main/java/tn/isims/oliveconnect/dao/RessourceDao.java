package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Ressource;

public class RessourceDao extends AbstractXmlEntityDao<Ressource> {

    public RessourceDao(OliveConnectDao store) {
        super(store, OliveConnectData::getRessources, Ressource.class, Ressource::getIdRessource);
    }
}
