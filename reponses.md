# TP1 — SOAP et WSDL — Réponses

## Partie A — Code-first

### Étape 1

**1.** `@WebService` fait de `EmpruntService` un service web. `@WebFault` fait de `LivreIndisponibleException` une erreur déclarée dans le contrat.

**2.** JAXB doit instancier les objets lors du *unmarshalling* du XML reçu. Sans constructeur public sans argument, il ne peut pas créer `Emprunt` ni `LivreIndisponibleInfo`.

### Étape 2

**1.** URL du service : `http://localhost:8080/bib/EmpruntService` (WSDL : `?wsdl`, XSD : `?xsd=1`).

- `emprunterLivre` : entrée `emprunterLivre` (`idAdherent`, `isbn`) → sortie `emprunterLivreResponse` (`emprunt` : `numero`, `dateRetour`) ; fault `LivreIndisponible` (`isbn`, `retourPrevu`).
- `rendreLivre` : entrée `rendreLivre` (`numeroEmprunt`) → sortie `rendreLivreResponse` (`penalite`) ; pas de fault.

**2.** Style `document`, use `literal`. C'est du **SOAP 1.1** uniquement.

**3.** `isbn` et `dateRetour` sont générés en `xs:string`. Non, la règle de format de l'ISBN n'apparaît pas : le `Pattern` Java reste une contrainte interne.

**4.** Non. L'élément global est qualifié, mais les enfants `idAdherent` et `isbn` ne portent aucun préfixe (pas de `elementFormDefault="qualified"`).

**5.** HTTP = transport (`POST`, `Content-Type`, `SOAPAction`, code de statut). XML = syntaxe des données. SOAP = protocole (`Envelope`, `Header`, `Body`, `Fault`). WSDL = description du contrat (types, messages, opérations, binding, adresse) ; il n'est pas envoyé à chaque appel.

### Étape 3

**1.** SOAP sur HTTP utilise `POST` pour toutes les opérations : l'enveloppe est dans le corps, ce qui permet d'envoyer des paramètres structurés, des en-têtes et des faults. `GET` sert seulement à récupérer la description (`?wsdl`, `?xsd=1`).

**2.** Non. Sans `mustUnderstand` (ou avec `"0"`), l'en-tête inconnu est ignoré et la requête est traitée normalement.

**3.** Le message SOAP 1.2 est rejeté, car le binding est SOAP 1.1 seulement. Avec `text/xml` : `VersionMismatchException` (réponse vide, code `000`). Avec `application/soap+xml` : **HTTP 415**.

**4.** Les cinq erreurs :

| Erreur | Correction |
|---|---|
| `<soap:envelope>` (minuscule) | `<soap:Envelope>` |
| namespace `http://supnum.mr/bibliotheque` | `http://supnum.mr/bib` |
| `<bib:numero>` (mauvais nom et préfixe) | `<numeroEmprunt>` sans préfixe |
| `</rendreLivre>` sans préfixe | `</bib:rendreLivre>` |
| `Header` après `Body` | `Header` avant `Body` |

Deux erreurs ne déclenchent aucune erreur serveur : le paramètre mal nommé (JAXB met `null`, aucune validation) et le `Header` après `Body` (ignoré par Metro). Elles restent contraires au schéma SOAP.

### Étape 4

**1.** Cas 1 (`978-2-10`) : `faultcode = S:Client`, `faultstring = "ISBN mal forme : 978-2-10"`, HTTP 500. Cas 2 (`978-2-10-074444-4`) : `faultcode = S:Server`, `faultstring = "Livre indisponible"`, HTTP 500.

**2.** Le `<detail>` contient `LivreIndisponible` avec `isbn` et `retourPrevu`. Sa structure est décrite dans le XSD référencé par `schemaLocation` (`?xsd=1`), élément `LivreIndisponible` / type `livreIndisponibleInfo`, référencé par le message de fault et le `wsdl:fault`.

**3.** JAX-WS a choisi `Server`. C'est pourtant une erreur du client (livre déjà emprunté) ; j'aurais choisi `Client` (`Sender` en SOAP 1.2).

**4.** Avec `mustUnderstand="1"` : Fault `S:MustUnderstand`, HTTP 500 (en-tête non compris). Avec `"0"` : en-tête ignoré, traitement normal.

**5.** SOAP 1.2 utilise `Code/Value` (`Sender`/`Receiver`), `Reason/Text` avec `xml:lang` obligatoire et `Detail` (majuscule) ; SOAP 1.1 utilise `faultcode` (`Client`/`Server`), `faultstring` et `detail`.

## Partie B — Contract-first

### Étape 5

**1.** Opération `emprunterLivre`. Message de fault `LivreIndisponibleFault` (`part fault = bib:LivreIndisponible`). Action SOAP : `http://supnum.mr/bib/emprunterLivre`.

**2.** Signature dans `EmpruntPortType` :

```java
EmpruntType emprunterLivre(String idAdherent, String isbn)
    throws LivreIndisponibleFault;
```

**3.** `dateRetour` est généré en `XMLGregorianCalendar` (car `xs:date`). En partie A, c'était un `String` (`xs:string`).

**4.** `LivreIndisponibleFault`. Le nom vient du `wsdl:message` de fault `LivreIndisponibleFault`.

### Étape 6

**1.** Oui : avec `wsdlLocation`, le WSDL publié est celui fourni. Il contient `IsbnType` avec son motif et `xs:date`.

**2.** Oui. `elementFormDefault="qualified"` impose de qualifier les enfants : `<bib:idAdherent>` et `<bib:isbn>`. Il faut aussi `SOAPAction: http://supnum.mr/bib/emprunterLivre`.

**3.** Sans `@SchemaValidation`, `978-2-10` est accepté (HTTP 200). Avec, on obtient une Fault `S:Client`, HTTP 500 (`cvc-pattern-valid ... for type 'IsbnType'`).

**4.** Sans `wsdlLocation`, Metro régénère le WSDL : le schéma est importé depuis `?xsd=1`, `IsbnType` et son motif disparaissent (`isbn` redevient `xs:string`), le fault devient `LivreIndisponibleFault` et le binding `EmpruntPortBinding`.

## Conclusion

**1.** Deux différences : (a) partie A `isbn`/`dateRetour` en `xs:string` sans motif, partie B `IsbnType` avec motif et `xs:date` ; (b) partie A `soapAction` vide et éléments non qualifiés, partie B `soapAction` défini et éléments qualifiés.

**2.** En code-first, le contrat change immédiatement (WSDL régénéré) : risque de casser les clients générés sur l'ancien WSDL. En contract-first, le WSDL reste la source de vérité tant qu'il n'est pas modifié.

**3.** Pour Paiement partagé par .NET, PHP et Node.js : **contract-first** (un seul WSDL versionné fait foi). Pour un prototype interne de deux jours : **code-first**, à condition de figer le WSDL avant la production.
