<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Tableau de bord — OliveConnect</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.css" rel="stylesheet">
    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/oliveconnect.css?v=2026-12-08-1"/>
</head>
<body>
<%@ include file="fragments/navbar.jspf" %>
<c:set var="role" value="${sessionScope.currentUser.role}"/>

<div class="container-fluid px-4 py-4">
    <%@ include file="fragments/alerts.jspf" %>

    <!-- Navigation par onglets selon le rôle -->
    <ul class="nav nav-pills mb-4 gap-2 flex-wrap">
        <li class="nav-item">
            <a class="nav-link ${activeTab == 'overview' ? 'active' : ''}" href="?tab=overview">
                <i class="bi bi-speedometer2 me-1"></i>Vue d'ensemble
            </a>
        </li>
        <c:if test="${role == 'AGRICULTEUR' || role == 'RESPONSABLE_COLLECTE'}">
            <li class="nav-item">
                <a class="nav-link ${activeTab == 'vergers' ? 'active' : ''}" href="?tab=vergers">
                    <i class="bi bi-geo-alt me-1"></i>${role == 'AGRICULTEUR' ? 'Mes Vergers & Alertes' : 'Vergers & Alertes'} (${visibleVergers.size()} / ${visibleAlertes.size()})
                </a>
            </li>
        </c:if>
        <c:if test="${role == 'AGRICULTEUR' || role == 'RESPONSABLE_COLLECTE' || role == 'CHEF_EQUIPE'}">
            <li class="nav-item">
                <a class="nav-link ${activeTab == 'recoltes' ? 'active' : ''}" href="?tab=recoltes">
                    <i class="bi bi-truck me-1"></i>${role == 'AGRICULTEUR' ? 'Mes Récoltes & Suivi' : role == 'CHEF_EQUIPE' ? 'Suivi des Tournées' : 'Récoltes & Tournées'}
                </a>
            </li>
        </c:if>
        <c:if test="${role == 'AGRICULTEUR'}">
            <li class="nav-item">
                <a class="nav-link ${activeTab == 'notifications' ? 'active' : ''}" href="?tab=notifications">
                    <i class="bi bi-bell me-1"></i>Notifications
                    <span class="badge ${notificationsNonLues > 0 ? 'bg-danger' : 'bg-secondary'} ms-1">${notificationsNonLues}</span>
                </a>
            </li>
        </c:if>
        <c:if test="${role == 'RESPONSABLE_LOGISTIQUE' || role == 'RESPONSABLE_PRESSOIR'}">
            <li class="nav-item">
                <a class="nav-link ${activeTab == 'ressources' ? 'active' : ''}" href="?tab=ressources">
                    <i class="bi bi-tools me-1"></i>${role == 'RESPONSABLE_LOGISTIQUE' ? 'Ressources & Calendrier' : 'Pressoirs & Réceptions'}
                </a>
            </li>
        </c:if>
        <c:if test="${role == 'ADMIN'}">
            <li class="nav-item">
                <a class="nav-link ${activeTab == 'admin' ? 'active' : ''}" href="?tab=admin">
                    <i class="bi bi-people me-1"></i>Comptes &amp; Demandes
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${activeTab == 'notifications' ? 'active' : ''}" href="?tab=notifications">
                    <i class="bi bi-bell me-1"></i>Notifications
                    <span class="badge ${notificationsNonLues > 0 ? 'bg-danger' : 'bg-secondary'} ms-1">${notificationsNonLues}</span>
                </a>
            </li>
            <li class="nav-item">
                <a class="nav-link ${activeTab == 'xml' ? 'active' : ''}" href="?tab=xml">
                    <i class="bi bi-arrow-left-right me-1"></i>Échanges XML
                </a>
            </li>
        </c:if>
    </ul>

    <!-- TAB 1: OVERVIEW -->
    <c:if test="${activeTab == 'overview'}">
        <div class="row g-3 mb-4">
            <div class="col-md-3 col-6">
                <div class="card card-olive kpi-card p-3">
                    <div class="small text-muted">${role == 'AGRICULTEUR' ? 'Mes vergers' : 'Vergers coopérative'}</div>
                    <div class="fs-3 fw-bold text-success">${visibleVergers.size()}</div>
                </div>
            </div>
            <div class="col-md-3 col-6">
                <div class="card card-olive kpi-card kpi-gold p-3">
                    <div class="small text-muted">Récolte réalisée / estimée</div>
                    <div class="fs-4 fw-bold">${totalRecolteKg} <span class="fs-6 text-muted">/ ${totalEstimeKg} kg</span></div>
                </div>
            </div>
            <div class="col-md-3 col-6">
                <div class="card card-olive kpi-card p-3">
                    <c:choose>
                        <c:when test="${role == 'RESPONSABLE_LOGISTIQUE'}">
                            <a class="text-decoration-none" href="?tab=ressources">
                                <div class="small text-muted">Demandes de ressources à valider</div>
                                <div class="fs-3 fw-bold text-warning">${demandesRessourcesEnAttente}</div>
                            </a>
                        </c:when>
                        <c:otherwise>
                            <div class="small text-muted">Alertes actives</div>
                            <div class="fs-3 fw-bold text-danger">${alertesOuvertes}</div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
            <div class="col-md-3 col-6">
                <div class="card card-olive kpi-card kpi-gold p-3">
                    <c:choose>
                        <c:when test="${role == 'AGRICULTEUR'}">
                            <div class="small text-muted">Notifications non lues</div>
                            <a class="text-decoration-none" href="?tab=notifications">
                                <div class="fs-4 fw-bold text-primary">${notificationsNonLues}</div>
                                <span class="small text-muted">Consulter les mises à jour</span>
                            </a>
                        </c:when>
                        <c:when test="${role == 'RESPONSABLE_LOGISTIQUE'}">
                            <a class="text-decoration-none" href="?tab=ressources">
                                <div class="small text-muted">Notifications non lues</div>
                                <div class="fs-4 fw-bold text-primary">${notificationsNonLues}</div>
                                <span class="small text-muted">Messages sur les ressources</span>
                            </a>
                        </c:when>
                        <c:otherwise>
                            <div class="small text-muted">Capacité pressoirs dispo.</div>
                            <div class="fs-4 fw-bold text-primary">${capacitePressoirs} kg</div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </div>

        <div class="row g-4">
            <div class="col-lg-8">
                <div class="card card-olive p-3">
                    <h5 class="fw-bold mb-3"><i class="bi bi-map me-2 text-success"></i>Carte en temps réel des vergers</h5>
                    <div id="dashMap" class="map-container"></div>
                    <c:if test="${role == 'AGRICULTEUR' && visibleVergersGeolocalises.size() < visibleVergers.size()}">
                        <p class="small text-muted mt-2 mb-0">Les vergers sans coordonnées GPS ne sont pas placés sur la carte. Ajoutez leurs coordonnées dans « Modifier le verger ».</p>
                    </c:if>
                </div>
            </div>
            <div class="col-lg-4">
                <div class="card card-olive p-3 h-100">
                    <div class="d-flex justify-content-between align-items-center mb-3 gap-2">
                        <h5 class="fw-bold mb-0"><i class="bi bi-bell me-2 text-warning"></i>Mes notifications</h5>
                        <c:if test="${role == 'AGRICULTEUR'}">
                            <a class="btn btn-sm btn-outline-olive" href="?tab=notifications">Voir tout (${mesNotifications.size()})</a>
                        </c:if>
                        <c:if test="${role == 'RESPONSABLE_LOGISTIQUE'}">
                            <a class="btn btn-sm btn-outline-olive" href="?tab=ressources">Voir les demandes</a>
                        </c:if>
                        <c:if test="${role == 'RESPONSABLE_COLLECTE'}">
                            <a class="btn btn-sm btn-outline-olive" href="?tab=recoltes">Voir les tournées</a>
                        </c:if>
                    </div>
                    <c:if test="${empty mesNotifications}">
                        <p class="text-muted small">Aucune notification pour votre profil.</p>
                    </c:if>
                    <div class="list-group list-group-flush">
                        <c:forEach var="n" items="${mesNotifications}">
                            <div class="list-group-item px-0 d-flex justify-content-between align-items-start gap-2">
                                <div>
                                    <div class="small ${n.lue ? 'text-muted' : 'fw-semibold'}">${n.message}</div>
                                    <div class="text-muted" style="font-size: 0.72rem;">${n.dateEnvoi}</div>
                                </div>
                                <c:if test="${!n.lue}">
                                    <form method="post" action="${pageContext.request.contextPath}/app" class="m-0">
                                        <input type="hidden" name="action" value="markNotifRead"/>
                                        <input type="hidden" name="tab" value="overview"/>
                                        <input type="hidden" name="idNotification" value="${n.idNotification}"/>
                                        <button class="btn btn-sm btn-outline-success py-0 px-2" title="Marquer comme lue" aria-label="Marquer comme lue">
                                            <i class="bi bi-check2" aria-hidden="true"></i>
                                        </button>
                                    </form>
                                </c:if>
                            </div>
                        </c:forEach>
                    </div>
                </div>
            </div>
        </div>
    </c:if>

    <c:if test="${activeTab == 'notifications' && (role == 'AGRICULTEUR' || role == 'ADMIN')}">
        <section class="card card-olive p-3" aria-labelledby="notifications-title">
            <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
                <h4 id="notifications-title" class="fw-bold mb-0">
                    <i class="bi bi-bell me-2 text-warning" aria-hidden="true"></i>${role == 'ADMIN' ? 'Notifications administrateur' : 'Notifications de la coopérative'}
                </h4>
                <span class="badge ${notificationsNonLues > 0 ? 'bg-danger' : 'bg-success'}">
                    ${notificationsNonLues} non lue(s)
                </span>
            </div>
            <c:if test="${empty mesNotifications}">
                <p class="text-muted mb-0">${role == 'ADMIN' ? 'Aucune notification pour le moment.' : "Aucune mise à jour pour le moment. Les changements de statut, d'alerte et d'avancement apparaîtront ici."}</p>
            </c:if>
            <div class="list-group list-group-flush">
                <c:forEach var="n" items="${mesNotifications}">
                    <div class="list-group-item px-0 d-flex justify-content-between align-items-start gap-3">
                        <div>
                            <div class="${n.lue ? 'text-muted' : 'fw-semibold'}">${n.message}</div>
                            <time class="text-muted small">${n.dateEnvoi}</time>
                        </div>
                        <c:if test="${!n.lue}">
                            <form method="post" action="${pageContext.request.contextPath}/app" class="m-0">
                                <input type="hidden" name="action" value="markNotifRead"/>
                                <input type="hidden" name="tab" value="notifications"/>
                                <input type="hidden" name="idNotification" value="${n.idNotification}"/>
                                <button class="btn btn-sm btn-outline-success text-nowrap" type="submit">
                                    <i class="bi bi-check2 me-1" aria-hidden="true"></i>Marquer lue
                                </button>
                            </form>
                        </c:if>
                    </div>
                </c:forEach>
            </div>
        </section>
    </c:if>

    <!-- TAB 2: VERGERS & ALERTES -->
    <c:if test="${activeTab == 'vergers' && (role == 'AGRICULTEUR' || role == 'RESPONSABLE_COLLECTE')}">
        <div class="row g-4">
            <div class="col-lg-7">
                <div class="card card-olive p-3 mb-4">
                    <h5 class="fw-bold mb-3"><i class="bi bi-tree me-2 text-success"></i>${role == 'AGRICULTEUR' ? 'Mes Vergers' : 'Tous les Vergers'}</h5>
                    <div class="table-responsive">
                        <table class="table table-sm table-hover align-middle">
                            <thead class="table-light">
                            <tr><th>ID</th><th>Nom</th><th>Variété</th><th>Surface</th><th>Maturité</th><th>Statut récolte</th><th>Propriétaire</th>
                                <c:if test="${role == 'AGRICULTEUR'}"><th>Actions</th></c:if>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="v" items="${visibleVergers}">
                                <tr>
                                    <td><span class="badge bg-dark">${v.idVerger}</span></td>
                                    <td class="fw-semibold">${v.nom}<div class="small text-muted">${v.localisation}</div></td>
                                    <td>${v.variete}</td>
                                    <td>${v.superficie} ha</td>
                                    <td><span class="badge ${v.maturite >= 85 ? 'bg-danger' : 'bg-success'}">${v.maturite}%</span></td>
                                    <c:set var="statutRecolteVerger" value="${statutRecolteParVerger[v.idVerger]}"/>
                                    <td>
                                        <span class="badge ${statutRecolteVerger == 'Déjà récolté' ? 'bg-success' : (statutRecolteVerger == 'Non récolté' ? 'bg-secondary' : 'bg-primary')}">
                                            ${statutRecolteVerger}
                                        </span>
                                    </td>
                                    <td class="small">${v.proprietaireRef.nomComplet}</td>
                                    <c:if test="${role == 'AGRICULTEUR'}">
                                        <td>
                                            <div class="d-flex gap-1">
                                                <button type="button" class="btn btn-sm btn-outline-olive py-0 px-2"
                                                        onclick="openEditVerger('${v.idVerger}', '${v.nom}', '${v.superficie}', '${v.localisation}', '${v.variete}', '${v.maturite}', '${v.latitude}', '${v.longitude}')"
                                                        title="Modifier"><i class="bi bi-pencil"></i></button>
                                                <form method="post" action="${pageContext.request.contextPath}/app" class="m-0"
                                                      onsubmit="return confirm('Supprimer ce verger ainsi que ses alertes et récoltes ? Les tournées sans récoltes et leurs réceptions seront aussi supprimées. Cette action est définitive.');">
                                                    <input type="hidden" name="action" value="deleteVerger"/>
                                                    <input type="hidden" name="tab" value="vergers"/>
                                                    <input type="hidden" name="vergerId" value="${v.idVerger}"/>
                                                    <button class="btn btn-sm btn-outline-danger py-0 px-2" type="submit" title="Supprimer"><i class="bi bi-trash"></i></button>
                                                </form>
                                            </div>
                                        </td>
                                    </c:if>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>

                <div class="card card-olive p-3">
                    <h5 class="fw-bold mb-3"><i class="bi bi-exclamation-triangle me-2 text-danger"></i>Alertes Terrain</h5>
                    <div class="table-responsive">
                        <table class="table table-sm table-hover align-middle">
                            <thead class="table-light">
                            <tr><th>ID</th><th>Verger</th><th>Type</th><th>Description</th><th>Statut</th>
                                <c:if test="${role == 'AGRICULTEUR'}"><th>Position GPS</th></c:if>
                <c:if test="${role == 'RESPONSABLE_COLLECTE'}"><th>Traiter</th></c:if>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="a" items="${visibleAlertes}">
                                <tr>
                                    <td><span class="badge bg-secondary">${a.idAlerte}</span></td>
                                    <td class="small fw-semibold">${a.vergerRef.nom}</td>
                                    <td><span class="badge bg-warning text-dark">${a.type}</span></td>
                                    <td class="small">${a.description}</td>
                                    <td><span class="badge bg-info text-dark">${a.statut}</span></td>
                                    <c:if test="${role == 'AGRICULTEUR'}">
                                        <td class="small">
                                            <c:choose>
                                                <c:when test="${a.vergerRef.latitude != null && a.vergerRef.longitude != null}">
                                                    <a href="https://www.openstreetmap.org/?mlat=${a.vergerRef.latitude}&amp;mlon=${a.vergerRef.longitude}#map=16/${a.vergerRef.latitude}/${a.vergerRef.longitude}"
                                                       target="_blank" rel="noopener noreferrer">
                                                        <i class="bi bi-geo-alt me-1" aria-hidden="true"></i>Ouvrir la carte
                                                    </a>
                                                    <div class="text-muted">${a.vergerRef.latitude}, ${a.vergerRef.longitude}</div>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="text-muted">GPS du verger manquant</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                    </c:if>
                <c:if test="${role == 'RESPONSABLE_COLLECTE'}">
                                        <td>
                        <div class="d-flex flex-column gap-1">
                                            <form method="post" action="${pageContext.request.contextPath}/app" class="d-flex gap-1 m-0">
                                                <input type="hidden" name="action" value="updateAlerteStatut"/>
                                                <input type="hidden" name="tab" value="vergers"/>
                                                <input type="hidden" name="alerteId" value="${a.idAlerte}"/>
                                                <select name="statut" class="form-select form-select-sm" style="width:130px;">
                                                    <option value="En cours de traitement">En cours</option>
                                                    <option value="En attente de complément">Complément</option>
                                                    <option value="Traitée">Traitée</option>
                                                    <option value="Classée sans suite">Classée</option>
                                                </select>
                                                <button class="btn btn-sm btn-outline-olive" type="submit">OK</button>
                                            </form>
                                            <c:if test="${a.type == 'maturité optimale' && alertesPlanifiables[a.idAlerte]}">
                                                <a class="btn btn-sm btn-outline-success"
                                                   href="${pageContext.request.contextPath}/dashboard?tab=recoltes&amp;alerteTourneeId=${a.idAlerte}#planifier-tournee">
                                                    Planifier une tournée
                                                </a>
                                            </c:if>
                                            </div>
                                        </td>
                                    </c:if>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <div class="col-lg-5">
                <c:if test="${role == 'AGRICULTEUR'}">
                    <div class="card card-olive p-3 mb-4">
                        <h5 class="fw-bold mb-3"><i class="bi bi-bell-fill me-2 text-danger"></i>Signaler la maturité ou un problème</h5>
                        <p class="small text-muted">Le signalement est envoyé à la coopérative avec la position GPS du verger.</p>
                        <form method="post" action="${pageContext.request.contextPath}/app">
                            <input type="hidden" name="action" value="addAlerte"/>
                            <input type="hidden" name="tab" value="vergers"/>
                            <div class="mb-2">
                                <label class="form-label small fw-semibold">Verger concerné</label>
                                <select name="vergerId" class="form-select form-select-sm" required>
                                    <c:forEach var="v" items="${visibleVergers}">
                                        <option value="${v.idVerger}" ${v.latitude == null || v.longitude == null ? 'disabled' : ''}>
                                            ${v.nom} — ${v.localisation}
                                            <c:choose>
                                                <c:when test="${v.latitude != null && v.longitude != null}"> (GPS ${v.latitude}, ${v.longitude})</c:when>
                                                <c:otherwise> (GPS non renseigné)</c:otherwise>
                                            </c:choose>
                                        </option>
                                    </c:forEach>
                                </select>
                                <div class="form-text">Les vergers sans GPS sont désactivés. Ajoutez leurs coordonnées dans « Modifier le verger » avant le signalement.</div>
                            </div>
                            <div class="mb-2">
                                <label class="form-label small fw-semibold">Type d'alerte</label>
                                <select name="type" class="form-select form-select-sm" required>
                                    <option value="maturité optimale">Maturité optimale</option>
                                    <option value="pluie">Pluie / Intempéries</option>
                                    <option value="ravageurs">Ravageurs</option>
                                    <option value="autre">Autre</option>
                                </select>
                            </div>
                            <div class="mb-3">
                                <label class="form-label small fw-semibold">Description</label>
                                <textarea name="description" class="form-control form-control-sm" rows="2" required placeholder="Détails terrain..."></textarea>
                            </div>
                            <button type="submit" class="btn btn-danger btn-sm w-100 fw-semibold">Envoyer l'alerte</button>
                        </form>
                    </div>

                    <div class="card card-olive p-3">
                        <h5 class="fw-bold mb-3"><i class="bi bi-plus-circle me-2 text-success"></i>Ajouter un verger</h5>
                        <form method="post" action="${pageContext.request.contextPath}/app">
                            <input type="hidden" name="action" value="addVerger"/>
                            <input type="hidden" name="tab" value="vergers"/>
                            <div class="mb-2"><input type="text" name="nom" class="form-control form-control-sm" placeholder="Nom du verger" required></div>
                            <div class="row g-2 mb-2">
                                <div class="col"><input type="number" step="0.1" name="superficie" class="form-control form-control-sm" placeholder="Superficie (ha)" required></div>
                                <div class="col"><input type="number" step="0.1" min="0" max="100" name="maturite" class="form-control form-control-sm" placeholder="Maturité (%)" required></div>
                            </div>
                            <div class="mb-2"><input type="text" name="variete" class="form-control form-control-sm" placeholder="Variété (Chemlali, Chetoui...)" required></div>
                            <div class="mb-2"><input type="text" name="localisation" class="form-control form-control-sm" placeholder="Localisation (ex: Sfax)" required></div>
                            <div class="row g-2 mb-3">
                                <div class="col"><input type="number" step="any" min="-90" max="90" id="latInput" name="latitude" class="form-control form-control-sm" placeholder="Latitude"></div>
                                <div class="col"><input type="number" step="any" min="-180" max="180" id="lngInput" name="longitude" class="form-control form-control-sm" placeholder="Longitude"></div>
                                <div class="col-auto">
                                    <button type="button" class="btn btn-sm btn-outline-secondary" onclick="detectGps()" title="Géolocalisation auto">
                                        <i class="bi bi-crosshair"></i>
                                    </button>
                                </div>
                            </div>
                            <button type="submit" class="btn btn-olive btn-sm w-100 fw-semibold">Enregistrer le verger</button>
                        </form>
                    </div>
                </c:if>
            </div>
        </div>
    </c:if>

    <!-- TAB 3: RECOLTES & TOURNEES -->
    <c:if test="${activeTab == 'recoltes' && (role == 'AGRICULTEUR' || role == 'RESPONSABLE_COLLECTE' || role == 'CHEF_EQUIPE')}">
        <div class="row g-4">
            <div class="col-lg-8">
                <div class="card card-olive p-3 mb-4">
                    <h5 class="fw-bold mb-3"><i class="bi bi-basket me-2 text-success"></i>${role == 'AGRICULTEUR' ? 'Mes Récoltes' : 'Demandes de Récolte'}</h5>
                    <div class="table-responsive">
                        <table class="table table-sm table-hover align-middle">
                            <thead class="table-light">
                            <tr>
                                <th>ID</th><th>Verger</th><th>Type</th><th>Estimée / Récoltée</th><th>Statut</th>
                                <c:if test="${role == 'AGRICULTEUR'}"><th>Avancement de la collecte</th></c:if>
                                <c:if test="${role == 'AGRICULTEUR' || role == 'RESPONSABLE_COLLECTE'}">
                                    <th>${role == 'RESPONSABLE_COLLECTE' ? 'Décision' : 'Actions'}</th>
                                </c:if>
                            </tr>
                            </thead>
                            <tbody>
                            <c:forEach var="r" items="${visibleRecoltes}">
                                <tr>
                                    <td><span class="badge bg-dark">${r.idRecolte}</span></td>
                                    <td class="small fw-semibold">${r.vergerRef.nom}</td>
                                    <td><span class="badge ${r.type == 'urgente' ? 'bg-danger' : 'bg-secondary'}">${r.type}</span></td>
                                    <td class="small">${r.quantiteEstimee} / <strong>${r.quantiteRecoltee} kg</strong></td>
                                    <td><span class="badge ${r.statut == 'Refusée' ? 'bg-danger' : 'bg-primary'}">${r.statut}</span></td>
                                    <c:if test="${role == 'AGRICULTEUR'}">
                                        <td>
                                            <c:set var="recolteTournee" value="${tourneeParRecolte[r.idRecolte]}"/>
                                            <c:choose>
                                                <c:when test="${not empty recolteTournee}">
                                                    <div class="progress" style="height:16px; min-width:110px;"
                                                         role="progressbar" aria-label="Avancement de la tournée ${recolteTournee.idTournee}"
                                                         aria-valuenow="${recolteTournee.avancement}" aria-valuemin="0" aria-valuemax="100">
                                                        <div class="progress-bar bg-success" style="width:${recolteTournee.avancement}%">
                                                            ${recolteTournee.avancement}%
                                                        </div>
                                                    </div>
                                                    <span class="small text-muted">Tournée ${recolteTournee.idTournee} · ${recolteTournee.statut}</span>
                                                </c:when>
                                                <c:otherwise>
                                                    <span class="small text-muted">En attente de planification</span>
                                                </c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <c:if test="${recoltesModifiables[r.idRecolte]}">
                                                <div class="d-flex gap-1">
                                                    <button type="button" class="btn btn-sm btn-outline-olive py-0 px-2"
                                                            onclick="openEditRecolte('${r.idRecolte}', '${r.type}', '${r.quantiteEstimee}')">
                                                        <i class="bi bi-pencil" aria-hidden="true"></i> Modifier
                                                    </button>
                                                    <form method="post" action="${pageContext.request.contextPath}/app" class="m-0"
                                                          onsubmit="return confirm('Annuler cette récolte ? Si elle est la dernière d’une tournée planifiée, la tournée sera annulée aussi.');">
                                                        <input type="hidden" name="action" value="cancelRecolte"/>
                                                        <input type="hidden" name="tab" value="recoltes"/>
                                                        <input type="hidden" name="recolteId" value="${r.idRecolte}"/>
                                                        <button type="submit" class="btn btn-sm btn-outline-danger py-0 px-2">Annuler</button>
                                                    </form>
                                                </div>
                                            </c:if>
                                        </td>
                                    </c:if>
                                    <c:if test="${role == 'RESPONSABLE_COLLECTE'}">
                                        <td>
                                            <c:if test="${r.statut == 'En attente'}">
                                                <div class="d-flex gap-1">
                                                    <form method="post" action="${pageContext.request.contextPath}/app" class="m-0">
                                                        <input type="hidden" name="action" value="updateRecolteStatut"/>
                                                        <input type="hidden" name="tab" value="recoltes"/>
                                                        <input type="hidden" name="recolteId" value="${r.idRecolte}"/>
                                                        <input type="hidden" name="statut" value="Validée"/>
                                                        <button class="btn btn-sm btn-outline-success" type="submit">Valider</button>
                                                    </form>
                                                    <form method="post" action="${pageContext.request.contextPath}/app" class="m-0">
                                                        <input type="hidden" name="action" value="updateRecolteStatut"/>
                                                        <input type="hidden" name="tab" value="recoltes"/>
                                                        <input type="hidden" name="recolteId" value="${r.idRecolte}"/>
                                                        <input type="hidden" name="statut" value="Refusée"/>
                                                        <button class="btn btn-sm btn-outline-danger" type="submit">Refuser</button>
                                                    </form>
                                                </div>
                                            </c:if>
                                        </td>
                                    </c:if>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>

                <c:if test="${role != 'AGRICULTEUR'}">
                <div class="card card-olive p-3">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0"><i class="bi bi-truck me-2 text-success"></i>Tournées &amp; Affectations</h5>
                        <span class="tournee-count small text-muted">${data.tournees.size()} tournée(s)</span>
                    </div>
                    <div class="tournees-list">
                        <c:choose>
                            <c:when test="${empty data.tournees}">
                                <div class="tournee-empty">
                                    <i class="bi bi-signpost-split fs-4 d-block mb-2"></i>
                                    Aucune tournée enregistrée.
                                </div>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="t" items="${data.tournees}">
                                    <article class="tournee-card">
                                        <header class="tournee-card-header">
                                            <div class="tournee-id">${t.idTournee}</div>
                                            <div class="tournee-period">
                                                <span class="tournee-meta-label">Période</span>
                                                <span class="tournee-meta-value">${t.dateDebut} → ${t.dateFin}</span>
                                            </div>
                                            <div class="tournee-supervisor">
                                                <span class="tournee-meta-label">Superviseur</span>
                                                <span class="tournee-meta-value">${t.superviseurRef.nomComplet}</span>
                                            </div>
                                            <span class="tournee-status ${t.statut == 'Terminée' ? 'status-terminee' : (t.statut == 'En cours' ? 'status-en-cours' : (t.statut == 'Annulée' ? 'status-annulee' : ''))}">
                                                ${t.statut}
                                            </span>
                                        </header>
                                        <div class="tournee-card-body">
                                            <div class="tournee-assignments">
                                                <c:if test="${t.alerteRef != null}">
                                                    <div class="small mb-2">
                                                        <span class="badge bg-warning-subtle text-dark border">
                                                            Alerte ${t.alerteRef.idAlerte} — ${t.alerteRef.vergerRef.nom}
                                                        </span>
                                                    </div>
                                                </c:if>
                                                <c:if test="${not empty t.recoltes}">
                                                    <div class="d-flex flex-wrap gap-1 mb-2">
                                                        <c:forEach var="rec" items="${t.recoltes}">
                                                            <span class="badge bg-light text-dark border">${rec.idRecolte}</span>
                                                        </c:forEach>
                                                    </div>
                                                </c:if>
                                                <c:choose>
                                                    <c:when test="${empty t.affectations}">
                                                        <div class="small text-muted py-2">Aucune affectation enregistrée.</div>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <c:forEach var="af" items="${t.affectations}">
                                                            <div class="assignment-row">
                                                                <div class="assignment-resource">
                                                                    <span class="assignment-resource-icon"><i class="bi bi-tools" aria-hidden="true"></i></span>
                                                                    <div>
                                                                        <div class="assignment-resource-name">${af.ressourceRef.nom}</div>
                                                                        <span class="assignment-status">${af.idAffectation} · ${af.statut}</span>
                                                                    </div>
                                                                </div>
                                                                <div class="assignment-actions">
                                                                    <c:if test="${role == 'RESPONSABLE_COLLECTE'}">
                                                                        <details>
                                                                            <summary>
                                                                                <c:choose>
                                                                                    <c:when test="${af.statut == 'Modification proposée'}">Proposition à confirmer (${af.messages.size()})</c:when>
                                                                                    <c:when test="${af.statut == 'Modification demandée'}">Remplacement en attente (${af.messages.size()})</c:when>
                                                                                    <c:when test="${af.statut == 'Suppression demandée'}">Retrait en attente (${af.messages.size()})</c:when>
                                                                                    <c:otherwise>Échanges avec la logistique (${af.messages.size()})</c:otherwise>
                                                                                </c:choose>
                                                                            </summary>
                                                                            <div class="assignment-details">
                                                                                <c:if test="${af.statut == 'Modification demandée'}">
                                                                                    <p class="small text-muted mt-2 mb-2">
                                                                                        Remplacement demandé : <c:out value="${af.ressourceProposeeRef.nom}"/>.
                                                                                    </p>
                                                                                </c:if>
                                                                                <c:if test="${af.statut == 'Suppression demandée'}">
                                                                                    <p class="small text-muted mt-2 mb-2">Le retrait peut être effectué directement avec le bouton ci-dessous.</p>
                                                                                </c:if>
                                                                                <c:if test="${af.statut == 'Modification proposée'}">
                                                                                    <div class="small text-muted mt-2 mb-2">
                                                                                        Proposition : <c:if test="${not empty af.ressourceProposeeRef}"><c:out value="${af.ressourceProposeeRef.nom}"/>, </c:if>
                                                                                        <c:out value="${af.dateDebutProposee}"/> → <c:out value="${af.dateFinProposee}"/>
                                                                                    </div>
                                                                                    <form method="post" action="${pageContext.request.contextPath}/app" class="mb-2">
                                                                                        <input type="hidden" name="action" value="confirmAffectationProposal"/>
                                                                                        <input type="hidden" name="tab" value="recoltes"/>
                                                                                        <input type="hidden" name="affectationId" value="${af.idAffectation}"/>
                                                                                        <input type="text" name="message" maxlength="2000" class="form-control form-control-sm mb-2"
                                                                                               placeholder="Votre commentaire (facultatif)"/>
                                                                                        <div class="d-flex gap-2">
                                                                                            <button class="btn btn-sm btn-outline-success" name="decision" value="confirm" type="submit">Confirmer</button>
                                                                                            <button class="btn btn-sm btn-outline-danger" name="decision" value="decline" type="submit">Refuser</button>
                                                                                        </div>
                                                                                    </form>
                                                                                </c:if>
                                                                                <c:if test="${not empty af.messages}">
                                                                                    <div class="border rounded p-2 mb-2">
                                                                                        <c:forEach var="message" items="${af.messages}">
                                                                                            <div class="small mb-1">
                                                                                                <strong><c:out value="${message.auteurNom}"/></strong>
                                                                                                <span class="text-muted"><c:out value="${message.dateEnvoi}"/></span><br/>
                                                                                                <c:out value="${message.contenu}"/>
                                                                                            </div>
                                                                                        </c:forEach>
                                                                                    </div>
                                                                                </c:if>
                                                                                <c:if test="${t.statut != 'Terminée' and t.statut != 'Annulée'}">
                                                                                    <form method="post" action="${pageContext.request.contextPath}/app" class="d-flex gap-2">
                                                                                        <input type="hidden" name="action" value="sendAffectationMessage"/>
                                                                                        <input type="hidden" name="tab" value="recoltes"/>
                                                                                        <input type="hidden" name="affectationId" value="${af.idAffectation}"/>
                                                                                        <input type="text" name="message" maxlength="2000" class="form-control form-control-sm"
                                                                                               placeholder="Écrire à la logistique" required/>
                                                                                        <button class="btn btn-sm btn-outline-olive text-nowrap" type="submit">Envoyer</button>
                                                                                    </form>
                                                                                </c:if>
                                                                            </div>
                                                                        </details>
                                                                    </c:if>
                                                                    <c:if test="${role == 'RESPONSABLE_COLLECTE' && t.statut == 'Planifiée' && af.statut == 'Validée'}">
                                                                        <c:set var="ressourcesRemplacement" value="${ressourcesAjoutablesParTournee[t.idTournee]}"/>
                                                                        <c:if test="${not empty ressourcesRemplacement}">
                                                                            <form method="post" action="${pageContext.request.contextPath}/app" class="d-flex gap-2 mt-2">
                                                                                <input type="hidden" name="action" value="requestAffectationModification"/>
                                                                                <input type="hidden" name="tab" value="recoltes"/>
                                                                                <input type="hidden" name="affectationId" value="${af.idAffectation}"/>
                                                                                <select name="ressourceId" class="form-select form-select-sm" aria-label="Nouvelle ressource" required>
                                                                                    <option value="">Remplacer par…</option>
                                                                                    <c:forEach var="res" items="${ressourcesRemplacement}">
                                                                                        <option value="${res.idRessource}">${res.typeRessource}: ${res.nom}</option>
                                                                                    </c:forEach>
                                                                                </select>
                                                                                <button class="btn btn-sm btn-outline-olive text-nowrap" type="submit">Demander</button>
                                                                            </form>
                                                                        </c:if>
                                                                    </c:if>
                                                                    <c:if test="${role == 'RESPONSABLE_COLLECTE' && t.statut == 'Planifiée' && af.reservationActive}">
                                                                        <form method="post" action="${pageContext.request.contextPath}/app" class="mt-2"
                                                                              onsubmit="return confirm('Désaffecter immédiatement cette ressource ?');">
                                                                            <input type="hidden" name="action" value="removeAffectation"/>
                                                                            <input type="hidden" name="tab" value="recoltes"/>
                                                                            <input type="hidden" name="affectationId" value="${af.idAffectation}"/>
                                                                            <button class="btn btn-sm btn-outline-danger" type="submit">Désaffecter</button>
                                                                        </form>
                                                                    </c:if>
                                                                </div>
                                                            </div>
                                                        </c:forEach>
                                                    </c:otherwise>
                                                </c:choose>
                                            </div>
                                            <aside class="tournee-side">
                                                <div class="tournee-progress-copy">
                                                    <span>Avancement</span>
                                                    <strong>${t.avancement}%</strong>
                                                </div>
                                                <div class="tournee-progress" role="progressbar" aria-valuenow="${t.avancement}" aria-valuemin="0" aria-valuemax="100">
                                                    <div class="tournee-progress-bar" style="width:${t.avancement}%"></div>
                                                </div>
                                                <c:if test="${role == 'RESPONSABLE_COLLECTE' && t.statut == 'Planifiée'}">
                                                    <div class="tournee-actions">
                                                        <button type="button" class="btn btn-sm btn-outline-secondary"
                                                                onclick="openEditTournee('${t.idTournee}', '${t.dateDebut}', '${t.dateFin}')">
                                                            <i class="bi bi-pencil me-1"></i>Modifier les dates
                                                        </button>
                                                        <c:set var="ressourcesAjoutables" value="${ressourcesAjoutablesParTournee[t.idTournee]}"/>
                                                        <c:choose>
                                                            <c:when test="${empty ressourcesAjoutables}">
                                                                <span class="small text-muted">Aucune ressource disponible</span>
                                                            </c:when>
                                                            <c:otherwise>
                                                                <form method="post" action="${pageContext.request.contextPath}/app" class="d-grid gap-2">
                                                                    <input type="hidden" name="action" value="addAffectationToTournee"/>
                                                                    <input type="hidden" name="tab" value="recoltes"/>
                                                                    <input type="hidden" name="tourneeId" value="${t.idTournee}"/>
                                                                    <select name="ressourceId" class="form-select form-select-sm" aria-label="Ressource à ajouter">
                                                                        <c:forEach var="res" items="${ressourcesAjoutables}">
                                                                            <option value="${res.idRessource}">${res.nom}</option>
                                                                        </c:forEach>
                                                                    </select>
                                                                    <input type="text" name="message" maxlength="1800" class="form-control form-control-sm"
                                                                           placeholder="Note pour la logistique"/>
                                                                    <button class="btn btn-sm btn-outline-success" type="submit">
                                                                        <i class="bi bi-plus-lg me-1"></i>Affecter
                                                                    </button>
                                                                </form>
                                                            </c:otherwise>
                                                        </c:choose>
                                                    </div>
                                                </c:if>
                                            </aside>
                                        </div>
                                    </article>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
                </c:if>
            </div>

            <div class="col-lg-4">
                <c:if test="${role == 'AGRICULTEUR'}">
                    <div class="card card-olive p-3 mb-4">
                        <h5 class="fw-bold mb-3"><i class="bi bi-plus-square me-2 text-success"></i>Déclarer une récolte</h5>
                        <c:choose>
                            <c:when test="${empty visibleVergers}">
                                <p class="small text-muted mb-0">Enregistrez d'abord un verger pour pouvoir déclarer une récolte.</p>
                            </c:when>
                            <c:when test="${empty vergersDisponiblesPourRecolte}">
                                <div class="alert alert-info py-2 small mb-0" role="status">
                                    <i class="bi bi-info-circle me-1" aria-hidden="true"></i>
                                    Aucun verger n'est disponible : une récolte est déjà déclarée, en cours ou terminée.
                                </div>
                            </c:when>
                            <c:otherwise>
                        <form method="post" action="${pageContext.request.contextPath}/app">
                            <input type="hidden" name="action" value="addRecolte"/>
                            <input type="hidden" name="tab" value="recoltes"/>
                            <div class="mb-2">
                                <label class="form-label small fw-semibold">Mon verger</label>
                                <select name="vergerId" class="form-select form-select-sm" required>
                                    <c:forEach var="v" items="${vergersDisponiblesPourRecolte}">
                                        <option value="${v.idVerger}">${v.nom} (${v.maturite}%)</option>
                                    </c:forEach>
                                </select>
                            </div>
                            <div class="mb-2">
                                <label class="form-label small fw-semibold">Type</label>
                                <select name="type" class="form-select form-select-sm" required>
                                    <option value="planifiée">Planifiée</option>
                                    <option value="urgente">Urgente</option>
                                </select>
                            </div>
                            <div class="mb-3">
                                <label class="form-label small fw-semibold">Quantité estimée (kg)</label>
                                <input type="number" step="any" min="1" name="quantiteEstimee" class="form-control form-control-sm" required>
                            </div>
                            <button type="submit" class="btn btn-olive btn-sm w-100 fw-semibold">Déclarer la récolte</button>
                        </form>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </c:if>

                <c:if test="${role == 'CHEF_EQUIPE'}">
                    <div class="card card-olive p-3 mb-4">
                        <h5 class="fw-bold mb-2"><i class="bi bi-tree me-2 text-success"></i>Statut des vergers</h5>
                        <p class="small text-muted">Mis à jour automatiquement selon l'avancement des tournées.</p>
                        <c:choose>
                            <c:when test="${empty visibleVergers}">
                                <p class="small text-muted mb-0">Aucun verger à afficher.</p>
                            </c:when>
                            <c:otherwise>
                                <div class="list-group list-group-flush">
                                    <c:forEach var="v" items="${visibleVergers}">
                                        <div class="list-group-item px-0 d-flex justify-content-between align-items-center gap-2">
                                            <span class="small fw-semibold"><c:out value="${v.nom}"/></span>
                                            <c:set var="statutVerger" value="${statutRecolteParVerger[v.idVerger]}"/>
                                            <span class="badge ${statutVerger == 'Déjà récolté' ? 'bg-success' : (statutVerger == 'En cours de récolte (en tournée)' ? 'bg-primary' : (statutVerger == 'Collecte planifiée' ? 'bg-info text-dark' : 'bg-secondary'))}">
                                                <c:out value="${statutVerger}"/>
                                            </span>
                                        </div>
                                    </c:forEach>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>

                    <div class="card card-olive p-3">
                        <h5 class="fw-bold mb-2"><i class="bi bi-truck me-2 text-success"></i>Mettre à jour l'avancement d'une tournée</h5>
                        <p class="small text-muted">Le statut de la tournée et des vergers associés se met à jour automatiquement.</p>
                        <c:choose>
                            <c:when test="${empty data.tournees}">
                                <p class="small text-muted mb-0">Aucune tournée à mettre à jour.</p>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="t" items="${data.tournees}">
                                    <form method="post" action="${pageContext.request.contextPath}/app" class="border-top pt-2 mb-2">
                                        <input type="hidden" name="action" value="updateTourneeAvancement"/>
                                        <input type="hidden" name="tab" value="recoltes"/>
                                        <input type="hidden" name="tourneeId" value="${t.idTournee}"/>
                                        <div class="d-flex justify-content-between align-items-center gap-2 mb-2">
                                            <strong class="small">Tournée <c:out value="${t.idTournee}"/></strong>
                                            <span class="badge ${t.statut == 'Terminée' ? 'bg-success' : (t.statut == 'Annulée' ? 'bg-secondary' : 'bg-primary')}">
                                                <c:out value="${t.statut}"/>
                                            </span>
                                        </div>
                                        <c:if test="${t.statut == 'Terminée'}">
                                            <p class="small text-muted mb-2">Tournée terminée : les modifications sont désactivées.</p>
                                        </c:if>
                                        <label class="form-label small fw-semibold" for="avancement-${t.idTournee}">Avancement (%)</label>
                                        <div class="d-flex gap-2">
                                            <input type="number" id="avancement-${t.idTournee}" min="0" max="100" step="0.1" name="avancement" value="${t.avancement}" class="form-control form-control-sm" required ${t.statut == 'Terminée' ? 'disabled' : ''}>
                                        </div>
                                        <c:forEach var="recolte" items="${t.recoltes}">
                                            <c:if test="${recolte.statut == 'Planifiée' || recolte.statut == 'En cours' || recolte.statut == 'Récoltée'}">
                                                <label class="form-label small fw-semibold mt-2" for="quantite-${t.idTournee}-${recolte.idRecolte}">
                                                    Quantité récoltée (kg) — <c:out value="${recolte.vergerRef.nom}"/> (<c:out value="${recolte.idRecolte}"/>)
                                                </label>
                                                <input type="number" id="quantite-${t.idTournee}-${recolte.idRecolte}"
                                                       min="0" step="1" name="quantiteRecoltee_${recolte.idRecolte}"
                                                       value="${recolte.quantiteRecoltee}" class="form-control form-control-sm" required ${t.statut == 'Terminée' ? 'disabled' : ''}>
                                            </c:if>
                                        </c:forEach>
                                        <button class="btn btn-sm btn-outline-olive text-nowrap mt-2" type="submit" ${t.statut == 'Terminée' ? 'disabled' : ''}>Enregistrer</button>
                                    </form>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </c:if>

                <c:if test="${role == 'RESPONSABLE_COLLECTE'}">
                    <div class="card card-olive p-3" id="planifier-tournee">
                        <h5 class="fw-bold mb-3"><i class="bi bi-calendar-plus me-2 text-success"></i>Planifier une tournée</h5>
                        <c:choose>
                            <c:when test="${empty ressourcesDisponiblesPourTournee}">
                                <div class="alert alert-info py-2 small mb-0" role="status">
                                    Aucune ressource n'est disponible pour planifier une tournée.
                                </div>
                            </c:when>
                            <c:when test="${empty recoltesDisponiblesPourTournee && empty alertesDisponiblesPourTournee}">
                                <div class="alert alert-info py-2 small mb-0" role="status">
                                    Aucune récolte validée ni alerte de maturité optimale n'est disponible.
                                </div>
                            </c:when>
                            <c:otherwise>
                        <form method="post" action="${pageContext.request.contextPath}/app">
                            <input type="hidden" name="action" value="addTournee"/>
                            <input type="hidden" name="tab" value="recoltes"/>
                            <c:if test="${not empty recoltesDisponiblesPourTournee}">
                            <div class="mb-2">
                                <label class="form-label small fw-semibold">Récolte validée</label>
                                <select name="recolteId" class="form-select form-select-sm">
                                    <option value="">Choisir une récolte validée</option>
                                    <c:forEach var="r" items="${recoltesDisponiblesPourTournee}">
                                        <option value="${r.idRecolte}">${r.idRecolte} — ${r.vergerRef.nom} (${r.vergerRef.maturite}% mûr)</option>
                                    </c:forEach>
                                </select>
                            </div>
                            </c:if>
                            <c:if test="${not empty alertesDisponiblesPourTournee}">
                            <div class="mb-2">
                                <label class="form-label small fw-semibold">Alerte « maturité optimale »</label>
                                <select name="alerteId" class="form-select form-select-sm">
                                    <option value="">Choisir une alerte de maturité</option>
                                    <c:forEach var="a" items="${alertesDisponiblesPourTournee}">
                                        <option value="${a.idAlerte}" ${a.idAlerte == alerteTourneeSelectionnee ? 'selected' : ''}>
                                            ${a.vergerRef.nom} — ${a.idAlerte} (${a.statut})
                                        </option>
                                    </c:forEach>
                                </select>
                            </div>
                            </c:if>
                            <div class="form-text mb-2">Choisissez une récolte validée ou une alerte, mais pas les deux.</div>
                            <fieldset class="mb-2">
                                <legend class="form-label small fw-semibold mb-1">Ressources affectées</legend>
                                <div class="resource-choice-list">
                                    <c:forEach var="res" items="${ressourcesDisponiblesPourTournee}">
                                        <div class="form-check">
                                            <input class="form-check-input" type="checkbox" name="ressourceIds"
                                                   id="tournee-resource-${res.idRessource}" value="${res.idRessource}">
                                            <label class="form-check-label small" for="tournee-resource-${res.idRessource}">
                                                ${res.typeRessource}: ${res.nom}
                                            </label>
                                        </div>
                                    </c:forEach>
                                </div>
                                <div class="form-text">Sélectionnez une ou plusieurs ressources disponibles.</div>
                            </fieldset>
                            <div class="mb-2">
                                <label class="form-label small fw-semibold">Chef d'équipe / Superviseur</label>
                                <select name="superviseurId" class="form-select form-select-sm" required>
                                    <c:forEach var="u" items="${data.utilisateurs}">
                                        <c:if test="${u.role == 'CHEF_EQUIPE' || u.role == 'RESPONSABLE_COLLECTE'}">
                                            <option value="${u.id}">${u.nomComplet} (${u.role})</option>
                                        </c:if>
                                    </c:forEach>
                                </select>
                            </div>
                            <div class="row g-2 mb-3">
                                <div class="col"><label class="small">Début</label><input type="date" name="dateDebut" value="${dateDebutTourneeDefaut}" class="form-control form-control-sm" required></div>
                                <div class="col"><label class="small">Fin</label><input type="date" name="dateFin" value="${dateFinTourneeDefaut}" class="form-control form-control-sm" required></div>
                            </div>
                            <div class="mb-3">
                                <label class="form-label small fw-semibold">Message pour la logistique (facultatif)</label>
                                <textarea name="message" maxlength="1800" rows="2" class="form-control form-control-sm"></textarea>
                            </div>
                            <button type="submit" class="btn btn-olive btn-sm w-100 fw-semibold">Créer la tournée</button>
                        </form>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </c:if>
            </div>
        </div>
    </c:if>

    <!-- TAB 4: RESSOURCES & PRESSOIRS -->
    <c:if test="${activeTab == 'ressources' && (role == 'RESPONSABLE_LOGISTIQUE' || role == 'RESPONSABLE_PRESSOIR')}">
        <div class="row g-4">
            <c:if test="${role == 'RESPONSABLE_LOGISTIQUE'}">
                <div class="col-lg-6">
                    <div class="card card-olive p-3 mb-4">
                        <h5 class="fw-bold mb-3"><i class="bi bi-tools me-2 text-success"></i>Ressources logistiques</h5>
                        <div class="table-responsive">
                            <table class="table table-sm table-hover align-middle">
                                <thead class="table-light"><tr><th>ID</th><th class="d-none d-sm-table-cell">Type</th><th>Nom</th><th>État</th><th>Actions</th></tr></thead>
                                <tbody>
                                <c:forEach var="res" items="${data.ressources}">
                                    <tr>
                                        <td><span class="badge bg-dark">${res.idRessource}</span></td>
                                        <td class="d-none d-sm-table-cell"><span class="badge bg-secondary">${res.typeRessource}</span></td>
                                        <td class="small fw-semibold">${res.nom}</td>
                                        <td><span class="badge ${res.etat == 'Disponible' ? 'bg-success' : 'bg-warning text-dark'}">${res.etat}</span></td>
                                        <td>
                                            <div class="d-flex gap-1 align-items-center">
                                                <button type="button" class="btn btn-sm btn-outline-olive py-0 px-2"
                                                        onclick="openEditRessource('${res.idRessource}', '${res.nom}', '${res.etat}', '${res.typeRessource == 'Benne' ? res.capacite : 0}')"
                                                        title="Modifier"><i class="bi bi-pencil"></i></button>
                                                <form method="post" action="${pageContext.request.contextPath}/app" class="m-0"
                                                      onsubmit="return confirm('Supprimer la ressource ${res.nom} ?');">
                                                    <input type="hidden" name="action" value="deleteRessource"/>
                                                    <input type="hidden" name="tab" value="ressources"/>
                                                    <input type="hidden" name="ressourceId" value="${res.idRessource}"/>
                                                    <button class="btn btn-sm btn-outline-danger py-0 px-2" type="submit" title="Supprimer"><i class="bi bi-trash"></i></button>
                                                </form>
                                            </div>
                                        </td>
                                    </tr>
                                </c:forEach>
                                </tbody>
                            </table>
                        </div>
                        <form method="post" action="${pageContext.request.contextPath}/app" class="row g-2 mt-2">
                            <input type="hidden" name="action" value="addRessource"/>
                            <input type="hidden" name="tab" value="ressources"/>
                            <div class="col-4">
                                <select name="typeRessource" class="form-select form-select-sm">
                                    <option value="Ouvrier">Ouvrier</option>
                                    <option value="Tracteur">Tracteur</option>
                                    <option value="Benne">Benne</option>
                                    <option value="Materiel">Matériel</option>
                                </select>
                            </div>
                            <div class="col-5"><input type="text" name="nom" class="form-control form-control-sm" placeholder="Nom ressource" required></div>
                            <div class="col-3"><input type="number" name="capacite" value="8000" class="form-control form-control-sm" title="Capacité (Benne)"></div>
                            <div class="col-12"><button class="btn btn-olive btn-sm w-100" type="submit">Ajouter ressource</button></div>
                        </form>
                    </div>
                </div>
                <div class="col-lg-6">
                    <div class="card card-olive p-3">
                        <h5 class="fw-bold mb-3"><i class="bi bi-chat-square-text me-2 text-success"></i>Demandes de ressources &amp; échanges</h5>
                        <c:if test="${demandesRessourcesEnAttente == 0}">
                            <p class="small text-muted">Aucune demande n'attend actuellement une validation.</p>
                        </c:if>
                        <c:forEach var="t" items="${data.tournees}">
                            <c:if test="${t.statut != 'Terminée' and t.statut != 'Annulée'}">
                                <c:forEach var="af" items="${t.affectations}">
                                    <div class="border rounded p-2 mb-3">
                                        <div class="d-flex flex-wrap justify-content-between gap-2">
                                            <div>
                                                <strong>${af.ressourceRef.nom}</strong>
                                                <span class="badge bg-dark">${t.idTournee}</span>
                                                <span class="badge ${af.statut == 'En attente de validation' or af.statut == 'Modification demandée' or af.statut == 'Suppression demandée' ? 'bg-warning text-dark' : (af.statut == 'Refusée' ? 'bg-danger' : (af.statut == 'Modification proposée' ? 'bg-info text-dark' : 'bg-success'))}">
                                                    ${af.statut}
                                                </span>
                                            </div>
                                            <span class="small text-muted">${af.dateDebut} → ${af.dateFin}</span>
                                        </div>
                                        <c:if test="${not empty af.demandeurRef}">
                                            <div class="small text-muted">Demandée par ${af.demandeurRef.nomComplet}</div>
                                        </c:if>
                                        <c:if test="${af.statut == 'Modification proposée'}">
                                            <div class="small text-muted">En attente de validation par le responsable de collecte. La logistique ne peut pas valider sa propre proposition.</div>
                                        </c:if>
                                        <c:if test="${af.statut == 'Modification demandée'}">
                                            <div class="small text-muted">
                                                Remplacement demandé par le responsable de collecte :
                                                <c:out value="${af.ressourceProposeeRef.nom}"/>.
                                            </div>
                                        </c:if>
                                        <c:if test="${af.statut == 'Suppression demandée'}">
                                            <div class="small text-muted">Retrait demandé par le responsable de collecte.</div>
                                        </c:if>
                                        <c:if test="${not empty af.messages}">
                                            <div class="border rounded p-2 my-2">
                                                <c:forEach var="message" items="${af.messages}">
                                                    <div class="small">
                                                        <strong><c:out value="${message.auteurNom}"/> (<c:out value="${message.auteurRole}"/>)</strong>
                                                        <span class="text-muted"><c:out value="${message.dateEnvoi}"/></span><br/>
                                                        <c:out value="${message.contenu}"/>
                                                    </div>
                                                </c:forEach>
                                            </div>
                                        </c:if>
                                        <c:if test="${af.statut == 'En attente de validation' or af.statut == 'Modification demandée' or af.statut == 'Suppression demandée'}">
                                            <form method="post" action="${pageContext.request.contextPath}/app" class="mt-2">
                                                <input type="hidden" name="action" value="reviewAffectation"/>
                                                <input type="hidden" name="tab" value="ressources"/>
                                                <input type="hidden" name="affectationId" value="${af.idAffectation}"/>
                                                <c:if test="${af.statut == 'En attente de validation'}">
                                                <div class="row g-2 mb-2">
                                                    <div class="col-sm-6">
                                                        <label class="form-label small mb-1">Date proposée - début</label>
                                                        <input type="date" name="dateDebutProposee" value="${af.dateDebut}" class="form-control form-control-sm" required/>
                                                    </div>
                                                    <div class="col-sm-6">
                                                        <label class="form-label small mb-1">Date proposée - fin</label>
                                                        <input type="date" name="dateFinProposee" value="${af.dateFin}" class="form-control form-control-sm" required/>
                                                    </div>
                                                    <div class="col-12">
                                                        <label class="form-label small mb-1">Autre ressource (facultatif)</label>
                                                        <select name="ressourceProposeeId" class="form-select form-select-sm">
                                                            <option value="">Conserver la ressource demandée</option>
                                                            <c:forEach var="res" items="${ressourcesDisponiblesPourTournee}">
                                                                <option value="${res.idRessource}">${res.typeRessource}: ${res.nom}</option>
                                                            </c:forEach>
                                                        </select>
                                                    </div>
                                                    <div class="col-12">
                                                        <label class="form-label small mb-1">Message (facultatif)</label>
                                                        <textarea name="message" maxlength="1800" rows="2" class="form-control form-control-sm"></textarea>
                                                    </div>
                                                </div>
                                                </c:if>
                                                <c:if test="${af.statut != 'En attente de validation'}">
                                                    <div class="mb-2">
                                                        <label class="form-label small mb-1">Message (facultatif)</label>
                                                        <textarea name="message" maxlength="1800" rows="2" class="form-control form-control-sm"></textarea>
                                                    </div>
                                                </c:if>
                                                <div class="d-flex flex-wrap gap-2">
                                                    <button class="btn btn-sm btn-success" name="decision" value="approve" type="submit">Approuver</button>
                                                    <c:if test="${af.statut == 'En attente de validation'}">
                                                        <button class="btn btn-sm btn-outline-olive" name="decision" value="propose" type="submit">Proposer les changements</button>
                                                    </c:if>
                                                    <button class="btn btn-sm btn-outline-danger" name="decision" value="reject" type="submit">Refuser</button>
                                                </div>
                                            </form>
                                        </c:if>
                                        <c:if test="${t.statut != 'Terminée' and t.statut != 'Annulée'}">
                                            <form method="post" action="${pageContext.request.contextPath}/app" class="d-flex gap-1 mt-2">
                                                <input type="hidden" name="action" value="sendAffectationMessage"/>
                                                <input type="hidden" name="tab" value="ressources"/>
                                                <input type="hidden" name="affectationId" value="${af.idAffectation}"/>
                                                <input type="text" name="message" maxlength="2000" class="form-control form-control-sm"
                                                       placeholder="Écrire au responsable de collecte" required/>
                                                <button class="btn btn-sm btn-outline-olive" type="submit">Envoyer</button>
                                            </form>
                                        </c:if>
                                    </div>
                                </c:forEach>
                            </c:if>
                        </c:forEach>
                        <h5 class="fw-bold mt-4 mb-3"><i class="bi bi-calendar3 me-2 text-success"></i>Calendrier des tournées par ressource</h5>
                        <table class="table table-sm table-hover align-middle">
                            <thead class="table-light"><tr><th>Ressource</th><th>Tournée</th><th>Réservation (Début → Fin &amp; Statut)</th></tr></thead>
                            <tbody>
                            <c:forEach var="t" items="${data.tournees}">
                                <c:forEach var="af" items="${t.affectations}">
                                    <tr>
                                        <td class="small fw-semibold">${af.ressourceRef.nom}</td>
                                        <td><span class="badge bg-dark">${t.idTournee}</span></td>
                                        <td class="small">
                                            ${af.dateDebut} → ${af.dateFin}
                                            <span class="badge bg-secondary">${af.statut}</span>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
            </c:if>

            <c:if test="${role == 'RESPONSABLE_PRESSOIR'}">
                <div class="col-lg-8">
                    <div class="card card-olive p-3 mb-4">
                        <h5 class="fw-bold mb-3"><i class="bi bi-droplet-half me-2 text-warning"></i>Pressoirs &amp; Réceptions</h5>
                        <c:forEach var="p" items="${data.pressoirs}">
                            <div class="border rounded p-2 mb-2 d-flex justify-content-between align-items-center">
                                <div>
                                    <div class="fw-semibold">${p.nom} <span class="badge bg-dark">${p.idPressoir}</span></div>
                                    <div class="small text-muted">Capacité disponible : <strong>${p.capaciteTraitement} kg</strong></div>
                                </div>
                                <form method="post" action="${pageContext.request.contextPath}/app" class="d-flex gap-1 m-0">
                                    <input type="hidden" name="action" value="updatePressoirCapacite"/>
                                    <input type="hidden" name="tab" value="ressources"/>
                                    <input type="hidden" name="pressoirId" value="${p.idPressoir}"/>
                                    <input type="number" name="capaciteTraitement" value="${p.capaciteTraitement}" min="0" step="0.1" class="form-control form-control-sm" style="width:95px;">
                                    <button class="btn btn-sm btn-outline-olive" type="submit">Maj</button>
                                </form>
                            </div>
                        </c:forEach>
                        <h6 class="fw-bold mt-3">Réceptions enregistrées</h6>
                        <table class="table table-sm mb-3">
                            <thead class="table-light"><tr><th>ID</th><th>Tournée</th><th>Pressoir</th><th>Poids</th><th>Qualité</th></tr></thead>
                            <tbody>
                            <c:forEach var="rec" items="${data.receptions}">
                                <tr>
                                    <td>${rec.idReception}</td>
                                    <td>${rec.tourneeRef.idTournee}</td>
                                    <td class="small">${rec.pressoirRef.nom}</td>
                                    <td>${rec.poids} kg</td>
                                    <td><span class="badge bg-success">${rec.qualite}</span></td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>
                <div class="col-lg-4">
                    <div class="card card-olive p-3">
                        <h5 class="fw-bold mb-3">Confirmer une réception</h5>
                        <form method="post" action="${pageContext.request.contextPath}/app">
                            <input type="hidden" name="action" value="addReception"/>
                            <input type="hidden" name="tab" value="ressources"/>
                            <c:if test="${empty tourneesTermineesPourReception}">
                                <div class="alert alert-light border small mb-3">
                                    Aucune tournée terminée ne nécessite une réception.
                                </div>
                            </c:if>
                            <c:if test="${not empty tourneesTermineesPourReception and empty bennesDisponiblesPourReception}">
                                <div class="alert alert-light border small mb-3">
                                    Aucune benne n'est disponible. Ajoutez ou vérifiez les ressources bennes.
                                </div>
                            </c:if>
                            <div class="mb-2">
                                <label class="small fw-semibold">Tournée</label>
                                <select id="receptionTournee" name="tourneeId" class="form-select form-select-sm" ${empty tourneesTermineesPourReception ? 'disabled' : ''}>
                                    <c:forEach var="t" items="${tourneesTermineesPourReception}">
                                        <option value="${t.idTournee}" data-quantite-declaree="${t.quantiteRecolteeTotale}">${t.idTournee}</option>
                                    </c:forEach>
                                </select>
                            </div>
                            <div class="mb-2">
                                <label class="small fw-semibold">Benne</label>
                                <select name="benneId" class="form-select form-select-sm" ${empty bennesDisponiblesPourReception or empty tourneesTermineesPourReception ? 'disabled' : ''}>
                                    <c:forEach var="res" items="${bennesDisponiblesPourReception}">
                                        <option value="${res.idRessource}">${res.nom}</option>
                                    </c:forEach>
                                </select>
                            </div>
                            <div class="mb-2">
                                <label class="small fw-semibold">Pressoir</label>
                                <select name="pressoirId" class="form-select form-select-sm">
                                    <c:forEach var="p" items="${data.pressoirs}"><option value="${p.idPressoir}">${p.nom}</option></c:forEach>
                                </select>
                            </div>
                            <div class="mb-2">
                                <label for="receptionPoids" class="small fw-semibold">Quantité déclarée par le chef d'équipe (kg)</label>
                                <input id="receptionPoids" type="number" name="poids" min="0.1" step="0.1" value="${tourneesTermineesPourReception[0].quantiteRecolteeTotale}" class="form-control form-control-sm" readonly required ${empty tourneesTermineesPourReception or empty bennesDisponiblesPourReception ? 'disabled' : ''}>
                                <div id="receptionQuantiteInfo" class="form-text"></div>
                            </div>
                            <div class="mb-3">
                                <select name="qualite" class="form-select form-select-sm">
                                    <option value="Extra Vierge">Extra Vierge</option>
                                    <option value="Vierge">Vierge</option>
                                    <option value="Vierge Courante">Vierge Courante</option>
                                </select>
                            </div>
                            <button class="btn btn-olive btn-sm w-100" type="submit" ${empty tourneesTermineesPourReception or empty bennesDisponiblesPourReception ? 'disabled' : ''}>Confirmer réception</button>
                        </form>
                    </div>
                </div>
            </c:if>
        </div>
    </c:if>

    <!-- TAB 5: ADMIN -->
    <c:if test="${activeTab == 'admin' && role == 'ADMIN'}">
        <div class="row g-4">
            <div class="col-lg-7">
                <div class="card card-olive p-3 mb-4">
                    <div class="d-flex justify-content-between align-items-center mb-3">
                        <h5 class="fw-bold mb-0"><i class="bi bi-people me-2 text-success"></i>Gestion des comptes utilisateurs</h5>
                        <span class="badge bg-success-subtle text-success">${data.utilisateurs.size()} comptes</span>
                    </div>
                    <div class="table-responsive">
                        <table class="table table-sm table-hover align-middle">
                            <thead class="table-light"><tr><th>ID</th><th>Nom complet</th><th>Email</th><th>Rôle</th><th>Actions</th></tr></thead>
                            <tbody>
                            <c:forEach var="u" items="${data.utilisateurs}">
                                <tr>
                                    <td><span class="badge bg-dark">${u.id}</span></td>
                                    <td class="fw-semibold">${u.nomComplet}</td>
                                    <td class="small">${u.email}</td>
                                    <td><span class="badge bg-secondary">${u.role}</span></td>
                                    <td>
                                        <div class="d-flex gap-1">
                                            <button type="button" class="btn btn-sm btn-outline-olive py-0 px-2"
                                                    onclick="openEditUser('${u.id}', '${u.prenom}', '${u.nom}', '${u.email}', '${u.role}')"
                                                    title="Modifier">
                                                <i class="bi bi-pencil"></i>
                                            </button>
                                            <c:if test="${u.id != sessionScope.currentUser.id}">
                                                <form method="post" action="${pageContext.request.contextPath}/app" class="m-0"
                                                      onsubmit="return confirm('Supprimer cet utilisateur ainsi que ses données associées (vergers, alertes, récoltes, tournées, réceptions et notifications) ? Cette action est définitive.');">
                                                    <input type="hidden" name="action" value="deleteUser"/>
                                                    <input type="hidden" name="tab" value="admin"/>
                                                    <input type="hidden" name="userId" value="${u.id}"/>
                                                    <button class="btn btn-sm btn-outline-danger py-0 px-2" type="submit" title="Supprimer">
                                                        <i class="bi bi-trash"></i>
                                                    </button>
                                                </form>
                                            </c:if>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </div>

                <div class="card card-olive p-3">
                    <h5 class="fw-bold mb-3"><i class="bi bi-person-check me-2 text-warning"></i>Demandes d'inscription (Visiteurs)</h5>
                    <table class="table table-sm align-middle mb-0">
                        <thead class="table-light"><tr><th>ID</th><th>Nom</th><th>Email</th><th>Statut</th><th>Action</th></tr></thead>
                        <tbody>
                        <c:forEach var="d" items="${recentSignupRequests}">
                            <tr>
                                <td>${d.idDemande}</td>
                                <td class="fw-semibold">${d.nomComplet}</td>
                                <td class="small">${d.email}</td>
                                <td><span class="badge ${d.statut == 'Validée' ? 'bg-success' : (d.statut == 'Refusée' ? 'bg-danger' : 'bg-warning text-dark')}">${d.statut}</span></td>
                                <td>
                                    <div class="d-flex flex-wrap gap-1">
                                        <c:if test="${d.statut == 'En attente'}">
                                            <form method="post" action="${pageContext.request.contextPath}/app" class="m-0">
                                                <input type="hidden" name="action" value="validerDemande"/>
                                                <input type="hidden" name="tab" value="admin"/>
                                                <input type="hidden" name="idDemande" value="${d.idDemande}"/>
                                                <button class="btn btn-sm btn-outline-success" type="submit">Valider &amp; Créer compte</button>
                                            </form>
                                        </c:if>
                                        <c:if test="${d.statut == 'En attente'}">
                                            <form method="post" action="${pageContext.request.contextPath}/app" class="m-0"
                                                  onsubmit="return confirm('Refuser cette demande d’inscription ?');">
                                                <input type="hidden" name="action" value="refuserDemande"/>
                                                <input type="hidden" name="tab" value="admin"/>
                                                <input type="hidden" name="idDemande" value="${d.idDemande}"/>
                                                <button class="btn btn-sm btn-outline-danger" type="submit">Refuser</button>
                                            </form>
                                        </c:if>
                                    </div>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>

            <div class="col-lg-5">
                <div class="card card-olive p-4">
                    <h5 class="fw-bold mb-3"><i class="bi bi-person-plus me-2 text-success"></i>Créer un compte utilisateur</h5>
                    <form method="post" action="${pageContext.request.contextPath}/app">
                        <input type="hidden" name="action" value="addUser"/>
                        <input type="hidden" name="tab" value="admin"/>
                        <div class="row g-2 mb-2">
                            <div class="col"><label class="small fw-semibold">Prénom</label><input type="text" name="prenom" class="form-control form-control-sm" required></div>
                            <div class="col"><label class="small fw-semibold">Nom</label><input type="text" name="nom" class="form-control form-control-sm" required></div>
                        </div>
                        <div class="mb-2">
                            <label class="small fw-semibold">Email</label>
                            <input type="email" name="email" class="form-control form-control-sm" required>
                        </div>
                        <div class="mb-2">
                            <label class="small fw-semibold">Rôle</label>
                            <select name="role" class="form-select form-select-sm" required>
                                <option value="AGRICULTEUR">Agriculteur</option>
                                <option value="RESPONSABLE_COLLECTE">Responsable de collecte</option>
                                <option value="CHEF_EQUIPE">Chef d'équipe de récolte</option>
                                <option value="RESPONSABLE_LOGISTIQUE">Responsable logistique</option>
                                <option value="RESPONSABLE_PRESSOIR">Responsable du pressoir</option>
                                <option value="ADMIN">Administrateur</option>
                            </select>
                        </div>
                        <div class="row g-2 mb-2">
                            <div class="col"><label class="small">Téléphone (si Agriculteur)</label><input type="text" name="telephone" class="form-control form-control-sm"></div>
                            <div class="col"><label class="small">Région</label><input type="text" name="region" class="form-control form-control-sm" value="Sfax"></div>
                        </div>
                        <div class="mb-3">
                            <label class="small fw-semibold">Mot de passe</label>
                            <input type="password" name="motDePasse" class="form-control form-control-sm" value="demo123" required>
                        </div>
                        <button type="submit" class="btn btn-olive btn-sm w-100 fw-semibold">Créer le compte</button>
                    </form>
                </div>
            </div>
        </div>

        <!-- Modal Modifier Utilisateur -->
        <div class="modal fade" id="editUserModal" tabindex="-1">
            <div class="modal-dialog">
                <div class="modal-content">
                    <form method="post" action="${pageContext.request.contextPath}/app">
                        <input type="hidden" name="action" value="updateUser"/>
                        <input type="hidden" name="tab" value="admin"/>
                        <input type="hidden" name="userId" id="editUserId"/>
                        <div class="modal-header bg-success text-white">
                            <h5 class="modal-title">Modifier l'utilisateur</h5>
                            <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal"></button>
                        </div>
                        <div class="modal-body">
                            <div class="row g-2 mb-2">
                                <div class="col"><label class="small fw-semibold">Prénom</label><input type="text" name="prenom" id="editPrenom" class="form-control form-control-sm" required></div>
                                <div class="col"><label class="small fw-semibold">Nom</label><input type="text" name="nom" id="editNom" class="form-control form-control-sm" required></div>
                            </div>
                            <div class="mb-2">
                                <label class="small fw-semibold">Email</label>
                                <input type="email" name="email" id="editEmail" class="form-control form-control-sm" required>
                            </div>
                            <div class="mb-2">
                                <label class="small fw-semibold">Rôle</label>
                                <select name="role" id="editRole" class="form-select form-select-sm">
                                    <option value="AGRICULTEUR">Agriculteur</option>
                                    <option value="RESPONSABLE_COLLECTE">Responsable de collecte</option>
                                    <option value="CHEF_EQUIPE">Chef d'équipe de récolte</option>
                                    <option value="RESPONSABLE_LOGISTIQUE">Responsable logistique</option>
                                    <option value="RESPONSABLE_PRESSOIR">Responsable du pressoir</option>
                                    <option value="ADMIN">Administrateur</option>
                                </select>
                            </div>
                            <div class="mb-2">
                                <label class="small fw-semibold">Nouveau mot de passe (optionnel)</label>
                                <input type="password" name="motDePasse" class="form-control form-control-sm" placeholder="Laisser vide pour conserver">
                            </div>
                        </div>
                        <div class="modal-footer">
                            <button type="button" class="btn btn-sm btn-secondary" data-bs-dismiss="modal">Annuler</button>
                            <button type="submit" class="btn btn-sm btn-olive">Enregistrer</button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    </c:if>

    <c:if test="${activeTab == 'xml' && role == 'ADMIN'}">
        <div class="row g-4 mb-4">
            <div class="col-lg-7">
                <div class="card card-olive p-3 h-100">
                    <h5 class="fw-bold mb-2"><i class="bi bi-file-earmark-arrow-up me-2 text-success"></i>Importer et valider un document XML</h5>
                    <p class="small text-muted mb-3">L'import est appliqué uniquement si le document respecte son schéma XSD.</p>
                    <form id="xmlExchangeForm" data-api-base="${pageContext.request.contextPath}/api/xml/admin">
                        <div class="mb-2">
                            <label for="xmlFormat" class="small fw-semibold">Type de document / schéma XSD</label>
                            <select id="xmlFormat" class="form-select form-select-sm">
                                <option value="oliveconnect">Référentiels — vergers et ressources — oliveconnect.xsd</option>
                                <option value="ressources">Ressources seulement — oliveconnect.xsd</option>
                                <option value="meteo">Données météo — meteo-maturite.xsd</option>
                                <option value="pressoir">Réceptions pressoir — pressoir-reception.xsd</option>
                            </select>
                        </div>
                        <p class="small text-muted">Les nouveaux vergers sont rattachés à l’agriculteur indiqué par son ID dans le XML. Les IDs déjà présents ne sont pas réimportés.</p>
                        <div class="mb-3">
                            <label for="xmlFile" class="small fw-semibold">Fichier XML</label>
                            <input id="xmlFile" type="file" class="form-control form-control-sm" accept=".xml,application/xml,text/xml" required/>
                        </div>
                        <div class="d-flex flex-wrap gap-2">
                            <button type="submit" class="btn btn-olive btn-sm">Importer les données</button>
                            <button id="validateXmlButton" type="button" class="btn btn-outline-success btn-sm">Valider XSD seulement</button>
                        </div>
                    </form>
                    <div id="xmlFeedback" class="alert d-none mt-3 mb-0" role="status" aria-live="polite">
                        <pre id="xmlFeedbackDetails" class="small text-break mb-0"></pre>
                    </div>
                </div>
            </div>
            <div class="col-lg-5">
                <div class="card card-olive p-3 h-100">
                    <h5 class="fw-bold mb-2"><i class="bi bi-file-earmark-arrow-down me-2 text-success"></i>Exporter les données XML</h5>
                    <p class="small text-muted mb-3">Téléchargez l'ensemble des données OliveConnect après vérification par oliveconnect.xsd.</p>
                    <div>
                        <a class="btn btn-outline-success btn-sm" href="${pageContext.request.contextPath}/api/xml/admin/export/all">
                            <i class="bi bi-download me-1"></i>Exporter toutes les données
                        </a>
                    </div>
                </div>
            </div>
        </div>
        <div class="card card-olive p-3 mb-4">
            <div class="mb-3">
                <h5 class="fw-bold mb-1"><i class="bi bi-diagram-3 me-2 text-success"></i>Systèmes externes</h5>
                <p class="small text-muted mb-0">Vue informative des intégrations XML disponibles. Ces systèmes communiquent avec OliveConnect via l'API; ils ne sont pas des comptes utilisateurs.</p>
            </div>
            <div class="row g-3">
                <div class="col-md-4">
                    <div class="border rounded p-3 h-100">
                        <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                            <h6 class="fw-bold mb-0">Météo et maturité</h6>
                            <span class="badge bg-info text-dark">Entrant</span>
                        </div>
                        <p class="small text-muted mb-2">Transmet les mesures météo et les niveaux de maturité des vergers.</p>
                        <code class="small d-block">POST /api/xml/sync-meteo</code>
                        <span class="small text-muted">XSD : meteo-maturite.xsd</span>
                    </div>
                </div>
                <div class="col-md-4">
                    <div class="border rounded p-3 h-100">
                        <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                            <h6 class="fw-bold mb-0">Référentiels</h6>
                            <span class="badge bg-info text-dark">Entrant</span>
                        </div>
                        <p class="small text-muted mb-2">Transmet les vergers et les ressources de référence.</p>
                        <code class="small d-block">POST /api/xml/import-referentiels</code>
                        <span class="small text-muted">XSD : oliveconnect.xsd</span>
                    </div>
                </div>
                <div class="col-md-4">
                    <div class="border rounded p-3 h-100">
                        <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                            <h6 class="fw-bold mb-0">Pressoirs</h6>
                            <span class="badge bg-info text-dark">Entrant</span>
                        </div>
                        <p class="small text-muted mb-2">Transmet les mises à jour des pressoirs et les lots réceptionnés.</p>
                        <code class="small d-block">POST /api/xml/sync-pressoir</code>
                        <span class="small text-muted">XSD : pressoir-reception.xsd</span>
                    </div>
                </div>
            </div>
            <div class="border-top mt-3 pt-3">
                <span class="badge bg-success-subtle text-success me-2">Sortant</span>
                <span class="small text-muted">Les systèmes externes peuvent récupérer les données avec
                    <code>GET /api/xml/vergers</code>, <code>/api/xml/tournees</code> ou <code>/api/xml/all</code>.
                </span>
            </div>
        </div>
        <div class="card card-olive p-3">
            <div class="d-flex justify-content-between align-items-center mb-3">
                <h5 class="fw-bold mb-0"><i class="bi bi-arrow-left-right me-2 text-success"></i>Superviser les échanges XML</h5>
                <span class="badge bg-success-subtle text-success">${data.echangesXML.size()} échanges</span>
            </div>
            <div class="table-responsive">
                <table class="table table-sm table-hover align-middle mb-0">
                    <thead class="table-light">
                    <tr><th>Date</th><th>Flux</th><th>Statut</th><th>Détails</th><th>Superviseur</th></tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty data.echangesXML}">
                            <tr><td colspan="5" class="text-center text-muted py-4">Aucun échange XML enregistré.</td></tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="exchange" items="${data.echangesXML}">
                                <tr>
                                    <td class="small text-nowrap"><c:out value="${exchange.dateEchange}"/></td>
                                    <td><c:out value="${exchange.typeFlux}"/></td>
                                    <td>
                                        <span class="badge ${exchange.statut == 'VALIDE_XSD' ? 'bg-success' : ((exchange.statut == 'ECHEC_XSD' or exchange.statut == 'ECHEC_IMPORT') ? 'bg-danger' : 'bg-secondary')}">
                                            <c:out value="${exchange.statut}"/>
                                        </span>
                                    </td>
                                    <td class="small text-break"><c:out value="${exchange.details}"/></td>
                                    <td class="small"><c:out value="${exchange.superviseurRef.nomComplet}" default="—"/></td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                    </tbody>
                </table>
            </div>
        </div>
    </c:if>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script>
    if (document.getElementById('dashMap')) {
        const map = L.map('dashMap').setView([34.78, 10.60], 9);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution: '© OpenStreetMap' }).addTo(map);
        const vergers = [
            <c:choose>
            <c:when test="${role == 'AGRICULTEUR'}">
                <c:forEach var="v" items="${visibleVergersGeolocalises}" varStatus="st">
                { id: "${v.idVerger}", nom: "${v.nom}", variete: "${v.variete}", maturite: ${v.maturite},
                  lat: ${v.latitude}, lng: ${v.longitude} }${!st.last ? ',' : ''}
                </c:forEach>
            </c:when>
            <c:otherwise>
            <c:forEach var="v" items="${visibleVergers}" varStatus="st">
            { id: "${v.idVerger}", nom: "${v.nom}", variete: "${v.variete}", maturite: ${v.maturite},
              lat: ${v.latitude != null ? v.latitude : 34.74}, lng: ${v.longitude != null ? v.longitude : 10.76} }${!st.last ? ',' : ''}
            </c:forEach>
            </c:otherwise>
            </c:choose>
        ];
        vergers.forEach(v => {
            const color = v.maturite >= 85 ? '#dc3545' : (v.maturite >= 65 ? '#f59e0b' : '#2d5a27');
            L.circleMarker([v.lat, v.lng], { radius: 10, fillColor: color, color: '#fff', weight: 2, fillOpacity: 0.9 })
             .addTo(map).bindPopup(`<strong>\${v.nom} (\${v.id})</strong><br>\${v.variete} — Maturité : <b>\${v.maturite}%</b>`);
        });
    }
    function detectGps(latitudeId, longitudeId) {
        if (navigator.geolocation) {
            navigator.geolocation.getCurrentPosition(pos => {
                document.getElementById(latitudeId || 'latInput').value = pos.coords.latitude.toFixed(4);
                document.getElementById(longitudeId || 'lngInput').value = pos.coords.longitude.toFixed(4);
            });
        }
    }
    function openEditUser(id, prenom, nom, email, role) {
        document.getElementById('editUserId').value = id;
        document.getElementById('editPrenom').value = prenom;
        document.getElementById('editNom').value = nom;
        document.getElementById('editEmail').value = email;
        document.getElementById('editRole').value = role;
        new bootstrap.Modal(document.getElementById('editUserModal')).show();
    }
    function openEditVerger(id, nom, superficie, localisation, variete, maturite, latitude, longitude) {
        document.getElementById('editVergerId').value = id;
        document.getElementById('editVergerNom').value = nom;
        document.getElementById('editVergerSup').value = superficie;
        document.getElementById('editVergerLoc').value = localisation;
        document.getElementById('editVergerVar').value = variete;
        document.getElementById('editVergerMat').value = maturite;
        document.getElementById('editVergerLat').value = latitude === 'null' ? '' : latitude;
        document.getElementById('editVergerLng').value = longitude === 'null' ? '' : longitude;
        new bootstrap.Modal(document.getElementById('editVergerModal')).show();
    }
    function openEditTournee(id, dateDebut, dateFin) {
        document.getElementById('editTourneeId').value = id;
        document.getElementById('editTourneeDebut').value = dateDebut;
        document.getElementById('editTourneeFin').value = dateFin;
        new bootstrap.Modal(document.getElementById('editTourneeModal')).show();
    }
    function openEditRecolte(id, type, quantiteEstimee) {
        document.getElementById('editRecolteId').value = id;
        document.getElementById('editRecolteType').value = type;
        document.getElementById('editRecolteQuantite').value = quantiteEstimee;
        new bootstrap.Modal(document.getElementById('editRecolteModal')).show();
    }
    function openEditRessource(id, nom, etat, capacite) {
        document.getElementById('editResId').value = id;
        document.getElementById('editResNom').value = nom;
        document.getElementById('editResEtat').value = etat;
        document.getElementById('editResCap').value = capacite;
        new bootstrap.Modal(document.getElementById('editRessourceModal')).show();
    }
    const receptionTournee = document.getElementById('receptionTournee');
    const receptionPoids = document.getElementById('receptionPoids');
    const receptionQuantiteInfo = document.getElementById('receptionQuantiteInfo');
    if (receptionTournee && receptionPoids && receptionQuantiteInfo) {
        const updateReceptionQuantity = () => {
            const option = receptionTournee.options[receptionTournee.selectedIndex];
            if (!option) {
                return;
            }
            const quantiteDeclaree = option.dataset.quantiteDeclaree;
            receptionPoids.value = quantiteDeclaree;
            receptionQuantiteInfo.textContent = 'Cette quantité est fixée selon la déclaration du chef d’équipe.';
        };
        receptionTournee.addEventListener('change', updateReceptionQuantity);
        updateReceptionQuantity();
    }
    const xmlExchangeForm = document.getElementById('xmlExchangeForm');
    if (xmlExchangeForm) {
        const xmlRoutes = {
            oliveconnect: { import: '/import-referentiels', validate: '/validate-oliveconnect' },
            ressources: { import: '/import-ressources', validate: '/validate-ressources' },
            meteo: { import: '/sync-meteo', validate: '/validate-meteo' },
            pressoir: { import: '/sync-pressoir', validate: '/validate-pressoir' }
        };
        const xmlFile = document.getElementById('xmlFile');
        const xmlFormat = document.getElementById('xmlFormat');
        const xmlFeedback = document.getElementById('xmlFeedback');
        const xmlFeedbackDetails = document.getElementById('xmlFeedbackDetails');
        const apiBase = xmlExchangeForm.dataset.apiBase;
        const validateXmlButton = document.getElementById('validateXmlButton');

        async function sendXmlDocument(operation) {
            if (!xmlFile.files.length) {
                xmlFile.reportValidity();
                return;
            }
            const route = xmlRoutes[xmlFormat.value];
            xmlFeedback.className = 'alert alert-info mt-3 mb-0';
            xmlFeedbackDetails.textContent = operation === 'import'
                ? 'Validation XSD puis import en cours…'
                : 'Validation XSD en cours…';
            xmlExchangeForm.querySelector('button[type="submit"]').disabled = true;
            validateXmlButton.disabled = true;
            try {
                const xml = await xmlFile.files[0].text();
                const response = await fetch(apiBase + route[operation], {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/xml; charset=UTF-8' },
                    body: xml
                });
                const responseText = await response.text();
                xmlFeedback.className = 'alert ' + (response.ok ? 'alert-success' : 'alert-danger') + ' mt-3 mb-0';
                xmlFeedbackDetails.textContent = response.ok
                    ? (operation === 'import' ? 'Document validé et importé.' : 'Document conforme au XSD.') + '\n' + responseText
                    : responseText;
                if (response.status === 200 || response.status === 400) {
                    window.setTimeout(() => window.location.reload(), 1500);
                }
            } catch (error) {
                xmlFeedback.className = 'alert alert-danger mt-3 mb-0';
                xmlFeedbackDetails.textContent = 'Échec de l’échange XML : ' + error.message;
            } finally {
                xmlExchangeForm.querySelector('button[type="submit"]').disabled = false;
                validateXmlButton.disabled = false;
            }
        }

        xmlExchangeForm.addEventListener('submit', event => {
            event.preventDefault();
            sendXmlDocument('import');
        });
        validateXmlButton.addEventListener('click', () => sendXmlDocument('validate'));
    }
