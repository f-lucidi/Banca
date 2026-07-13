package exolab.banca.model;

import java.util.Objects;

/**
 * Modello dell'utente (tabella UTENTE).
 *
 * senza annotazioni: come gli altri model, il legame con tabella e colonne lo
 * definisco a mano nel mapper XML (utente.xml).
 *
 * FK: ID_RUOLO (NOT NULL) -> associazione {@link Ruolo} ruolo (JOIN nel mapper).
 * Il conto NON e' referenziato qui: e' il CONTO a puntare all'utente.
 *
 * Colonne: ID -> id, NOME -> nome, COGNOME -> cognome, EMAIL (NOT NULL UNIQUE) ->
 * email, CF (NOT NULL UNIQUE) -> cf, PASSWORD (NOT NULL) -> password, ID_RUOLO -> ruolo.id.
 * La password NON compare in toString (dato sensibile), come in Libreria.
 */
public class Utente {

	private Integer id;
	private String nome;
	private String cognome;
	private String email;
	private String cf;
	private String password;
	// FK ID_RUOLO mappata come associazione: obbligatoria (colonna NOT NULL)
	private Ruolo ruolo;

	public Utente() {
	}

	public Utente(String nome, String cognome, String email, String cf, String password, Ruolo ruolo) {
		this.nome = nome;
		this.cognome = cognome;
		this.email = email;
		this.cf = cf;
		this.password = password;
		this.ruolo = ruolo;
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

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public Ruolo getRuolo() {
		return ruolo;
	}

	public void setRuolo(Ruolo ruolo) {
		this.ruolo = ruolo;
	}

	@Override
	public String toString() {
		// password volutamente esclusa (dato sensibile): l'entity viene loggata
		return "Utente [id=" + id + ", nome=" + nome + ", cognome=" + cognome + ", email=" + email + ", cf=" + cf
				+ ", ruolo=" + ruolo + "]";
	}

	// identita' per id (come le entity di Libreria): stabile e senza rischio di
	// ricorsione con l'association ruolo. Due Utente sono "uguali" se hanno lo stesso id.
	@Override
	public int hashCode() {
		return Objects.hash(id);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (null == obj)
			return false;
		if (getClass() != obj.getClass())
			return false;
		Utente other = (Utente) obj;
		return Objects.equals(id, other.id);
	}
}
