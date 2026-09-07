package exolab.banca.utility.dto;

/**
 * DTO di RICHIESTA per le LETTURE di elenco: porta il solo CHIAMANTE.
 *
 * Trasversale, non legato a un'entita': lo usano getDashboard, getAllConti,
 * getAllRuoli, getAllTipiTransazione e getAllMovimenti, che hanno tutte lo stesso
 * identico payload. Un RequestDTO per ciascuna sarebbe stato cinque volte la stessa
 * classe (e Ruolo e TipoTransazione non ne hanno nemmeno uno).
 *
 * Perche' un body e non piu' una query string: l'email e' un dato personale, e in
 * ?emailChiamante=... finiva negli access log di WildFly, nella cronologia del browser
 * e in qualunque proxy sulla strada. Nel body no. E' la ragione per cui questi elenchi
 * sono POST pur essendo letture - come lo erano gia' getMovimentoById e getUtenteById.
 */
public class ChiamanteRequestDTO {

	/**
	 * Email del chiamante, usata come CROSS-CHECK di CONGRUENZA: da sola NON
	 * identifica (lo fa il {@link #codiceAccount}), ma deve appartenere allo STESSO
	 * utente del codice, altrimenti la richiesta e' respinta. Due identificatori che
	 * devono coincidere sono piu' difficili da falsificare di uno solo: la
	 * congruenza e' verificata nel lookup ({@code codice_account = ? AND email = ?}).
	 */
	private String emailChiamante;

	// CODICE ACCOUNT del chiamante: identificatore PRIMARIO NUMERICO (vedi
	// RegexCostanti.CODICE_ACCOUNT). Risolve l'identita'; l'email lo accompagna
	// come controllo di congruenza.
	private String codiceAccount;

	public String getEmailChiamante() {
		return emailChiamante;
	}

	public void setEmailChiamante(String emailChiamante) {
		this.emailChiamante = emailChiamante;
	}

	public String getCodiceAccount() {
		return codiceAccount;
	}

	public void setCodiceAccount(String codiceAccount) {
		this.codiceAccount = codiceAccount;
	}

	@Override
	public String toString() {
		// email inclusa: e' un identificatore, non un segreto come la password
		return "ChiamanteRequestDTO [codiceAccount=" + codiceAccount + ", emailChiamante=" + emailChiamante + "]";
	}
}
