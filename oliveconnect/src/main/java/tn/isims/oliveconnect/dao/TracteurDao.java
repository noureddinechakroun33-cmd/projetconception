package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Tracteur;

public class TracteurDao extends AbstractXmlEntityDao<Tracteur> {

    public TracteurDao(OliveConnectDao store) {
        super(store, OliveConnectData::getRessources, Tracteur.class, Tracteur::getIdRessource);
    }
}
