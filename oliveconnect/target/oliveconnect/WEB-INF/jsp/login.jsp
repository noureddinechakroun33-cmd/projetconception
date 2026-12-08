<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Connexion — OliveConnect</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.css" rel="stylesheet">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/oliveconnect.css?v=2026-12-06"/>
</head>
<body>
<%@ include file="fragments/navbar.jspf" %>

<div class="container py-5">
    <div class="row justify-content-center">
        <div class="col-md-6 col-lg-5">
            <%@ include file="fragments/alerts.jspf" %>
            <div class="card card-olive p-4 shadow">
                <div class="text-center mb-4">
                    <i class="bi bi-tree-fill text-success fs-1"></i>
                    <h3 class="fw-bold mt-2">Connexion à OliveConnect</h3>
                    <p class="text-muted small">Authentification par profil (Base XML BaseX : <code>oliveconnect</code>)</p>
                </div>

                <form method="post" action="${pageContext.request.contextPath}/auth">
                    <input type="hidden" name="action" value="login"/>
                    <div class="mb-3">
                        <label class="form-label small fw-semibold">Adresse email</label>
                        <input type="email" name="email" class="form-control" placeholder="ex: mohamed.bensalah@oliveconnect.tn" required>
                    </div>
                    <div class="mb-3">
                        <label class="form-label small fw-semibold">Mot de passe</label>
                        <input type="password" name="password" class="form-control" placeholder="••••••••" required>
                    </div>
                    <button type="submit" class="btn btn-olive w-100 fw-semibold py-2">
                        <i class="bi bi-box-arrow-in-right me-1"></i>Se connecter
                    </button>
                </form>

                <div class="text-center mt-3">
                    <span class="small text-muted">Pas encore adhérent ?</span>
                    <a href="${pageContext.request.contextPath}/signup" class="small fw-semibold text-success text-decoration-none">Demander son inscription</a>
                </div>

                <hr class="my-4">
                <form method="post" action="${pageContext.request.contextPath}/auth" class="m-0">
                    <input type="hidden" name="action" value="login"/>
                    <label for="quickUserId" class="small fw-semibold text-muted d-block mb-2">
                        Accès démo rapide (1 clic)
                    </label>
                    <select id="quickUserId" name="quickUserId" class="form-select form-select-sm"
                            required onchange="this.form.submit()">
                        <option value="" selected disabled>Choisir un profil...</option>
                    <c:forEach var="u" items="${data.utilisateurs}">
                        <option value="${u.id}">${u.role} — ${u.nomComplet}</option>
                    </c:forEach>
                    </select>
                    <noscript>
                        <button type="submit" class="btn btn-outline-olive btn-sm w-100 mt-2">
                            Se connecter avec ce profil
                        </button>
                    </noscript>
                </form>
            </div>
        </div>
    </div>
</div>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
