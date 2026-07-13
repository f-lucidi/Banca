package exolab.banca.utility.dto;

import java.time.LocalDateTime;

/**
 * DTO di RISPOSTA per il Movimento: la forma con cui il movimento esce dalle API.
 *
 * Rappresentazione RICCA: conto e tipoTransazione come DTO annidati
 * (ContoResponseDTO, TipoTransazioneResponseDTO), come ContoResponseDTO annida
 * utente e carta. Espone importo, causale e la dataMovimento decisa dal server.
 */
public class MovimentoResponseDTO {

	private Integer id;
	private Double importo;
	private String causale;
	private LocalDateTime dataMovimento;
	private ContoResponseDTO conto;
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

	public ContoResponseDTO getConto() {
		return conto;
	}

	public void setConto(ContoResponseDTO conto) {
		this.conto = conto;
	}

	public TipoTransazioneResponseDTO getTipoTransazione() {
		return tipoTransazione;
	}

	public void setTipoTransazione(TipoTransazioneResponseDTO tipoTransazione) {
		this.tipoTransazione = tipoTransazione;
	}

	@Override
	public String toString() {
		return "MovimentoResponseDTO [id=" + id + ", importo=" + importo + ", causale=" + causale + ", dataMovimento="
				+ dataMovimento + ", conto=" + conto + ", tipoTransazione=" + tipoTransazione + "]";
	}
}
