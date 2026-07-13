package exolab.banca.utility.constants;

/**
 * Regex di validazione centralizzate (come {@link ApiPaths} per i path REST).
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code RegexCostanti.CVV}), mai con {@code implements}.
 * Le classi di validazione compilano il {@code Pattern} a partire da queste stringhe.
 */
public interface RegexCostanti {

	/** CVV: esattamente 3 cifre. Rispecchia il vincolo CHECK chk_cvv sul DB. */
	String CVV = "^[0-9]{3}$";

	/** PIN: esattamente 4 cifre (colonna PIN VARCHAR2(4)). */
	String PIN = "^[0-9]{4}$";

	/** Numero carta: da 13 a 19 cifre (colonna NUMERO_CARTA VARCHAR2(19)). */
	String NUMERO_CARTA = "^[0-9]{13,19}$";

	/** Email: parte locale @ dominio . estensione (>= 2 lettere). Come Libreria. */
	String EMAIL = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

	/** CF italiano: 6 lettere, 2 cifre, 1 lettera, 2 cifre, 1 lettera, 3 cifre, 1 lettera (16 caratteri). Come Libreria. */
	String CF = "^[A-Za-z]{6}[0-9]{2}[A-Za-z][0-9]{2}[A-Za-z][0-9]{3}[A-Za-z]$";

	/** IBAN: 2 lettere (nazione) + 2 cifre (controllo) + 11-30 alfanumerici (BBAN). Ci sta in VARCHAR2(34). */
	String IBAN = "^[A-Z]{2}[0-9]{2}[A-Za-z0-9]{11,30}$";
}
