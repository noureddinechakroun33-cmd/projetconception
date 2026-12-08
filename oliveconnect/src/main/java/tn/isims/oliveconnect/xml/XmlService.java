package tn.isims.oliveconnect.xml;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import tn.isims.oliveconnect.model.MeteoMaturiteSync;
import tn.isims.oliveconnect.model.OliveConnectData;
import tn.isims.oliveconnect.model.PressoirSync;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.net.URL;

/**
 * Service central pour la sérialisation/désérialisation JAXB et la validation XSD.
 */
public class XmlService {

    private static final JAXBContext JAXB_CONTEXT;

    static {
        try {
            JAXB_CONTEXT = JAXBContext.newInstance(
                OliveConnectData.class,
                MeteoMaturiteSync.class,
                PressoirSync.class
            );
        } catch (JAXBException e) {
            throw new RuntimeException("Erreur d'initialisation JAXBContext", e);
        }
    }

    public static class ValidationResult {
        private final boolean valid;
        private final List<String> errors;

        public ValidationResult(boolean valid, List<String> errors) {
            this.valid = valid;
            this.errors = errors;
        }

        public boolean isValid() { return valid; }
        public List<String> getErrors() { return errors; }
    }

    public static String marshal(Object object) {
        try {
            Marshaller marshaller = JAXB_CONTEXT.createMarshaller();
            marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
            marshaller.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");
            StringWriter sw = new StringWriter();
            marshaller.marshal(object, sw);
            return sw.toString();
        } catch (JAXBException e) {
            throw new RuntimeException("Erreur de sérialisation JAXB : " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T unmarshal(String xmlContent, Class<T> expectedType) {
        try {
            Unmarshaller unmarshaller = JAXB_CONTEXT.createUnmarshaller();
            Object result = unmarshaller.unmarshal(new StringReader(xmlContent));
            return (T) expectedType.cast(result);
        } catch (JAXBException e) {
            throw new RuntimeException("Erreur de désérialisation JAXB : " + e.getMessage(), e);
        }
    }

    public static ValidationResult validate(String xmlContent, String xsdResourcePath) {
        List<String> errors = new ArrayList<>();
        try (InputStream xsdStream = XmlService.class.getResourceAsStream(xsdResourcePath)) {
            if (xsdStream == null) {
                errors.add("Schéma XSD introuvable : " + xsdResourcePath);
                return new ValidationResult(false, errors);
            }
            SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            URL xsdUrl = XmlService.class.getResource(xsdResourcePath);
            Schema schema = factory.newSchema(new StreamSource(xsdStream, xsdUrl != null ? xsdUrl.toExternalForm() : null));
            Validator validator = schema.newValidator();
            validator.setErrorHandler(new ErrorHandler() {
                @Override
                public void warning(SAXParseException e) {
                    errors.add(formatError("Avertissement", e));
                }

                @Override
                public void error(SAXParseException e) {
                    errors.add(formatError("Erreur XSD", e));
                }

                @Override
                public void fatalError(SAXParseException e) {
                    errors.add(formatError("Erreur fatale XML", e));
                }
            });
            validator.validate(new StreamSource(new StringReader(xmlContent)));
        } catch (SAXException e) {
            errors.add("Erreur de syntaxe XML : " + e.getMessage());
        } catch (Exception e) {
            errors.add("Erreur lors de la validation : " + e.getMessage());
        }
        return new ValidationResult(errors.isEmpty(), errors);
    }

    private static String formatError(String level, SAXParseException e) {
        return String.format("[%s] Ligne %d, Colonne %d : %s",
                level, e.getLineNumber(), e.getColumnNumber(), e.getMessage());
    }

    public static String readResourceAsString(String resourcePath) {
        try (InputStream is = XmlService.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("Ressource introuvable : " + resourcePath);
            }
            return new String(is.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Impossible de lire " + resourcePath, e);
        }
    }
}
