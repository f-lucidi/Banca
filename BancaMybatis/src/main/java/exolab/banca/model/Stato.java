package exolab.banca.model;

import java.util.Objects;

/**
 * Modello dello stato di conti e utenti (tabella STATO).
 *
 * senza annotazioni: come gli altri model, il legame con la tabella e le colonne
 * lo definisco a mano nel mapper XML (stato.xml). Qui ci sono solo i campi e i
 * relativi getter/setter, che MyBatis usera' per popolare/leggere l'oggetto.
 *
 * Colonne: ID (NUMBER) -> id, DESCRIZIONE_STATO (VARCHAR2) -> descrizioneStato.
 *
 * Tipologica FISSA a due righe: gli id NON sono generati, sono un contratto con
 * il backend (vedi {@link exolab.banca.utility.constants.StatoCostanti}): 1 attivo,
 * 2 disattivato.
 */
public class Stato {

	private Integer id;
	private String descrizioneStato;

	public Stato() {
	}

	public Stato(String descrizioneStato) {
		this.descrizioneStato = descrizioneStato;
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getDescrizioneStato() {
		return descrizioneStato;
	}

	public void setDescrizioneStato(String descrizioneStato) {
		this.descrizioneStato = descrizioneStato;
	}

	@Override
	public String toString() {
		return "Stato [id=" + id + ", descrizioneStato=" + descrizioneStato + "]";
	}

	// identita' per id (come gli altri model): stabile e senza rischio di ricorsione
	// con eventuali association. Due Stato sono "uguali" se hanno lo stesso id.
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
		Stato other = (Stato) obj;
		return Objects.equals(id, other.id);
	}
}
