package exolab.banca.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Modello del movimento (tabella MOVIMENTO).
 *
 * senza annotazioni: il legame con tabella e colonne e' nel mapper XML (movimento.xml).
 *
 * DUE FK in uscita, entrambe mappate come ASSOCIAZIONE (obbligatorie):
 * <ul>
 *   <li>ID_CONTO -> {@link Conto} conto: il conto movimentato;</li>
 *   <li>ID_TIPO_TRANSAZIONE -> {@link TipoTransazione} tipoTransazione: la natura
 *       del movimento (da cui il segno sul saldo).</li>
 * </ul>
 *
 * Colonne: ID -> id, IMPORTO (NUMBER, sempre POSITIVO: il segno lo decide il tipo)
 * -> importo (Double), CAUSALE (VARCHAR2, la scrive l'operatore) -> causale,
 * DATA_MOVIMENTO (DATE, la mette il server all'insert) -> dataMovimento (LocalDateTime).
 */
public class Movimento {

	private Integer id;
	private Double importo;
	private String causale;
	private LocalDateTime dataMovimento;
	// FK ID_CONTO (obbligatoria): association verso Conto
	private Conto conto;
	// FK ID_TIPO_TRANSAZIONE (obbligatoria): association verso TipoTransazione
	private TipoTransazione tipoTransazione;

	public Movimento() {
	}

	public Movimento(Double importo, String causale, Conto conto, TipoTransazione tipoTransazione) {
		this.importo = importo;
		this.causale = causale;
		this.conto = conto;
		this.tipoTransazione = tipoTransazione;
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

	public String getCausale() {
		return causale;
	}

	public void setCausale(String causale) {
		this.causale = causale;
	}

	public LocalDateTime getDataMovimento() {
		return dataMovimento;
	}

	public void setDataMovimento(LocalDateTime dataMovimento) {
		this.dataMovimento = dataMovimento;
	}

	public Conto getConto() {
		return conto;
	}

	public void setConto(Conto conto) {
		this.conto = conto;
	}

	public TipoTransazione getTipoTransazione() {
		return tipoTransazione;
	}

	public void setTipoTransazione(TipoTransazione tipoTransazione) {
		this.tipoTransazione = tipoTransazione;
	}

	@Override
	public String toString() {
		return "Movimento [id=" + id + ", importo=" + importo + ", causale=" + causale + ", dataMovimento="
				+ dataMovimento + ", conto=" + conto + ", tipoTransazione=" + tipoTransazione + "]";
	}

	// identita' per id (come le altre entity): stabile e senza rischio di ricorsione
	// con le association. Due Movimento sono "uguali" se hanno lo stesso id.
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
		Movimento other = (Movimento) obj;
		return Objects.equals(id, other.id);
	}
}
