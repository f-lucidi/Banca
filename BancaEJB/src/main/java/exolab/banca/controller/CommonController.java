package exolab.banca.controller;

import exolab.banca.controller.interfaces.ICommonController;
import exolab.banca.controller.interfaces.IContoController;
import exolab.banca.controller.interfaces.IMovimentoController;
import exolab.banca.controller.interfaces.ITipoTransazioneController;
import exolab.banca.controller.interfaces.IUtenteController;
import exolab.banca.concurrency.LockManager;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.inject.Inject;
import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.MandatoConverter;
import exolab.banca.controller.converter.MovimentoConverter;
import exolab.banca.controller.policy.AutorizzazioneValidator;
import exolab.banca.controller.validations.CartaValidation;
import exolab.banca.controller.validations.ContoValidation;
import exolab.banca.controller.validations.PagamentoOtpValidation;
import exolab.banca.controller.validations.PagamentoValidation;
import exolab.banca.controller.validations.UtenteValidation;
import exolab.banca.crud.CartaRepository;
import exolab.banca.crud.GestoreTelefonicoRepository;
import exolab.banca.crud.MandatoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.crud.TaglioRicaricaRepository;
import exolab.banca.controller.validations.MandatoValidation;
import exolab.banca.model.Carta;
import exolab.banca.model.Conto;
import exolab.banca.model.GestoreTelefonico;
import exolab.banca.model.Mandato;
import exolab.banca.model.Movimento;
import exolab.banca.model.TaglioRicarica;
import exolab.banca.model.TipoTransazione;
import exolab.banca.model.Chiamante;
import exolab.banca.utility.constants.EsitoAddebitoCostanti;
import exolab.banca.utility.constants.OtpCostanti;
import exolab.banca.utility.constants.SezioneF24Costanti;
import exolab.banca.utility.constants.StatoCostanti;
import exolab.banca.utility.constants.StatoMandatoCostanti;
import exolab.banca.utility.constants.StatoMovimentoCostanti;
import exolab.banca.utility.constants.TipoPagamentoCostanti;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.constants.TipoTransazioneCostanti;
import exolab.banca.utility.dto.AddebitoResponseDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.dto.DashboardResponseDTO;
import exolab.banca.utility.dto.GestoreTelefonicoResponseDTO;
import exolab.banca.utility.dto.MandatoResponseDTO;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.PagamentoCartaConfermaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaResponseDTO;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.dto.TaglioRicaricaResponseDTO;
import exolab.banca.utility.dto.TipoTransazioneResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;
import exolab.banca.utility.utils.PaginazioneValidation;
import exolab.banca.utility.utils.Utilities;

