package exolab.banca.model;

import java.util.Objects;

/**
 * Modello del gestore telefonico (tabella GESTORE_TELEFONICO).
 *
 * Tabella di lookup semplice, come {@link TipoTransazione}: solo id e nome, nessuna
 * relazione in uscita. Promuove a DB la whitelist prima hardcodata in GestoreCostanti,
 * cosi' la tendina della ricarica la fetcha da DB. Il legame con tabella e colonne e'
 * nel mapper XML (gestoreTelefonico.xml). Colonne: ID (NUMBER) -> id, NOME (VARCHAR2) -> nome.
 */
public class GestoreTelefonico {

	private Integer id;
	private String nome;

	public GestoreTelefonico() {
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

	@Override
	public String toString() {
		return "GestoreTelefonico [id=" + id + ", nome=" + nome + "]";
	}

	// identita' per id, come le altre lookup (TipoTransazione): stabile e senza rischio
	// di ricorsione. Due GestoreTelefonico sono "uguali" se hanno lo stesso id.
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
		GestoreTelefonico other = (GestoreTelefonico) obj;
		return Objects.equals(id, other.id);
	}
}
