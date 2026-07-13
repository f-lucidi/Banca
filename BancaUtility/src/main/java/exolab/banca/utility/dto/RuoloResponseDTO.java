package exolab.banca.utility.dto;

/**
 * DTO di RISPOSTA per il Ruolo, usato annidato dentro UtenteResponseDTO.
 *
 * Vive in BancaUtility (che non dipende dal modulo entity): per questo la
 * risposta annida un RuoloResponseDTO e non l'entity Ruolo, come fa Libreria.
 */
public class RuoloResponseDTO {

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
		return "RuoloResponseDTO [id=" + id + ", descrizione=" + descrizione + "]";
	}
}
