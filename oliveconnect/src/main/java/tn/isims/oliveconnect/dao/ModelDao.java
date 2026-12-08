package tn.isims.oliveconnect.dao;

import tn.isims.oliveconnect.xml.XmlService;

import java.util.List;
import java.util.Optional;

public interface ModelDao<T> {

    List<T> findAll();

    Optional<T> findById(String id);

    XmlService.ValidationResult save(T entity);

    XmlService.ValidationResult deleteById(String id);
}
