package exolab.banca.utility.dto;

import java.time.LocalDateTime;

/**
 * DTO di RISPOSTA del pagamento con carta: la RICEVUTA dell'addebito riuscito,
 * che finisce dentro ResponseDTO.data. L'esito (successo/errore) e il messaggio
 * stanno gia' nell'envelope ResponseDTO, non qui: sul fallimento questo DTO non
 * c'e' (data null).
 *
 * Rappresentazione MAGRA e pensata per un merchant ESTERNO: solo cio' che gli
 * serve per la ricevuta e per riconciliare/rimborsare. NIENTE saldo, conto,
 * iban, utente o dati di carta.
 */
public class PagamentoCartaResponseDTO {

	/**
	 * Riferimento della banca a questo addebito (id del movimento): la libreria lo
	 * salva per stornare/rimborsare eventualmente
	 */
	private Integer idTransazione;
	
	/** Quando l'addebito e' stato autorizzato (deciso dal server). */
	private LocalDateTime dataMovimento;
	
	/** Importo addebitato: eco di conferma. */
	private Double importo;

	public Integer getIdTransazione() {
		return idTransazione;
	}

	public void setIdTransazione(Integer idTransazione) {
		this.idTransazione = idTransazione;
	}

	public LocalDateTime getDataMovimento() {
		return dataMovimento;
	}

	public void setDataMovimento(LocalDateTime dataMovimento) {
		this.dataMovimento = dataMovimento;
	}

	public Double getImporto() {
		return importo;
	}

	public void setImporto(Double importo) {
		this.importo = importo;
	}

	@Override
	public String toString() {
		return "PagamentoCartaResponseDTO [idTransazione=" + idTransazione + ", dataMovimento=" + dataMovimento
				+ ", importo=" + importo + "]";
	}
}
