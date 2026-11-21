package mr.supnum.bib;

/** Donnees renvoyees par emprunterLivre. */
public class Emprunt {
    public String numero;
    public String dateRetour;

    /** Constructeur vide obligatoire pour JAXB (unmarshalling). */
    public Emprunt() { }

    public Emprunt(String numero, String dateRetour) {
        this.numero = numero;
        this.dateRetour = dateRetour;
    }
}