</script>

<!-- Modal Modifier Verger -->
<div class="modal fade" id="editVergerModal" tabindex="-1">
    <div class="modal-dialog"><div class="modal-content">
        <form method="post" action="${pageContext.request.contextPath}/app">
            <input type="hidden" name="action" value="updateVerger"/>
            <input type="hidden" name="tab" value="vergers"/>
            <input type="hidden" name="vergerId" id="editVergerId"/>
            <div class="modal-header bg-success text-white"><h5 class="modal-title">Modifier le verger</h5><button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal"></button></div>
            <div class="modal-body">
                <div class="mb-2"><label class="small fw-semibold">Nom</label><input type="text" name="nom" id="editVergerNom" class="form-control form-control-sm" required></div>
                <div class="row g-2 mb-2">
                    <div class="col"><label class="small fw-semibold">Superficie (ha)</label><input type="number" step="0.1" name="superficie" id="editVergerSup" class="form-control form-control-sm" required></div>
                    <div class="col"><label class="small fw-semibold">Maturité (%)</label><input type="number" step="0.1" min="0" max="100" name="maturite" id="editVergerMat" class="form-control form-control-sm" required></div>
                </div>
                <div class="mb-2"><label class="small fw-semibold">Variété</label><input type="text" name="variete" id="editVergerVar" class="form-control form-control-sm" required></div>
                <div class="mb-2"><label class="small fw-semibold">Localisation</label><input type="text" name="localisation" id="editVergerLoc" class="form-control form-control-sm" required></div>
                <div class="row g-2 align-items-end">
                    <div class="col">
                        <label class="small fw-semibold" for="editVergerLat">Latitude</label>
                        <input type="number" step="any" min="-90" max="90" name="latitude" id="editVergerLat" class="form-control form-control-sm">
                    </div>
                    <div class="col">
                        <label class="small fw-semibold" for="editVergerLng">Longitude</label>
                        <input type="number" step="any" min="-180" max="180" name="longitude" id="editVergerLng" class="form-control form-control-sm">
                    </div>
                    <div class="col-auto">
                        <button type="button" class="btn btn-sm btn-outline-secondary" onclick="detectGps('editVergerLat', 'editVergerLng')" title="Utiliser ma position actuelle">
                            <i class="bi bi-crosshair" aria-hidden="true"></i>
                        </button>
                    </div>
                </div>
            </div>
            <div class="modal-footer"><button type="button" class="btn btn-sm btn-secondary" data-bs-dismiss="modal">Annuler</button><button type="submit" class="btn btn-sm btn-olive">Enregistrer</button></div>
        </form>
    </div></div>
