package mr.supnum.bib;

import jakarta.xml.ws.WebFault;

/** Exception declaree dans le contrat : elle devient un wsdl:fault / soap:fault. */
@WebFault(name = "LivreIndisponible", targetNamespace = "http://supnum.mr/bib")
public class LivreIndisponibleException extends Exception {
    private final LivreIndisponibleInfo faultInfo;

    public LivreIndisponibleException(String msg, LivreIndisponibleInfo info) {
        super(msg);
        this.faultInfo = info;
    }

    /** JAX-WS place le resultat de cette methode dans soap:detail. */
    public LivreIndisponibleInfo getFaultInfo() {
        return faultInfo;
    }
}
