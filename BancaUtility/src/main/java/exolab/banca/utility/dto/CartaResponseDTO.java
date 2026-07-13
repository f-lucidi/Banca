package exolab.banca.utility.dto;

import java.time.LocalDate;

/**
 * DTO di RISPOSTA per la Carta: la forma con cui la carta esce dalle API.
 *
 * A differenza dell'entity, NON contiene pin e cvv (dati sensibili), come
 * UtenteResponseDTO di Libreria non contiene la password. Espone id, numero
 * carta e data di scadenza.
 */
public class CartaResponseDTO {

	private Integer id;
	private String numeroCarta;
	private LocalDate dataScadenza;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getNumeroCarta() {
		return numeroCarta;
	}

	public void setNumeroCarta(String numeroCarta) {
		this.numeroCarta = numeroCarta;
	}

	public LocalDate getDataScadenza() {
		return dataScadenza;
	}

	public void setDataScadenza(LocalDate dataScadenza) {
		this.dataScadenza = dataScadenza;
	}

	@Override
	public String toString() {
		return "CartaResponseDTO [id=" + id + ", numeroCarta=" + numeroCarta + ", dataScadenza=" + dataScadenza + "]";
	}
}