</div>

<!-- Modal Modifier Tournée -->
<div class="modal fade" id="editTourneeModal" tabindex="-1">
    <div class="modal-dialog"><div class="modal-content">
        <form method="post" action="${pageContext.request.contextPath}/app">
            <input type="hidden" name="action" value="updateTournee"/>
            <input type="hidden" name="tab" value="recoltes"/>
            <input type="hidden" name="tourneeId" id="editTourneeId"/>
            <div class="modal-header bg-success text-white"><h5 class="modal-title">Modifier les dates de la tournée</h5><button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal"></button></div>
            <div class="modal-body">
                <div class="row g-2 mb-2">
                    <div class="col"><label class="small fw-semibold">Date début</label><input type="date" name="dateDebut" id="editTourneeDebut" class="form-control form-control-sm" required></div>
                    <div class="col"><label class="small fw-semibold">Date fin</label><input type="date" name="dateFin" id="editTourneeFin" class="form-control form-control-sm" required></div>
                </div>
                <p class="small text-muted mb-0">Les ressources affectées seront soumises à une nouvelle validation logistique.</p>
            </div>
            <div class="modal-footer"><button type="button" class="btn btn-sm btn-secondary" data-bs-dismiss="modal">Annuler</button><button type="submit" class="btn btn-sm btn-olive">Enregistrer</button></div>
        </form>
    </div></div>
