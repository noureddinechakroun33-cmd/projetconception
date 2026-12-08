package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.Notification;
import tn.isims.oliveconnect.model.OliveConnectData;

public class NotificationDao extends AbstractXmlEntityDao<Notification> {

    public NotificationDao(OliveConnectDao store) {
        super(store, OliveConnectData::getNotifications, Notification.class, Notification::getIdNotification);
    }
}
