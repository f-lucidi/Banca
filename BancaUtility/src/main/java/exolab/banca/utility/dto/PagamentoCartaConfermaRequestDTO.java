package exolab.banca.utility.dto;

/**
 * Richiesta della FASE 2 del pagamento con carta (conferma). La libreria
 * risponde con EMAIL + OTP del titolare: l'email e' l'ancora per trovare il
 * pagamento IN_ELABORAZIONE (invariante 1-pending-per-utente), l'OTP e' il
 * segreto da verificare. Non riporta le credenziali carta ne' un riferimento
 * numerico.
 *
 * E' il motivo per cui il codiceOtp NON sta nel PagamentoCartaRequestDTO (fase
 * 1): in disposizione il codice non esiste ancora, vive solo qui.
 */
public class PagamentoCartaConfermaRequestDTO {

	/** numero carta del titolare: ancora per individuare il pagamento in attesa. */
	private String numeroCarta;

	/**
	 * Codice OTP a 6 cifre, ricevuto via mail e digitato dal titolare. Esiste SOLO
	 * in questa fase.
	 */
	private String codiceOtp;

	public PagamentoCartaConfermaRequestDTO() {
	}

	public String getNumeroCarta() {
		return numeroCarta;
	}

	public void setNumeroCarta(String numeroCarta) {
		this.numeroCarta = numeroCarta;
	}

	public String getCodiceOtp() {
		return codiceOtp;
	}

	public void setCodiceOtp(String codiceOtp) {
		this.codiceOtp = codiceOtp;
	}

	@Override
	public String toString() {
		return "PagamentoCartaConfermaRequestDTO [numeroCarta=" + numeroCarta + ", codiceOtp=" + codiceOtp + "]";
	}
}
