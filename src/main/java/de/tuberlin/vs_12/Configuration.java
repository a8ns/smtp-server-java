package de.tuberlin.vs_12;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.logging.Level;
import javax.xml.parsers.*;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import java.util.regex.*;;

public class Configuration {

    private static HashSet<String> recipients;
    private static Level rootLogLevel;
    private static Level consoleLogLevel;
    private static String logPath;
    private static int port;
    private static Pattern mailAddressPattern;

    static {
        mailAddressPattern = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
        useHardcodedValues();
    }

    static public void useConfigFile(String configPath) {
        recipients = new HashSet<String>();

        try {
            File xmlFile = new File(configPath);

            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            DocumentBuilder db         = dbf.newDocumentBuilder();
            Document configDB          = db.parse(xmlFile);
            configDB.getDocumentElement().normalize();

            // Get Logger Config
            NodeList rootLogLevels    = configDB.getElementsByTagName("rootLevel");
            NodeList consoleLogLevels = configDB.getElementsByTagName("consoleLevel");
            NodeList logPaths         = configDB.getElementsByTagName("logPath");
            rootLogLevel    = (rootLogLevels.getLength() > 0)    ? Level.parse(rootLogLevels.item(0).getTextContent())    : Level.INFO;
            consoleLogLevel = (consoleLogLevels.getLength() > 0) ? Level.parse(consoleLogLevels.item(0).getTextContent()) : Level.ALL;
            logPath         = (logPaths.getLength() > 0)         ? logPaths.item(0).getTextContent()                      : ".";

            // Get recipients and put them in the HashSet
            NodeList recipientNodes = configDB.getElementsByTagName("recipient");
            for (int i = 0; i < recipientNodes.getLength(); i++) {
                recipients.add(recipientNodes.item(i).getTextContent());
            }

            // Get port number
            NodeList portNodes = configDB.getElementsByTagName("port");
            port = (portNodes.getLength() > 0) ? Integer.parseUnsignedInt(portNodes.item(0).getTextContent()) : 9999;

        } catch (IOException e) {
            e.printStackTrace();
            System.exit(-1);
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(-2);
        }
    }

    static public void useHardcodedValues() {
        recipients = new HashSet<String>();
        recipients.add("abc@def.edu");
        recipients.add("ghi@jkl.com");
        recipients.add("nmo@pqr.gov");
        recipients.add("stu@vwx.de");
        rootLogLevel = Level.INFO;
        consoleLogLevel = Level.ALL;
        logPath = ".";
        port = 9999;
    }

    static public int getPort() {
        return port;
    }

    static public Level getRootLogLevel() {
        return rootLogLevel;
    }

    static public Level getConsoleLogLevel() {
        return consoleLogLevel;
    }

    static public String getLogPath() {
        return logPath;
    }

    static public boolean isValidEmailAddress(String address) {
        return mailAddressPattern.matcher(address).find();
    }

    static public boolean isValidRecipient(String recipient) {
        return recipients.contains(recipient);
    }
}