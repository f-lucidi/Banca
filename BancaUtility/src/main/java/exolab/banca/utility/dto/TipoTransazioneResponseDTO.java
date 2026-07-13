package exolab.banca.utility.dto;

/**
 * DTO di RISPOSTA per il TipoTransazione, usato annidato dentro MovimentoResponseDTO.
 *
 * Vive in BancaUtility (che non dipende dal modulo entity): per questo la risposta
 * annida un TipoTransazioneResponseDTO e non l'entity, come RuoloResponseDTO dentro
 * UtenteResponseDTO.
 */
public class TipoTransazioneResponseDTO {

	private Integer id;
	private String descrizione;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getDescrizione() {
		return descrizione;
	}

	public void setDescrizione(String descrizione) {
		this.descrizione = descrizione;
	}

	@Override
	public String toString() {
		return "TipoTransazioneResponseDTO [id=" + id + ", descrizione=" + descrizione + "]";
	}
}
