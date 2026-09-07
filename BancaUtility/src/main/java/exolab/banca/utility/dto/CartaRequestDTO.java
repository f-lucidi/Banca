package exolab.banca.utility.dto;

/**
 * DTO di INPUT per la creazione di una Carta e la sua associazione a un Conto
 * (azione da operatore).
 *
 * I nomi dei campi rispecchiano il payload del form NuovaCarta lato frontend
 * (idContoCorrente, numeroCarta, cvv, dataScadenza, emailChiamante), cosi' la
 * deserializzazione JSON lega per nome senza mapping custom.
 *
 * L'intestatario NON viaggia nel body: e' il TITOLARE del conto indicato da
 * idContoCorrente, che il backend rilegge da DB (colonna CARTA.ID_UTENTE_INTESTATARIO,
 * NOT NULL). Il pin non viene raccolto dal form (colonna nullable). dataScadenza e'
 * una String MM/AAAA (es. 11/2030), non una data ISO: la parsa il converter.
 * numeroCarta puo' arrivare con spazi/trattini di formattazione: e' il controller a
 * normalizzarlo a sole cifre prima di validarlo e persisterlo.
 */
public class CartaRequestDTO {

	// conto a cui la carta va associata (ID_CARTA sul conto, 1-a-1)
	private Integer idContoCorrente;
	private String numeroCarta;
	private String pin;
	private String cvv;
	// scadenza in formato MM/AAAA (es. 11/2030), come la regex DATA_SCADENZA
	private String dataScadenza;
	/**
	 * Email di CHI sta chiamando (la manda il frontend). Identifica il chiamante: il
	 * suo RUOLO non e' qui e non deve esserci mai - lo rilegge il backend da DB.
	 */
	private String emailChiamante;
	/**
	 * Identita' PRIMARIA del chiamante: codice account (con l'email a fare da cross-check
	 * di congruenza lato backend).
	 */
	private String codiceAccount;

	public Integer getIdContoCorrente() {
		return idContoCorrente;
	}

	public void setIdContoCorrente(Integer idContoCorrente) {
		this.idContoCorrente = idContoCorrente;
	}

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
		// numeroCarta e cvv volutamente ESCLUSI (dati sensibili): il DTO puo' finire nei log
		return "CartaRequestDTO [idContoCorrente=" + idContoCorrente + ", dataScadenza=" + dataScadenza
				+ ", emailChiamante=" + emailChiamante + "]";
	}
}
