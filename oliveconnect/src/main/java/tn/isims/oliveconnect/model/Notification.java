package tn.isims.oliveconnect.model;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
public class Notification {

    @XmlAttribute(required = true)
    @XmlID
    private String idNotification;

    @XmlElement(required = true)
    private String message;

    @XmlElement(required = true)
    private String dateEnvoi;

    private boolean lue;

    @XmlIDREF
    @XmlElement(required = true)
    private Utilisateur destinataireRef;

    @XmlIDREF
    @XmlElement
    private Verger vergerRef;

    public Notification() {}

    public Notification(String idNotification, String message, String dateEnvoi, boolean lue, Utilisateur destinataireRef) {
        this(idNotification, message, dateEnvoi, lue, destinataireRef, null);
    }

    public Notification(String idNotification, String message, String dateEnvoi, boolean lue,
                        Utilisateur destinataireRef, Verger vergerRef) {
        this.idNotification = idNotification;
        this.message = message;
        this.dateEnvoi = dateEnvoi;
        this.lue = lue;
        this.destinataireRef = destinataireRef;
        this.vergerRef = vergerRef;
    }

    public String getIdNotification() { return idNotification; }
    public void setIdNotification(String idNotification) { this.idNotification = idNotification; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(String dateEnvoi) { this.dateEnvoi = dateEnvoi; }

    public boolean isLue() { return lue; }
    public void setLue(boolean lue) { this.lue = lue; }

    public Utilisateur getDestinataireRef() { return destinataireRef; }
    public void setDestinataireRef(Utilisateur destinataireRef) { this.destinataireRef = destinataireRef; }

    public Verger getVergerRef() { return vergerRef; }
    public void setVergerRef(Verger vergerRef) { this.vergerRef = vergerRef; }
}
