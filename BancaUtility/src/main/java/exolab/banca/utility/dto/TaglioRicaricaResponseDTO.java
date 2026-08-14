package exolab.banca.utility.dto;

/**
 * DTO di RISPOSTA del TaglioRicarica (importo fisso), usato dentro DashboardResponseDTO
 * per popolare la tendina degli importi della ricarica.
 *
 * Vive in BancaUtility (che non dipende dal modulo entity): la risposta annida un
 * TaglioRicaricaResponseDTO e non l'entity, come TipoTransazioneResponseDTO.
 */
public class TaglioRicaricaResponseDTO {

	private Integer id;
	private Double importo;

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

	@Override
	public String toString() {
		return "TaglioRicaricaResponseDTO [id=" + id + ", importo=" + importo + "]";
	}
}
