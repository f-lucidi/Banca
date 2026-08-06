package exolab.banca.controller;

import exolab.banca.controller.interfaces.ICommonController;
import exolab.banca.controller.interfaces.IContoController;
import exolab.banca.controller.interfaces.IMovimentoController;
import exolab.banca.controller.interfaces.ITipoTransazioneController;
import exolab.banca.controller.interfaces.IUtenteController;
import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;
import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.MovimentoConverter;
import exolab.banca.controller.policy.AutorizzazioneValidator;
import exolab.banca.controller.validations.CartaValidation;
import exolab.banca.controller.validations.ContoValidation;
import exolab.banca.controller.validations.PagamentoValidation;
import exolab.banca.utility.calcolo.PaginazioneValidation;
import exolab.banca.crud.CartaRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Carta;
import exolab.banca.model.Conto;
import exolab.banca.model.Movimento;
import exolab.banca.model.TipoTransazione;
import exolab.banca.model.Utente;
import exolab.banca.utility.constants.StatoCostanti;
import exolab.banca.utility.constants.TipoPagamentoCostanti;
import exolab.banca.utility.constants.TipoTransazioneCostanti;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.dto.DashboardResponseDTO;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.PagamentoCartaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaResponseDTO;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.dto.TipoTransazioneResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * TESTA del polipo: coordina le operazioni CROSS-CONTROLLER, cioe' le sole che
 * toccano piu' aggregati e non possono quindi appartenere a un tentacolo solo -
 * quelle sui MOVIMENTI, che sono sempre "scrivi il movimento E muovi il saldo
 * del conto" (creaMovimento, eseguiBonifico, eseguiPagamentoCarta).
 *
 * "Cross-aggregato" e non "cross-tabella": getAllConti joina cinque tabelle e
 * resta un tentacolo autonomo, perche' e' pur sempre il Conto con le sue
 * associazioni.
 *
 * Una di queste orchestrazioni, getDashboard, e' di sola LETTURA: attinge a tre
 * tentacoli ma non scrive niente, quindi non ha begin() ne' commit(). Se cerchi
 * la cerimonia transazionale li' dentro, e' assente per costruzione, non per
 * dimenticanza.
 *
 * Tutto il resto NON passa piu' di qui: le operazioni che riguardano un solo
 * aggregato sono AUTONOME nel rispettivo tentacolo, che possiede la propria
 * sessione e viene iniettato direttamente dal suo ApiImpl (vedi
 * {@link ContoController} e {@link UtenteController}).
 *
 * Qui la SqlSession la POSSIEDE la testa: la apre ({@code begin()}), la PASSA
 * come parametro ai metodi INTERNI dei tentacoli, poi committa e chiude LEI
 * ({@code commit()} / {@code chiudiInSicurezza()} nel finally). E' questo che
 * rende atomiche le operazioni sui movimenti: una sola sessione, un solo
 * commit, mai un movimento scritto senza la sua variazione di saldo.
 *
 * ATTENZIONE: i tentacoli ora estendono anch'essi SqlSessionHandler, quindi
 * hanno un getSqlSession() proprio. Da qui si chiamano SOLO i loro metodi
 * INTERNI (quelli con SqlSession in firma), mai gli autonomi: un autonomo
 * aprirebbe una SECONDA sessione, con la sua transazione separata, e
 * l'atomicita' sarebbe persa in silenzio.
 *
 * La cerimonia transazionale e' ripetuta in ogni metodo (lettura: nessun begin
 * ne' commit; scrittura: begin in cima, commit alla fine, rollback nel catch):
 * niente template ne' interfacce funzionali, ogni operazione e' leggibile
 * dall'alto in basso.
 */
@Stateful
public class CommonController extends SqlSessionHandler implements ICommonController {
	private static final Logger log = LogManager.getLogger(CommonController.class);

	// iniettati per interfaccia (ITipoTransazioneController ecc.), non per classe
	// concreta: la testa vede il CONTRATTO del tentacolo, non la sua
	// implementazione
	@Inject
	private ITipoTransazioneController tipoTransazioneController;
	@Inject
	private IContoController contoController;
	@Inject
	private IMovimentoController movimentoController;
	@Inject
	private IUtenteController utenteController;

