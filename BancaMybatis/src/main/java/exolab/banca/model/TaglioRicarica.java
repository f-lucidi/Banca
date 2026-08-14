package exolab.banca.model;

import java.util.Objects;

/**
 * Modello del taglio di ricarica (tabella TAGLIO_RICARICA): un importo fisso ammesso
 * per la ricarica.
 *
 * Tabella di lookup semplice, come {@link TipoTransazione}: solo id e importo, nessuna
 * relazione. I tagli sono GLOBALI (validi per qualunque gestore), quindi nessuna FK
 * verso GESTORE_TELEFONICO. Il legame con tabella e colonne e' nel mapper XML
 * (taglioRicarica.xml). Colonne: ID (NUMBER) -> id, IMPORTO (NUMBER) -> importo.
 */
public class TaglioRicarica {

	private Integer id;
	private Double importo;

	public TaglioRicarica() {
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Double getImporto() {
		return importo;
	}

	public void setImporto(Double importo) {
		this.importo = importo;
	}

	@Override
	public String toString() {
		return "TaglioRicarica [id=" + id + ", importo=" + importo + "]";
	}

	// identita' per id, come le altre lookup (TipoTransazione).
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
		TaglioRicarica other = (TaglioRicarica) obj;
		return Objects.equals(id, other.id);
	}
}
