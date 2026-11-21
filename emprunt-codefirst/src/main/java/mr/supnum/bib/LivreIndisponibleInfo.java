package mr.supnum.bib;

/** Detail structur de la fault LivreIndisponible. */
public class LivreIndisponibleInfo {
    public String isbn;
    public String retourPrevu;

    /** Constructeur vide obligatoire pour JAXB (unmarshalling). */
    public LivreIndisponibleInfo() { }

    public LivreIndisponibleInfo(String isbn, String retourPrevu) {
        this.isbn = isbn;
        this.retourPrevu = retourPrevu;
    }
}
