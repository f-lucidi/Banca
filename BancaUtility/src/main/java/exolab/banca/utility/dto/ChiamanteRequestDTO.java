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

	private String emailChiamante;

	public String getEmailChiamante() {
		return emailChiamante;
	}

	public void setEmailChiamante(String emailChiamante) {
		this.emailChiamante = emailChiamante;
	}

	@Override
	public String toString() {
		return "ChiamanteRequestDTO [emailChiamante=" + emailChiamante + "]";
	}
}
