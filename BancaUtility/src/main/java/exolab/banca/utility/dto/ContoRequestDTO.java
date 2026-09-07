package exolab.banca.utility.dto;

/**
 * DTO di INPUT per creazione/aggiornamento di un Conto.
 *
 * Le FK viaggiano come SOLO id: idUtente (titolare, obbligatorio) e idCarta
 * (opzionale). NON contiene il saldo: alla creazione lo mette il server (DEFAULT
 * 0) e non e' modificabile via update del conto (cambia con i Movimenti).
 * L'id e' presente in UPDATE; in CREATE resta null (lo genera il DB).
 */
public class ContoRequestDTO {

	private Integer id;
	private String iban;
	private Integer idUtente;
	private Integer idCarta;
	/**
	 * Email di CHI sta chiamando (la manda il frontend), da non confondere con
	 * idUtente, che e' il TITOLARE del conto. Identifica il chiamante: il suo RUOLO
	 * non e' qui e non deve esserci mai - lo rilegge il backend da DB.
	 */
	private String emailChiamante;
	/**
	 * Identita' PRIMARIA di CHI sta chiamando: codice account (con l'email a fare da
	 * cross-check di congruenza lato backend), da non confondere con idUtente (titolare).
	 */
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

	public String getIban() {
		return iban;
	}

	public void setIban(String iban) {
		this.iban = iban;
	}

	public Integer getIdUtente() {
		return idUtente;
	}

	public void setIdUtente(Integer idUtente) {
		this.idUtente = idUtente;
	}

	public Integer getIdCarta() {
		return idCarta;
	}

	public void setIdCarta(Integer idCarta) {
		this.idCarta = idCarta;
	}

	@Override
	public String toString() {
		return "ContoRequestDTO [id=" + id + ", iban=" + iban + ", idUtente=" + idUtente + ", idCarta=" + idCarta
				+ ", emailChiamante=" + emailChiamante + "]";
	}
}
