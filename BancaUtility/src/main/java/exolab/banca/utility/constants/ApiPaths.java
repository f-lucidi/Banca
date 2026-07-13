package exolab.banca.utility.constants;

/**
 * Frammenti di path REST centralizzati, per evitare stringhe duplicate
 * negli endpoint.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code ApiPaths.RUOLI}), mai con {@code implements}.
 */
public interface ApiPaths {

	/** Application path (vedi {@code @ApplicationPath} su RestApplication). */
	String API = "/api";

	/** Base path delle risorse Ruolo. */
	String RUOLI = "/ruoli";

	/** Sotto-path per la lista di tutti i ruoli. */
	String ALL_RUOLI = "/getAllRuoli";

	/** Sotto-path per la creazione di un nuovo ruolo (POST). */
	String CREATE_RUOLO = "/createRuolo";

	/** Sotto-path per la risorsa singola ruolo identificata da id (GET, id nel path). */
	String RUOLO_BY_ID = "/getRuoloById";

	/** Sotto-path per l'eliminazione di un ruolo identificato da id (DELETE, id nel path). */
	String DELETE_RUOLO = "/deleteRuolo";

	/** Sotto-path per l'aggiornamento di un ruolo (POST, ruolo con id nel body). */
	String UPDATE_RUOLO = "/updateRuolo";

	/** Base path delle risorse TipoTransazione. */
	String TIPI_TRANSAZIONE = "/tipiTransazione";

	/** Sotto-path per la lista di tutti i tipi transazione. */
	String ALL_TIPI = "/getAllTipi";

	/** Sotto-path per la risorsa singola tipo transazione identificata da id (GET, id nel path). */
	String TIPO_BY_ID = "/getTipoById";

	/** Sotto-path per la creazione di un nuovo tipo transazione (POST). */
	String CREATE_TIPO = "/createTipo";

	/** Sotto-path per l'eliminazione di un tipo transazione identificato da id (DELETE, id nel path). */
	String DELETE_TIPO = "/deleteTipo";

	/** Sotto-path per l'aggiornamento di un tipo transazione (POST, tipo con id nel body). */
	String UPDATE_TIPO = "/updateTipo";

	/** Base path delle risorse Utente. */
	String UTENTI = "/utenti";

	/** Sotto-path per la lista di tutti gli utenti. */
	String ALL_UTENTI = "/getAllUtenti";

	/** Sotto-path per il login (POST, email+password nel body). */
	String LOGIN = "/login";

	/** Sotto-path per la risorsa singola utente identificata da id (POST, id nel body). */
	String UTENTE_BY_ID = "/getUtenteById";

	/** Sotto-path per la creazione di un nuovo utente (POST). */
	String CREATE_UTENTE = "/createUtente";

	/** Sotto-path per l'eliminazione di un utente identificato da id (POST, id nel body). */
	String DELETE_UTENTE = "/deleteUtente";

	/** Sotto-path per l'aggiornamento di un utente (POST, UtenteRequestDTO con id nel body). */
	String UPDATE_UTENTE = "/updateUtente";

	/** Base path delle risorse Carta. */
	String CARTE = "/carte";

	/** Sotto-path per la lista di tutte le carte. */
	String ALL_CARTE = "/getAllCarte";

	/** Sotto-path per la risorsa singola carta identificata da id (GET, id nel path). */
	String CARTA_BY_ID = "/getCartaById";

	/** Sotto-path per la creazione di una nuova carta (POST). */
	String CREATE_CARTA = "/createCarta";

	/** Sotto-path per l'eliminazione di una carta identificata da id (DELETE, id nel path). */
	String DELETE_CARTA = "/deleteCarta";

	/** Sotto-path per l'aggiornamento di una carta (POST, CartaRequestDTO con id nel body). */
	String UPDATE_CARTA = "/updateCarta";

	/** Base path delle risorse Conto. */
	String CONTI = "/conti";

	/** Sotto-path per la lista di tutti i conti. */
	String ALL_CONTI = "/getAllConti";

	/** Sotto-path per la risorsa singola conto identificata da id (GET, id nel path). */
	String CONTO_BY_ID = "/getContoById";

	/** Sotto-path per la creazione di un nuovo conto (POST). */
	String CREATE_CONTO = "/createConto";

	/** Sotto-path per l'aggiornamento di un conto (POST, ContoRequestDTO con id nel body). */
	String UPDATE_CONTO = "/updateConto";

	/** Sotto-path per l'eliminazione di un conto identificato da id (DELETE, id nel path). */
	String DELETE_CONTO = "/deleteConto";

	/** Base path delle risorse Movimento. */
	String MOVIMENTI = "/movimenti";

	/** Sotto-path per la lista di tutti i movimenti. */
	String ALL_MOVIMENTI = "/getAllMovimenti";

	/** Sotto-path per la risorsa singola movimento identificata da id (POST, id nel body). */
	String MOVIMENTO_BY_ID = "/getMovimentoById";

	/** Sotto-path per la creazione di un nuovo movimento (POST). */
	String CREATE_MOVIMENTO = "/createMovimento";

	/** Sotto-path per l'aggiornamento della causale di un movimento (POST, id + causale nel body). */
	String UPDATE_MOVIMENTO = "/updateMovimento";

	/** Sotto-path per l'eliminazione di un movimento identificato da id (POST, id nel body). */
	String DELETE_MOVIMENTO = "/deleteMovimento";
}
