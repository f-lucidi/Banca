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
 *
 * OTP / 3DS (valorizzati SOLO dai pagamenti carta con verifica; NULL per i
 * movimenti normali): CODICE_OTP (CHAR(2), CHECK '^[0-9]{2}$' quando presente) ->
 * codiceOtp; DATA_SCADENZA (TIMESTAMP) -> dataScadenza (adesso + 5 min, la mette
 * l'insert OTP); TENTATIVI (NUMBER(1)) -> tentativi (codici errati). Lo STATO del
 * ciclo di vita ID_STATO_MOVIMENTO (NUMBER, CHECK IN (1..4), DEFAULT 2 CONFERMATO)
 * -> idStatoMovimento (Integer puro, contratto con StatoMovimentoCostanti): i
 * movimenti normali nascono CONFERMATO, i pagamenti carta OTP nascono
 * IN_ELABORAZIONE (soldi gia' detratti) e transitano.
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

	// OTP inline (solo pagamenti carta con verifica 3DS; null per i movimenti normali)
	private String codiceOtp;
	private LocalDateTime dataScadenza;
	private Integer tentativi;
	// stato del ciclo di vita (StatoMovimentoCostanti): DEFAULT 2 CONFERMATO a DB
	private Integer idStatoMovimento;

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

	public String getCodiceOtp() {
		return codiceOtp;
	}

	public void setCodiceOtp(String codiceOtp) {
		this.codiceOtp = codiceOtp;
	}

	public LocalDateTime getDataScadenza() {
		return dataScadenza;
	}

	public void setDataScadenza(LocalDateTime dataScadenza) {
		this.dataScadenza = dataScadenza;
	}

	public Integer getTentativi() {
		return tentativi;
	}

	public void setTentativi(Integer tentativi) {
		this.tentativi = tentativi;
	}

	public Integer getIdStatoMovimento() {
		return idStatoMovimento;
	}

	public void setIdStatoMovimento(Integer idStatoMovimento) {
		this.idStatoMovimento = idStatoMovimento;
	}

	@Override
	public String toString() {
		// codiceOtp incluso: dato di test (Mailpit); se un domani diventasse sensibile
		// andrebbe mascherato qui.
		return "Movimento [id=" + id + ", importo=" + importo + ", causale=" + causale + ", dataMovimento="
				+ dataMovimento + ", conto=" + conto + ", tipoTransazione=" + tipoTransazione + ", codiceOtp=" + codiceOtp
				+ ", dataScadenza=" + dataScadenza + ", tentativi=" + tentativi + ", idStatoMovimento=" + idStatoMovimento
				+ "]";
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
