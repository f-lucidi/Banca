package exolab.banca.controller;

import exolab.banca.controller.interfaces.IMovimentoController;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.MovimentoConverter;
import exolab.banca.controller.policy.AutorizzazioneValidator;
import exolab.banca.controller.validations.ContoValidation;
import exolab.banca.controller.validations.MovimentoValidation;
import exolab.banca.controller.validations.UtenteValidation;
import exolab.banca.crud.MovimentoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Movimento;
import exolab.banca.model.Chiamante;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.MovimentoRigaResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Logica di business sui Movimenti. TENTACOLO del polipo.
 *
 * Qui vivono le operazioni PROPRIE del movimento. Le SCRITTURE non sono mai
 * proprie: un movimento e' sempre "scrivi la riga E muovi il saldo", quindi le
 * orchestra la testa {@link CommonController} e i metodi relativi sono INTERNI
 * (create spezzata in {@link #salvaMovimento}); l'effetto sul saldo lo applica
 * il {@link ContoController}, altro tentacolo.
 *
 * Le LETTURE (estratto conto) invece riguardano il solo aggregato movimento:
 * sono AUTONOME e le chiama direttamente MovimentoApiImpl. Per questo il
 * controller estende {@link SqlSessionHandler}, come gli altri tentacoli:
 * <ul>
 * <li>AUTONOMI (senza SqlSession in firma, es. {@link #getAllMovimenti}):
 * aprono la PROPRIA sessione con getSqlSession() e la chiudono nel finally.
 * Sola lettura: niente begin ne' commit;</li>
 * <li>INTERNI (con SqlSession come PRIMO parametro, es.
 * {@link #salvaMovimento}): lavorano sulla sessione della TESTA. NON devono MAI
 * usare getSqlSession(): aprirebbero una seconda transazione e il movimento
 * potrebbe restare scritto con il saldo non aggiornato.</li>
 * </ul>
 */
@Stateful
public class MovimentoController extends SqlSessionHandler implements IMovimentoController {
	private static final Logger log = LogManager.getLogger(MovimentoController.class);

	/**
	 * AUTONOMO - ESTRATTO CONTO: l'operatore vede TUTTI i movimenti, il cliente
	 * solo quelli dei PROPRI conti e solo se il conto e' ATTIVO. Il filtro sta qui
	 * e non nel browser, per la stessa ragione degli altri elenchi filtrati per
	 * ruolo: una lista che parte intera e viene scremata dal frontend e' leggibile
	 * da chiunque guardi la risposta - e qui viaggiano importi e causali. Sola
	 * lettura: nessun commit.
	 *
	 * I movimenti di un conto disattivato spariscono dalla vista del cliente
	 * insieme al conto: gli restano visibili all'operatore.
	 */
	public List<MovimentoRigaResponseDTO> getAllMovimenti(String codiceAccount, String emailChiamante)
			throws BusinessException {
		log.debug("inizio metodo getAllMovimenti");
		try {
			List<String> erroriAutorizzazione = new ArrayList<>();
			// SINTATTICA dell'identita' (400): codice (presenza + FORMATO) ed email
			// (presenza),
			// col validatore UNICO condiviso. Accumula e RITORNA: decide qui il controller
			// col
			// size(), PRIMA del DB. La lista resta vuota se passa e viene riusata sotto.
			if (UtenteValidation.validaSintatticaIdentitaChiamante(codiceAccount, emailChiamante, erroriAutorizzazione)
					.size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriAutorizzazione));
			}
			// IDENTIFICAZIONE per codice account + CONGRUENZA email nel WHERE: torna il
			// Chiamante (id, ruolo, stato) SOLO se codice ed email sono dello stesso
			// utente,
			// altrimenti null controllato da metodo x identificazione con ternario
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					codiceAccount.trim(), emailChiamante.trim());
			if (AutorizzazioneValidator.verificaChiamanteAttivo(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			// elenco NON filtrato dal repository: lo filtra questa testa in base al ruolo
			List<Movimento> listaMovimenti = new MovimentoRepository().findAll(getSqlSession());
			List<MovimentoResponseDTO> movimentiTrovati = MovimentoConverter.convertiListaInResponse(listaMovimenti);
			List<MovimentoResponseDTO> movimentiVisibili;
			if (AutorizzazioneValidator.isOperatore(utenteDaVerificare)) {
				movimentiVisibili = movimentiTrovati;
			} else {
				movimentiVisibili = new ArrayList<>();
				for (MovimentoResponseDTO movimento : movimentiTrovati) {
					// un movimento e' visibile se lo e' il suo CONTO: stessa regola con cui
					// ContoController screma i conti, e vive in un posto solo
					if (ContoValidation.isVisibileAlCliente(movimento.getConto(), utenteDaVerificare.getId())) {
						movimentiVisibili.add(movimento);
					}
				}
				log.debug("cliente {}: {} movimenti su {}", emailChiamante, movimentiVisibili.size(),
						movimentiTrovati.size());
			}
			// LISTA in forma MAGRA: la scrematura per ruolo e' avvenuta sui DTO ricchi
			// (unico
			// predicato di visibilita'); qui si riduce a riga, togliendo il conto che il
			// client
			// gia' conosce e che la tabella non mostra
			return MovimentoConverter.convertiListaInRighe(movimentiVisibili);
		} catch (BusinessException eccezione) {
			log.error("errore di business in getAllMovimenti", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getAllMovimenti", eccezione);
			throw new BusinessException("Errore durante l'operazione getAllMovimenti", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getAllMovimenti");
		}
	}

	/**
	 * AUTONOMO - DETTAGLIO: un movimento per id. Lo vede l'operatore (chiunque) o
	 * il cliente TITOLARE del conto movimentato (403 altrimenti); al cliente, come
	 * nella lista, il movimento di un conto disattivato resta precluso (409).
	 * Movimento inesistente -> 404 dal repository. Sola lettura: nessun commit.
	 */
	public MovimentoResponseDTO getMovimentoById(Integer id, String codiceAccount, String emailChiamante)
			throws BusinessException {
		log.debug("inizio metodo getMovimentoById, id={}", id);
		try {
			// identifica PRIMA di caricare il movimento: a un non autorizzato non si rivela
			// se quell'id esiste (403, non 404)
			List<String> erroriAutorizzazione = new ArrayList<>();
			// SINTATTICA (400): identita' (codice+email) col validatore UNICO condiviso,
			// piu'
			// l'id specifico del dettaglio - tutto PRIMA di toccare il DB (una .trim() su
			// null
			// sarebbe un 500). Accumulano nella STESSA lista, un solo size(); la lista
			// resta
			// vuota se passa e viene riusata per l'autorizzazione.
			if (null == id) {
				erroriAutorizzazione.add("dettaglio movimento: id non valorizzato");
			}
			if (UtenteValidation.validaSintatticaIdentitaChiamante(codiceAccount, emailChiamante, erroriAutorizzazione)
					.size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriAutorizzazione));
			}
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					codiceAccount.trim(), emailChiamante.trim());
			if (AutorizzazioneValidator.verificaChiamanteAttivo(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			// carica l'aggregato (404 se non esiste), con conto (titolare+stato) e tipo,
			// per decidere autorizzazione e visibilita' PRIMA di convertire
			Movimento movimentoTrovato = new MovimentoRepository().findById(getSqlSession(), id);
			if (AutorizzazioneValidator.verificaTitolareOOperatore(utenteDaVerificare,
					movimentoTrovato.getConto().getUtente().getId(), erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			if (AutorizzazioneValidator.isOperatore(utenteDaVerificare)) {
				log.debug("operatore {}: movimento visibile anche su conto disattivato", emailChiamante);
			} else {
				// il conto e' gia' stato riconosciuto come SUO: dirgli che e' disattivato
				// non rivela nulla che non sappia
				// guardia (409): lancia da se' se il conto e' disattivato
				ContoValidation.validaContoAttivo(movimentoTrovato.getConto());
			}
			return MovimentoConverter.convertiMovimentoInResponse(movimentoTrovato);
		} catch (BusinessException eccezione) {
			log.error("errore di business in getMovimentoById", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getMovimentoById", eccezione);
			throw new BusinessException("Errore durante l'operazione getMovimentoById", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getMovimentoById");
		}
	}

	/**
	 * REGISTRA il movimento (senza toccare il saldo): valida (strutturale +
	 * esistenza conto/tipo), converte, valorizza la dataMovimento (now(), decisa
	 * dal server), inserisce e RILEGGE l'aggregato. Ritorna l'entity Movimento con
	 * dentro conto (saldo attuale) e tipoTransazione (descrizione), cosi' la testa
	 * puo' far applicare il saldo al {@link ContoController}. NIENTE commit.
	 */
	public Movimento salvaMovimento(SqlSession sessione, MovimentoRequestDTO richiestaMovimentoDTO)
			throws BusinessException {
		log.debug("inizio metodo salvaMovimento, dto={}", richiestaMovimentoDTO);
		List<String> erroriValidazione = new ArrayList<>();
		try {
			// 1) strutturale (idConto, idTipoTransazione, importo>0): accumula e RITORNA,
			// decide qui il controller col size(). Se respinge, la sostanziale - che tocca
			// il DB e assume DTO e id gia' presenti - non deve nemmeno partire.
			if (MovimentoValidation.validaMovimento(richiestaMovimentoDTO, erroriValidazione).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriValidazione));
			}
			// 2) sostanziale: esistenza a DB di conto e tipoTransazione (causale se
			// PAGAMENTO)
			else if (MovimentoValidation.validaSostanziale(richiestaMovimentoDTO, sessione, erroriValidazione)
					.size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriValidazione));
			} else {
				// 3) inserisco il movimento (scheletri conto/tipo con solo id); la data la
				// decide il SERVER
				Movimento movimentoDaInserire = MovimentoConverter.convertiRichiestaInMovimento(richiestaMovimentoDTO);
				movimentoDaInserire.setDataMovimento(LocalDateTime.now());
				new MovimentoRepository().insert(sessione, movimentoDaInserire);
				// 4) rileggo l'aggregato: porta dentro conto (con saldo) e tipoTransazione (con
				// descrizione)
				Movimento movimentoInserito = new MovimentoRepository().findById(sessione, movimentoDaInserire.getId());
				log.debug("registrato {}", movimentoInserito);
				return movimentoInserito;
			}
		} catch (BusinessException eccezione) {
			log.error("errore di business in salvaMovimento", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in salvaMovimento", eccezione);
			throw new BusinessException("Errore durante la registrazione del movimento", eccezione);
		} finally {
			log.debug("uscita dal metodo salvaMovimento");
		}
	}

	/**
	 * INTERNO - INVARIANTE 1-pending: dice alla testa se il titolare (per numero
	 * carta) ha gia' un pagamento IN_ELABORAZIONE. Lettura sulla sessione della TESTA
	 * (nessun getSqlSession, nessun commit): e' il {@link CommonController} a
	 * possedere la transazione del pagamento carta. Il conteggio->boolean lo fa il
	 * repository.
	 */
	public boolean esisteInElaborazioneByNumeroCarta(SqlSession sessione, String numeroCarta) throws BusinessException {
		log.debug("inizio metodo esisteInElaborazioneByNumeroCarta, numeroCarta={}", numeroCarta);
		try {
			return new MovimentoRepository().esisteInElaborazioneByNumeroCarta(sessione, numeroCarta);
		} catch (BusinessException eccezione) {
			log.error("errore di business in esisteInElaborazioneByNumeroCarta", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in esisteInElaborazioneByNumeroCarta", eccezione);
			throw new BusinessException("Errore durante la verifica del pagamento in elaborazione", eccezione);
		}
	}

	/**
	 * INTERNO - apre il PAGAMENTO IN_ELABORAZIONE (stato=1, +5min, tentativi=0)
	 * sulla sessione della TESTA, che orchestra il pagamento carta e possiede la
	 * transazione. Nessun commit qui.
	 */
	public Movimento insertInElaborazione(SqlSession sessione, Movimento movimento) throws BusinessException {
		log.debug("inizio metodo insertInElaborazione");
		try {
			return new MovimentoRepository().insertInElaborazione(sessione, movimento);
		} catch (BusinessException eccezione) {
			log.error("errore di business in insertInElaborazione", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in insertInElaborazione", eccezione);
			throw new BusinessException("Errore durante l'apertura del pagamento in elaborazione", eccezione);
		}
	}

	/**
	 * INTERNO - rilegge l'aggregato movimento (conto+tipo) per id, sulla sessione
	 * della TESTA. Sola lettura: nessun commit.
	 */
	public Movimento caricaPerId(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo caricaPerId, id={}", id);
		try {
			return new MovimentoRepository().findById(sessione, id);
		} catch (BusinessException eccezione) {
			log.error("errore di business in caricaPerId", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in caricaPerId", eccezione);
			throw new BusinessException("Errore durante il recupero del movimento", eccezione);
		}
	}

	/**
	 * INTERNO - trova l'UNICO pagamento IN_ELABORAZIONE per numero carta
	 * (invariante 1-pending), sulla sessione della TESTA. Sola lettura: nessun
	 * commit.
	 */
	public Movimento findInElaborazioneByNumeroCarta(SqlSession sessione, String numeroCarta) throws BusinessException {
		log.debug("inizio metodo findInElaborazioneByNumeroCarta, numeroCarta={}", numeroCarta);
		try {
			return new MovimentoRepository().findInElaborazioneByNumeroCarta(sessione, numeroCarta);
		} catch (BusinessException eccezione) {
			log.error("errore di business in findInElaborazioneByNumeroCarta", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findInElaborazioneByNumeroCarta", eccezione);
			throw new BusinessException("Errore durante il recupero del pagamento in elaborazione", eccezione);
		}
	}

	/**
	 * BATCH scaduti-OTP: i pagamenti con carta rimasti IN_ELABORAZIONE con OTP scaduto.
	 * Lettura pura (nessun begin/commit): li itera lo scheduler, sotto write lock.
	 */
	public List<Movimento> findPagamentiCartaScaduti(SqlSession sessione) throws BusinessException {
		log.debug("inizio metodo findPagamentiCartaScaduti");
		try {
			return new MovimentoRepository().findPagamentiCartaScaduti(sessione);
		} catch (BusinessException eccezione) {
			log.error("errore di business in findPagamentiCartaScaduti", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findPagamentiCartaScaduti", eccezione);
			throw new BusinessException("Errore durante il recupero dei pagamenti carta scaduti", eccezione);
		}
	}

	/**
	 * INTERNO - incrementa di 1 i tentativi OTP del pagamento, sulla sessione della
	 * TESTA (che apre begin/commit al confine). Nessun commit qui.
	 */
	public void incrementaTentativi(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo incrementaTentativi, id={}", id);
		try {
			new MovimentoRepository().incrementaTentativi(sessione, id);
		} catch (BusinessException eccezione) {
			log.error("errore di business in incrementaTentativi", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in incrementaTentativi", eccezione);
			throw new BusinessException("Errore durante l'incremento dei tentativi OTP", eccezione);
		}
	}

	/**
	 * INTERNO - porta il movimento al nuovo stato (CONFERMATO/RIFIUTATO...), sulla
	 * sessione della TESTA (che apre begin/commit al confine). Nessun commit qui.
	 */
	public void aggiornaStato(SqlSession sessione, Integer id, Integer idStato) throws BusinessException {
		log.debug("inizio metodo aggiornaStato, id={}, idStato={}", id, idStato);
		try {
			new MovimentoRepository().aggiornaStato(sessione, id, idStato);
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaStato", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaStato", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dello stato del movimento", eccezione);
		}
	}

	public void deleteMovimento(SqlSession sessione, Integer idMovimento) throws BusinessException {
		log.debug("inizio metodo deleteMovimento, id={}", idMovimento);
		try {
			new MovimentoRepository().deleteMovimento(sessione, idMovimento);
		} catch (BusinessException eccezione) {
			log.error("errore di business in deleteMovimento", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in deleteMovimento", eccezione);
			throw new BusinessException("Errore durante l'eliminazione del movimento", eccezione);
		}
		
	}

	/**
	 * INTERNO - TETTO tentativi: incrementa i tentativi E porta lo stato
	 * (RIFIUTATO) in un SOLO update, sulla sessione della TESTA (che apre
	 * begin/commit al confine). Nessun commit qui.
	 */
	public void incrementaTentativiEAggiornaStato(SqlSession sessione, Integer id, Integer idStato)
			throws BusinessException {
		log.debug("inizio metodo incrementaTentativiEAggiornaStato, id={}, idStato={}", id, idStato);
		try {
			new MovimentoRepository().incrementaTentativiEAggiornaStato(sessione, id, idStato);
		} catch (BusinessException eccezione) {
			log.error("errore di business in incrementaTentativiEAggiornaStato", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in incrementaTentativiEAggiornaStato", eccezione);
			throw new BusinessException("Errore durante l'incremento dei tentativi con passaggio di stato", eccezione);
		}
	}

}
