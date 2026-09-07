package exolab.banca.utility.constants;

/**
 * Id degli stati del ciclo di vita di un movimento (colonna
 * MOVIMENTO.ID_STATO_MOVIMENTO), centralizzati come {@link StatoMandatoCostanti}.
 *
 * Come gli altri stati sono ID (non descrizioni): 1..4 sono un contratto stabile
 * su cui il codice decide. NON c'e' una tabella di lookup - e' un semplice
 * CHECK IN (1,2,3,4) sulla colonna, scelta da ambiente studio per non creare una
 * tipologica. Se un domani servisse una STATO_MOVIMENTO vera con FK, questi valori
 * restano gli stessi.
 *
 * DEFAULT a DB = 2 (CONFERMATO): i movimenti NORMALI (deposito, bonifico,
 * ricarica, F24, RID...) nascono gia' accettati. Solo il pagamento carta con
 * verifica 3DS nasce 1 (IN_ELABORAZIONE) e transita a 2 (conferma OTP) oppure a
 * 4 (RIFIUTATO, con riaccredito) / 3 (SCADUTO, marcato dallo scheduler).
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code StatoMovimentoCostanti.CONFERMATO}).
 */
public interface StatoMovimentoCostanti {

	/** Pagamento carta disposto e in attesa di conferma OTP del titolare (soldi GIA' detratti). */
	Integer IN_ELABORAZIONE = 1;

	/** Movimento accettato ed effettivo. DEFAULT a DB: e' lo stato dei movimenti normali. */
	Integer CONFERMATO = 2;

	/** Finestra OTP scaduta senza conferma. Lo marchera' uno scheduler futuro (col riaccredito). */
	Integer SCADUTO = 3;

	/** Pagamento rifiutato: tentativi OTP esauriti -> riaccredito dei soldi (storno saldo). */
	Integer RIFIUTATO = 4;
}
