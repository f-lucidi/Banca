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
import exolab.banca.crud.MovimentoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Movimento;
import exolab.banca.model.Utente;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Logica di business sui Movimenti. TENTACOLO del polipo.
 *
 * Qui vivono le operazioni PROPRIE del movimento. Le SCRITTURE non sono mai proprie:
 * un movimento e' sempre "scrivi la riga E muovi il saldo", quindi le orchestra la
 * testa {@link CommonController} e i metodi relativi sono INTERNI (create spezzata in
 * {@link #registra}, delete in {@link #caricaPerStorno} + {@link #rimuovi}); l'effetto
 * sul saldo lo applica il {@link ContoController}, altro tentacolo.
 *
 * Le LETTURE (estratto conto) invece riguardano il solo aggregato movimento: sono
 * AUTONOME e le chiama direttamente MovimentoApiImpl. Per questo il controller estende
 * {@link SqlSessionHandler}, come gli altri tentacoli:
 * <ul>
 * <li>AUTONOMI (senza SqlSession in firma, es. {@link #getAllMovimenti}): aprono la
 * PROPRIA sessione con getSqlSession() e la chiudono nel finally. Sola lettura: niente
 * begin ne' commit;</li>
 * <li>INTERNI (con SqlSession come PRIMO parametro, es. {@link #registra}): lavorano
 * sulla sessione della TESTA. NON devono MAI usare getSqlSession(): aprirebbero una
 * seconda transazione e il movimento potrebbe restare scritto con il saldo non
 * aggiornato.</li>
 * </ul>
 */
@Stateful
public class MovimentoController extends SqlSessionHandler implements IMovimentoController {
	private static final Logger log = LogManager.getLogger(MovimentoController.class);

	/**
	 * AUTONOMO - ESTRATTO CONTO: l'operatore vede TUTTI i movimenti, il cliente solo
	 * quelli dei PROPRI conti e solo se il conto e' ATTIVO. Il filtro sta qui e non nel
	 * browser, per la stessa ragione di {@link ContoController#getAllConti}: una lista
	 * che parte intera e viene scremata dal frontend e' leggibile da chiunque guardi la
	 * risposta - e qui viaggiano importi e causali. Sola lettura: nessun commit.
	 *
	 * I movimenti di un conto disattivato spariscono dalla vista del cliente insieme al
	 * conto: gli restano visibili all'operatore.
	 */
	public List<MovimentoResponseDTO> getAllMovimenti(String emailChiamante) throws BusinessException {
		log.debug("inizio metodo getAllMovimenti");
		try {
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(), emailChiamante.trim());
			if (AutorizzazioneValidator.verificaRuoloEAttivazione(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			// elenco NON filtrato dal repository: lo screma questa testa in base al ruolo
			List<Movimento> listaMovimenti = new MovimentoRepository().findAll(getSqlSession());
			List<MovimentoResponseDTO> movimentiTrovati = MovimentoConverter.convertiListaInResponse(listaMovimenti);
			if (AutorizzazioneValidator.isOperatore(utenteDaVerificare)) {
				return movimentiTrovati;
			} else {
				List<MovimentoResponseDTO> movimentiDelChiamante = new ArrayList<>();
				for (MovimentoResponseDTO movimento : movimentiTrovati) {
					// un movimento e' visibile se lo e' il suo CONTO: stessa regola con cui
					// ContoController screma i conti, e vive in un posto solo
					if (ContoValidation.isVisibileAlCliente(movimento.getConto(), utenteDaVerificare.getId())) {
						movimentiDelChiamante.add(movimento);
					}
				}
				log.debug("cliente {}: {} movimenti su {}", emailChiamante, movimentiDelChiamante.size(),
						movimentiTrovati.size());
				return movimentiDelChiamante;
			}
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
	 * AUTONOMO - DETTAGLIO: un movimento per id. Lo vede l'operatore (chiunque) o il
	 * cliente TITOLARE del conto movimentato (403 altrimenti); al cliente, come nella
	 * lista, il movimento di un conto disattivato resta precluso (409). Movimento
	 * inesistente -> 404 dal repository. Sola lettura: nessun commit.
	 */
	public MovimentoResponseDTO getMovimentoById(Integer id, String emailChiamante) throws BusinessException {
		log.debug("inizio metodo getMovimentoById, id={}", id);
		List<String> erroriValidazione = new ArrayList<>();
		try {
			// identifica PRIMA di caricare il movimento: a un non autorizzato non si rivela
			// se quell'id esiste (403, non 404)
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(), emailChiamante.trim());
			if (AutorizzazioneValidator.verificaRuoloEAttivazione(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			// carica l'aggregato (404 se non esiste), con conto (titolare+stato) e tipo,
			// per decidere autorizzazione e visibilita' PRIMA di convertire
			Movimento movimentoTrovato = new MovimentoRepository().findById(getSqlSession(), id);
			if (AutorizzazioneValidator.verificaAutorizzazioneRuolo(utenteDaVerificare,
					movimentoTrovato.getConto().getUtente().getId(), erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			if (AutorizzazioneValidator.isOperatore(utenteDaVerificare)) {
				log.debug("operatore {}: movimento visibile anche su conto disattivato", emailChiamante);
			} else {
				// il conto e' gia' stato riconosciuto come SUO: dirgli che e' disattivato
				// non rivela nulla che non sappia
				// lancia da sola (409) se il conto e' disattivato: niente isEmpty() qui
				ContoValidation.validaContoAttivo(movimentoTrovato.getConto(), erroriValidazione);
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
	 * REGISTRA il movimento (senza toccare il saldo): valida (strutturale + esistenza
	 * conto/tipo), converte, valorizza la dataMovimento (now(), decisa dal server),
	 * inserisce e RILEGGE l'aggregato. Ritorna l'entity Movimento con dentro conto (saldo
	 * attuale) e tipoTransazione (descrizione), cosi' la testa puo' far applicare il saldo
	 * al {@link ContoController}. NIENTE commit.
	 */
	public Movimento registra(SqlSession sessione, MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException {
		log.debug("inizio metodo registra, dto={}", richiestaMovimentoDTO);
		List<String> erroriValidazione = new ArrayList<>();
		try {
			// 1) validazione strutturale (idConto, idTipoTransazione, importo>0, causale):
			// lancia da sola, niente isEmpty() qui
			MovimentoValidation.validaMovimento(richiestaMovimentoDTO, erroriValidazione);
			// 2) validazione sostanziale: esistenza a DB di conto e tipoTransazione
			MovimentoValidation.validaSostanziale(richiestaMovimentoDTO, sessione, erroriValidazione);
			// 3) inserisco il movimento (scheletri conto/tipo con solo id); la data la decide il SERVER
			Movimento movimentoDaInserire = MovimentoConverter.convertiRichiestaInMovimento(richiestaMovimentoDTO);
			movimentoDaInserire.setDataMovimento(LocalDateTime.now());
			new MovimentoRepository().insert(sessione, movimentoDaInserire);
			// 4) rileggo l'aggregato: porta dentro conto (con saldo) e tipoTransazione (con descrizione)
			Movimento movimentoInserito = new MovimentoRepository().findById(sessione, movimentoDaInserire.getId());
			log.debug("registrato {}", movimentoInserito);
			return movimentoInserito;
		} catch (BusinessException eccezione) {
			log.error("errore di business in registra", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in registra", eccezione);
			throw new BusinessException("Errore durante la registrazione del movimento", eccezione);
		} finally {
			log.debug("uscita dal metodo registra");
		}
	}

	/**
	 * Carica l'aggregato Movimento per lo STORNO (delete): rilegge il movimento (404 se
	 * manca) con dentro conto (saldo) e tipoTransazione (descrizione), cosi' la testa puo'
	 * far calcolare al {@link ContoController} il saldo post-storno prima di eliminare.
	 */
	public Movimento caricaPerStorno(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo caricaPerStorno, id={}", id);
		try {
			Movimento movimento = new MovimentoRepository().findById(sessione, id);
			log.debug("caricato per storno {}", movimento);
			return movimento;
		} catch (BusinessException eccezione) {
			log.error("errore di business in caricaPerStorno", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in caricaPerStorno", eccezione);
			throw new BusinessException("Errore durante il caricamento del movimento per lo storno", eccezione);
		} finally {
			log.debug("uscita dal metodo caricaPerStorno");
		}
	}

	/**
	 * Elimina la riga del movimento (senza toccare il saldo): lo storno del saldo lo
	 * applica prima la testa (via {@link ContoController}), nella stessa transazione.
	 * NIENTE commit.
	 */
	public void rimuovi(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo rimuovi, id={}", id);
		try {
			new MovimentoRepository().delete(sessione, id);
			log.debug("rimosso movimento con id {}", id);
		} catch (BusinessException eccezione) {
			log.error("errore di business in rimuovi", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in rimuovi", eccezione);
			throw new BusinessException("Errore durante l'eliminazione del movimento", eccezione);
		} finally {
			log.debug("uscita dal metodo rimuovi");
		}
	}
}
