package exolab.banca.utility.constants;

/**
 * Costanti del flusso OTP (usa-e-getta, inviato via mail e verificato in fase 2).
 * Separata dagli stati bonifico: qui vivono le REGOLE del codice, non gli stati
 * del bonifico che lo ospita.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code OtpCostanti.MAX_TENTATIVI}).
 */
public interface OtpCostanti {

	/**
	 * Tetto ai tentativi di conferma con codice errato. Raggiunto il tetto il
	 * controller porta il pagamento a RIFIUTATO (con riaccredito). Difesa contro il
	 * bruteforce dell'OTP a 6 cifre (1.000.000 combinazioni): con 3 tentativi la
	 * probabilita' di indovinare e' trascurabile. NON e' a DB (il CHECK sulla colonna
	 * dei tentativi e' solo >= 0): e' una regola di dominio, sta qui con la sua costante.
	 */
	Integer MAX_TENTATIVI = 3;

	/** Oggetto della mail con il codice OTP. */
	String OGGETTO_MAIL = "Codice di verifica del pagamento";

	/** Prefisso del corpo mail; il codice viene appeso dopo. */
	String CORPO_MAIL_PREFISSO = "Il tuo codice di verifica per confermare il pagamento e': ";
}
