<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Inscription Adhérent — OliveConnect</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.css" rel="stylesheet">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/oliveconnect.css?v=2026-12-06"/>
</head>
<body>
<%@ include file="fragments/navbar.jspf" %>

<div class="container py-5">
    <div class="row justify-content-center">
        <div class="col-md-7 col-lg-6">
            <%@ include file="fragments/alerts.jspf" %>
            <div class="card card-olive p-4 shadow">
                <div class="text-center mb-4">
                    <i class="bi bi-person-plus-fill text-success fs-1"></i>
                    <h3 class="fw-bold mt-2">Demande d'inscription (Sign Up)</h3>
                    <p class="text-muted small">
                        En tant que <strong>Visiteur</strong>, soumettez votre demande d'adhésion à la coopérative.
                        Dès validation par l'Administrateur, votre compte <strong>Agriculteur</strong> est créé dans BaseX.
                    </p>
                </div>

                <form method="post" action="${pageContext.request.contextPath}/auth">
                    <input type="hidden" name="action" value="register"/>
                    <div class="row g-3 mb-3">
                        <div class="col-md-6">
                            <label class="form-label small fw-semibold">Prénom</label>
                            <input type="text" name="prenom" class="form-control" placeholder="Ex: Hedi" required>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label small fw-semibold">Nom</label>
                            <input type="text" name="nom" class="form-control" placeholder="Ex: Chakroun" required>
                        </div>
                    </div>
                    <div class="mb-3">
                        <label class="form-label small fw-semibold">Adresse email</label>
                        <input type="email" name="email" class="form-control" placeholder="hedi.chakroun@sfax-agro.tn" required>
                    </div>
                    <div class="row g-3 mb-3">
                        <div class="col-md-6">
                            <label class="form-label small fw-semibold">Téléphone</label>
                            <input type="text" name="telephone" class="form-control" placeholder="+216 20 000 000" required>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label small fw-semibold">Région / Délégation</label>
                            <input type="text" name="region" class="form-control" placeholder="Sfax, Agareb, El Hencha..." required>
                        </div>
                    </div>
                    <div class="mb-4">
                        <label class="form-label small fw-semibold">Mot de passe souhaité</label>
                        <input type="password" name="motDePasse" class="form-control" placeholder="Choisissez un mot de passe" required>
                    </div>
                    <button type="submit" class="btn btn-olive w-100 fw-semibold py-2">
                        <i class="bi bi-send-check me-1"></i>Envoyer la demande d'inscription
                    </button>
                </form>

                <div class="text-center mt-3">
                    <span class="small text-muted">Déjà inscrit ?</span>
                    <a href="${pageContext.request.contextPath}/login" class="small fw-semibold text-success text-decoration-none">Se connecter</a>
                </div>
            </div>
        </div>
    </div>
</div>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
