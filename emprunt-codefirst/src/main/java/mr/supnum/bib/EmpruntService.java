package mr.supnum.bib;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import jakarta.xml.soap.SOAPConstants;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPFactory;
import jakarta.xml.soap.SOAPFault;
import jakarta.xml.ws.soap.SOAPFaultException;

import javax.xml.namespace.QName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

@WebService(serviceName = "EmpruntService", portName = "EmpruntPort",
            targetNamespace = "http://supnum.mr/bib")
public class EmpruntService {

    private static final Pattern ISBN = Pattern.compile("97[89]-\\d-\\d{2,5}-\\d{2,6}-\\d");

    /** ISBN -> date de retour prevue. */
    private final Map<String, LocalDate> sortis =
            new ConcurrentHashMap<>(Map.of("978-2-10-074444-4", LocalDate.of(2026, 12, 2)));

    /** Numero d'emprunt -> ISBN, pour pouvoir rendre un livre. */
    private final Map<String, String> emprunts = new ConcurrentHashMap<>();

    private final AtomicInteger compteur = new AtomicInteger(812);

    @WebMethod
    @WebResult(name = "emprunt")
    public Emprunt emprunterLivre(@WebParam(name = "idAdherent") String idAdherent,
                                  @WebParam(name = "isbn") String isbn)
            throws LivreIndisponibleException {
        if (isbn == null || !ISBN.matcher(isbn).matches()) {
            throw faultClient("ISBN mal forme : " + isbn);
        }
        LocalDate retour = sortis.get(isbn);
        if (retour != null) {
            throw new LivreIndisponibleException("Livre indisponible",
                    new LivreIndisponibleInfo(isbn, retour.toString()));
        }
        LocalDate dateRetour = LocalDate.now().plusDays(14);
        String numero = String.format("E-2026-%04d", compteur.getAndIncrement());
        sortis.put(isbn, dateRetour);
        emprunts.put(numero, isbn);
        return new Emprunt(numero, dateRetour.toString());
    }

    @WebMethod
    @WebResult(name = "penalite")
    public BigDecimal rendreLivre(@WebParam(name = "numeroEmprunt") String numeroEmprunt) {
        // Correction de l'etape 4 : numero invalide => Fault Client.
        if (numeroEmprunt == null || !numeroEmprunt.startsWith("E-2026-")) {
            throw faultClient("Numero d'emprunt inconnu : " + numeroEmprunt);
        }
        String isbn = emprunts.remove(numeroEmprunt);
        if (isbn != null) {
            sortis.remove(isbn);
        }
        // Aucune penalite dans le sujet : on renvoie 0.
        return BigDecimal.ZERO;
    }

    /** Fault SOAP 1.1 de type Client (equivalent Sender en SOAP 1.2). */
    private static SOAPFaultException faultClient(String message) {
        try {
            SOAPFault f = SOAPFactory.newInstance().createFault(message,
                    new QName(SOAPConstants.URI_NS_SOAP_1_1_ENVELOPE, "Client"));
            return new SOAPFaultException(f);
        } catch (SOAPException e) {
            throw new IllegalStateException(e);
        }
    }
}