	private static final String CARTA_NON_VALIDA = "dati carta non validi";

	// ═════════════════════════════════════════ STATO
	// ═════════════════════════════════════════

	/**
	 * ORCHESTRAZIONE cross-controller: DISATTIVA l'utente (tentacolo Utente) e a
	 * CASCATA tutti i suoi conti (tentacolo Conto), sulla STESSA sessione. Un solo
	 * commit -> atomico: mai un utente disattivato con i conti ancora vivi.
	 *
	 * La cascata non e' un vezzo: un conto "attivo" di un utente che non esiste
	 * piu' operativamente resterebbe bonificabile da terzi.
	 *
	 * Prende il posto della vecchia eliminazione fisica dell'utente, che con un
	 * conto collegato falliva comunque sulla FK (409).
	 */
	public void disattivaUtente(Integer id, String emailChiamante) throws BusinessException {
		cambiaStatoUtente(id, StatoCostanti.DISATTIVATO, emailChiamante);
	}

	/**
	 * ORCHESTRAZIONE cross-controller: RIATTIVA l'utente e, simmetricamente alla
	 * disattivazione, tutti i suoi conti. Stessa sessione, un solo commit.
	 *
	 * La cascata QUI e' obbligatoria, non simmetrica per eleganza: non esiste un
	 * riattivaConto: senza questa riga un utente riattivato resterebbe con tutti i
	 * conti a stato 2 e nessun modo di riaccenderli se non una UPDATE a mano sul
	 * DB.
	 *
	 * ATTENZIONE, effetto collaterale accettato: riattiva anche i conti che erano
	 * stati disattivati SINGOLARMENTE prima della disattivazione dell'utente.
	 * Distinguerli richiederebbe di ricordare quali conti fossero gia' spenti (una
	 * colonna in piu').
	 */
	public void riattivaUtente(Integer id, String emailChiamante) throws BusinessException {
		cambiaStatoUtente(id, StatoCostanti.ATTIVO, emailChiamante);
	}

