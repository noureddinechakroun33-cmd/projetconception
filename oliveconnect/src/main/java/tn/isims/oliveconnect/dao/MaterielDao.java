package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.Materiel;
import tn.isims.oliveconnect.model.OliveConnectData;

public class MaterielDao extends AbstractXmlEntityDao<Materiel> {

    public MaterielDao(OliveConnectDao store) {
        super(store, OliveConnectData::getRessources, Materiel.class, Materiel::getIdRessource);
    }
}
