package exolab.banca.utility.constants;

/**
 * Limiti della paginazione, centralizzati come {@link ApiPaths} e {@link RuoloCostanti}.
 *
 * Sono String e non int perche' {@code @DefaultValue} di JAX-RS accetta solo costanti
 * di compilazione testuali: l'annotazione vuole una stringa, la conversione a Integer
 * la fa RESTEasy. Accanto ci sono i gemelli numerici per la validazione.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code PaginazioneCostanti.LIMITE_MASSIMO}).
 */
public interface PaginazioneCostanti {

	/** Offset di partenza quando il client non lo manda: prima pagina. */
	String OFFSET_DEFAULT = "0";

	/** Quante righe per pagina quando il client non lo manda. */
	String LIMITE_DEFAULT = "20";

	/**
	 * Tetto massimo di righe per pagina. Senza, un ?limit=999999 annullerebbe la
	 * paginazione con un solo carattere: il tetto e' la ragione per cui il limite si
	 * valida invece di fidarsi.
	 */
	int LIMITE_MASSIMO = 100;
}