/**
 * TESTA del polipo: coordina le operazioni CROSS-CONTROLLER, cioe' le sole che
 * toccano piu' aggregati e non possono quindi appartenere a un tentacolo solo -
 * quelle sui MOVIMENTI, che sono sempre "scrivi il movimento E muovi il saldo
 * del conto" (creaMovimento, eseguiBonifico, iniziaPagamentoCarta).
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
 *
 * ORGANIZZAZIONE del file: una sezione per area di dominio (banner ═══), e in
 * ogni sezione il metodo ENTRYPOINT (pubblico, o il dispatcher) sta in cima,
 * seguito dai suoi metodi privati satelliti. Gli helper condivisi da piu'
 * branch stanno in coda alla loro sezione; l'unico trasversale a tutte le
 * sezioni (respingiSeNonAutorizzato) sta nella sezione SUPPORTO in fondo.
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
	public void disattivaUtente(Integer id, String codiceAccount, String emailChiamante) throws BusinessException {
		cambiaStatoUtente(id, StatoCostanti.DISATTIVATO, codiceAccount, emailChiamante);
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
	public void riattivaUtente(Integer id, String codiceAccount, String emailChiamante) throws BusinessException {
		cambiaStatoUtente(id, StatoCostanti.ATTIVO, codiceAccount, emailChiamante);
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
	private void cambiaStatoUtente(Integer id, Integer idStato, String codiceAccount, String emailChiamante)
			throws BusinessException {
		log.debug("inizio metodo cambiaStatoUtente, id={}, idStato={}", id, idStato);
		new LockManager().eseguiLockConTimeout(); // lock esclusivo: in attesa (max 30s) se gira il batch
		try {
			// operazione riservata all'operatore: identita' (400) col validatore UNICO
			// condiviso, poi risoluzione e ruolo ADMIN, PRIMA di begin()
			List<String> erroriAutorizzazione = new ArrayList<>();
			if (UtenteValidation.validaSintatticaIdentitaChiamante(codiceAccount, emailChiamante, erroriAutorizzazione)
					.size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriAutorizzazione));
			}
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					codiceAccount.trim(), emailChiamante.trim());
			respingiSeNonAutorizzato(
					AutorizzazioneValidator.verificaOperatore(utenteDaVerificare, erroriAutorizzazione));
			begin();
			utenteController.aggiornaStato(getSqlSession(), id, idStato);
			contoController.aggiornaStatoPerUtente(getSqlSession(), id, idStato);
			commit();
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di cambiaStatoUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("cambiaStatoUtente");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in cambiaStatoUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("cambiaStatoUtente");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in cambiaStatoUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("cambiaStatoUtente");
			throw new BusinessException("Errore durante l'operazione cambiaStatoUtente", eccezione);
		} finally {
			new LockManager().rilasciaLock();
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
		new LockManager().eseguiLockConTimeout(); // lock esclusivo: in attesa (max 30s) se gira il batch
		try {
			List<String> errori = new ArrayList<>();
			// identita' (400) col validatore UNICO condiviso, poi AUTENTICAZIONE (403)
			// PRIMA di
			// leggere il conto bersaglio: a un chiamante non identificato non si rivela via
			// 404
			// se quell'id esiste (enumerazione).
			if (UtenteValidation.validaSintatticaIdentitaChiamante(richiestaMovimentoDTO.getCodiceAccount(),
					richiestaMovimentoDTO.getEmailChiamante(), errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			}
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					richiestaMovimentoDTO.getCodiceAccount().trim(), richiestaMovimentoDTO.getEmailChiamante().trim());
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
			Movimento movimento = movimentoController.salvaMovimento(getSqlSession(), richiestaMovimentoDTO);
			contoController.applicaMovimentoAlSaldo(getSqlSession(), movimento.getConto(), movimento);
			commit();
			return MovimentoConverter.convertiMovimentoInResponse(movimento);
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di creaMovimento, eseguo rollback", eccezione);
			rollbackSeAttiva("creaMovimento");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaMovimento, eseguo rollback", eccezione);
			rollbackSeAttiva("creaMovimento");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaMovimento, eseguo rollback", eccezione);
			rollbackSeAttiva("creaMovimento");
			throw new BusinessException("Errore durante l'operazione creaMovimento", eccezione);
		} finally {
			new LockManager().rilasciaLock();
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaMovimento");
		}
	}

	// ═════════════════════════════════════════ PAGAMENTI (/createPagamento)
	// ═════════════════════════════════════════

	/**
	 * ENDPOINT UNICO dei pagamenti: il DISPATCHER. Legge il {@code tipo} dal DTO
	 * grasso e instrada verso l'orchestrazione giusta. NON possiede transazione:
	 * begin/commit stanno nel metodo di tipo che chiama (eseguiBonifico ecc.),
	 * cosi' il rollback resta di chi apre la transazione - qui non c'e' niente da
	 * annullare.
	 *
	 * Due esiti distinti per due nature diverse: tipo assente o non riconosciuto ->
	 * 400 (VALIDAZIONE), controllato PRIMA dello switch cosi' un valore garbage non
	 * scivola nel default; tipo riconosciuto ma ancora da costruire (accredito e i
	 * pagamenti in lavorazione) -> 501 (NON_IMPLEMENTATO): la richiesta e' valida,
	 * manca il codice dietro.
	 *
	 * RITORNA Object, non piu' MovimentoResponseDTO: i branch classici (bonifico,
	 * ricarica, F24) restano un movimento, ma i branch RID hanno risposte diverse -
	 * la SOTTOSCRIZIONE (FASE 1) torna null (apre solo la prima rata IN_ELABORAZIONE e
	 * manda l'OTP; il RUM arriva dopo, alla conferma), l'ADDEBITO un AddebitoResponseDTO
	 * (esito). L'ApiImpl mette comunque il risultato in ResponseDTO.data, che e' Object,
	 * quindi il tipo comune non serve piu' stretto.
	 */
	public Object eseguiPagamento(PagamentoRequestDTO richiestaPagamentoDTO) throws BusinessException {
		String tipo = richiestaPagamentoDTO.getTipo();
		log.debug("inizio metodo eseguiPagamento, tipo={}", tipo);
		if (null == tipo || !TipoPagamentoCostanti.TIPI_AMMESSI.contains(tipo)) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, "tipo pagamento non valido: " + tipo);
		}
		// lock esclusivo al confine transazionale: UNICA acquisizione che avvolge lo
		// switch, cosi' ogni tipo (bonifico/ricarica/F24/addebito/sottoscrizione) si mette
		// in attesa (max 30s) mentre lo scheduler tiene il lock. I branch sono privati e
		// girano solo da qui, quindi NON riprendono il lock (sarebbe comunque rientrante).
		new LockManager().eseguiLockConTimeout();
		try {
			switch (tipo) {
			case TipoPagamentoCostanti.BONIFICO:
				return eseguiBonifico(richiestaPagamentoDTO);
			case TipoPagamentoCostanti.RICARICA:
				return eseguiRicarica(richiestaPagamentoDTO);
			case TipoPagamentoCostanti.F24:
				return eseguiF24(richiestaPagamentoDTO);
			// RID (addebito diretto/mandato): due operazioni distinte sotto lo stesso
			// endpoint.
			// La SOTTOSCRIZIONE e' la FASE 1 (prima rata + OTP): riusa l'intero flusso del
			// pagamento carta, il mandato nascera' alla conferma dell'OTP.
			// L'ADDEBITO e' cross-aggregato (movimento + saldo), quindi e' un branch qui.
			case TipoPagamentoCostanti.RID_SOTTOSCRIZIONE:
				// FASE 1 non produce dati (void): l'endpoint unico risponde comunque 201,
				// il RUM lo dara' la conferma dell'OTP.
				iniziaSottoscrizione(richiestaPagamentoDTO);
				return null;
			case TipoPagamentoCostanti.RID_ADDEBITO:
				return eseguiAddebitoMandato(richiestaPagamentoDTO);
			default:
				throw new BusinessException(TipoErrore.NON_IMPLEMENTATO,
						"tipo pagamento non ancora disponibile: " + tipo);
			}
		} finally {
			new LockManager().rilasciaLock();
			log.debug("uscita dal metodo eseguiPagamento");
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
				// PROLOGO per CODICE: identifica il chiamante per codice account + congruenza
				// email (403 opaco), authn (403), carico il conto mittente (404) e authz sulla
				// PROPRIETA' (403), nell'ordine di sicurezza non negoziabile. Migrato al codice
				// come ricarica e F24.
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
				Movimento movimentoUscita = registraMovimento(contoMittente.getId(),
						TipoTransazioneCostanti.BONIFICO_USCITA, importo, pagamentoDto.getCausale());
				contoController.applicaMovimentoAlSaldo(getSqlSession(), movimentoUscita.getConto(), movimentoUscita);
				Movimento movimentoEntrata = registraMovimento(contoDestinatario.getId(),
						TipoTransazioneCostanti.BONIFICO_ENTRATA, importo, pagamentoDto.getCausale());
				contoController.applicaMovimentoAlSaldo(getSqlSession(), movimentoEntrata.getConto(), movimentoEntrata);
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
				// SOSTANZIALE (400): gestore e importo devono essere fra quelli AMMESSI a DB
				// (GESTORE_TELEFONICO / TAGLIO_RICARICA), non piu' contro una whitelist in
				// memoria.
				if (PagamentoValidation.validaSostanzialeRicarica(richiestaPagamentoDTO, getSqlSession(), errori)
						.size() > 0) {
					throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
				}
				// PROLOGO per CODICE: identifica il chiamante per codice account + congruenza
				// email (403 opaco/404), poi authz sulla PROPRIETA' del conto (403),
				// nell'ordine di sicurezza non negoziabile. Tutte le filiere di pagamento
				// (ricarica, bonifico, F24) ora identificano per codice.
				Conto contoMittente = identificaEAutorizzaSulConto(richiestaPagamentoDTO, errori);
				// TRANSAZIONE: begin() avvolge SOLO la scrittura
				begin();
				Double importo = richiestaPagamentoDTO.getImporto();
				Movimento movimentoUscita = registraMovimento(contoMittente.getId(), TipoTransazioneCostanti.RICARICA,
						importo, richiestaPagamentoDTO.getCausale());
				contoController.applicaMovimentoAlSaldo(getSqlSession(), movimentoUscita.getConto(), movimentoUscita);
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
	 * ORCHESTRAZIONE dell'F24, branch PRIVATO del dispatcher
	 * {@link #eseguiPagamento} (tipo F24). E' un ADDEBITO a UNA gamba sola, come la
	 * ricarica: nessun conto destinatario, un solo movimento di tipo F24 (segno -
	 * via CalcoloSaldo, importo sempre positivo). I dati del tributo NON si
	 * persistono (percorso "solo causale"): li riassume la causale sintetizzata da
	 * {@link #componiCausaleF24}.
	 *
	 * Stesso ordine non negoziabile della ricarica: validazione sintattica PRIMA
	 * della transazione, poi il prologo comune (authn 403 + conto 404 + authz 403),
	 * infine begin() che avvolge SOLO la scrittura + commit.
	 */
	private MovimentoResponseDTO eseguiF24(PagamentoRequestDTO richiestaPagamentoDTO) throws BusinessException {
		log.debug("inizio metodo eseguiF24, dto={}", richiestaPagamentoDTO);
		try {
			// 1. Validazione Sintattica (Fuori da sessione/DB)
			List<String> errori = new ArrayList<>();
			if (PagamentoValidation.validaSintatticaF24(richiestaPagamentoDTO, errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			} else {
				// PROLOGO per CODICE: identifica il chiamante per codice account + congruenza
				// email (403 opaco), authn (403), carico il conto mittente (404) e authz sulla
				// PROPRIETA' (403), nell'ordine di sicurezza non negoziabile. Migrato al codice
				// come bonifico e ricarica.
				Conto contoMittente = identificaEAutorizzaSulConto(richiestaPagamentoDTO, errori);
				// l'F24 non porta una causale nel DTO: la sintetizza il server dai suoi campi
				String causale = componiCausaleF24(richiestaPagamentoDTO);
				Double importo = richiestaPagamentoDTO.getImporto();
				// validazioni SOSTANZIALI sul conto GIA' letto, PRIMA della transazione:
				// capienza (400 accumulato) + operativita' del conto (409), come nel bonifico.
				validazioniSostanzialiF24(contoMittente, importo, errori);
				// TRANSAZIONE: begin() avvolge SOLO la scrittura (addebito a una gamba sola)
				begin();
				Movimento movimentoUscita = registraMovimento(contoMittente.getId(), TipoTransazioneCostanti.F24,
						importo, causale);
				contoController.applicaMovimentoAlSaldo(getSqlSession(), movimentoUscita.getConto(), movimentoUscita);
				commit();
				return MovimentoConverter.convertiMovimentoInResponse(movimentoUscita);
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di eseguiF24, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiF24");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in eseguiF24, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiF24");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eseguiF24, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiF24");
			throw new BusinessException("Errore durante l'operazione eseguiF24", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eseguiF24");
		}
	}

	/**
	 * Validazioni SOSTANZIALI dell'F24, PRIMA della transazione, come il bonifico:
	 * capienza (400 accumulato) e operativita' del conto (409) restano SEPARATE per
	 * status. La capienza la accumula
	 * {@link PagamentoValidation#validaSostanzialeF24} e la lancia qui il
	 * controller; l'operativita' la lancia da se'
	 * {@link ContoValidation#validaContoAttivo} (VIOLAZIONE_VINCOLO -> 409).
	 * Ordine: prima lo STATO del conto, poi il dato mandato (capienza). La
	 * disattivazione e' una GUARDIA bloccante (precondizione dell'operazione): su
	 * un conto spento la capienza e' irrilevante, e va respinto con 409 anche
	 * quando manca pure il saldo. Sono le stesse due regole che
	 * {@code calcolaSaldoDopoMovimento} riverifica a write-time come backstop.
	 */
	private void validazioniSostanzialiF24(Conto contoMittente, Double importo, List<String> errori)
			throws BusinessException {
		// operativita' (409): guardia bloccante, lancia da se' VIOLAZIONE_VINCOLO
		ContoValidation.validaContoAttivo(contoMittente);
		// capienza (400 accumulato): il merito, solo dopo che lo stato del conto e' ok
		if (PagamentoValidation.validaSostanzialeF24(contoMittente, importo, errori).size() > 0) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
		}
	}

	/**
	 * Causale sintetizzata dell'F24: il DTO grasso non porta un campo causale per
	 * questo tipo, quindi la compone il server dai campi del tributo, cosi' il
	 * movimento resta leggibile in estratto conto. Base comune "F24 &lt;sezione&gt;
	 * tributo &lt;codiceTributo&gt; anno &lt;anno&gt;", piu' il codice pertinente
	 * alla SEZIONE.
	 *
	 * SECTION-AWARE di proposito: appende SOLO il codice della sezione scelta
	 * (regione per RG, comune per EL, identificativo facoltativo per ER), non
	 * "qualunque codice valorizzato". Cosi' un campo di un'altra sezione, se il
	 * client lo invia per errore, resta fuori dalla causale - ed e' anche il motivo
	 * per cui la validazione non deve rifiutarlo. Per RG/EL il codice e' garantito
	 * presente dalla validazione; per ER e' facoltativo, quindi si aggiunge solo se
	 * c'e'.
	 */
	private String componiCausaleF24(PagamentoRequestDTO pagamentoDto) {
		String sezione = pagamentoDto.getSezione().trim();
		StringBuilder causale = new StringBuilder("F24 ").append(sezione).append(" tributo ")
				.append(pagamentoDto.getCodiceTributo().trim()).append(" anno ")
				.append(pagamentoDto.getAnnoRiferimento());
		if (SezioneF24Costanti.REGIONE.equals(sezione)) {
			causale.append(" regione ").append(pagamentoDto.getCodiceRegione().trim());
		} else if (SezioneF24Costanti.ENTE_LOCALE.equals(sezione)) {
			causale.append(" comune ").append(pagamentoDto.getCodiceComune().trim().toUpperCase());
		} else if (pagamentoDto.getCodiceIdentificativo() != null
				&& !pagamentoDto.getCodiceIdentificativo().trim().isEmpty()) {
			causale.append(" id ").append(pagamentoDto.getCodiceIdentificativo().trim().toUpperCase());
		}
		return causale.toString();
	}

	/**
	 * ORCHESTRAZIONE dell'ADDEBITO diretto su mandato RID, branch PRIVATO del
	 * dispatcher {@link #eseguiPagamento} (tipo RID_ADDEBITO). A differenza degli
	 * altri branch, qui l'esito e' DATO DI DOMINIO
	 * ({@link EsitoAddebitoCostanti#ACCETTATO}/{@link EsitoAddebitoCostanti#RIFIUTATO}
	 * nello {@link AddebitoResponseDTO}, letto dallo scheduler), non l'envelope: un
	 * addebito respinto per merito e' un 200 con esito RIFIUTATO, NON un 4xx.
	 *
	 * Filiera:
	 * <ol>
	 * <li>SINTATTICA (400): {@link MandatoValidation#validaSintatticaAddebito} -
	 * tipo RID_ADDEBITO, presenza del RUM, formato del mese se valorizzato;</li>
	 * <li>MANDATO per RUM (404 se assente: il RUM e' un UUID nostro, non fa da
	 * oracolo);</li>
	 * <li>CONTO da addebitare: il mandato non ricopia il conto, lo raggiunge via la
	 * CARTA (ID_CARTA) - {@code caricaPerCarta} -> 404 se la carta non ha piu' un
	 * conto;</li>
	 * <li>MERITO ({@link #addebitabile}): mandato revocato, conto disattivato o
	 * saldo incapiente -> RIFIUTATO, senza toccare il DB;</li>
	 * <li>ACCETTATO: TRANSAZIONE (begin/commit) col movimento RID + variazione
	 * saldo, come gli altri addebiti a una gamba sola.</li>
	 * </ol>
	 */
	private AddebitoResponseDTO eseguiAddebitoMandato(PagamentoRequestDTO richiestaAddebitoDTO)
			throws BusinessException {
		log.debug("inizio metodo eseguiAddebitoMandato");
		try {
			List<String> errori = new ArrayList<>();
			// 1) SINTATTICA (400): guardia sul tipo (RID_ADDEBITO), presenza del RUM,
			// formato del mese se valorizzato. Accumula e ritorna: decide qui il
			// controller.
			if (MandatoValidation.validaSintatticaAddebito(richiestaAddebitoDTO, errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			} else {
				// 2) MANDATO per RUM: findByRum lancia 404 se il RUM non esiste (e' un UUID
				// generato da backend. Da qui e' entity certa.
				Mandato mandato = new MandatoRepository().findByRum(getSqlSession(),
						richiestaAddebitoDTO.getRum().trim());
				// 3) CONTO dell'abbonamento: il mandato non ricopia il conto, lo raggiunge via
				// la CARTA (ID_CARTA). caricaPerCarta -> 404 se la carta non ha piu' un conto.
				Conto contoDaAddebitare = contoController.caricaPerCarta(getSqlSession(), mandato.getCarta().getId());
				// 4) MERITO -> ESITO di DOMINIO, non eccezione: mandato revocato, conto
				// disattivato o saldo incapiente danno RIFIUTATO in un 200 (lo legge lo
				// scheduler). Nessuna scrittura: esco subito, senza idTransazione.
				if (!addebitabile(mandato, contoDaAddebitare)) {
					log.info("addebito RIFIUTATO per mandato {} (rum {})", mandato.getId(), mandato.getRum());
					return componiEsito(EsitoAddebitoCostanti.RIFIUTATO, null);
				} else {
					// 5) ACCETTATO: TRANSAZIONE. Registro il movimento RID (segno - via
					// CalcoloSaldo,
					// importo sempre positivo = rata mensile) e applico il saldo, sulla stessa
					// sessione. calcolaSaldoDopoMovimento riverifica stato e capienza
					begin();
					Movimento movimento = registraMovimento(contoDaAddebitare.getId(), TipoTransazioneCostanti.RID,
							mandato.getImportoMensile(), componiCausaleAddebito(mandato));
					contoController.applicaMovimentoAlSaldo(getSqlSession(), movimento.getConto(), movimento);
					commit();
					log.info("addebito ACCETTATO per mandato {} (rum {}), movimento {}", mandato.getId(),
							mandato.getRum(), movimento.getId());
					return componiEsito(EsitoAddebitoCostanti.ACCETTATO, movimento.getId());
				}
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di eseguiAddebitoMandato, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiAddebitoMandato");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in eseguiAddebitoMandato, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiAddebitoMandato");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eseguiAddebitoMandato, eseguo rollback", eccezione);
			rollbackSeAttiva("eseguiAddebitoMandato");
			throw new BusinessException("Errore durante l'operazione eseguiAddebitoMandato", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eseguiAddebitoMandato");
		}
	}

	/**
	 * Precondizioni dell'addebito, tutte di MERITO (esito di dominio, non 4xx):
	 * mandato ATTIVO (non revocato), conto ATTIVO e saldo capiente per la rata
	 * mensile. Un solo punto che decide ACCETTATO vs RIFIUTATO.
	 *
	 * Non riusa {@code ContoValidation.validaContoAttivo} ne'
	 * {@code PagamentoValidation.validaSostanzialeF24}: quelli LANCIANO (409/400),
	 * mentre qui lo stesso conto spento o senza fondi e' un RIFIUTATO da
	 * restituire, non un errore da propagare. Lo stato null si legge come ATTIVO,
	 * come in ContoValidation (ID_STATO e' NOT NULL: un null e' difetto di
	 * mappatura, non un conto spento).
	 */
	private boolean addebitabile(Mandato mandato, Conto conto) {
		boolean mandatoAttivo = StatoMandatoCostanti.ATTIVO.equals(mandato.getIdStatoMandato());
		// stato null -> ATTIVO (ID_STATO e' NOT NULL: un null e' difetto di mappatura,
		// non un conto spento), stessa lettura di ContoValidation
		boolean contoAttivo = true;
		if (null != conto.getStato() && StatoCostanti.DISATTIVATO.equals(conto.getStato().getId())) {
			contoAttivo = false;
		}
		boolean saldoCapiente = conto.getSaldo() >= mandato.getImportoMensile();
		return mandatoAttivo && contoAttivo && saldoCapiente;
	}

	/**
	 * Causale sintetizzata dell'addebito RID: il DTO non porta una causale per
	 * questo tipo (la dispone lo scheduler, non l'utente), quindi la compone il
	 * server dal RUM del mandato, cosi' il movimento resta riconoscibile in
	 * estratto conto.
	 */
	private String componiCausaleAddebito(Mandato mandato) {
		return "Addebito RID mandato " + mandato.getRum();
	}

	/**
	 * Risposta dell'addebito: esito di dominio + timestamp deciso dal server.
	 * idTransazione e' l'id del movimento generato, valorizzato SOLO sull'ACCETTATO
	 * (null sul RIFIUTATO, dove non c'e' nessun movimento).
	 */
	private AddebitoResponseDTO componiEsito(String esito, Integer idTransazione) {
		AddebitoResponseDTO risposta = new AddebitoResponseDTO();
		risposta.setEsito(esito);
		risposta.setDataAddebito(LocalDateTime.now());
		risposta.setIdTransazione(idTransazione);
		return risposta;
	}

	/**
	 * PROLOGO comune ai branch di pagamento di {@link #eseguiPagamento} sul lato
	 * ADDEBITO (ricarica, bonifico, F24): identifica il chiamante per CODICE
	 * ACCOUNT con congruenza dell'email (CROSS-CHECK: {@code identificaChiamante}
	 * torna il {@link Chiamante} solo se codice ed email sono dello STESSO utente,
	 * altrimenti null -> 403 opaco), AUTENTICA (403), carica il conto da addebitare
	 * (404) e verifica l'AUTORIZZAZIONE sulla PROPRIETA' del conto (403, operatore
	 * o titolare). Ritorna il conto mittente GIA' letto, cosi' il branch non lo
	 * rilegge. Codice ed email sono ENTRAMBI obbligatori e gia' validati (presenza
	 * + formato) dalla sintattica a monte, percio' qui {@code .trim()} diretto.
	 *
	 * ORDINE di sicurezza, non negoziabile: authn PRIMA di toccare il DB dei conti
	 * (a un ignoto non si rivela via 404 se un conto esiste), authz PRIMA di
	 * rivelare stato/saldo (un non-titolare non scopre nulla di un conto non suo).
	 * Va quindi chiamato DOPO la validazione sintattica e PRIMA di leggere
	 * qualunque altro conto (es. il destinatario del bonifico).
	 */
	private Conto identificaEAutorizzaSulConto(PagamentoRequestDTO pagamentoDto, List<String> errori)
			throws BusinessException {
		// identita' per CODICE + congruenza EMAIL nel WHERE: 403 opaco se codice
		// sconosciuto o email non combaciante (indistinguibili).
		Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
				pagamentoDto.getCodiceAccount().trim(), pagamentoDto.getEmailChiamante().trim());
		// authn (403): mi blocco PRIMA di caricare il conto da db.
		respingiSeNonAutorizzato(AutorizzazioneValidator.verificaChiamanteAttivo(utenteDaVerificare, errori));
		// carico il conto (404) e verifico la proprieta' (403)
		return autorizzaChiamanteSulConto(utenteDaVerificare, pagamentoDto.getIdConto(), errori);
	}

	/**
	 * Seconda meta' del prologo di pagamento, dopo l'identificazione del chiamante:
	 * carica il conto mittente (404) e verifica l'AUTORIZZAZIONE sulla PROPRIETA'
	 * (403, operatore o titolare) sul conto GIA' riletto da DB - mai su un id che
	 * arriva dal client. Ritorna il conto mittente.
	 */
	private Conto autorizzaChiamanteSulConto(Chiamante chiamante, Integer idConto, List<String> errori)
			throws BusinessException {
		Conto contoMittente = contoController.caricaPerId(getSqlSession(), idConto);
		respingiSeNonAutorizzato(AutorizzazioneValidator.verificaTitolareOOperatore(chiamante,
				contoMittente.getUtente().getId(), errori));
		return contoMittente;
	}

	// ═════════════════════════════════════════ PAGAMENTO CON CARTA
	// ═════════════════════════════════════════

	/**
	 * FASE 1 del pagamento con carta (3DS): OGNI pagamento carta genera un OTP, non
	 * esiste un percorso senza. Valida credenziali, apre il PAGAMENTO
	 * IN_ELABORAZIONE col codice, DETRAE subito il saldo (addebito-prima) e invia
	 * l'OTP al TITOLARE del conto. Possono coesistere piu' pending per la stessa
	 * carta: una nuova Fase 1 non viene bloccata, apre un ulteriore pending.
	 *
	 * Confini tx: begin()/commit() avvolge apertura movimento + detrazione saldo +
	 * invio mail. L'invio sta DENTRO la transazione, PRIMA del commit: se fallisce
	 * (Mailpit giu', indirizzo inesistente) si fa rollback -> niente movimento,
	 * niente addebito, la libreria riceve l'insuccesso e nessun codice resta "a
	 * vuoto". Conto disattivato / fondi insufficienti (409) fanno rollback ancora
	 * prima, in applicaMovimentoAlSaldo.
	 */
	public PagamentoCartaResponseDTO iniziaPagamentoCarta(PagamentoCartaRequestDTO richiestaPagamentoCartaDTO)
			throws BusinessException {
		log.debug("inizio metodo iniziaPagamentoCarta");
		new LockManager().eseguiLockConTimeout(); // lock esclusivo: in attesa (max 30s) se gira il batch
		try {
			List<String> errori = new ArrayList<>();
			// 1) SINTATTICA (400, accumula): presenza + regex + importo>0. Decide qui il
			// controller con size(), PRIMA di tutto (il lookup carta fa .trim() sui campi).
			if (CartaValidation.validaSintatticaPagamentoCarta(richiestaPagamentoCartaDTO, errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			} else {
				// 2) VERIFICA CARTA - esito OPACO (carta inesistente e credenziali errate danno
				// lo stesso messaggio): ritorna la carta validata per non rileggerla a db.
				Carta cartaValidata = verificaCredenzialiCarta(richiestaPagamentoCartaDTO);
				// 3) conto tramite id Carta validata (404 se la carta non ha un conto). La
				// query snella findByIdCarta porta gia' l'email del titolare (destinatario
				// OTP).
				Conto contoDaAddebitare = contoController.caricaPerCarta(getSqlSession(), cartaValidata.getId());
				String emailTitolare = contoDaAddebitare.getUtente().getEmail();
				// causale opzionale: se assente la crea il server
				String causale = impostaCausaleOppureDefault(richiestaPagamentoCartaDTO.getCausale());
				// OTP a 6 cifre: ogni pagamento carta e' verificato
				String codiceOtp = Utilities.generaCodiceOtp();
				// 5) TRANSAZIONE: apre il PAGAMENTO IN_ELABORAZIONE col codice, DETRAE il saldo
				begin();
				Movimento movimento = registraMovimentoInElaborazione(contoDaAddebitare.getId(),
						richiestaPagamentoCartaDTO.getImporto(), causale, codiceOtp,
						TipoTransazioneCostanti.PAGAMENTO);
				contoController.applicaMovimentoAlSaldo(getSqlSession(), movimento.getConto(), movimento);
				// 6) invio la mail PRIMA del commit(), pertanto se l'invio della mail fallisse,
				// farei rollback e "brucerei" il movimento non ancora creato
				Utilities.inviaMail(emailTitolare, OtpCostanti.OGGETTO_MAIL,
						OtpCostanti.CORPO_MAIL_PREFISSO + codiceOtp);
				commit();
				return SetterPagamentoCartaResponseDTO(movimento);
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di iniziaPagamentoCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("iniziaPagamentoCarta");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in iniziaPagamentoCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("iniziaPagamentoCarta");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in iniziaPagamentoCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("iniziaPagamentoCarta");
			throw new BusinessException("Errore durante l'operazione iniziaPagamentoCarta", eccezione);
		} finally {
			new LockManager().rilasciaLock();
			chiudiInSicurezza();
			log.debug("uscita dal metodo iniziaPagamentoCarta");
		}
	}

	private PagamentoCartaResponseDTO SetterPagamentoCartaResponseDTO(Movimento movimento) {
		PagamentoCartaResponseDTO risposta = new PagamentoCartaResponseDTO();
		risposta.setIdTransazione(movimento.getId());
		risposta.setDataMovimento(movimento.getDataMovimento());
		risposta.setImporto(movimento.getImporto());
		return risposta;
	}

	/**
	 * Gemello di {@link #registraMovimento}, ma apre il movimento IN_ELABORAZIONE
	 * col codice OTP (insertInElaborazione: stato=1, data_scadenza=+5min,
	 * tentativi=0). Il tipo transazione arriva come parametro: PAGAMENTO per il
	 * pagamento carta, RID per la PRIMA RATA di una sottoscrizione (che ne condivide
	 * l'intero flusso OTP e ne differisce solo al momento della conferma). Rilegge
	 * l'aggregato cosi' porta il conto (con saldo) per l'applicazione del saldo.
	 * NIENTE commit (lo fa la testa).
	 */
	private Movimento registraMovimentoInElaborazione(Integer idConto, Double importo, String causale, String codiceOtp,
			String descrizioneTipoTransazione) throws BusinessException {
		TipoTransazione tipoTransazione = tipoTransazioneController.findByDescrizione(getSqlSession(),
				descrizioneTipoTransazione);
		Movimento movimento = new Movimento();
		Conto contoScheletro = new Conto();
		contoScheletro.setId(idConto);
		movimento.setConto(contoScheletro);
		movimento.setTipoTransazione(tipoTransazione);
		movimento.setImporto(importo);
		movimento.setCausale(causale);
		movimento.setDataMovimento(LocalDateTime.now());
		movimento.setCodiceOtp(codiceOtp);
		movimentoController.insertInElaborazione(getSqlSession(), movimento);
		return movimentoController.caricaPerId(getSqlSession(), movimento.getId());
	}

	/**
	 * FASE 2 del pagamento con carta (3DS): la libreria inoltra NUMERO CARTA + OTP.
	 * Trova il pagamento IN_ELABORAZIONE piu' recente per quella carta (lookup
	 * ORDER BY data DESC + FETCH FIRST 1: possono esserci piu' pending) e verifica
	 * il codice. L'esito viaggia via STATUS HTTP (l'ApiImpl mappa il TipoErrore):
	 * corretto -> 200; codice errato o nessun pending -> 403 (opaco); al 3° errore
	 * -> storno + RIFIUTATO + 403. I soldi sono gia' usciti in fase 1, quindi il
	 * ramo corretto NON muove denaro: marca solo CONFERMATO.
	 */
	public MandatoResponseDTO confermaPagamentoCarta(PagamentoCartaConfermaRequestDTO richiestaConfermaPagamento)
			throws BusinessException {
		log.debug("inizio metodo confermaPagamentoCarta");
		new LockManager().eseguiLockConTimeout(); // lock esclusivo: in attesa (max 30s) se gira il batch
		try {
			List<String> errori = new ArrayList<>();
			if (PagamentoOtpValidation.validaSintatticaConferma(richiestaConfermaPagamento, errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			} else {
				Movimento movimento = movimentoController.findInElaborazioneByNumeroCarta(getSqlSession(),
						richiestaConfermaPagamento.getNumeroCarta().trim());
				// SOSTANZIALE (opaca): esiste un pending per quella carta E il codice combacia.
				// Riuso la lista 'errori' (vuota dopo la sintattica).
				if (PagamentoOtpValidation.validazioneSostanzialeConfermaPagamento(movimento, richiestaConfermaPagamento, errori)
						.size() > 0) {
					// GUARDIA - nessun pending per quella carta: manca la precondizione (il
					// movimento IN_ELABORAZIONE da confermare) -> 412, non c'e' alcun tentativo
					// da contare.
					if (null == movimento) {
						throw new BusinessException(TipoErrore.PRECONDIZIONE_FALLITA, String.join("; ", errori));
					} else {
						// codice errato su pending esistente: begin/commit QUI (al confine), l'helper
						// fa solo le scritture. Al tetto -> RIFIUTATO con messaggio dedicato.
						begin();
						Integer tentativi = registraTentativoFallito(movimento);
						commit();
						if (tentativi >= OtpCostanti.MAX_TENTATIVI) {
							// tetto: storno (riaccredito) e cancellazione del pending li ha gia'
							// fatti registraTentativoFallito, nella stessa transazione
							begin();
							movimentoController.deleteMovimento(getSqlSession(), movimento.getId());
							commit();
							throw new BusinessException(TipoErrore.ACCESSO_NEGATO,
									"Pagamento rifiutato: tentativi esauriti, importo riaccreditato");
						} else {
							// codice errato sotto il tetto: 406. il client saprà che ha altri tentativi
							throw new BusinessException(TipoErrore.NON_ACCETTATO, String.join("; ", errori));
						}
					}
				} else {
					// CORRETTO: i soldi sono gia' usciti in fase 1. Rileggo l'aggregato completo
					// (porta tipo transazione + conto/carta + importo) per decidere il ramo.
					Movimento movimentoCompleto = movimentoController.caricaPerId(getSqlSession(), movimento.getId());
					begin();
					movimentoController.aggiornaStato(getSqlSession(), movimentoCompleto.getId(),
							StatoMovimentoCostanti.CONFERMATO);
					// DISCRIMINANTE: se il movimento e' una PRIMA RATA RID (sottoscrizione), la
					// conferma dell'OTP attiva l'abbonamento creando il mandato e rispondendo col RUM.
					// Ogni altro tipo e' un pagamento normale: confermato e basta.
					if (TipoTransazioneCostanti.RID.equals(movimentoCompleto.getTipoTransazione().getDescrizione())) {
						Mandato mandatoAttivo = costruisciMandatoAttivo(movimentoCompleto);
						new MandatoRepository().insert(getSqlSession(), mandatoAttivo);
						commit();
						return MandatoConverter.convertiMandatoInResponse(mandatoAttivo);
					}
					commit();
					return null;
				}
			}

		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di confermaPagamentoCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("confermaPagamentoCarta");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in confermaPagamentoCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("confermaPagamentoCarta");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in confermaPagamentoCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("confermaPagamentoCarta");
			throw new BusinessException("Errore durante l'operazione confermaPagamentoCarta", eccezione);
		} finally {
			new LockManager().rilasciaLock();
			chiudiInSicurezza();
			log.debug("uscita dal metodo confermaPagamentoCarta");
		}
	}

	/**
	 * FASE 1 della SOTTOSCRIZIONE RID: condivide l'INTERO flusso OTP del pagamento
	 * carta - apre un movimento IN_ELABORAZIONE con tipo RID (la PRIMA RATA), detrae
	 * il saldo e invia l'OTP al titolare - e ne differisce solo alla conferma, dove
	 * l'OTP corretto fara' nascere il mandato (vedi confermaPagamentoCarta, ramo RID).
	 * Chiamata dal dispatcher eseguiPagamento, che gia' possiede il lock: qui NON si
	 * riprende. NON produce risposta (void): niente rum in questa fase, arriva alla
	 * conferma dell'OTP.
	 */
	private void iniziaSottoscrizione(PagamentoRequestDTO richiestaSottoscrizione) throws BusinessException {
		log.debug("inizio metodo iniziaSottoscrizione");
		try {
			List<String> erroriValidazione = new ArrayList<>();
			if (MandatoValidation.validaSintatticaSottoscrizione(richiestaSottoscrizione, erroriValidazione).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriValidazione));
			} else {
				Carta cartaValidata = new CartaRepository().findByNumeroCarta(getSqlSession(),
						richiestaSottoscrizione.getCarta().getNumeroCarta().trim());
				if (!CartaValidation.controlloCredenzialiValide(richiestaSottoscrizione.getCarta(), cartaValidata)) {
					throw new BusinessException(TipoErrore.VALIDAZIONE, CARTA_NON_VALIDA);
				} else {
					Conto contoDaAddebitare = contoController.caricaPerCarta(getSqlSession(), cartaValidata.getId());
					String emailTitolare = contoDaAddebitare.getUtente().getEmail();
					String codiceOtp = Utilities.generaCodiceOtp();
					begin();
					Movimento movimentoPrimaRata = registraMovimentoInElaborazione(contoDaAddebitare.getId(),
							richiestaSottoscrizione.getImporto(), "Prima rata abbonamento", codiceOtp,
							TipoTransazioneCostanti.RID);
					contoController.applicaMovimentoAlSaldo(getSqlSession(), movimentoPrimaRata.getConto(),
							movimentoPrimaRata);
					Utilities.inviaMail(emailTitolare, OtpCostanti.OGGETTO_MAIL,
							OtpCostanti.CORPO_MAIL_PREFISSO + codiceOtp);
					commit();
					// niente rum: il client conferma con l'OTP e lo riceve alla conferma
				}
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di iniziaSottoscrizione, eseguo rollback", eccezione);
			rollbackSeAttiva("iniziaSottoscrizione");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in iniziaSottoscrizione, eseguo rollback", eccezione);
			rollbackSeAttiva("iniziaSottoscrizione");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in iniziaSottoscrizione, eseguo rollback", eccezione);
			rollbackSeAttiva("iniziaSottoscrizione");
			throw new BusinessException("Errore durante l'operazione iniziaSottoscrizione", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo iniziaSottoscrizione");
		}
	}

	/**
	 * Costruisce il mandato ATTIVO dalla prima rata gia' confermata: RUM nuovo (prefisso
	 * condiviso + UUID, come il vecchio generaRum), rata = importo del movimento, carta
	 * = quella del conto del movimento. Estratto per tenere snello il ramo RID di
	 * confermaPagamentoCarta.
	 */
	private Mandato costruisciMandatoAttivo(Movimento movimentoPrimaRata) {
		Mandato mandatoAttivo = new Mandato();
		mandatoAttivo.setRum(RegexCostanti.RUM_PREFISSO + UUID.randomUUID());
		mandatoAttivo.setImportoMensile(movimentoPrimaRata.getImporto());
		mandatoAttivo.setIdStatoMandato(StatoMandatoCostanti.ATTIVO);
		mandatoAttivo.setDataSottoscrizione(LocalDateTime.now());
		Carta cartaMandato = new Carta();
		cartaMandato.setId(movimentoPrimaRata.getConto().getCarta().getId());
		mandatoAttivo.setCarta(cartaMandato);
		return mandatoAttivo;
	}

	/**
	 * BATCH scaduti-OTP (invocato dallo scheduler): annulla i pagamenti carta rimasti
	 * IN_ELABORAZIONE con OTP scaduto. Per ognuno riaccredito (storno) + delete del
	 * pending - stessa coppia del tetto tentativi in confermaPagamentoCarta.
	 *
	 * Prende il lock BLOCCANTE (JVM + DB) in cima e lo rilascia nel finally: lo scheduler
	 * deve girare a prescindere, quindi qui NON si usa il timeout (a differenza dei
	 * controller). Vedi LockManager (il lock DB gira su una sessione dedicata, distinta da
	 * quella del batch; release_on_commit=FALSE, cosi' regge tra i commit per-movimento).
	 *
	 * Una TRANSAZIONE PER MOVIMENTO: una riga che fallisce non travolge le altre;
	 * riaccredito e delete SEMPRE nella stessa transazione (crash tra i due =
	 * doppio riaccredito al giro dopo). Idempotente: dopo il delete la riga sparisce.
	 *
	 * @return quanti movimenti sono stati annullati (per il log dello scheduler).
	 */
	@Override
	public int annullaPagamentiCartaScaduti() throws BusinessException {
		log.debug("inizio batch annullaPagamentiCartaScaduti");
		int annullati = 0;
		// lock BLOCCANTE (JVM + DB): lo scheduler deve girare a prescindere, quindi
		// aspetta senza timeout. Il lock DB gira su una sessione dedicata del LockManager;
		// rilasciato nel finally.
		new LockManager().eseguiLockBloccante();
		try {
			// FASE 1 - lettura (nessun begin/commit: e' una SELECT)
			List<Movimento> scaduti = movimentoController.findPagamentiCartaScaduti(getSqlSession());
			log.info("batch scaduti-OTP: trovati {} pagamenti carta scaduti", scaduti.size());
			// FASE 2 - una transazione per movimento
			for (Movimento movimento : scaduti) {
				try {
					begin();
					Movimento completo = movimentoController.caricaPerId(getSqlSession(), movimento.getId());
					contoController.stornaMovimentoDalSaldo(getSqlSession(), completo.getConto(), completo);
					movimentoController.deleteMovimento(getSqlSession(), completo.getId());
					commit();
					annullati++;
					log.info("movimento {} scaduto: riaccreditato e cancellato", completo.getId());
				} catch (Exception eccezione) {
					// isolo il fallimento della SINGOLA riga, poi proseguo con le altre
					rollbackSeAttiva("annullaPagamentiCartaScaduti");
					log.error("movimento {}: annullo fallito, salto", movimento.getId(), eccezione);
				}
			}
			return annullati;
		} finally {
			new LockManager().rilasciaLock();
			chiudiInSicurezza();
			log.debug("uscita dal batch annullaPagamentiCartaScaduti");
		}
	}

	/**
	 * Ramo ERRATO, PURA sequenza di scritture: il begin/commit e il throw
	 * dell'esito li gestisce il chiamante, al confine transazionale. Incrementa i
	 * tentativi e, al tetto, rilegge il movimento COMPLETO (conto+tipo), lo storna
	 * (riaccredito) e CANCELLA il pending - non resta nessuna traccia RIFIUTATO a
	 * DB. Ritorna il NUMERO di tentativi dopo l'incremento, cosi' la guardia
	 * chiamante decide l'esito confrontandolo col tetto
	 * ({@link OtpCostanti#MAX_TENTATIVI}).
	 */
	private Integer registraTentativoFallito(Movimento movimento) throws BusinessException {
		// numero di tentativi DOPO l'incremento corrente (a db parte da 0); la chiamata
		// avviene solo se esiste un pending e il codice otp e' errato
		int tentativi = movimento.getTentativi() + 1;
		if (tentativi >= OtpCostanti.MAX_TENTATIVI) {
			// SOLO al tetto: rileggo il movimento completo (conto+saldo+tipo), RIACCREDITO
			// (storno) e CANCELLO il pending. Tutto nella transazione del chiamante.
			Movimento movimentoPerStorno = movimentoController.caricaPerId(getSqlSession(), movimento.getId());
			contoController.stornaMovimentoDalSaldo(getSqlSession(), movimentoPerStorno.getConto(), movimentoPerStorno);
			movimentoController.deleteMovimento(getSqlSession(), movimentoPerStorno.getId());
		} else {
			// sotto soglia: solo l'incremento, lo stato resta IN_ELABORAZIONE
			movimentoController.incrementaTentativi(getSqlSession(), movimento.getId());
		}
		return tentativi;
	}

	/**
	 * VERIFICA CARTA a esito OPACO: carta inesistente e credenziali errate danno lo
	 * STESSO messaggio, per non fare da oracolo a chi indovina. Il non trovato lo
	 * lancia il repository (EntitaNonTrovataException): risale al catch del metodo
	 * e il collassatore di PagamentoCartaApiImpl lo rende opaco, indistinguibile
	 * dal mismatch di credenziali qui sotto. Ritorna la carta validata cosi' il
	 * chiamante non la rilegge. La SINTATTICA e' gia' passata a monte (guard nel
	 * controller), quindi qui i campi sono presenti e ben formati.
	 */
	private Carta verificaCredenzialiCarta(PagamentoCartaRequestDTO richiestaPagamentoCartaDTO)
			throws BusinessException {
		Carta cartaDaValidare = new CartaRepository().findByNumeroCarta(getSqlSession(),
				richiestaPagamentoCartaDTO.getCarta().getNumeroCarta().trim());
		if (!CartaValidation.controlloCredenzialiValide(richiestaPagamentoCartaDTO.getCarta(), cartaDaValidare)) {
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
	public DashboardResponseDTO getDashboard(String codiceAccount, String emailChiamante, Integer offset,
			Integer limite) throws BusinessException {
		log.debug("inizio metodo getDashboard, offset={}, limite={}", offset, limite);
		try {
			// niente begin(): lettura. SINTATTICA identita' (400, validatore UNICO
			// condiviso)
			// PRIMA del lookup - chiude anche il 500 latente (trim su null).
			// identificaChiamante
			// respinge gia' utente disattivato E ruolo non leggibile, quindi qui il
			// chiamante ha
			// SEMPRE un ruolo su cui decidere quale meta' della dashboard comporre.
			List<String> erroriAutorizzazione = new ArrayList<>();
			if (UtenteValidation.validaSintatticaIdentitaChiamante(codiceAccount, emailChiamante, erroriAutorizzazione)
					.size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriAutorizzazione));
			}
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					codiceAccount.trim(), emailChiamante.trim());
			respingiSeNonAutorizzato(
					AutorizzazioneValidator.verificaChiamanteAttivo(utenteDaVerificare, erroriAutorizzazione));
			// autorizzato il chiamante, preparo per frontend dashboard operatore o utente
			DashboardResponseDTO dashboard = AutorizzazioneValidator.isOperatore(utenteDaVerificare)
					? componiPerOperatore(offset, limite)
					: componiPerCliente(utenteDaVerificare);
			log.debug("dashboard composta per {} con ruolo {}", emailChiamante,
					utenteDaVerificare.getRuoloDescrizione());
			return dashboard;
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di getDashboard", eccezione);
			throw eccezione;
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
	private DashboardResponseDTO componiPerCliente(Chiamante chiamante) throws BusinessException {
		DashboardResponseDTO dashboard = new DashboardResponseDTO();
		dashboard.setConti(contiVisibiliAlCliente(chiamante));
		dashboard.setTipiTransazione(tipiTransazioneInResponse());
		dashboard.setGestoriTelefonici(gestoriInResponse());
		dashboard.setTagliRicarica(tagliInResponse());
		return dashboard;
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
	private List<ContoResponseDTO> contiVisibiliAlCliente(Chiamante chiamante) throws BusinessException {
		List<ContoResponseDTO> contiTrovati = contoController.findAll(getSqlSession());
		List<ContoResponseDTO> contiDelChiamante = new ArrayList<>();
		for (ContoResponseDTO conto : contiTrovati) {
			if (ContoValidation.isVisibileAlCliente(conto, chiamante.getId())) {
				contiDelChiamante.add(conto);
			}
		}
		log.debug("cliente {}: {} conti attivi su {}", chiamante.getId(), contiDelChiamante.size(),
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

	/**
	 * I gestori telefonici nella forma di risposta. Come
	 * {@link #tipiTransazioneInResponse}: il repository da' MODEL, la dashboard e'
	 * fatta di DTO e BancaUtility non vede i model, quindi si mappa a mano. I
	 * repository sono senza stato e si istanziano al volo, come CartaRepository
	 * altrove.
	 */
	private List<GestoreTelefonicoResponseDTO> gestoriInResponse() throws BusinessException {
		List<GestoreTelefonicoResponseDTO> gestoriResponseDTO = new ArrayList<>();
		for (GestoreTelefonico gestore : new GestoreTelefonicoRepository().findAll(getSqlSession())) {
			GestoreTelefonicoResponseDTO gestoreResponseDTO = new GestoreTelefonicoResponseDTO();
			gestoreResponseDTO.setId(gestore.getId());
			gestoreResponseDTO.setNome(gestore.getNome());
			gestoriResponseDTO.add(gestoreResponseDTO);
		}
		return gestoriResponseDTO;
	}

	/**
	 * I tagli di ricarica nella forma di risposta. Come {@link #gestoriInResponse}.
	 */
	private List<TaglioRicaricaResponseDTO> tagliInResponse() throws BusinessException {
		List<TaglioRicaricaResponseDTO> tagliResponseDTO = new ArrayList<>();
		for (TaglioRicarica taglio : new TaglioRicaricaRepository().findAll(getSqlSession())) {
			TaglioRicaricaResponseDTO taglioResponseDTO = new TaglioRicaricaResponseDTO();
			taglioResponseDTO.setId(taglio.getId());
			taglioResponseDTO.setImporto(taglio.getImporto());
			tagliResponseDTO.add(taglioResponseDTO);
		}
		return tagliResponseDTO;
	}

	// ═════════════════════════════════════════ SUPPORTO TRASVERSALE
	// ═════════════════════════════════════════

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
	 * GAMBA di scrittura comune a TUTTI i pagamenti (bonifico, ricarica, F24,
	 * pagamento con carta, addebito RID): traduce (idConto, tipo, importo, causale)
	 * in un MovimentoRequestDTO e SCRIVE la SOLA riga movimento, restituendola. Il
	 * segno lo mette il tipo transazione via CalcoloSaldo, l'importo passato e'
	 * sempre positivo.
	 *
	 * L'effetto sul saldo NON e' qui: lo applica il CHIAMANTE, subito dopo, con
	 * {@link IContoController#applicaMovimentoAlSaldo} sulla stessa sessione, cosi'
	 * il passo-saldo e' ESPLICITO nell'orchestrazione (il layer superiore) invece
	 * di restare nascosto in questa gamba. Va chiamato DENTRO begin()/commit() del
	 * chiamante: movimento e saldo restano nella stessa transazione -> atomico.
	 */
	private Movimento registraMovimento(Integer idConto, String descrizioneTipo, Double importo, String causale)
			throws BusinessException {
		TipoTransazione tipoTransazione = tipoTransazioneController.findByDescrizione(getSqlSession(), descrizioneTipo);
		MovimentoRequestDTO richiestaMovimentoDTO = new MovimentoRequestDTO();
		richiestaMovimentoDTO.setIdConto(idConto);
		richiestaMovimentoDTO.setIdTipoTransazione(tipoTransazione.getId());
		richiestaMovimentoDTO.setImporto(importo);
		richiestaMovimentoDTO.setCausale(causale);
		return movimentoController.salvaMovimento(getSqlSession(), richiestaMovimentoDTO);
	}
}
