# TP 12 : Service SOAP avec Apache CXF (JAX-WS, JAXB, WSDL, WS-Security)

Implémentation d'un service web SOAP en Java avec **Apache CXF 4.0.3**, **JAX-WS**, **JAXB**, **Jetty embarqué**, **WSDL**, un client Java minimal (`ClientDemo`) et une authentification **WS-Security (`UsernameToken` / WSS4J)**.

---

## Description du projet

Ce projet Maven (`com.acme.cxf:soap-cxf-service`) met en place un service SOAP suivant une approche **code-first → WSDL → test → sécurité** :

- Exposition d'un contrat JAX-WS (`HelloService`) et de son implémentation (`HelloServiceImpl`) via `JaxWsServerFactoryBean` sur `http://localhost:8080/services/hello` (`?wsdl`).
- Sérialisation/désérialisation XML d'objets Java (`Person`) grâce aux annotations JAXB (`@XmlRootElement`, `@XmlElement`).
- Consommation via proxy dynamique JAX-WS (`ClientDemo`) et via requêtes SOAP XML.
- Sécurisation d'un endpoint dédié (`http://localhost:8080/services/hello-secure`) avec `WSS4JInInterceptor` et `UTPasswordCallback` (`UsernameToken` / `PasswordText`).

### Architecture & Structure

```text
TP12-SOAP-Apache-CXF/
├── pom.xml
├── screenshots/
│   ├── 01-server-client-terminal.png
│   ├── 02-soap-xml-terminal.png
│   └── 03-ws-security-tests-terminal.png
└── src/
    ├── main/java/com/acme/cxf/
    │   ├── Server.java                      # Serveur CXF embarqué (http://localhost:8080/services/hello)
    │   ├── SecureServer.java                # Serveur CXF sécurisé WS-Security (/services/hello-secure)
    │   ├── api/
    │   │   └── HelloService.java            # Interface @WebService (SayHello, FindPerson)
    │   ├── impl/
    │   │   └── HelloServiceImpl.java        # Implémentation JAX-WS du service SOAP
    │   ├── model/
    │   │   └── Person.java                  # POJO annoté JAXB (@XmlRootElement, @XmlElement)
    │   ├── client/
    │   │   └── ClientDemo.java              # Client JAX-WS dynamique consommant le WSDL
    │   └── security/
    │       └── UTPasswordCallback.java      # CallbackHandler WSS4J (UsernameToken)
    └── test/java/com/acme/cxf/
        └── HelloServiceTest.java            # Tests d'intégration JUnit 5 (public + WS-Security)
```

### Technologies & Dépendances

- **Java 17** & **Maven**
- **Apache CXF 4.0.3** (`cxf-rt-frontend-jaxws`, `cxf-rt-transports-http`, `cxf-rt-transports-http-jetty`)
- **Apache CXF WS-Security / WSS4J** (`cxf-rt-ws-security`)
- **Jakarta XML Binding / JAXB** (`jakarta.xml.bind-api:4.0.1`, `jaxb-runtime:4.0.3`)
- **JUnit 5** (`junit-jupiter:5.10.2`)

### Endpoints & Opérations SOAP

| Endpoint | Opérations / Sécurité | Description |
| :--- | :--- | :--- |
| `http://localhost:8080/services/hello?wsdl` | Contrat WSDL | Description WSDL générée automatiquement par CXF |
| `http://localhost:8080/services/hello` | `SayHello(name)` | Renvoie `"Bonjour, <name>"` (`"Bonjour, inconnu"` si null) |
| `http://localhost:8080/services/hello` | `FindPerson(id)` | Renvoie un objet `Person` sérialisé en XML via JAXB |
| `http://localhost:8080/services/hello-secure` | `WS-Security (UsernameToken)` | Exige un header `<wsse:Security>` (`student` / `secret123`, `PasswordText`) |

---

## Exécution du TP dans le terminal

### 1. Compilation, démarrage du serveur CXF, WSDL & `ClientDemo`

```bash
mvn -q -DskipTests package
mvn -q dependency:build-classpath -Dmdep.outputFile=target/cp.txt
```

Lancement de `Server` puis vérification de l'accès au WSDL (`HTTP 200`) et exécution du client Java `ClientDemo` :

![Démarrage Serveur CXF, WSDL et ClientDemo dans le terminal](screenshots/01-server-client-terminal.png)

> **Description :** Publication de `HelloService` sur `http://localhost:8080/services/hello`, exposition du contrat `?wsdl` (`HTTP 200`), et appels distants via `ClientDemo` affichant `Bonjour, ClientJava` et `Ada Lovelace`.

---

### 2. Appels SOAP XML (`SayHello` & `FindPerson` / JAXB)

Envoi d'enveloppes SOAP XML pour les opérations `SayHello` et `FindPerson` :

![Requêtes SOAP XML SayHello et FindPerson dans le terminal](screenshots/02-soap-xml-terminal.png)

> **Description :** Validation des messages SOAP XML retournés par Apache CXF et sérialisation JAXB de l'objet `Person` (`id=P-777`, `name=Ada Lovelace`, `age=36`).

---

### 3. Sécurité WS-Security (`UsernameToken`) & Tests JUnit 5

Lancement de `SecureServer` (`http://localhost:8080/services/hello-secure`), validation du rejet sans jeton (`SOAP Fault` / `HTTP 500`), succès avec `student` / `secret123`, puis exécution de la suite de tests `mvn test` :

```bash
mvn test
```

![Tests WS-Security UsernameToken et JUnit 5 dans le terminal](screenshots/03-ws-security-tests-terminal.png)

> **Description :** `WSS4JInInterceptor` bloque les appels sans en-tête `<wsse:Security>` (`WSSecurityException`), autorise les requêtes munies du `UsernameToken` valide (`student` / `secret123`), et la suite JUnit 5 (`HelloServiceTest`) passe à **4/4 tests réussis (`BUILD SUCCESS`)**.
