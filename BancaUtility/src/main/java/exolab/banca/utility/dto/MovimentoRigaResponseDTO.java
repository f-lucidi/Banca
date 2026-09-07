package exolab.banca.utility.dto;

import java.time.LocalDateTime;

/**
 * DTO di RISPOSTA MAGRO per l'ESTRATTO CONTO (la LISTA dei movimenti).
 *
 * A differenza del ricco {@link MovimentoResponseDTO}, la riga di lista NON porta il
 * conto (con utente e carta): sono dati che il client gia' conosce (il chiamante e'
 * loggato) e che, moltiplicati per ogni riga, gonfierebbero la risposta facendo viaggiare
 * in chiaro CF, email, IBAN, numero carta e saldo. La lista espone solo cio' che la
 * tabella mostra: importo, causale, dataMovimento e il tipoTransazione (id + descrizione).
 *
 * Il ricco {@link MovimentoResponseDTO} resta per il DETTAGLIO ({@code getMovimentoById}),
 * dove il conto puo' servire.
 */
public class MovimentoRigaResponseDTO {

	private Integer id;
	private Double importo;
	private String causale;
	private LocalDateTime dataMovimento;
	private TipoTransazioneResponseDTO tipoTransazione;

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

	public TipoTransazioneResponseDTO getTipoTransazione() {
		return tipoTransazione;
	}

	public void setTipoTransazione(TipoTransazioneResponseDTO tipoTransazione) {
		this.tipoTransazione = tipoTransazione;
	}

	@Override
	public String toString() {
		return "MovimentoRigaResponseDTO [id=" + id + ", importo=" + importo + ", causale=" + causale
				+ ", dataMovimento=" + dataMovimento + ", tipoTransazione=" + tipoTransazione + "]";
	}
}
