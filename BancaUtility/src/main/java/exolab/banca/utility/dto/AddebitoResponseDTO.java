package exolab.banca.utility.dto;

import java.time.LocalDateTime;

/**
 * DTO di RISPOSTA dell'addebito mensile, dentro ResponseDTO.data.
 *
 * A differenza del pagamento con carta, qui l'esito e' DATO DI DOMINIO, non
 * solo l'envelope: esito = ACCETTATO / RIFIUTATO (costanti
 * EsitoAddebitoCostanti). Il client scheduler lo legge per sapere se il mese e'
 * andato a buon fine.
 *
 * dataAddebito e' il timestamp deciso dal server (LocalDateTime.now());
 * idTransazione l'id del movimento generato, valorizzato SOLO se ACCETTATO (null
 * sul rifiuto - non c'e' movimento).
 */
public class AddebitoResponseDTO {

	/** ACCETTATO oppure RIFIUTATO (EsitoAddebitoCostanti). */
	private String esito;

	/** Quando l'addebito e' stato deciso dal server. */
	private LocalDateTime dataAddebito;

	/**
	 * id del movimento generato: valorizzato solo se ACCETTATO, null se RIFIUTATO.
	 */
	private Integer idTransazione;

	public String getEsito() {
		return esito;
	}

	public void setEsito(String esito) {
		this.esito = esito;
	}

	public LocalDateTime getDataAddebito() {
		return dataAddebito;
	}

	public void setDataAddebito(LocalDateTime dataAddebito) {
		this.dataAddebito = dataAddebito;
	}

	public Integer getIdTransazione() {
		return idTransazione;
	}

	public void setIdTransazione(Integer idTransazione) {
		this.idTransazione = idTransazione;
	}

	@Override
	public String toString() {
		return "AddebitoResponseDTO [esito=" + esito + ", dataAddebito=" + dataAddebito + ", idTransazione="
				+ idTransazione + "]";
	}
}
