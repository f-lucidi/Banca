package exolab.banca.utility.dto;

import java.time.LocalDate;

/**
 * DTO di INPUT per la creazione di un Utente.
 *
 * Come UtenteRequestDTO di Libreria: la FK verso il ruolo viaggia come SOLO id
 * (ruoloId). NON contiene l'id dell'utente: in creazione lo genera il DB.
 * La password arriva dal client (create), ma toString NON la stampa (dato
 * sensibile): il controller logga il DTO in ingresso.
 */
public class UtenteRequestDTO {

	// presente in UPDATE (id nel body); in CREATE resta null (lo genera il DB)
	private Integer id;
	private String nome;
	private String cognome;
	private String email;
	private String cf;
	// il client la manda come "YYYY-MM-DD"; JSON-B la mappa su LocalDate (ISO by default)
	private LocalDate dataNascita;
	// anagrafica di contatto (obbligatoria): editabile in create e update
	private String numeroTelefono;
	private String indirizzoResidenza;
	private String professione;
	private String password;
	private Integer ruoloId;
	/**
	 * Email di CHI sta chiamando (la manda il frontend), da non confondere con
	 * {@link #email}, che e' l'utente BERSAGLIO della create/update. Identifica il
	 * chiamante: il suo RUOLO non e' qui e non deve esserci mai - lo rilegge il
	 * backend da DB. Non si valorizza sul login (li' il chiamante e' anonimo).
	 */
	private String emailChiamante;
	/**
	 * Identita' PRIMARIA di CHI sta chiamando: codice account (con l'email a fare da
	 * cross-check di congruenza lato backend), da non confondere con {@link #email}
	 * (utente BERSAGLIO). Non si valorizza sul login (li' il chiamante e' anonimo).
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

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getCognome() {
		return cognome;
	}

	public void setCognome(String cognome) {
		this.cognome = cognome;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getCf() {
		return cf;
	}

	public void setCf(String cf) {
		this.cf = cf;
	}

	public LocalDate getDataNascita() {
		return dataNascita;
	}

	public void setDataNascita(LocalDate dataNascita) {
		this.dataNascita = dataNascita;
	}

	public String getNumeroTelefono() {
		return numeroTelefono;
	}

	public void setNumeroTelefono(String numeroTelefono) {
		this.numeroTelefono = numeroTelefono;
	}

	public String getIndirizzoResidenza() {
		return indirizzoResidenza;
	}

	public void setIndirizzoResidenza(String indirizzoResidenza) {
		this.indirizzoResidenza = indirizzoResidenza;
	}

	public String getProfessione() {
		return professione;
	}

	public void setProfessione(String professione) {
		this.professione = professione;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public Integer getRuoloId() {
		return ruoloId;
	}

	public void setRuoloId(Integer ruoloId) {
		this.ruoloId = ruoloId;
	}

	@Override
	public String toString() {
		// password volutamente esclusa (dato sensibile)
		return "UtenteRequestDTO [id=" + id + ", nome=" + nome + ", cognome=" + cognome + ", email=" + email + ", cf="
				+ cf + ", dataNascita=" + dataNascita + ", numeroTelefono=" + numeroTelefono + ", indirizzoResidenza="
				+ indirizzoResidenza + ", professione=" + professione + ", ruoloId=" + ruoloId + ", emailChiamante="
				+ emailChiamante + "]";
	}
}
