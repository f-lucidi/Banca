package exolab.banca.utility.constants;

/**
 * Id degli stati di un mandato (colonna MANDATO.ID_STATO_MANDATO), centralizzati
 * come {@link StatoCostanti}.
 *
 * Come StatoCostanti sono ID (non descrizioni): 1 e 2 sono un contratto stabile su
 * cui il codice decide. Qui pero' NON c'e' una tabella di lookup - lo stato mandato
 * e' un semplice CHECK IN (1,2) sulla colonna, scelta presa in ambiente studio per
 * non creare una tipologica da due righe. Se un domani servisse una STATO_MANDATO
 * vera con FK, questi valori restano gli stessi.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code StatoMandatoCostanti.ATTIVO}).
 */
public interface StatoMandatoCostanti {

	/** Mandato attivo: gli addebiti mensili sono ammessi. E' lo stato alla sottoscrizione (DEFAULT 1). */
	Integer ATTIVO = 1;

	/** Mandato revocato (abbonamento disdetto): nessun ulteriore addebito. */
	Integer REVOCATO = 2;
}
