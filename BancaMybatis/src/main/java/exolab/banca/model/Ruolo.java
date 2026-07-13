package exolab.banca.model;

import java.util.Objects;

/**
 * Modello del ruolo utente (tabella RUOLO).
 *
 * senza annotazioni: il legame con la tabella e le colonne lo
 * definirò a mano nel mapper XML (ruolo.xml). Qui ci sono solo i campi e i
 * relativi getter/setter, che MyBatis usera' per popolare/leggere l'oggetto.
 *
 * Colonne: ID (NUMBER) -> id, DESCRIZIONE (VARCHAR2) -> descrizione.
 */
public class Ruolo {

	private Integer id;
	private String descrizione;

	public Ruolo() {
	}

	public Ruolo(String descrizione) {
		this.descrizione = descrizione;
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getDescrizione() {
		return descrizione;
	}

	public void setDescrizione(String descrizione) {
		this.descrizione = descrizione;
	}

	@Override
	public String toString() {
		return "Ruolo [id=" + id + ", descrizione=" + descrizione + "]";
	}

	// identita' per id (come le entity di Libreria): stabile e senza rischio di
	// ricorsione con eventuali association. Due Ruolo sono "uguali" se hanno lo stesso id.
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
		Ruolo other = (Ruolo) obj;
		return Objects.equals(id, other.id);
	}
}
