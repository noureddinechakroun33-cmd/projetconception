package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.EchangeXML;
import tn.isims.oliveconnect.model.OliveConnectData;

public class EchangeXMLDao extends AbstractXmlEntityDao<EchangeXML> {

    public EchangeXMLDao(OliveConnectDao store) {
        super(store, OliveConnectData::getEchangesXML, EchangeXML.class, EchangeXML::getIdEchange);
    }
}
