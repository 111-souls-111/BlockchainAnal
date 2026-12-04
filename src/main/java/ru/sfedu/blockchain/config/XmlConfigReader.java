package ru.sfedu.blockchain.config;

import org.apache.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Чтение переменных окружения из файла формата XML (через DOM).
 * <p>
 * Пример:
 * <pre>
 * &lt;environment&gt;
 *   &lt;planets&gt;
 *     &lt;planet&gt;Земля&lt;/planet&gt;
 *   &lt;/planets&gt;
 *   &lt;months&gt;
 *     &lt;month number="1"&gt;Январь&lt;/month&gt;
 *   &lt;/months&gt;
 *   &lt;settings&gt;
 *     &lt;setting name="actor"&gt;system&lt;/setting&gt;
 *   &lt;/settings&gt;
 * &lt;/environment&gt;
 * </pre>
 */
public class XmlConfigReader implements IEnvironmentConfigReader {

    private static final Logger log = Logger.getLogger(XmlConfigReader.class);

    @Override
    public EnvironmentConfig read(String path) {
        log.debug("XmlConfigReader[1]: started reading config from " + path);

        try (Reader reader = ConfigFiles.open(path)) {
            Document document = createBuilder().parse(new InputSource(reader));
            document.getDocumentElement().normalize();

            EnvironmentConfig config = new EnvironmentConfig();
            config.setPlanets(parsePlanets(document));
            config.setMonths(parseMonths(document));
            config.setSettings(parseSettings(document));

            log.debug("XmlConfigReader[2]: config loaded. planets=" + config.getPlanets().size()
                    + ", months=" + config.getMonths().size()
                    + ", settings=" + config.getSettings().size());
            return config;
        } catch (SAXException | IOException ex) {
            log.error("XmlConfigReader[3]: error reading " + path + ": " + ex.getMessage());
            throw new ConfigException("Cannot read XML config: " + path, ex);
        }
    }

    private DocumentBuilder createBuilder() {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            return factory.newDocumentBuilder();
        } catch (ParserConfigurationException ex) {
            log.error("XmlConfigReader[4]: cannot create DocumentBuilder: " + ex.getMessage());
            throw new ConfigException("Cannot create XML parser", ex);
        }
    }

    private List<String> parsePlanets(Document document) {
        NodeList nodes = document.getElementsByTagName("planet");
        List<String> planets = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            String value = nodes.item(i).getTextContent().trim();
            if (!value.isEmpty()) {
                planets.add(value);
            }
        }
        log.debug("XmlConfigReader[5]: parsed planets = " + planets);
        return planets;
    }

    private Map<Integer, String> parseMonths(Document document) {
        NodeList nodes = document.getElementsByTagName("month");
        Map<Integer, String> months = new LinkedHashMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element element = (Element) nodes.item(i);
            String rawNumber = element.getAttribute("number");
            try {
                months.put(Integer.valueOf(rawNumber), element.getTextContent().trim());
            } catch (NumberFormatException ex) {
                log.error("XmlConfigReader[6]: invalid month number: " + rawNumber);
                throw new ConfigException("Invalid month number in XML: " + rawNumber, ex);
            }
        }

        Map<Integer, String> sorted = new LinkedHashMap<>();
        months.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
                .forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));
        log.debug("XmlConfigReader[7]: parsed months = " + sorted);
        return sorted;
    }

    private Map<String, String> parseSettings(Document document) {
        NodeList nodes = document.getElementsByTagName("setting");
        Map<String, String> settings = new LinkedHashMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element element = (Element) nodes.item(i);
            settings.put(element.getAttribute("name"), element.getTextContent().trim());
        }
        log.debug("XmlConfigReader[8]: parsed settings = " + settings.keySet());
        return settings;
    }
}
