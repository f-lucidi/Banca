package exolab.banca.utility.dto;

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
	private String password;
	private Integer ruoloId;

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
				+ cf + ", ruoloId=" + ruoloId + "]";
	}
}
