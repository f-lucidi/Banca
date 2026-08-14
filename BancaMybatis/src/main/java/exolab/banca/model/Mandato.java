package exolab.banca.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Modello del mandato (tabella MANDATO).
 *
 * senza annotazioni: come gli altri model, il legame con tabella e colonne e'
 * nel mapper XML (mandato.xml). Qui solo campi e getter/setter che MyBatis
 * usera'.
 *
 * FK in uscita: ID_CARTA (NOT NULL) -> association {@link Carta}, la carta gia'
 * a DB su cui gira l'abbonamento (il mandato NON ricopia PAN/CVV, li tiene la
 * CARTA).
 *
 * Colonne: ID -> id, RUM (VARCHAR2 NOT NULL UNIQUE) -> rum (riferimento univoco
 * generato dal backend), IMPORTO_MENSILE (NUMBER(15,2), CHECK > 0) ->
 * importoMensile, ID_STATO_MANDATO (NUMBER, CHECK IN (1,2)) -> idStatoMandato
 * (Integer puro, non una association: lo stato mandato non ha tabella di
 * lookup), DATA_SOTTOSCRIZIONE (TIMESTAMP NOT NULL) -> dataSottoscrizione.
 *
 * La colonna ULTIMO_MESE_ADDEBITATO (CHAR(6), nullable) esiste ancora a DB ma
 * NON e' piu' mappata qui: l'addebito non traccia lo storico degli addebiti, gli
 * basta il timestamp deciso dal server e restituito nell'AddebitoResponseDTO.
 */
public class Mandato {

	private Integer id;
	private String rum;
	private Double importoMensile;

	private Integer idStatoMandato;
	// timestamp della sottoscrizione: lo valorizza il server (LocalDateTime.now())
	private LocalDateTime dataSottoscrizione;

	// FK ID_CARTA (obbligatoria): association verso Carta su cui gira l'abbonamento
	private Carta carta;

	public Mandato() {
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getRum() {
		return rum;
	}

	public void setRum(String rum) {
		this.rum = rum;
	}

	public Double getImportoMensile() {
		return importoMensile;
	}

	public void setImportoMensile(Double importoMensile) {
		this.importoMensile = importoMensile;
	}

	public Integer getIdStatoMandato() {
		return idStatoMandato;
	}

	public void setIdStatoMandato(Integer idStatoMandato) {
		this.idStatoMandato = idStatoMandato;
	}

	public LocalDateTime getDataSottoscrizione() {
		return dataSottoscrizione;
	}

	public void setDataSottoscrizione(LocalDateTime dataSottoscrizione) {
		this.dataSottoscrizione = dataSottoscrizione;
	}

	
	public Carta getCarta() {
		return carta;
	}

	public void setCarta(Carta carta) {
		this.carta = carta;
	}

	@Override
	public String toString() {
		return "Mandato [id=" + id + ", rum=" + rum + ", importoMensile=" + importoMensile + ", idStatoMandato="
				+ idStatoMandato + ", dataSottoscrizione=" + dataSottoscrizione + ", carta=" + carta + "]";
	}

	// identita' per id (come le altre entity): stabile e senza ricorsione con le
	// association. Due Mandato sono "uguali" se hanno lo stesso id.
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
		Mandato other = (Mandato) obj;
		return Objects.equals(id, other.id);
	}
}