</div>

<!-- Modal Modifier Récolte -->
<div class="modal fade" id="editRecolteModal" tabindex="-1" aria-labelledby="editRecolteTitle" aria-hidden="true">
    <div class="modal-dialog"><div class="modal-content">
        <form method="post" action="${pageContext.request.contextPath}/app">
            <input type="hidden" name="action" value="modifyRecolte"/>
            <input type="hidden" name="tab" value="recoltes"/>
            <input type="hidden" name="recolteId" id="editRecolteId"/>
            <div class="modal-header bg-success text-white">
                <h5 class="modal-title" id="editRecolteTitle">Modifier la récolte</h5>
                <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Fermer"></button>
            </div>
            <div class="modal-body">
                <p class="small text-muted">Le type et la quantité estimée peuvent être modifiés jusqu'au démarrage de la tournée.</p>
                <div class="mb-2">
                    <label class="form-label small fw-semibold" for="editRecolteType">Type</label>
                    <select name="type" id="editRecolteType" class="form-select" required>
                        <option value="planifiée">Planifiée</option>
                        <option value="urgente">Urgente</option>
                    </select>
                </div>
                <div class="mb-2">
                    <label class="form-label small fw-semibold" for="editRecolteQuantite">Quantité estimée (kg)</label>
                    <input type="number" step="any" min="1" name="quantiteEstimee" id="editRecolteQuantite" class="form-control" required>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-sm btn-secondary" data-bs-dismiss="modal">Annuler</button>
                <button type="submit" class="btn btn-sm btn-olive">Enregistrer</button>
            </div>
        </form>
    </div></div>
