package exolab.banca.utility.dto;

import java.time.LocalDate;

/**
 * DTO di RISPOSTA per l'Utente: la forma con cui l'utente esce dalle API.
 *
 * Espone id, nome, cognome, email, cf e il ruolo annidato come RuoloResponseDTO.
 * NON contiene la password (dato sensibile), come UtenteResponseDTO di Libreria.
 */
public class UtenteResponseDTO {

	private Integer id;
	private String nome;
	private String cognome;
	private String email;
	private String cf;
	// identificatore NUMERICO del chiamante (05428 + 14 cifre): il client lo rimanda
	// come identita' primaria, con l'email a fare da cross-check di congruenza.
	private String codiceAccount;
	private LocalDate dataNascita;
	// anagrafica di contatto, esposta in risposta (NON e' sensibile come la password)
	private String numeroTelefono;
	private String indirizzoResidenza;
	private String professione;
	private RuoloResponseDTO ruolo;
	// stato annidato (1 attivo / 2 disattivato): e' quello su cui l'operatore vede il flag
	private StatoResponseDTO stato;
	/**
	 * Quanti conti ha l'utente, chiusi compresi. Valorizzato SOLO dalla dashboard
	 * dell'operatore, che con questo conteggio evita di caricare i conti di tutti al
	 * mount: i conti veri li chiede al click sulla riga. Altrove (getUtenteById, login)
	 * resta null, perche' la query di provenienza non lo calcola.
	 */
	private Integer numeroConti;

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

	public String getCodiceAccount() {
		return codiceAccount;
	}

	public void setCodiceAccount(String codiceAccount) {
		this.codiceAccount = codiceAccount;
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

	public RuoloResponseDTO getRuolo() {
		return ruolo;
	}

	public void setRuolo(RuoloResponseDTO ruolo) {
		this.ruolo = ruolo;
	}

	public StatoResponseDTO getStato() {
		return stato;
	}

	public void setStato(StatoResponseDTO stato) {
		this.stato = stato;
	}

	public Integer getNumeroConti() {
		return numeroConti;
	}

	public void setNumeroConti(Integer numeroConti) {
		this.numeroConti = numeroConti;
	}

	@Override
	public String toString() {
		return "UtenteResponseDTO [id=" + id + ", nome=" + nome + ", cognome=" + cognome + ", email=" + email + ", cf="
				+ cf + ", dataNascita=" + dataNascita + ", numeroTelefono=" + numeroTelefono + ", indirizzoResidenza="
				+ indirizzoResidenza + ", professione=" + professione + ", ruolo=" + ruolo + ", stato=" + stato
				+ ", numeroConti=" + numeroConti + "]";
	}
}
