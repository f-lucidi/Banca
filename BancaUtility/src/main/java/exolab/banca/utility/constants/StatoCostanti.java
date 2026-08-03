package exolab.banca.utility.constants;

/**
 * Id degli stati di conti e utenti (tabella STATO), centralizzati come
 * {@link ApiPaths} e {@link RuoloCostanti}.
 *
 * ATTENZIONE, differenza da {@link RuoloCostanti} e {@link TipoTransazioneCostanti}:
 * li' le costanti sono le DESCRIZIONI (il DB genera gli id, quindi non ci si puo'
 * appoggiare); qui sono gli ID. La tipologica STATO ha la PK esplicita e i suoi due
 * valori sono inseriti a mano dalla migrazione proprio perche' 1 e 2 siano un
 * contratto stabile su cui il codice puo' decidere.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code StatoCostanti.ATTIVO}).
 */
public interface StatoCostanti {

	/** Conto/utente operativo: e' lo stato con cui nascono (DEFAULT 1 sul DB). */
	Integer ATTIVO = 1;

	/** Conto/utente disattivato: niente login, niente movimenti, invisibile al cliente. */
	Integer DISATTIVATO = 2;
}
