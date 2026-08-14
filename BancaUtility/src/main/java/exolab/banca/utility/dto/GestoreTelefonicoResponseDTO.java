package exolab.banca.utility.dto;

/**
 * DTO di RISPOSTA del GestoreTelefonico, usato dentro DashboardResponseDTO per popolare
 * la tendina della ricarica.
 *
 * Vive in BancaUtility (che non dipende dal modulo entity): la risposta annida un
 * GestoreTelefonicoResponseDTO e non l'entity, come TipoTransazioneResponseDTO.
 */
public class GestoreTelefonicoResponseDTO {

	private Integer id;
	private String nome;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	@Override
	public String toString() {
		return "GestoreTelefonicoResponseDTO [id=" + id + ", nome=" + nome + "]";
	}
}