</div>

<!-- Modal Modifier Ressource -->
<div class="modal fade" id="editRessourceModal" tabindex="-1">
    <div class="modal-dialog"><div class="modal-content">
        <form method="post" action="${pageContext.request.contextPath}/app">
            <input type="hidden" name="action" value="updateRessource"/>
            <input type="hidden" name="tab" value="ressources"/>
            <input type="hidden" name="ressourceId" id="editResId"/>
            <div class="modal-header bg-success text-white"><h5 class="modal-title">Modifier la ressource</h5><button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal"></button></div>
            <div class="modal-body">
                <div class="mb-2"><label class="small fw-semibold">Nom</label><input type="text" name="nom" id="editResNom" class="form-control form-control-sm" required></div>
                <div class="mb-2"><label class="small fw-semibold">État</label>
                    <select name="etat" id="editResEtat" class="form-select form-select-sm">
                        <option value="Disponible">Disponible</option><option value="En mission">En mission</option><option value="Maintenance">Maintenance</option>
                    </select>
                </div>
                <div class="mb-2"><label class="small fw-semibold">Capacité (si Benne, kg)</label><input type="number" name="capacite" id="editResCap" class="form-control form-control-sm"></div>
            </div>
            <div class="modal-footer"><button type="button" class="btn btn-sm btn-secondary" data-bs-dismiss="modal">Annuler</button><button type="submit" class="btn btn-sm btn-olive">Enregistrer</button></div>
        </form>
    </div></div>
</div>
</body>
</html>
