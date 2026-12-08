package com.acme.cxf;

import com.acme.cxf.api.HelloService;
import com.acme.cxf.impl.HelloServiceImpl;
import com.acme.cxf.model.Person;
import com.acme.cxf.security.UTPasswordCallback;
import jakarta.xml.ws.Service;
import jakarta.xml.ws.soap.SOAPFaultException;
import org.apache.cxf.endpoint.Client;
import org.apache.cxf.endpoint.Server;
import org.apache.cxf.frontend.ClientProxy;
import org.apache.cxf.jaxws.JaxWsServerFactoryBean;
import org.apache.cxf.ws.security.wss4j.WSS4JInInterceptor;
import org.apache.cxf.ws.security.wss4j.WSS4JOutInterceptor;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.xml.namespace.QName;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HelloServiceTest {

    private static final String NAMESPACE = "http://api.cxf.acme.com/";
    private static final String PUBLIC_ADDR = "http://localhost:18080/services/hello";
    private static final String SECURE_ADDR = "http://localhost:18081/services/hello-secure";

    private static Server publicServer;
    private static Server secureServer;

    @BeforeAll
    static void startServers() {
        JaxWsServerFactoryBean publicFactory = new JaxWsServerFactoryBean();
        publicFactory.setServiceClass(HelloServiceImpl.class);
        publicFactory.setAddress(PUBLIC_ADDR);
        publicServer = publicFactory.create();

        Map<String, Object> inProps = new HashMap<>();
        inProps.put("action", "UsernameToken");
        inProps.put("passwordType", "PasswordText");
        inProps.put("passwordCallbackRef", new UTPasswordCallback(Map.of("student", "secret123")));

        JaxWsServerFactoryBean secureFactory = new JaxWsServerFactoryBean();
        secureFactory.setServiceClass(HelloServiceImpl.class);
        secureFactory.setAddress(SECURE_ADDR);
        secureServer = secureFactory.create();
        secureServer.getEndpoint().getInInterceptors().add(new WSS4JInInterceptor(inProps));
    }

    @AfterAll
    static void stopServers() {
        if (publicServer != null) {
            publicServer.destroy();
        }
        if (secureServer != null) {
            secureServer.destroy();
        }
    }

    @Test
    void wsdlShouldBeAccessible() throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(PUBLIC_ADDR + "?wsdl").openConnection();
        conn.setRequestMethod("GET");
        assertEquals(200, conn.getResponseCode());
    }

    @Test
    void publicEndpointShouldRespondCorrectly() throws Exception {
        Service svc = Service.create(new URL(PUBLIC_ADDR + "?wsdl"), new QName(NAMESPACE, "HelloService"));
        HelloService port = svc.getPort(HelloService.class);

        assertEquals("Bonjour, ClientJava", port.sayHello("ClientJava"));
        assertEquals("Bonjour, inconnu", port.sayHello(null));

        Person person = port.findPersonById("P-777");
        assertNotNull(person);
        assertEquals("P-777", person.getId());
        assertEquals("Ada Lovelace", person.getName());
        assertEquals(36, person.getAge());
    }

    @Test
    void secureEndpointShouldRejectMissingToken() throws Exception {
        Service svc = Service.create(new URL(SECURE_ADDR + "?wsdl"), new QName(NAMESPACE, "HelloService"));
        HelloService port = svc.getPort(HelloService.class);

        assertThrows(SOAPFaultException.class, () -> port.sayHello("Unauthorized"));
    }

    @Test
    void secureEndpointShouldAcceptValidUsernameToken() throws Exception {
        Service svc = Service.create(new URL(SECURE_ADDR + "?wsdl"), new QName(NAMESPACE, "HelloService"));
        HelloService port = svc.getPort(HelloService.class);

        Map<String, Object> outProps = new HashMap<>();
        outProps.put("action", "UsernameToken");
        outProps.put("user", "student");
        outProps.put("passwordType", "PasswordText");
        outProps.put("passwordCallbackRef", new UTPasswordCallback(Map.of("student", "secret123")));

        Client client = ClientProxy.getClient(port);
        client.getOutInterceptors().add(new WSS4JOutInterceptor(outProps));

        assertEquals("Bonjour, SecureClient", port.sayHello("SecureClient"));
        Person person = port.findPersonById("P-999");
        assertEquals("Ada Lovelace", person.getName());
    }
}