	/**
	 * ORCHESTRAZIONE cross-controller condivisa da {@link #disattivaUtente} e
	 * {@link #riattivaUtente}: porta l'utente E, a cascata, tutti i suoi conti allo
	 * stato indicato, nella STESSA transazione (un solo commit). Le due operazioni
	 * differivano SOLO per la costante di stato: qui diventa il parametro idStato.
	 * Non e' un flag di comportamento, e' il dato di dominio che si scrive - lo
	 * stesso che prende aggiornaStato.
	 *
	 * PRIVATO: e' l'implementazione condivisa, non un'operazione di dominio a se'.
	 * I punti d'ingresso restano i due metodi pubblici coi loro nomi parlanti, che
	 * sono anche quelli esposti da ICommonController e chiamati dagli endpoint
	 * REST.
	 *
	 * ATTENZIONE (ereditato da riattivaUtente): la cascata di riattivazione
	 * riaccende anche i conti che erano stati chiusi SINGOLARMENTE prima della
	 * disattivazione dell'utente. Distinguerli richiederebbe di ricordare quali
	 * fossero gia' spenti.
	 */
	private void cambiaStatoUtente(Integer id, Integer idStato, String emailChiamante) throws BusinessException {
		log.debug("inizio metodo cambiaStatoUtente, id={}, idStato={}", id, idStato);
		try {
			// operazione riservata all'operatore: autenticazione + ruolo ADMIN, PRIMA di
			// begin()
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(), emailChiamante.trim());
			respingiSeNonAutorizzato(
					AutorizzazioneValidator.verificaOperatore(utenteDaVerificare, erroriAutorizzazione));
			begin();
			utenteController.aggiornaStato(getSqlSession(), id, idStato);
			contoController.aggiornaStatoPerUtente(getSqlSession(), id, idStato);
			commit();
		} catch (BusinessException eccezione) {
			log.error("errore di business in cambiaStatoUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("cambiaStatoUtente");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in cambiaStatoUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("cambiaStatoUtente");
			throw new BusinessException("Errore durante l'operazione cambiaStatoUtente", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo cambiaStatoUtente");
		}
	}

	// ═════════════════════════════════════════ MOVIMENTO
	// ═════════════════════════════════════════

	/**
	 * ORCHESTRAZIONE cross-controller: la testa registra il movimento (tentacolo
	 * Movimento) e poi fa APPLICARE l'effetto sul saldo del conto (tentacolo
	 * Conto), sulla STESSA sessione. Un solo commit -> atomico. Fondi insufficienti
	 * -> 409 -> rollback.
	 *
	 * AUTORIZZAZIONE: si opera sul PROPRIO conto (o si e' operatore). Senza questo
	 * check un cliente potrebbe versare/prelevare sul conto di chiunque,
	 * conoscendone il solo id.
	 */
	public MovimentoResponseDTO creaMovimento(MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException {
		log.debug("inizio metodo creaMovimento");
		try {
			List<String> errori = new ArrayList<>();
			// AUTENTICAZIONE (403) PRIMA di leggere il conto bersaglio: a un chiamante non
			// identificato non si rivela via 404 se quell'id esiste (enumerazione).
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(),
					richiestaMovimentoDTO.getEmailChiamante().trim());
			respingiSeNonAutorizzato(AutorizzazioneValidator.verificaChiamanteAttivo(utenteDaVerificare, errori));
			// ora che il chiamante e' identificato, carico il conto bersaglio (404 se
			// assente)
			Conto contoBersaglio = contoController.caricaPerId(getSqlSession(), richiestaMovimentoDTO.getIdConto());
			// AUTORIZZAZIONE sulla PROPRIETA' (403): opero sul MIO conto (o sono
			// operatore),
			// non su quello di chiunque conoscendone il solo id.
			respingiSeNonAutorizzato(AutorizzazioneValidator.verificaTitolareOOperatore(utenteDaVerificare,
					contoBersaglio.getUtente().getId(), errori));
			// da qui la TRANSAZIONE: begin() avvolge SOLO le scritture
			begin();
			Movimento movimento = movimentoController.registra(getSqlSession(), richiestaMovimentoDTO);
			contoController.applicaMovimentoAlSaldo(getSqlSession(), movimento);
			commit();
			return MovimentoConverter.convertiMovimentoInResponse(movimento);
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaMovimento, eseguo rollback", eccezione);
			rollbackSeAttiva("creaMovimento");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaMovimento, eseguo rollback", eccezione);
			rollbackSeAttiva("creaMovimento");
			throw new BusinessException("Errore durante l'operazione creaMovimento", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaMovimento");
		}
	}

	/**
	 * ORCHESTRAZIONE del BONIFICO, branch PRIVATO del dispatcher
	 * {@link #eseguiPagamento} (tipo BONIFICO). Un bonifico NON e' un movimento, ne
	 * sono DUE (BONIFICO_USCITA sul mittente, BONIFICO_ENTRATA sul destinatario): i
	 * segni li mettono i tipi via CalcoloSaldo, l'importo inviato e' sempre
	 * positivo.
	 *
	 * TUTTE le validazioni stanno PRIMA della transazione; begin() avvolge SOLO le
	 * due scritture + commit (le validazioni leggono con getSqlSession(), che apre
	 * la sessione pigramente, e commit() confermera' la STESSA sessione). L'ordine
	 * non e' negoziabile, ed e' anche una scelta di sicurezza:
	 * <ol>
	 * <li>SINTATTICA (400): forma della richiesta, formato IBAN incluso;</li>
	 * <li>ESISTENZA: i due conti letti UNA sola volta e riusati ovunque; un conto
	 * inesistente per ora esce come 404 (EntitaNonTrovataException lasciata
	 * propagare), la traduzione in 400 si aggiungera' dopo;</li>
	 * <li>AUTORIZZAZIONE (403): fail-fast PRIMA di rivelare stato/saldo del conto,
	 * cosi' un non-titolare non scopre nulla di un conto che non e' suo;</li>
	 * <li>SOSTANZIALE (400): non-uguaglianza + capienza, sui conti gia' letti, DOPO
	 * l'authz;</li>
	 * <li>OPERATIVITA' di entrambi i conti (409), anch'essa dopo l'authz;</li>
	 * <li>begin(), le due gambe, commit.</li>
	 * </ol>
	 * Ritorna il movimento di USCITA, quello che interessa a chi dispone il
	 * bonifico.
	 */
	private MovimentoResponseDTO eseguiBonifico(PagamentoRequestDTO pagamentoDto) throws BusinessException {
		log.debug("inizio metodo eseguiBonifico, dto={}", pagamentoDto);
		try {
			List<String> errori = new ArrayList<>();
			// valida sintattica
			if (PagamentoValidation.validaSintatticaBonifico(pagamentoDto, errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			} else {
				// PROLOGO comune: authn (403) + carico il conto mittente (404) + authz sulla
				// PROPRIETA' del conto (403), nell'ordine di sicurezza non negoziabile.
				Conto contoMittente = identificaEAutorizzaSulConto(pagamentoDto, errori);
				// destinatario per IBAN (404 se assente): l'authz sul mittente e' gia' fatta,
				// quindi rivelarlo ora non espone nulla di un conto non del chiamante.
				Conto contoDestinatario = contoController.caricaPerIban(getSqlSession(),
						pagamentoDto.getIbanDestinatario().trim());
				// validazioni SOSTANZIALI (non-uguaglianza, capienza) + OPERATIVITA' dei conti
				validazioniSostanziali(pagamentoDto, contoMittente, contoDestinatario, errori);
				// da qui la TRANSAZIONE: begin() e commit()
				begin();
				Double importo = pagamentoDto.getImporto();
				Movimento movimentoUscita = eseguiPartePagamento(contoMittente.getId(),
						TipoTransazioneCostanti.BONIFICO_USCITA, importo, pagamentoDto.getCausale());
				eseguiPartePagamento(contoDestinatario.getId(), TipoTransazioneCostanti.BONIFICO_ENTRATA, importo,
						pagamentoDto.getCausale());
				commit();
				return MovimentoConverter.convertiMovimentoInResponse(movimentoUscita);
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di eseguiBonifico, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiBonifico");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in eseguiBonifico, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiBonifico");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eseguiBonifico, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiBonifico");
			throw new BusinessException("Errore durante l'operazione eseguiBonifico", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eseguiBonifico");
		}
	}

	private void validazioniSostanziali(PagamentoRequestDTO pagamentoDto, Conto contoMittente, Conto contoDestinatario,
			List<String> errori) throws BusinessException {
		// SOSTANZIALE (400): non-uguaglianza + capienza sui conti GIA' letti, DOPO
		// l'auth, cosi' il saldo lo scopre solo chi puo' operare sul conto.
		if (PagamentoValidation
				.validaSostanzialeBonifico(contoMittente, contoDestinatario, pagamentoDto.getImporto(), errori)
				.size() > 0) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
		}
		// OPERATIVITA' (409, non 400): la richiesta e' ben formata e il chiamante e'
		// autorizzato, e' lo STATO del conto (disattivato) a impedire l'operazione.
		// Stesso status di validaContoAttivo (versamento/storno) e del Javadoc di
		// ContoValidation: lo stesso "conto chiuso" non deve dare 409 da un endpoint e
		// 400 da un altro.
		if (ContoValidation.validaContiAttivi(contoMittente, contoDestinatario, errori).size() > 0) {
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, String.join("; ", errori));
		}
	}

	private MovimentoResponseDTO eseguiRicarica(PagamentoRequestDTO richiestaPagamentoDTO) throws BusinessException {
		log.debug("inizio metodo eseguiRicarica, dto={}", richiestaPagamentoDTO);
		try {
			// 1. Validazione Sintattica (Fuori da sessione/DB)
			List<String> errori = new ArrayList<>();
			if (PagamentoValidation.validaSintatticaRicarica(richiestaPagamentoDTO, errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			} else {
				// PROLOGO comune: authn (403) + carico il conto mittente (404) + authz sulla
				// PROPRIETA' del conto (403), nell'ordine di sicurezza non negoziabile.
				Conto contoMittente = identificaEAutorizzaSulConto(richiestaPagamentoDTO, errori);
				// TRANSAZIONE: begin() avvolge SOLO la scrittura
				begin();
				Double importo = richiestaPagamentoDTO.getImporto();
				Movimento movimentoUscita = eseguiPartePagamento(contoMittente.getId(),
						TipoTransazioneCostanti.RICARICA, importo, richiestaPagamentoDTO.getCausale());
				commit();
				return MovimentoConverter.convertiMovimentoInResponse(movimentoUscita);
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di eseguiRicarica, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiRicarica");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in eseguiRicarica, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiRicarica");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eseguiRicarica, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiRicarica");
			throw new BusinessException("Errore durante l'operazione eseguiRicarica", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eseguiRicarica");
		}
	}

	/**
	 * ENDPOINT UNICO dei pagamenti: il DISPATCHER. Legge il {@code tipo} dal DTO
	 * grasso e instrada verso l'orchestrazione giusta. NON possiede transazione:
	 * begin/commit stanno nel metodo di tipo che chiama (eseguiBonifico ecc.),
	 * cosi' il rollback resta di chi apre la transazione - qui non c'e' niente da
	 * annullare.
	 *
	 * Due esiti distinti per due nature diverse: tipo assente o non riconosciuto ->
	 * 400 (VALIDAZIONE), controllato PRIMA dello switch cosi' un valore garbage non
	 * scivola nel default; tipo riconosciuto ma ancora da costruire (RID,
	 * accredito, e i pagamenti in lavorazione) -> 501 (NON_IMPLEMENTATO): la
	 * richiesta e' valida, manca il codice dietro.
	 */
	public MovimentoResponseDTO eseguiPagamento(PagamentoRequestDTO richiestaPagamentoDTO) throws BusinessException {
		String tipo = richiestaPagamentoDTO.getTipo();
		log.debug("inizio metodo eseguiPagamento, tipo={}", tipo);
		if (null == tipo || !TipoPagamentoCostanti.TIPI_AMMESSI.contains(tipo)) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, "tipo pagamento non valido: " + tipo);
		}
		switch (tipo) {
		case TipoPagamentoCostanti.BONIFICO:
			return eseguiBonifico(richiestaPagamentoDTO);
		case TipoPagamentoCostanti.RICARICA:
			return eseguiRicarica(richiestaPagamentoDTO);
		// TODO: altri case
		default:
			throw new BusinessException(TipoErrore.NON_IMPLEMENTATO, "tipo pagamento non ancora disponibile: " + tipo);
		}
	}

	/**
	 * GUARDIA di autorizzazione: se la lista di errori accumulata da una verifica
	 * di {@link AutorizzazioneValidator} NON e' vuota, la richiesta e' respinta con
	 * 403 (ACCESSO_NEGATO), unendo gli errori nel messaggio. Estratta perche' era
	 * la STESSA coda ripetuta in ogni check di autorizzazione della testa
	 * (identita', proprieta' del conto, ruolo operatore): le *Validation accumulano
	 * e ritornano la lista, e' il controller a decidere se lanciare - questa
	 * guardia e' quel "decidere", in un posto solo.
	 *
	 * Vale SOLO per il 403: gli altri esiti (400 VALIDAZIONE, 409
	 * VIOLAZIONE_VINCOLO) restano espliciti al loro punto, perche' cambiano tipo
	 * d'errore e messaggio.
	 */
	private void respingiSeNonAutorizzato(List<String> errori) throws BusinessException {
		if (errori.size() > 0) {
			throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", errori));
		}
	}

	/**
	 * PROLOGO comune ai branch di {@link #eseguiPagamento} sul lato ADDEBITO:
	 * identifica il chiamante (AUTENTICAZIONE, 403), carica il conto da addebitare
	 * (404) e verifica che il chiamante possa operarci sopra (AUTORIZZAZIONE sulla
	 * proprieta', 403). Tre passi che erano IDENTICI in {@link #eseguiBonifico} e
	 * {@link #eseguiRicarica}, estratti qui come gia' fatto per
	 * {@link #validazioniSostanziali}. Ritorna il conto mittente GIA' letto, cosi'
	 * il branch non lo rilegge.
	 *
	 * ORDINE di sicurezza, non negoziabile: authn PRIMA di toccare il DB dei conti
	 * (a un ignoto non si rivela via 404 se un conto esiste), authz PRIMA di
	 * rivelare stato/saldo (un non-titolare non scopre nulla di un conto non suo).
	 * Va quindi chiamato DOPO la validazione sintattica e PRIMA di leggere
	 * qualunque altro conto (es. il destinatario del bonifico).
	 */
	private Conto identificaEAutorizzaSulConto(PagamentoRequestDTO pagamentoDto, List<String> errori)
			throws BusinessException {
		// cerco chiamante a db. se non esiste 404 che si propaga sopra
		Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(),
				pagamentoDto.getEmailChiamante().trim());
		// primo step di verifica sul chiamante: se non è valorizzato, se è disattivato
		// o se il suo ruolo non è leggibile mi blocco PRIMA di caricare il conto da db.
		respingiSeNonAutorizzato(AutorizzazioneValidator.verificaChiamanteAttivo(utenteDaVerificare, errori));
		Conto contoMittente = contoController.caricaPerId(getSqlSession(), pagamentoDto.getIdConto());
		// secondo step di verifica sul chimante. è operatore oppure titolare del conto?
		// OK, altrimenti respinto
		respingiSeNonAutorizzato(AutorizzazioneValidator.verificaTitolareOOperatore(utenteDaVerificare,
				contoMittente.getUtente().getId(), errori));
		return contoMittente;
	}

	private Movimento eseguiPartePagamento(Integer idConto, String descrizioneTipo, Double importo, String causale)
			throws BusinessException {
		TipoTransazione tipoTransazione = tipoTransazioneController.findByDescrizione(getSqlSession(), descrizioneTipo);
		MovimentoRequestDTO richiestaMovimentoDTO = new MovimentoRequestDTO();
		richiestaMovimentoDTO.setIdConto(idConto);
		richiestaMovimentoDTO.setIdTipoTransazione(tipoTransazione.getId());
		richiestaMovimentoDTO.setImporto(importo);
		richiestaMovimentoDTO.setCausale(causale);
		// registro movimento a DB prima di calcolare il saldo
		Movimento movimento = movimentoController.registra(getSqlSession(), richiestaMovimentoDTO);
		contoController.applicaMovimentoAlSaldo(getSqlSession(), movimento);
		return movimento;
	}

	// ═════════════════════════════════════════ DASHBOARD
	// ═════════════════════════════════════════

	/**
	 * ORCHESTRAZIONE cross-controller di sola LETTURA: tutto cio' che serve alla
	 * dashboard al mount, in UNA chiamata, al posto delle due o tre di prima.
	 *
	 * Sta qui e non in un tentacolo perche' attinge a TRE tentacoli diversi
	 * (Utente, Conto, TipoTransazione) e non e' ricomponibile dentro nessuno di
	 * essi. Notare che "tocca piu' tabelle" non sarebbe bastato: anche getAllConti
	 * ne joina cinque e resta autonomo, perche' e' un aggregato solo.
	 *
	 * UNICA lettura della testa, quindi NIENTE begin() ne' commit(): non c'e' nulla
	 * da rendere atomico. Resta il chiudiInSicurezza() nel finally, come in ogni
	 * altro metodo che apre una sessione.
	 *
	 * Il contenuto lo decide il RUOLO, non il client:
	 * <ul>
	 * <li>OPERATORE: una PAGINA di utenti, ciascuno col CONTEGGIO dei suoi conti,
	 * piu' il totale. I conti veri NON si caricano - e' il punto dell'endpoint: al
	 * mount nessun conto, e quelli di un utente si chiedono quando si apre la sua
	 * riga;</li>
	 * <li>CLIENTE: i suoi conti e i tipi transazione, che gli servono per tradurre
	 * DEPOSITO/PRELIEVO/PAGAMENTO nel rispettivo id.</li>
	 * </ul>
	 * Il ramo che non compete al chiamante resta null, non lista vuota.
	 *
	 * offset e limite valgono SOLO per il ramo operatore: i conti di un cliente
	 * sono due o tre, paginarli sarebbe cerimonia senza guadagno. Al cliente
	 * arrivano tutti e i due parametri vengono ignorati.
	 */
	public DashboardResponseDTO getDashboard(String emailChiamante, Integer offset, Integer limite)
			throws BusinessException {
		log.debug("inizio metodo getDashboard, offset={}, limite={}", offset, limite);
		try {
			// niente begin(): lettura. identifica respinge gia' utente disattivato E ruolo
			// non leggibile, quindi qui il chiamante ha SEMPRE un ruolo su cui decidere
			// quale meta' della dashboard comporre: nessuna vista servita "a indovinare"
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(), emailChiamante.trim());
			respingiSeNonAutorizzato(
					AutorizzazioneValidator.verificaChiamanteAttivo(utenteDaVerificare, erroriAutorizzazione));
			// autorizzato il chiamante, preparo per frontend dashboard operatore o utente
			DashboardResponseDTO dashboard = AutorizzazioneValidator.isOperatore(utenteDaVerificare)
					? componiPerOperatore(offset, limite)
					: componiPerCliente(utenteDaVerificare);
			log.debug("dashboard composta per {} con ruolo {}", emailChiamante,
					utenteDaVerificare.getRuolo().getDescrizione());
			return dashboard;
		} catch (BusinessException eccezione) {
			log.error("errore di business in getDashboard", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getDashboard", eccezione);
			throw new BusinessException("Errore durante l'operazione getDashboard", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getDashboard");
		}
	}

	/**
	 * Ramo OPERATORE della dashboard: una PAGINA di utenti col conteggio dei conti,
	 * piu' il totale. La paginazione si valida QUI, dove e' l'unico posto che la
	 * usa: nel ramo cliente non serve, e un limite fuori scala non deve respingere
	 * chi non lo sta usando. Errori di paginazione -> 400.
	 */
	private DashboardResponseDTO componiPerOperatore(Integer offset, Integer limite) throws BusinessException {
		// lancia da sola se offset/limite non sono validi: niente isEmpty() qui
		PaginazioneValidation.validaPaginazione(offset, limite, new ArrayList<>());
		DashboardResponseDTO dashboard = new DashboardResponseDTO();
		dashboard.setUtenti(utenteController.findPaginaUtenti(getSqlSession(), offset, limite));
		dashboard.setTotaleUtenti(utenteController.contaUtenti(getSqlSession()));
		return dashboard;
	}

	/**
	 * Ramo CLIENTE della dashboard: i suoi conti visibili e i tipi transazione.
	 * Niente paginazione (i conti di un cliente sono due o tre) e nessuna vista
	 * dell'operatore.
	 */
	private DashboardResponseDTO componiPerCliente(Utente chiamante) throws BusinessException {
		DashboardResponseDTO dashboard = new DashboardResponseDTO();
		dashboard.setConti(contiVisibiliAlCliente(chiamante));
		dashboard.setTipiTransazione(tipiTransazioneInResponse());
		return dashboard;
	}

	public PagamentoCartaResponseDTO eseguiPagamentoCarta(PagamentoCartaRequestDTO richiestaPagamentoCartaDTO)
			throws BusinessException {
		log.debug("inizio metodo eseguiPagamentoCarta");
		try {
			List<String> errori = new ArrayList<>();
			// validazioni sintattica e sostanziale. Ritorno carta validata
			// per evitare rilettura a db.
			Carta cartaValidata = validazioniPagamentoCarta(richiestaPagamentoCartaDTO, errori);
			// lettura del conto tramite id Carta validata
			Conto contoDaAddebitare = contoController.caricaPerCarta(getSqlSession(), cartaValidata.getId())
					.orElseThrow(() -> new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
							"nessun conto associato alla carta"));
			// causale opzionale: se assente la crea il server
			String causale = impostaCausaleOppureDefault(richiestaPagamentoCartaDTO.getCausale());
			// TRANSAZIONE: begin() avvolge SOLO la scrittura. eseguiPartePagamento
			// registra il movimento PAGAMENTO e applica il saldo; conto disattivato e
			// fondi insufficienti (409) li guarda applicaMovimentoAlSaldo, che qui fa
			// rollback. Nessuna duplicazione della regola.
			begin();
			Movimento movimento = eseguiPartePagamento(contoDaAddebitare.getId(), TipoTransazioneCostanti.PAGAMENTO,
					richiestaPagamentoCartaDTO.getImporto(), causale);
			commit();
			PagamentoCartaResponseDTO risposta = new PagamentoCartaResponseDTO();
			risposta.setIdTransazione(movimento.getId());
			risposta.setDataMovimento(movimento.getDataMovimento());
			risposta.setImporto(movimento.getImporto());
			return risposta;
		} catch (BusinessException eccezione) {
			log.error("errore di business in eseguiPagamentoCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiPagamentoCarta");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eseguiPagamentoCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiPagamentoCarta");
			throw new BusinessException("Errore durante l'operazione eseguiPagamentoCarta", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eseguiPagamentoCarta");
		}
	}

	private Carta validazioniPagamentoCarta(PagamentoCartaRequestDTO richiestaPagamentoCartaDTO, List<String> errori)
			throws BusinessException {
		// 1) SINTATTICA (400, accumula): presenza + regex + importo>0. PRIMA di tutto,
		// anche perche' il lookup sotto fa .trim() sui campi.
		if (CartaValidation.validaSintattica(richiestaPagamentoCartaDTO, errori).size() > 0) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
		}
		// 2) VERIFICA CARTA - esito OPACO: carta inesistente e credenziali errate danno
		// lo STESSO messaggio, per non fare da oracolo a chi indovina.
		Carta cartaDaValidare = new CartaRepository()
				.findByNumeroCarta(getSqlSession(), richiestaPagamentoCartaDTO.getNumeroCarta().trim())
				.orElseThrow(() -> new BusinessException(TipoErrore.VALIDAZIONE, CARTA_NON_VALIDA));
		if (!CartaValidation.controlloCredenzialiValide(richiestaPagamentoCartaDTO, cartaDaValidare)) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, CARTA_NON_VALIDA);
		}
		return cartaDaValidare;
	}

	/**
	 * Causale del pagamento con carta: quella inviata dal client se valorizzata,
	 * altrimenti un default sintetizzato dal server (la causale e' opzionale nel
	 * DTO).
	 */
	private String impostaCausaleOppureDefault(String causaleRichiesta) {
		return null == causaleRichiesta || causaleRichiesta.trim().isEmpty() ? "Pagamento con carta"
				: causaleRichiesta.trim();
	}

	/**
	 * I conti che il CLIENTE puo' vedere: i suoi ED attivi. Il criterio non e'
	 * scritto qui, e' ContoValidation.isVisibileAlCliente - la stessa riga che usa
	 * getAllConti, cosi' la regola resta in un posto solo e le due strade non
	 * possono divergere.
	 *
	 * Passa dal metodo INTERNO findAll del tentacolo, sulla sessione della testa:
	 * quello AUTONOMO aprirebbe una seconda sessione.
	 */
	private List<ContoResponseDTO> contiVisibiliAlCliente(Utente chiamante) throws BusinessException {
		List<ContoResponseDTO> contiTrovati = contoController.findAll(getSqlSession());
		List<ContoResponseDTO> contiDelChiamante = new ArrayList<>();
		for (ContoResponseDTO conto : contiTrovati) {
			if (ContoValidation.isVisibileAlCliente(conto, chiamante.getId())) {
				contiDelChiamante.add(conto);
			}
		}
		log.debug("cliente {}: {} conti attivi su {}", chiamante.getEmail(), contiDelChiamante.size(),
				contiTrovati.size());
		return contiDelChiamante;
	}

	/**
	 * I tipi transazione nella forma di risposta. Il tentacolo li da' come MODEL -
	 * il suo endpoint pubblico li espone cosi' - mentre la dashboard e' fatta di
	 * DTO, e BancaUtility non puo' vedere i model. Conversione a mano, come gia' fa
	 * MovimentoConverter per il tipo annidato: sono due campi, e un
	 * TipoTransazioneConverter avrebbe senso solo se servisse anche altrove.
	 */
	private List<TipoTransazioneResponseDTO> tipiTransazioneInResponse() throws BusinessException {
		List<TipoTransazioneResponseDTO> tipiResponseDTO = new ArrayList<>();
		for (TipoTransazione tipoTransazione : tipoTransazioneController.findAll(getSqlSession())) {
			TipoTransazioneResponseDTO tipoResponseDTO = new TipoTransazioneResponseDTO();
			tipoResponseDTO.setId(tipoTransazione.getId());
			tipoResponseDTO.setDescrizione(tipoTransazione.getDescrizione());
			tipiResponseDTO.add(tipoResponseDTO);
		}
		return tipiResponseDTO;
	}
}
