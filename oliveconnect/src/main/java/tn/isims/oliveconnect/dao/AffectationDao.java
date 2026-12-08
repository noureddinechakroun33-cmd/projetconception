package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.Affectation;
import tn.isims.oliveconnect.model.Tournee;
import tn.isims.oliveconnect.xml.XmlService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class AffectationDao {

    private final TourneeDao tourneeDao;

    public AffectationDao(TourneeDao tourneeDao) {
        this.tourneeDao = Objects.requireNonNull(tourneeDao, "tourneeDao");
    }

    public List<Affectation> findAll(String tourneeId) {
        return findTournee(tourneeId).map(t -> List.copyOf(t.getAffectations())).orElseGet(List::of);
    }

    public Optional<Affectation> findById(String tourneeId, String affectationId) {
        if (affectationId == null || affectationId.isBlank()) {
            return Optional.empty();
        }
        return findTournee(tourneeId)
                .flatMap(tournee -> tournee.getAffectations().stream()
                        .filter(a -> Objects.equals(affectationId, a.getIdAffectation()))
                        .findFirst());
    }

    public XmlService.ValidationResult save(String tourneeId, Affectation affectation) {
        Objects.requireNonNull(affectation, "affectation");
        Tournee tournee = findTournee(tourneeId)
                .orElseThrow(() -> new IllegalArgumentException("Tournee not found: " + tourneeId));
        String id = affectation.getIdAffectation();
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Affectation id must not be blank");
        }
        for (int i = 0; i < tournee.getAffectations().size(); i++) {
            if (Objects.equals(id, tournee.getAffectations().get(i).getIdAffectation())) {
                tournee.getAffectations().set(i, affectation);
                return tourneeDao.save(tournee);
            }
        }
        tournee.getAffectations().add(affectation);
        return tourneeDao.save(tournee);
    }

    public XmlService.ValidationResult deleteById(String tourneeId, String affectationId) {
        if (affectationId == null || affectationId.isBlank()) {
            throw new IllegalArgumentException("affectationId must not be blank");
        }
        Tournee tournee = findTournee(tourneeId)
                .orElseThrow(() -> new IllegalArgumentException("Tournee not found: " + tourneeId));
        boolean removed = tournee.getAffectations().removeIf(a -> Objects.equals(affectationId, a.getIdAffectation()));
        return removed
                ? tourneeDao.save(tournee)
                : new XmlService.ValidationResult(true, List.of());
    }

    private Optional<Tournee> findTournee(String id) {
        return id == null || id.isBlank() ? Optional.empty() : tourneeDao.findById(id);
    }
}
