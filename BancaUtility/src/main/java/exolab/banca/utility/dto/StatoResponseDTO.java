package exolab.banca.utility.dto;

/**
 * DTO di RISPOSTA per lo Stato, usato annidato dentro UtenteResponseDTO e
 * ContoResponseDTO.
 *
 * Vive in BancaUtility (che non dipende dal modulo entity): per questo la
 * risposta annida uno StatoResponseDTO e non l'entity Stato, come gia' fa
 * {@link RuoloResponseDTO}.
 *
 * E' quello su cui il frontend disegna il flag "disattivato" accanto ai conti e
 * agli utenti che l'operatore vede.
 */
public class StatoResponseDTO {

	private Integer id;
	private String descrizioneStato;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getDescrizioneStato() {
		return descrizioneStato;
	}

	public void setDescrizioneStato(String descrizioneStato) {
		this.descrizioneStato = descrizioneStato;
	}

	@Override
	public String toString() {
		return "StatoResponseDTO [id=" + id + ", descrizioneStato=" + descrizioneStato + "]";
	}
}
