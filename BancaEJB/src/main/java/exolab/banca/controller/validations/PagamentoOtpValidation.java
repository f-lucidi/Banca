package exolab.banca.controller.validations;

import java.util.List;

import exolab.banca.model.Movimento;
import exolab.banca.utility.dto.PagamentoCartaConfermaRequestDTO;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Validazioni della CONFERMA pagamento carta (fase 2). Come le altre *Validation:
 * metodi statici che ACCUMULANO gli errori in una lista e la RITORNANO (il
 * controller decide con size()); il corpo e' avvolto in try/catch che incarta un
 * guasto tecnico in {@link ValidazioneException}.
 */
public class PagamentoOtpValidation {

	private PagamentoOtpValidation() {
		// classe di soli metodi statici
	}

	/**
	 * SINTATTICA della conferma: numero carta presente e codice OTP di 6 cifre. Non
	 * tocca il DB (l'esistenza del pagamento la verifica il controller via
	 * findInElaborazioneByNumeroCarta).
	 */
	public static List<String> validaSintatticaConferma(PagamentoCartaConfermaRequestDTO dto, List<String> errori)
			throws ValidazioneException {
		try {
			if (null == dto.getNumeroCarta() || dto.getNumeroCarta().trim().isEmpty()) {
				errori.add("numero carta obbligatorio");
			}
			if (null == dto.getCodiceOtp() || !dto.getCodiceOtp().trim().matches("^[0-9]{6}$")) {
				errori.add("codice OTP non valido (attese 6 cifre)");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("Errore tecnico nella validazione della conferma pagamento", eccezione);
		}
	}

	/**
	 * SOSTANZIALE della conferma: dev'esistere un pagamento IN_ELABORAZIONE per
	 * l'email (movimento non nullo) E il codice deve combaciare. Un solo messaggio
	 * OPACO ("Codice OTP non valido") per entrambi i casi (nessun pending / codice
	 * errato), per non rivelare se un'email ha un pending in corso.
	 *
	 * PURA (nessun effetto collaterale): accumula e ritorna. Sara' il controller,
	 * sul codice errato con pending esistente, a incrementare i tentativi (scrittura
	 * che non puo' stare in una validazione).
	 */
	public static List<String> validazioneSostanzialeConfermaPagamento(Movimento movimento,
			PagamentoCartaConfermaRequestDTO dto, List<String> errori) throws ValidazioneException {
		try {
			if (null == movimento || !movimento.getCodiceOtp().equals(dto.getCodiceOtp().trim())) {
				errori.add("Codice OTP non valido");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("Errore tecnico nella validazione sostanziale della conferma", eccezione);
		}
	}
}
