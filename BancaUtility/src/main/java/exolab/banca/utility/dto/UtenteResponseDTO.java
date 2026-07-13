package exolab.banca.utility.dto;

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
	private RuoloResponseDTO ruolo;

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

	public RuoloResponseDTO getRuolo() {
		return ruolo;
	}

	public void setRuolo(RuoloResponseDTO ruolo) {
		this.ruolo = ruolo;
	}

	@Override
	public String toString() {
		return "UtenteResponseDTO [id=" + id + ", nome=" + nome + ", cognome=" + cognome + ", email=" + email + ", cf="
				+ cf + ", ruolo=" + ruolo + "]";
	}
}
