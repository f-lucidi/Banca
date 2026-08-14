package exolab.banca.utility.dto;

/**
 * DTO di INPUT per un PAGAMENTO CON CARTA disposto da un sistema ESTERNO (es. la
 * libreria). La carta identifica il conto da ADDEBITARE: una gamba sola, un movimento
 * di tipo PAGAMENTO. Nessun emailChiamante - il chiamante e' una macchina, non un Utente.
 *
 * L'importo e' sempre POSITIVO (il segno lo mette il tipo transazione). La causale e'
 * opzionale: se assente la sintetizza il server.
 *
 * TODO idempotenza: aggiungere riferimentoEsterno (String, obbligatorio) + colonna
 * RIFERIMENTO_ESTERNO UNIQUE su MOVIMENTO. Senza, un retry del chiamante raddoppia l'addebito.
 */
public class PagamentoCartaRequestDTO implements CredenzialiCarta {

	// ── credenziali carta ────────────────────────────────────────────────────
	private String numeroCarta;
	/** String (non int) per preservare eventuali zeri iniziali. */
	private String pin;
	private String cvv;
	/** Formato MM/AAAA (es. 12/2028): si confronta a mese/anno con la carta. */
	private String dataScadenza;
	/** Confronto vs Utente.nome del titolare del conto. */
	private String nomeIntestatario;
	/** Confronto vs Utente.cognome del titolare del conto. */
	private String cognomeIntestatario;

	// ── pagamento ─────────────────────────────────────────────────────────────
	/** Importo da addebitare, sempre positivo. */
	private Double importo;
	/** Opzionale: se assente la sintetizza il server. */
	private String causale;

	public String getNumeroCarta() {
		return numeroCarta;
	}

	public void setNumeroCarta(String numeroCarta) {
		this.numeroCarta = numeroCarta;
	}

	public String getPin() {
		return pin;
	}

	public void setPin(String pin) {
		this.pin = pin;
	}

	public String getCvv() {
		return cvv;
	}

	public void setCvv(String cvv) {
		this.cvv = cvv;
	}

	public String getDataScadenza() {
		return dataScadenza;
	}

	public void setDataScadenza(String dataScadenza) {
		this.dataScadenza = dataScadenza;
	}

	public String getNomeIntestatario() {
		return nomeIntestatario;
	}

	public void setNomeIntestatario(String nomeIntestatario) {
		this.nomeIntestatario = nomeIntestatario;
	}

	public String getCognomeIntestatario() {
		return cognomeIntestatario;
	}

	public void setCognomeIntestatario(String cognomeIntestatario) {
		this.cognomeIntestatario = cognomeIntestatario;
	}

	public Double getImporto() {
		return importo;
	}

	public void setImporto(Double importo) {
		this.importo = importo;
	}

	public String getCausale() {
		return causale;
	}

	public void setCausale(String causale) {
		this.causale = causale;
	}

	@Override
	public String toString() {
		// pin e cvv volutamente esclusi (dati sensibili), come in Carta
		return "PagamentoCartaRequestDTO [numeroCarta=" + numeroCarta + ", dataScadenza=" + dataScadenza
				+ ", nomeIntestatario=" + nomeIntestatario + ", cognomeIntestatario=" + cognomeIntestatario
				+ ", importo=" + importo + ", causale=" + causale + "]";
	}
}
