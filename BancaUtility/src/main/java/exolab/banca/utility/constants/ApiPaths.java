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

	/** Base path delle risorse Utente. */
	String UTENTI = "/utenti";

	/*
	 * ALL_UTENTI ("/getAllUtenti") rimosso: l'elenco utenti lo serve GET_DASHBOARD, che
	 * lo filtra per ruolo e ci aggiunge il conteggio dei conti.
	 */

	/** Sotto-path per il login (POST, email+password nel body). */
	String LOGIN = "/login";

	/** Sotto-path per la risorsa singola utente identificata da id (POST, id nel body). */
	String UTENTE_BY_ID = "/getUtenteById";

	/** Sotto-path per la creazione di un nuovo utente (POST). */
	String CREATE_UTENTE = "/createUtente";

	/**
	 * Sotto-path per la DISATTIVAZIONE di un utente e dei suoi conti (POST, id nel body).
	 * Non e' piu' "delete": l'operazione non cancella nessuna riga, porta utente e conti
	 * allo stato 2 - cioe' e' un update, e il path lo dice.
	 */
	String DISATTIVA_UTENTE = "/disattivaUtente";

	/** Sotto-path per la RIATTIVAZIONE di un utente e dei suoi conti (POST, id nel body). */
	String RIATTIVA_UTENTE = "/riattivaUtente";

	/** Sotto-path per l'aggiornamento di un utente (POST, UtenteRequestDTO con id nel body). */
	String UPDATE_UTENTE = "/updateUtente";

	/** Base path delle risorse Conto. */
	String CONTI = "/conti";

	/** Sotto-path per la risorsa singola conto identificata da id (GET, id nel path). */
	String CONTO_BY_ID = "/getContoById";

	/** Sotto-path per la creazione di un nuovo conto (POST). */
	String CREATE_CONTO = "/createConto";

	/** Sotto-path per l'aggiornamento di un conto (POST, ContoRequestDTO con id nel body). */
	String UPDATE_CONTO = "/updateConto";

	/**
	 * Sotto-path per la DISATTIVAZIONE di un conto (POST, id nel body). Non e' piu' una
	 * DELETE: l'operazione porta il conto allo stato 2 e non cancella niente.
	 */
	String DISATTIVA_CONTO = "/disattivaConto";

	/** Base path delle risorse Movimento. */
	String MOVIMENTI = "/movimenti";

	/** Sotto-path per la lista di tutti i movimenti. */
	String ALL_MOVIMENTI = "/getAllMovimenti";

	/** Sotto-path per la risorsa singola movimento identificata da id (POST, id nel body). */
	String MOVIMENTO_BY_ID = "/getMovimentoById";

	/** Sotto-path per la creazione di un nuovo movimento (POST). */
	String CREATE_MOVIMENTO = "/createMovimento";

	/** Sotto-path per il bonifico (POST, BonificoRequestDTO nel body): due movimenti, una transazione. */
	String CREATE_BONIFICO = "/createBonifico";

	/**
	 * Sotto-path UNICO dei pagamenti (POST, PagamentoRequestDTO nel body). Il campo
	 * {@code tipo} del DTO decide l'operazione: la testa (CommonController) smista con
	 * uno switch verso l'orchestrazione giusta. Ricarica, F24, bollettino e gli stub
	 * RID/accredito entrano tutti da qui.
	 */
	String CREATE_PAGAMENTO = "/createPagamento";

	/** Base path della risorsa Dashboard: non un'entita' a DB, la vista di apertura. */
	String DASHBOARD = "/dashboard";

	/**
	 * Sotto-path per la dashboard (POST, ChiamanteRequestDTO nel body): in una sola
	 * chiamata tutto cio' che serve al mount, con contenuto deciso dal RUOLO del
	 * chiamante. POST pur essendo una lettura, come gli altri elenchi: l'email del
	 * chiamante e' un dato personale e in query string finirebbe negli access log.
	 */
	String GET_DASHBOARD = "/getDashboard";

	/**
	 * Sotto-path per i conti di UN utente (POST, ContoRequestDTO con idUtente nel body).
	 * Sta sotto /dashboard e non sotto /conti perche' e' il SEGUITO di getDashboard: la
	 * lettura che l'operatore fa quando espande una riga, e che esiste solo perche' la
	 * dashboard al mount i conti non li carica.
	 */
	String CONTI_BY_UTENTE = "/getContiByUtente";

	/**
	 * Base path della risorsa PAGAMENTO CON CARTA: endpoint ESTERNO (server-to-server),
	 * consumato da un sistema terzo (es. la libreria) e non dal frontend. Autenticazione
	 * per CARTA, non per emailChiamante: per questo sta su una risorsa a se' e non tra i
	 * /movimenti.
	 */
	String PAGAMENTI_CARTA = "/pagamentiCarta";

	/** Sotto-path del pagamento con carta (POST, PagamentoCartaRequestDTO nel body): un addebito sul conto della carta. */
	String CREATE_PAGAMENTO_CARTA = "/createPagamentoCarta";

	/** Sotto-path della conferma OTP (POST, PagamentoCartaConfermaRequestDTO {email, codiceOtp} nel body). */
	String CONFERMA_PAGAMENTO_CARTA = "/confermaPagamentoCarta";

	/** Base path delle risorse Carta (creazione/associazione al conto, azione da operatore). */
	String CARTE = "/carte";

	/**
	 * Sotto-path per la creazione di una carta e l'associazione al conto (POST,
	 * CartaRequestDTO nel body): inserisce la carta e ne scrive l'id su CONTO.ID_CARTA.
	 */
	String CREA_CARTA = "/creaCarta";

	/**
	 * Base path della risorsa MANDATO: endpoint ESTERNO (server-to-server), consumato
	 * da un sistema terzo (es. la libreria) e non dal frontend. Come PAGAMENTI_CARTA
	 * il chiamante e' una macchina autenticata per CARTA (sottoscrizione) o per RUM
	 * (addebito), non un Utente con emailChiamante.
	 */
	String MANDATI = "/mandati";

	/**
	 * Sotto-path per la SOTTOSCRIZIONE del mandato (POST, PagamentoRequestDTO con
	 * tipo=RID_SOTTOSCRIZIONE nel body): verifica la carta e crea il mandato,
	 * rispondendo col RUM.
	 */
	String CREA_MANDATO = "/creaMandato";

	/**
	 * Sotto-path per l'ADDEBITO mensile (POST, PagamentoRequestDTO con tipo=RID_ADDEBITO
	 * e il RUM nel body): addebita l'importo del mandato sul conto della carta associata.
	 */
	String ADDEBITA_MANDATO = "/addebita";

	/**
	 * Sotto-path per l'AGGIORNAMENTO dello STATO del mandato (POST,
	 * PagamentoRequestDTO col solo RUM nel body): REVOCA il mandato portandolo allo
	 * stato REVOCATO, scrivendo la sola colonna ID_STATO_MANDATO. Il RUM (gia' nel
	 * fat DTO, univoco) identifica e autentica, come per l'addebito.
	 */
	String AGGIORNA_STATO_MANDATO = "/aggiornaStato";
}
