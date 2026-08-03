package exolab.banca.utility.calcolo;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.utility.constants.TipoTransazioneCostanti;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di calcolo del saldo a fronte di un movimento. Vive in BancaUtility per
 * essere condivisa da tutti i moduli. Metodi d'ISTANZA (si usa con {@code new
 * CalcoloSaldo()}).
 *
 * Lavora su valori {@code Double}: riceve il saldo attuale e l'importo, restituisce
 * il NUOVO saldo. NON conosce il model Conto (starebbe in un modulo superiore, non
 * visibile da Utility): e' il controller a fare il setSaldo sul conto e a persistere.
 *
 * Il SEGNO del movimento lo decide il {@link TipoTransazioneCostanti tipo}:
 * DEPOSITO e BONIFICO_ENTRATA sono ACCREDITI (+), PRELIEVO/BONIFICO_USCITA/PAGAMENTO
 * sono ADDEBITI (-). L'importo in ingresso e' sempre positivo.
 *
 * Regola invariante: il saldo non puo' mai scendere sotto zero (CHECK SALDO &gt;= 0
 * sul DB). Se l'operazione lo violerebbe si lancia un errore di tipo
 * {@link TipoErrore#SALDO_INSUFFICIENTE} PRIMA di toccare il DB, cosi' il movimento
 * non viene nemmeno salvato.
 */
public class CalcoloSaldo {
	private static final Logger log = LogManager.getLogger(CalcoloSaldo.class);

	/**
	 * Saldo dopo aver APPLICATO il movimento (create). Fa tutto: accredito somma
	 * l'importo, addebito lo sottrae (il segno lo decide il tipo), e verifica che il
	 * risultato non sia negativo (altrimenti TipoErrore.SALDO_INSUFFICIENTE -> 409). Un
	 * tipo non riconosciuto e' un errore di validazione (-> 400).
	 */
	public Double saldoDopoApplicazione(Double saldoAttuale, Double importo, String descrizioneTipo)
			throws BusinessException {
		log.debug("inizio metodo saldoDopoApplicazione, saldoAttuale={}, importo={}, tipo={}", saldoAttuale, importo,
				descrizioneTipo);
		try {
			Double nuovoSaldo;
			if (TipoTransazioneCostanti.ACCREDITI.contains(descrizioneTipo)) {
				nuovoSaldo = saldoAttuale + importo;
			} else if (TipoTransazioneCostanti.ADDEBITI.contains(descrizioneTipo)) {
				nuovoSaldo = saldoAttuale - importo;
			} else {
				throw new ValidazioneException(
						"Tipo transazione non riconosciuto per il calcolo del saldo: " + descrizioneTipo);
			}
			// guardia: il saldo non puo' scendere sotto zero (CHECK SALDO >= 0 sul DB)
			if (nuovoSaldo < 0) {
				throw new BusinessException(TipoErrore.SALDO_INSUFFICIENTE, "Saldo insufficiente per eseguire l'operazione");
			}
			log.debug("nuovo saldo calcolato: {}", nuovoSaldo);
			return nuovoSaldo;
		} catch (BusinessException eccezione) {
			log.error("errore di business in saldoDopoApplicazione", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in saldoDopoApplicazione", eccezione);
			throw new BusinessException("Errore durante il calcolo del saldo", eccezione);
		} finally {
			log.debug("uscita dal metodo saldoDopoApplicazione");
		}
	}

	/**
	 * Saldo dopo aver STORNATO il movimento (delete): effetto inverso. Uno storno e'
	 * un'applicazione dell'importo NEGATO, quindi si delega a
	 * {@link #saldoDopoApplicazione}: un accredito stornato toglie il denaro, un
	 * addebito stornato lo rimette. Stessa guardia sul sotto-zero.
	 */
	public Double saldoDopoStorno(Double saldoAttuale, Double importo, String descrizioneTipo)
			throws BusinessException {
		log.debug("inizio metodo saldoDopoStorno, saldoAttuale={}, importo={}, tipo={}", saldoAttuale, importo,
				descrizioneTipo);
		try {
			Double nuovoSaldo = saldoDopoApplicazione(saldoAttuale, -importo, descrizioneTipo);
			log.debug("nuovo saldo calcolato: {}", nuovoSaldo);
			return nuovoSaldo;
		} catch (BusinessException eccezione) {
			log.error("errore di business in saldoDopoStorno", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in saldoDopoStorno", eccezione);
			throw new BusinessException("Errore durante il calcolo dello storno", eccezione);
		} finally {
			log.debug("uscita dal metodo saldoDopoStorno");
		}
	}
}
