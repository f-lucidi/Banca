package exolab.banca.utility.constants;

/**
 * Esiti possibili di un addebito mensile su mandato, come li legge il client nello
 * AddebitoResponseDTO.esito. Centralizzati come {@link ApiPaths} e {@link StatoCostanti}.
 *
 * Sono STRINGHE (non id a DB): l'esito e' un dato di dominio che viaggia solo nella
 * risposta REST, non una tipologica persistita. Col design a colonna
 * ultimo_mese_addebitato non salviamo lo storico degli addebiti, quindi questi valori
 * non finiscono su nessuna tabella - vivono solo nel payload verso lo scheduler.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code EsitoAddebitoCostanti.ACCETTATO}).
 */
public interface EsitoAddebitoCostanti {

	/** Addebito andato a buon fine: il movimento e' stato registrato. */
	String ACCETTATO = "ACCETTATO";

	/** Addebito respinto (mandato revocato, conto disattivato, fondi insufficienti, ...). */
	String RIFIUTATO = "RIFIUTATO";
}
