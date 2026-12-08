# OliveConnect — Application Web MVC, JAXB, XSD & BaseX

Application web Maven (`war`) pour la gestion intelligente de la collecte des olives dans une coopérative oléicole (Sfax), conforme à la **Partie 3** du cahier des charges.

## 1. Prérequis & Configuration BaseX
1. **Java 21+** et **Maven 3.9+**.
2. **BaseX Server** démarré sur le port `1984` (base de données `oliveconnect` créée).
   - Configuration dans `src/main/resources/basex.properties` :
     ```properties
     basex.host=localhost
     basex.port=1984
     basex.user=admin
     basex.password=admin
     basex.database=oliveconnect
     basex.document=oliveconnect.xml
     ```
   - Au premier démarrage, si `oliveconnect.xml` n'existe pas dans la base `oliveconnect`, l'application l'initialise automatiquement avec `src/main/resources/samples/seed-oliveconnect.xml`.

## 2. Compilation, Tests & Lancement
```bash
cd oliveconnect
mvn test
mvn clean package
```
Pour Tomcat 10.1+, copier `target/oliveconnect.war` dans le dossier `webapps` de Tomcat, puis démarrer ou recharger Tomcat. L'application sera disponible à [http://localhost:8080/oliveconnect/](http://localhost:8080/oliveconnect/).

Pour un lancement local avec Jetty à la place de Tomcat : `mvn jetty:run` (port `8081`).

## 3. Architecture MVC
- **Models (`tn.isims.oliveconnect.model`)** : POJOs annotés JAXB (`@XmlRootElement`, `@XmlID`, `@XmlIDREF`, `@XmlSeeAlso`) fidèles au diagramme de classes UML.
- **XML & XSD (`tn.isims.oliveconnect.xml` & `src/main/resources/xsd/`)** :
  - `XmlService` : sérialisation/désérialisation JAXB et validation XSD avec rapport d'erreurs détaillé (ligne/colonne).
  - `SyncService` : logique partagée pour les scénarios d'import Météo/Maturité et Pressoir.
- **DAO (`tn.isims.oliveconnect.dao`)** :
  - `OliveConnectDao` gère le document XML partagé, BaseX et le mode de secours local ; `BaseXClient` gère le protocole BaseX.
  - `ModelDaos` expose un DAO dédié pour chaque entité métier persistée (`dao.models().vergers()`, `dao.models().utilisateurs()`, etc.). Chaque DAO fournit `findAll`, `findById`, `save` et `deleteById`, tout en validant et sauvegardant le document complet avec `oliveconnect.xsd`.
  - Les affectations étant imbriquées dans une tournée, `AffectationDao` effectue ses opérations avec l'identifiant de la tournée parente. Les modèles de synchronisation Météo/Pressoir ne sont pas des entités persistées et n'ont pas de DAO.
  - Les opérations métier qui modifient plusieurs collections peuvent continuer à charger puis sauvegarder l'agrégat avec `OliveConnectDao`, afin de conserver une seule écriture cohérente du document XML.
- **Controllers (`tn.isims.oliveconnect.servlet`)** : `AuthServlet`, `DashboardServlet`, `CooperativeServlet`, `XmlRestApiServlet`.
- **Views (`src/main/webapp/WEB-INF/jsp/`)** : `public.jsp` (Visiteur + carte Leaflet), `dashboard.jsp` (rôles coopérative).
- L'espace **Agriculteur** permet de gérer ses vergers, déclarer des récoltes et signaler des alertes. La planification des tournées de collecte reste gérée par la coopérative.

## 4. Correspondance UML ↔ XML / XSD
| Élément UML | Représentation XSD / JAXB | Exemple OliveConnect |
|---|---|---|
| Classe | `xs:complexType` | `VergerType`, `RecolteType`, `TourneeType` |
| Attribut / propriété | Attribut `xs:ID` / élément simple | `idVerger`, `superficie` (`xs:decimal`), `maturite` (`PourcentageType`) |
| Association | `xs:ID` / `xs:IDREF` (`@XmlID` / `@XmlIDREF`) | `Recolte.vergerRef` → `Verger`, `Affectation.ressourceRef` → `Ressource` |
| Composition | Imbrication hiérarchique | `Tournee` contient `<affectations><affectation .../></affectations>` |
| Héritage | `xs:extension` (`@XmlSeeAlso`) | `Agriculteur` → `Utilisateur` ; `Ouvrier`, `Tracteur`, `Benne`, `Materiel` → `Ressource` |
| Énumération | `xs:simpleType` + `xs:enumeration` | `StatutRecolteEnum`, `StatutAlerteEnum`, `TypeRecolteEnum`, `RoleUtilisateurEnum` |
| Cardinalité | `minOccurs` / `maxOccurs` | `Tournee` : `1..*` `Affectation` et `1..*` `recolteRef` |

## 5. Services REST XML
`GET /api/xml/vergers`, `GET /api/xml/tournees`, `POST /api/xml/sync-meteo` et `POST /api/xml/sync-pressoir`.

Depuis l'onglet administrateur **Échanges XML**, les documents peuvent être validés seuls ou importés après validation XSD. L'import `POST /api/xml/admin/import-referentiels` ajoute les nouveaux vergers associés à un agriculteur existant et les nouvelles ressources; les IDs déjà présents sont ignorés et un propriétaire inconnu est signalé. `POST /api/xml/admin/sync-meteo` met ensuite à jour la maturité des vergers référencés dans le flux. `POST /api/xml/admin/sync-pressoir` synchronise les pressoirs et réceptions.

Depuis **Échanges XML**, l'administrateur peut aussi choisir **Ressources seulement** pour importer uniquement les ressources d'un document `oliveconnect.xsd`, avec `POST /api/xml/admin/import-ressources`; la validation seule utilise `POST /api/xml/admin/validate-ressources`. Toutes les opérations XML de l'interface d'administration nécessitent une session `ADMIN`. Les ressources restent consultables et gérables par le Responsable Logistique depuis **Ressources & Calendrier**, mais celui-ci ne peut pas effectuer d'échanges XML. Les validations seules de l'administrateur sont `POST /api/xml/admin/validate-oliveconnect`, `/validate-meteo` et `/validate-pressoir`. L'export complet est disponible via `GET /api/xml/admin/export/all`. Les imports et validations sont inscrits dans l'historique des échanges. Les endpoints non préfixés utilisés par les systèmes externes restent inchangés.
