package exolab.banca.utility.calcolo;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.utility.constants.PaginazioneCostanti;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Validazione dei parametri di PAGINAZIONE. Non e' legata a un'entita': la useranno
 * tutti gli elenchi che verranno paginati, non solo quello degli utenti.
 *
 * Vive in BancaUtility, accanto a {@link CalcoloSaldo}, per essere condivisa da tutti i
 * moduli senza dipendere dal layer controller: offset e limite sono due numeri, e la
 * regola che li valida non ha bisogno di conoscere ne' EJB ne' il model.
 *
 * Validazione di FORMA: guarda due numeri, non tocca il DB. RICEVE dal chiamante la
 * lista degli errori gia' inizializzata e vi ACCUMULA dentro, come l'intera famiglia
 * delle *Validation. Ha un solo esito possibile, il 400 - qui il torto e' davvero di
 * chi ha chiamato - quindi in fondo al metodo LANCIA {@link ValidazioneException} da
 * sola, senza che il controller debba fare nessun {@code isEmpty()}.
 */
public class PaginazioneValidation {
	private static final Logger log = LogManager.getLogger(PaginazioneValidation.class);

	private PaginazioneValidation() {
		// utility class: solo metodi statici
	}

	/**
	 * offset non negativo, limite positivo e non oltre il tetto.
	 *
	 * I due null NON dovrebbero capitare - {@code @DefaultValue} sull'endpoint li
	 * riempie - ma il controller e' chiamabile anche da altro codice, e un null qui
	 * diventerebbe un NullPointerException dentro la query invece di un 400 leggibile.
	 *
	 * Il TETTO sul limite e' il controllo che conta: senza, ?limit=999999 rimette in
	 * piedi esattamente il caricamento di tutto che la paginazione serve a evitare.
	 */
	public static void validaPaginazione(Integer offset, Integer limite, List<String> errori)
			throws ValidazioneException {
		if (null == offset) {
			errori.add("paginazione: offset non valorizzato");
		} else if (offset < 0) {
			errori.add("paginazione: offset non puo' essere negativo");
		}
		if (null == limite) {
			errori.add("paginazione: limite non valorizzato");
		} else if (limite <= 0) {
			errori.add("paginazione: limite deve essere positivo");
		} else if (limite > PaginazioneCostanti.LIMITE_MASSIMO) {
			errori.add("paginazione: limite oltre il massimo consentito di " + PaginazioneCostanti.LIMITE_MASSIMO);
		}
		if (!errori.isEmpty()) {
			log.debug("[PaginazioneValidation] validaPaginazione - respinta: offset={}, limite={}", offset, limite);
			throw new ValidazioneException(errori);
		}
	}
}
