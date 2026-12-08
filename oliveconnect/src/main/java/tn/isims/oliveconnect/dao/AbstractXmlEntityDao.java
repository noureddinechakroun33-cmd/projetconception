package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.xml.XmlService;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

abstract class AbstractXmlEntityDao<T> implements ModelDao<T> {

    private final OliveConnectDao store;
    private final Function<OliveConnectData, List<? super T>> collection;
    private final Class<T> modelType;
    private final Function<T, String> idProvider;

    AbstractXmlEntityDao(
            OliveConnectDao store,
            Function<OliveConnectData, List<? super T>> collection,
            Class<T> modelType,
            Function<T, String> idProvider) {
        this.store = Objects.requireNonNull(store, "store");
        this.collection = Objects.requireNonNull(collection, "collection");
        this.modelType = Objects.requireNonNull(modelType, "modelType");
        this.idProvider = Objects.requireNonNull(idProvider, "idProvider");
    }

    @Override
    public List<T> findAll() {
        List<T> results = new ArrayList<>();
        for (Object value : collection.apply(store.loadData())) {
            if (modelType.isInstance(value)) {
                results.add(modelType.cast(value));
            }
        }
        return List.copyOf(results);
    }

    @Override
    public Optional<T> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        for (Object value : collection.apply(store.loadData())) {
            if (modelType.isInstance(value)) {
                T entity = modelType.cast(value);
                if (Objects.equals(id, idProvider.apply(entity))) {
                    return Optional.of(entity);
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public XmlService.ValidationResult save(T entity) {
        Objects.requireNonNull(entity, "entity");
        if (!modelType.isInstance(entity)) {
            throw new IllegalArgumentException("Expected entity type " + modelType.getSimpleName());
        }
        String id = idProvider.apply(entity);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(modelType.getSimpleName() + " id must not be blank");
        }

        OliveConnectData data = store.loadData();
        List<? super T> entities = collection.apply(data);
        for (int i = 0; i < entities.size(); i++) {
            Object existing = entities.get(i);
            if (modelType.isInstance(existing)
                    && Objects.equals(id, idProvider.apply(modelType.cast(existing)))) {
                entities.set(i, entity);
                return store.saveData(data);
            }
        }
        entities.add(entity);
        return store.saveData(data);
    }

    @Override
    public XmlService.ValidationResult deleteById(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        OliveConnectData data = store.loadData();
        List<? super T> entities = collection.apply(data);
        boolean removed = false;
        for (int i = entities.size() - 1; i >= 0; i--) {
            Object existing = entities.get(i);
            if (modelType.isInstance(existing)
                    && Objects.equals(id, idProvider.apply(modelType.cast(existing)))) {
                entities.remove(i);
                removed = true;
            }
        }
        return removed
                ? store.saveData(data)
                : new XmlService.ValidationResult(true, List.of());
    }
}
