package tn.isims.oliveconnect.dao;

import java.util.Objects;

public final class ModelDaos {

    private final UtilisateurDao utilisateurs;
    private final AgriculteurDao agriculteurs;
    private final DemandeInscriptionDao demandesInscription;
    private final VergerDao vergers;
    private final AlerteDao alertes;
    private final RecolteDao recoltes;
    private final RessourceDao ressources;
    private final OuvrierDao ouvriers;
    private final TracteurDao tracteurs;
    private final BenneDao bennes;
    private final MaterielDao materiels;
    private final TourneeDao tournees;
    private final AffectationDao affectations;
    private final PressoirDao pressoirs;
    private final ReceptionDao receptions;
    private final NotificationDao notifications;
    private final EchangeXMLDao echangesXML;

    public ModelDaos(OliveConnectDao store) {
        Objects.requireNonNull(store, "store");
        utilisateurs = new UtilisateurDao(store);
        agriculteurs = new AgriculteurDao(store);
        demandesInscription = new DemandeInscriptionDao(store);
        vergers = new VergerDao(store);
        alertes = new AlerteDao(store);
        recoltes = new RecolteDao(store);
        ressources = new RessourceDao(store);
        ouvriers = new OuvrierDao(store);
        tracteurs = new TracteurDao(store);
        bennes = new BenneDao(store);
        materiels = new MaterielDao(store);
        tournees = new TourneeDao(store);
        affectations = new AffectationDao(tournees);
        pressoirs = new PressoirDao(store);
        receptions = new ReceptionDao(store);
        notifications = new NotificationDao(store);
        echangesXML = new EchangeXMLDao(store);
    }

    public UtilisateurDao utilisateurs() { return utilisateurs; }
    public AgriculteurDao agriculteurs() { return agriculteurs; }
    public DemandeInscriptionDao demandesInscription() { return demandesInscription; }
    public VergerDao vergers() { return vergers; }
    public AlerteDao alertes() { return alertes; }
    public RecolteDao recoltes() { return recoltes; }
    public RessourceDao ressources() { return ressources; }
    public OuvrierDao ouvriers() { return ouvriers; }
    public TracteurDao tracteurs() { return tracteurs; }
    public BenneDao bennes() { return bennes; }
    public MaterielDao materiels() { return materiels; }
    public TourneeDao tournees() { return tournees; }
    public AffectationDao affectations() { return affectations; }
    public PressoirDao pressoirs() { return pressoirs; }
    public ReceptionDao receptions() { return receptions; }
    public NotificationDao notifications() { return notifications; }
    public EchangeXMLDao echangesXML() { return echangesXML; }
}
