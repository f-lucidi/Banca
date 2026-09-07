package exolab.banca.utility.dto;

/**
 * Blocco CREDENZIALI CARTA annidato nei payload di pagamento: nel JSON e' l'oggetto
 * {@code "carta": { numeroCarta, cvv, dataScadenza, nomeIntestatario,
 * cognomeIntestatario }}. Il pin NON e' piu' un campo: la verifica del titolare
 * nei pagamenti carta avviene ora via OTP.
 *
 * Implementa {@link CredenzialiCarta}, quindi passa TALE E QUALE alla verifica
 * condivisa in CartaValidation (validaCampiCarta / controlloCredenzialiValide): i
 * campi carta prima erano piatti dentro {@link PagamentoCartaRequestDTO} e
 * {@link PagamentoRequestDTO}, ora vivono qui e i due DTO lo contengono come campo
 * {@code carta}. Si chiama CredenzialiCartaDTO e non "Carta" per non confonderlo con
 * l'entity {@link exolab.banca.model.Carta} ne' con {@link CartaRequestDTO}.
 */
public class CredenzialiCartaDTO implements CredenzialiCarta {

	private String numeroCarta;
	/** String (non int) per preservare eventuali zeri iniziali. */
	private String cvv;
	/** Formato MM/AAAA (es. 12/2028). */
	private String dataScadenza;
	private String nomeIntestatario;
	private String cognomeIntestatario;

	@Override
	public String getNumeroCarta() {
		return numeroCarta;
	}

	public void setNumeroCarta(String numeroCarta) {
		this.numeroCarta = numeroCarta;
	}

	

	@Override
	public String getCvv() {
		return cvv;
	}

	public void setCvv(String cvv) {
		this.cvv = cvv;
	}

	@Override
	public String getDataScadenza() {
		return dataScadenza;
	}

	public void setDataScadenza(String dataScadenza) {
		this.dataScadenza = dataScadenza;
	}

	@Override
	public String getNomeIntestatario() {
		return nomeIntestatario;
	}

	public void setNomeIntestatario(String nomeIntestatario) {
		this.nomeIntestatario = nomeIntestatario;
	}

	@Override
	public String getCognomeIntestatario() {
		return cognomeIntestatario;
	}

	public void setCognomeIntestatario(String cognomeIntestatario) {
		this.cognomeIntestatario = cognomeIntestatario;
	}

	@Override
	public String toString() {
		// cvv volutamente escluso (dato sensibile), come in Carta
		return "CredenzialiCartaDTO [numeroCarta=" + numeroCarta + ", dataScadenza=" + dataScadenza
				+ ", nomeIntestatario=" + nomeIntestatario + ", cognomeIntestatario=" + cognomeIntestatario + "]";
	}
}
