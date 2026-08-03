package exolab.banca.utility.constants;

import java.util.List;

/**
 * Gestori telefonici ammessi per la RICARICA, centralizzati come
 * {@link TipoTransazioneCostanti} e {@link RegexCostanti}.
 *
 * Il gestore e' un VALORE, non un'entita' a DB: non ha id ne' ciclo di vita, e la
 * ricarica lo scrive tale e quale nella causale del movimento. Qui sta la whitelist
 * su cui {@code RicaricaValidation} controlla l'appartenenza e da cui la tendina del
 * frontend prende le opzioni: un solo posto, cosi' i valori accettati dal backend e
 * quelli mostrati dal form non divergono mai.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code GestoreCostanti.TIM}).
 */
public interface GestoreCostanti {

	String TIM = "TIM";
	String VODAFONE = "VODAFONE";
	String WINDTRE = "WINDTRE";
	String ILIAD = "ILIAD";

	/** Lista immutabile dei gestori ammessi: la validazione controlla l'appartenenza a questa. */
	List<String> GESTORI_AMMESSI = List.of(TIM, VODAFONE, WINDTRE, ILIAD);
}
