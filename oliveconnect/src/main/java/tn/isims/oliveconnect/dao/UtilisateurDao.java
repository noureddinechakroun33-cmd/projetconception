package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Utilisateur;

public class UtilisateurDao extends AbstractXmlEntityDao<Utilisateur> {

    public UtilisateurDao(OliveConnectDao store) {
        super(store, OliveConnectData::getUtilisateurs, Utilisateur.class, Utilisateur::getId);
    }
}
