package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.Pressoir;

public class PressoirDao extends AbstractXmlEntityDao<Pressoir> {

    public PressoirDao(OliveConnectDao store) {
        super(store, OliveConnectData::getPressoirs, Pressoir.class, Pressoir::getIdPressoir);
    }
}
