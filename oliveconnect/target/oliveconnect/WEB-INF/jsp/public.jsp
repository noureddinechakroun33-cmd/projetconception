<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>OliveConnect — Coopérative Oléicole Connectée de Sfax</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.css" rel="stylesheet">
    <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/oliveconnect.css?v=2026-12-06"/>
</head>
<body>
<%@ include file="fragments/navbar.jspf" %>

<div class="container py-4">
    <%@ include file="fragments/alerts.jspf" %>

    <!-- Hero -->
    <div class="hero-olive p-4 p-md-5 mb-4 shadow">
        <div class="row align-items-center g-4">
            <div class="col-lg-8">
                <span class="badge bg-warning text-dark fw-semibold mb-2 px-3 py-2 rounded-pill">Coopérative Oléicole de Sfax · Campagne 2026–2027</span>
                <h1 class="display-5 fw-bold mb-3">Gestion intelligente de la collecte des olives</h1>
                <p class="lead mb-4 opacity-90">
                    Consultez la carte publique des vergers de la région de Sfax, suivez l'évolution de la maturité et rejoignez notre réseau de producteurs connectés.
                </p>
                <div class="d-flex flex-wrap gap-3">
                    <div class="bg-white bg-opacity-10 rounded-3 px-3 py-2">
                        <div class="small opacity-75">Vergers suivis</div>
                        <div class="fs-5 fw-bold">${data.vergers.size()}</div>
                    </div>
                    <div class="bg-white bg-opacity-10 rounded-3 px-3 py-2">
                        <div class="small opacity-75">Récoltes déclarées</div>
                        <div class="fs-5 fw-bold">${data.recoltes.size()}</div>
                    </div>
                    <div class="bg-white bg-opacity-10 rounded-3 px-3 py-2">
                        <div class="small opacity-75">Capacité Pressoirs</div>
                        <div class="fs-5 fw-bold">${capacitePressoirs} kg</div>
                    </div>
                </div>
            </div>
            <div class="col-lg-4">
                <div class="card card-olive text-dark p-3">
                    <h5 class="fw-bold mb-3"><i class="bi bi-shield-lock me-2 text-success"></i>Connexion</h5>
                    <form method="post" action="${pageContext.request.contextPath}/auth">
                        <input type="hidden" name="action" value="login"/>
                        <div class="mb-2">
                            <input type="email" name="email" class="form-control form-control-sm" placeholder="Email (ex: admin@oliveconnect.tn)" required>
                        </div>
                        <div class="mb-3">
                            <input type="password" name="password" class="form-control form-control-sm" placeholder="Mot de passe" required>
                        </div>
                        <button type="submit" class="btn btn-olive w-100 btn-sm fw-semibold">Se connecter</button>
                    </form>
                </div>
            </div>
        </div>
    </div>

    <!-- Carte Publique des Vergers -->
    <div class="row g-4">
        <div class="col-lg-8">
            <div class="card card-olive p-3 h-100">
                <div class="d-flex justify-content-between align-items-center mb-3">
                    <h5 class="fw-bold mb-0"><i class="bi bi-map me-2 text-success"></i>Carte interactive des vergers (Sfax)</h5>
                    <span class="badge bg-success-subtle text-success">Vue Visiteur</span>
                </div>
                <div id="publicMap" class="map-container mb-3"></div>
                <div class="table-responsive">
                    <table class="table table-sm table-hover align-middle mb-0">
                        <thead class="table-light">
                        <tr>
                            <th>Verger</th>
                            <th>Variété</th>
                            <th>Superficie</th>
                            <th>Maturité</th>
                            <th>Localisation</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="v" items="${data.vergers}">
                            <tr>
                                <td class="fw-semibold">${v.nom} <span class="text-muted small">(${v.idVerger})</span></td>
                                <td><span class="badge bg-secondary-subtle text-dark">${v.variete}</span></td>
                                <td>${v.superficie} ha</td>
                                <td>
                                    <span class="badge ${v.maturite >= 85 ? 'bg-danger' : (v.maturite >= 65 ? 'bg-warning text-dark' : 'bg-success')}">
                                        ${v.maturite}%
                                    </span>
                                </td>
                                <td class="small text-muted">${v.localisation}</td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>

        <div class="col-lg-4">
            <div class="card card-olive p-4">
                <h6 class="fw-bold mb-2"><i class="bi bi-info-circle me-2 text-success"></i>À propos de la coopérative</h6>
                <p class="small text-muted mb-3">
                    OliveConnect coordonne les adhérents, les équipes de récolte sur le terrain, la logistique et les huileries partenaires de Sfax.
                </p>
                <div class="d-grid gap-2">
                    <a href="${pageContext.request.contextPath}/signup" class="btn btn-outline-olive btn-sm fw-semibold">
                        <i class="bi bi-person-plus me-1"></i>Créer un compte adhérent
                    </a>
                    <a href="${pageContext.request.contextPath}/login" class="btn btn-outline-secondary btn-sm">
                        <i class="bi bi-box-arrow-in-right me-1"></i>Accès espace membre
                    </a>
                </div>
            </div>
        </div>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script>
    const map = L.map('publicMap').setView([34.78, 10.60], 9);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap'
    }).addTo(map);

    const vergers = [
        <c:forEach var="v" items="${data.vergers}" varStatus="st">
        {
            id: "${v.idVerger}",
            nom: "${v.nom}",
            variete: "${v.variete}",
            maturite: ${v.maturite},
            superficie: ${v.superficie},
            lat: ${v.latitude != null ? v.latitude : 34.74},
            lng: ${v.longitude != null ? v.longitude : 10.76}
        }${!st.last ? ',' : ''}
        </c:forEach>
    ];

    vergers.forEach(v => {
        const color = v.maturite >= 85 ? '#dc3545' : (v.maturite >= 65 ? '#f59e0b' : '#2d5a27');
        L.circleMarker([v.lat, v.lng], {
            radius: 10,
            fillColor: color,
            color: '#fff',
            weight: 2,
            fillOpacity: 0.9
        }).addTo(map).bindPopup(
            `<strong>\${v.nom} (\${v.id})</strong><br>Variété : \${v.variete}<br>Superficie : \${v.superficie} ha<br>Maturité : <b>\${v.maturite}%</b>`
        );
    });
</script>
</body>
</html>
