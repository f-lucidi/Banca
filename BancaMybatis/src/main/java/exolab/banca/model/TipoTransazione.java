package exolab.banca.model;

import java.util.Objects;

/**
 * Modello del tipo di transazione (tabella TIPO_TRANSAZIONE).
 *
 * Tabella di lookup semplice, come Ruolo: solo id e descrizione, nessuna
 * relazione in uscita. Il legame con tabella e colonne e' nel mapper XML
 * (tipoTransazione.xml). Colonne: ID (NUMBER) -> id, DESCRIZIONE (VARCHAR2) -> descrizione.
 */
public class TipoTransazione {

	private Integer id;
	private String descrizione;

	public TipoTransazione() {
	}

	public TipoTransazione(String descrizione) {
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
		return "TipoTransazione [id=" + id + ", descrizione=" + descrizione + "]";
	}

	// identita' per id (come le entity di Libreria): stabile e senza rischio di
	// ricorsione con eventuali association. Due TipoTransazione sono "uguali" se hanno lo stesso id.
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
		TipoTransazione other = (TipoTransazione) obj;
		return Objects.equals(id, other.id);
	}
}
