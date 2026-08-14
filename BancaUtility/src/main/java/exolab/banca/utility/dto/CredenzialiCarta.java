package exolab.banca.utility.dto;

/**
 * Contratto dei campi CREDENZIALE di una carta presenti in un payload in ingresso.
 *
 * Estratto perche' due richieste diverse - il pagamento con carta e la
 * sottoscrizione di un mandato - portano gli STESSI dati carta e devono passare per
 * la STESSA verifica (CartaValidation), che altrimenti sarebbe legata a un solo DTO.
 *
 * Solo i campi carta: l'importo NON entra qui, perche' cambia significato tra i due
 * (una tantum vs mensile) e lo valida ciascun chiamante per conto suo.
 */
public interface CredenzialiCarta {
	String getNumeroCarta();

	String getPin();

	String getCvv();

	String getDataScadenza();

	String getNomeIntestatario();

	String getCognomeIntestatario();
}
