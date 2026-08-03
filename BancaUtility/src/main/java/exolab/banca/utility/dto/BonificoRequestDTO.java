package exolab.banca.utility.dto;

/**
 * DTO di INPUT per il BONIFICO (disposizione da cliente).
 *
 * Non riusa {@link MovimentoRequestDTO} perche' il bonifico ha una forma sua: il
 * destinatario si indica per IBAN (non per id, che il cliente non conosce) e il
 * TIPO transazione NON lo sceglie il client - lo decide il backend, che spacca il
 * bonifico in due movimenti (BONIFICO_USCITA sul mittente, BONIFICO_ENTRATA sul
 * destinatario).
 *
 * L'importo e' sempre POSITIVO: i segni li mettono i due tipi. La causale e'
 * obbligatoria (un bonifico dice sempre perche').
 */
public class BonificoRequestDTO {

	private Integer idContoMittente;
	private String ibanDestinatario;
	private Double importo;
	private String causale;
	/**
	 * Email di CHI sta chiamando (la manda il frontend). Identifica il chiamante: il
	 * suo RUOLO non e' qui e non deve esserci mai - lo rilegge il backend da DB.
	 */
	private String emailChiamante;

	public String getEmailChiamante() {
		return emailChiamante;
	}

	public void setEmailChiamante(String emailChiamante) {
		this.emailChiamante = emailChiamante;
	}

	public Integer getIdContoMittente() {
		return idContoMittente;
	}

	public void setIdContoMittente(Integer idContoMittente) {
		this.idContoMittente = idContoMittente;
	}

	public String getIbanDestinatario() {
		return ibanDestinatario;
	}

	public void setIbanDestinatario(String ibanDestinatario) {
		this.ibanDestinatario = ibanDestinatario;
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
		return "BonificoRequestDTO [idContoMittente=" + idContoMittente + ", ibanDestinatario=" + ibanDestinatario
				+ ", importo=" + importo + ", causale=" + causale + ", emailChiamante=" + emailChiamante + "]";
	}
}
