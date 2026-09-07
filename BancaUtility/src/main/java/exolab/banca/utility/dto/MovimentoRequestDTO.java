package exolab.banca.utility.dto;

/**
 * DTO di INPUT per creazione/aggiornamento di un Movimento.
 *
 * Le FK viaggiano come SOLO id: idConto e idTipoTransazione (entrambi obbligatori
 * in create). L'importo e' sempre POSITIVO: il segno sul saldo lo decide il tipo.
 * La causale la scrive l'operatore. NON contiene dataMovimento: la mette il server
 * all'insert. L'id e' presente in UPDATE (dove si aggiorna la SOLA causale); in
 * CREATE resta null (lo genera il DB).
 */
public class MovimentoRequestDTO {

	private Integer id;
	private Integer idConto;
	private Double importo;
	private String causale;
	private Integer idTipoTransazione;
	/**
	 * Email di CHI sta chiamando (la manda il frontend). Identifica il chiamante: il
	 * suo RUOLO non e' qui e non deve esserci mai - lo rilegge il backend da DB.
	 * NB: e' un campo di trasporto, il converter verso l'entity lo ignora.
	 */
	private String emailChiamante;

	// identita' PRIMARIA del chiamante: codice account (con l'email a fare da cross-check
	// di congruenza lato backend). Campo di trasporto, il converter verso l'entity lo ignora.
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

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Integer getIdConto() {
		return idConto;
	}

	public void setIdConto(Integer idConto) {
		this.idConto = idConto;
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

	public Integer getIdTipoTransazione() {
		return idTipoTransazione;
	}

	public void setIdTipoTransazione(Integer idTipoTransazione) {
		this.idTipoTransazione = idTipoTransazione;
	}

	@Override
	public String toString() {
		return "MovimentoRequestDTO [id=" + id + ", idConto=" + idConto + ", importo=" + importo + ", causale="
				+ causale + ", idTipoTransazione=" + idTipoTransazione + ", emailChiamante=" + emailChiamante + "]";
	}
}
