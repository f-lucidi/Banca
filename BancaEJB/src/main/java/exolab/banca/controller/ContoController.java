package exolab.banca.controller;

import exolab.banca.controller.interfaces.IContoController;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.ContoConverter;
import exolab.banca.controller.policy.AutorizzazioneValidator;
import exolab.banca.controller.validations.ContoValidation;
import exolab.banca.crud.ContoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.crud.UtenteRepository;
import exolab.banca.model.Conto;
import exolab.banca.model.Movimento;
import exolab.banca.model.Utente;
import exolab.banca.utility.calcolo.CalcoloSaldo;
import exolab.banca.utility.constants.StatoCostanti;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Logica di business sui Conti (DTO al confine, conversione qui). TENTACOLO del
 * polipo, AUTONOMO sulle operazioni che riguardano il solo conto (elenco,
 * apertura, modifica, chiusura): quelle partono e finiscono qui, quindi la
 * sessione la gestisce lui e ContoApiImpl si inietta questo controller invece
 * della testa.
 *
 * Ospita anche la logica del SALDO, che INVECE e' sempre guidata dalla testa:
 * nelle operazioni sui Movimenti e' {@link CommonController} a registrare il
 * movimento e poi a chiedere qui di applicare/stornare l'effetto
 * ({@link #applicaMovimentoAlSaldo} / {@link #stornaMovimentoDalSaldo}), tutto
 * sulla SUA sessione -> atomico, un solo commit.
 *
 * Di qui la divisione, da non confondere:
 * <ul>
 * <li>AUTONOMI (senza SqlSession in firma, es. {@link #getAllConti}): aprono la
 * PROPRIA sessione (begin() in scrittura, getSqlSession() in sola lettura),
 * committano in scrittura, chiudono nel finally;</li>
 * <li>INTERNI (con SqlSession come PRIMO parametro, es.
 * {@link #applicaMovimentoAlSaldo}): lavorano sulla sessione di CHI li chiama.
 * NON devono MAI usare getSqlSession(): aprirebbero una seconda transazione e
 * il movimento potrebbe restare scritto con il saldo non aggiornato.</li>
 * </ul>
 */
//@Stateful sull'interfaccia non basta: è un'annotazione bean-defining, 
//cioè risponde alla domanda "questa classe deve diventare un bean?" — e un'interfaccia non è una classe istanziabile, 
//quindi la domanda non si applica. Il container la ignora e logga WFLYEJB0118.

@Stateful
public class ContoController extends SqlSessionHandler implements IContoController {
	private static final Logger log = LogManager.getLogger(ContoController.class);

	// helper di calcolo del saldo: applica/storna il delta con la guardia sui fondi
	private final CalcoloSaldo calcoloSaldo = new CalcoloSaldo();

	/**
	 * AUTONOMO: l'operatore vede TUTTI i conti (disattivati inclusi, con lo stato
	 * nella response perche' ci disegni sopra il flag); il cliente solo i PROPRI e
	 * solo se ATTIVI. Il filtro sta qui e non nel browser: prima la lista partiva
	 * intera e la scremava il frontend, cioe' chiunque guardasse la risposta vedeva
	 * i conti (e i saldi) di tutti. Sola lettura: nessun commit.
	 *
	 * NB: nascondere qui il conto disattivato e' cosmetica, non sicurezza - il
	 * cliente conosce l'id del proprio conto e potrebbe chiamare lo stesso le
	 * operazioni. Il blocco vero e' in {@link CommonController}, sui movimenti.
	 */
	public List<ContoResponseDTO> getAllConti(String emailChiamante) throws BusinessException {
		log.debug("inizio metodo getAllConti");
		try {
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(), emailChiamante.trim());
			if (AutorizzazioneValidator.verificaRuoloEAttivazione(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			List<ContoResponseDTO> contiTrovati = findAll(getSqlSession());
			if (AutorizzazioneValidator.isOperatore(utenteDaVerificare)) {
				return contiTrovati;
			} else {
				List<ContoResponseDTO> contiDelChiamante = new ArrayList<>();
				for (ContoResponseDTO conto : contiTrovati) {
					// la regola "e' suo ED e' attivo" sta in ContoValidation: la stessa
					// che MovimentoController applica ai movimenti
					if (ContoValidation.isVisibileAlCliente(conto, utenteDaVerificare.getId())) {
						contiDelChiamante.add(conto);
					}
				}
				log.debug("cliente {}: {} conti attivi su {}", emailChiamante, contiDelChiamante.size(),
						contiTrovati.size());
				return contiDelChiamante;
			}
		} catch (BusinessException eccezione) {
			log.error("errore di business in getAllConti", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getAllConti", eccezione);
			throw new BusinessException("Errore durante l'operazione getAllConti", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getAllConti");
		}
	}

	/** AUTONOMO: apertura conto, riservata all'operatore. Scrittura: commit qui. */
	public ContoResponseDTO creaConto(ContoRequestDTO richiestaContoDTO) throws BusinessException {
		log.debug("inizio metodo creaConto");
		try {
			// inizio validazioni
			// apertura conto riservata all'operatore: autenticazione + ADMIN, PRIMA di begin()
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(),
					richiestaContoDTO.getEmailChiamante().trim());
			if (AutorizzazioneValidator.verificaOperatore(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			begin();
			// validazione: strutturale (iban/intestatario/idUtente) + sostanziale (esistenza
			// utente, e carta se valorizzata). Lanciano da sole, niente isEmpty() qui.
			List<String> erroriValidazione = new ArrayList<>();
			ContoValidation.validaConto(richiestaContoDTO, erroriValidazione);
			ContoValidation.validaSostanziale(richiestaContoDTO, getSqlSession(), erroriValidazione);
			// converto, timestamp deciso dal server (create = prima attivita'), inserisco e
			// RICARICO. FK inesistente / carta gia' associata -> VIOLAZIONE_VINCOLO (409)
			Conto contoDaInserire = ContoConverter.convertiRichiestaInConto(richiestaContoDTO);
			contoDaInserire.setDataUltimoAggiornamento(LocalDateTime.now());
			new ContoRepository().insert(getSqlSession(), contoDaInserire);
			Conto contoRicaricato = new ContoRepository().findById(getSqlSession(), contoDaInserire.getId());
			ContoResponseDTO contoInserito = ContoConverter.convertiContoInResponse(contoRicaricato);
			commit();
			return contoInserito;
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaConto, eseguo rollback", eccezione);
			rollbackSeAttiva("creaConto");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaConto, eseguo rollback", eccezione);
			rollbackSeAttiva("creaConto");
			throw new BusinessException("Errore durante l'operazione creaConto", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaConto");
		}
	}

	/** AUTONOMO: modifica conto, riservata all'operatore. Scrittura: commit qui. */
	public ContoResponseDTO aggiornaConto(ContoRequestDTO richiestaContoDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaConto");
		List<String> erroriValidazione = new ArrayList<>();
		try {
			// modifica conto riservata all'operatore: autenticazione + ADMIN, PRIMA di begin()
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(),
					richiestaContoDTO.getEmailChiamante().trim());
			if (AutorizzazioneValidator.verificaOperatore(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			begin();
			// validazione: strutturale (id + campi) + sostanziale (utente/carta). Lanciano
			// da sole, niente isEmpty() qui.
			ContoValidation.validaContoUpdate(richiestaContoDTO, erroriValidazione);
			ContoValidation.validaSostanziale(richiestaContoDTO, getSqlSession(), erroriValidazione);
			// esistenza: se manca lancia EntitaNonTrovataException prima di aggiornare
			new ContoRepository().findById(getSqlSession(), richiestaContoDTO.getId());
			// converto, aggiorno il timestamp (ogni update e' un'attivita') e aggiorno; il
			// SALDO non lo tocca il mapper. Poi RICARICO. iban duplicato / carta gia'
			// associata -> VIOLAZIONE_VINCOLO (409)
			Conto contoDaAggiornare = ContoConverter.convertiRichiestaInConto(richiestaContoDTO);
			contoDaAggiornare.setDataUltimoAggiornamento(LocalDateTime.now());
			new ContoRepository().update(getSqlSession(), contoDaAggiornare);
			Conto contoRicaricato = new ContoRepository().findById(getSqlSession(), richiestaContoDTO.getId());
			ContoResponseDTO contoAggiornato = ContoConverter.convertiContoInResponse(contoRicaricato);
			commit();
			return contoAggiornato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaConto, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaConto");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaConto, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaConto");
			throw new BusinessException("Errore durante l'operazione aggiornaConto", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo aggiornaConto");
		}
	}

	/**
	 * AUTONOMO: chiusura conto, riservata all'operatore. Scrittura: commit qui.
	 *
	 * Non cancella piu' la riga: DISATTIVA (stato 2). La DELETE fisica era di fatto
	 * inservibile - un conto con anche un solo movimento la fa esplodere sulla FK
	 * (409) - e avrebbe portato via lo storico. Il conto disattivato sparisce dalla
	 * vista del cliente e non accetta piu' movimenti; l'operatore continua a
	 * vederlo.
	 */
	public void disattivaConto(Integer id, String emailChiamante) throws BusinessException {
		log.debug("inizio metodo disattivaConto, id={}", id);
		try {
			// chiusura conto riservata all'operatore: autenticazione + ADMIN, PRIMA di begin()
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(), emailChiamante.trim());
			if (AutorizzazioneValidator.verificaOperatore(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			begin();
			// esistenza: se manca lancia EntitaNonTrovataException prima di toccare il DB.
			// Poi DISATTIVA (scrive il solo ID_STATO), non cancella: preserva lo storico
			new ContoRepository().findById(getSqlSession(), id);
			new ContoRepository().aggiornaStato(getSqlSession(), id, StatoCostanti.DISATTIVATO);
			commit();
		} catch (BusinessException eccezione) {
			log.error("errore di business in disattivaConto, eseguo rollback", eccezione);
			rollbackSeAttiva("disattivaConto");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in disattivaConto, eseguo rollback", eccezione);
			rollbackSeAttiva("disattivaConto");
			throw new BusinessException("Errore durante l'operazione disattivaConto", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo disattivaConto");
		}
	}

	/**
	 * AUTONOMO: i conti di UN utente, chiusi compresi. Riservato all'OPERATORE.
	 * Sola lettura: nessun commit.
	 *
	 * Nasce per la dashboard, che al mount non carica piu' nessun conto: della riga
	 * utente basta il conteggio, e questi arrivano quando l'operatore la espande.
	 *
	 * solo operatore ({@code isOperatore}) e NON operatore-o-titolare
	 * ({@code verificaPuoOperareSu}): al cliente i propri conti li da' gia' getDashboard, filtrati con
	 * isVisibileAlCliente. Aprire qui una seconda strada allo stesso dato
	 * significherebbe dover ricordare in due posti che al cliente i conti chiusi
	 * non si mostrano - e questo metodo non li filtra.
	 *
	 * L'esistenza dell'utente si verifica PRIMA di leggere i conti: senza, un id
	 * inesistente tornerebbe una lista vuota indistinguibile da "utente senza
	 * conti".
	 */
	public List<ContoResponseDTO> getContiByUtente(Integer idUtente, String emailChiamante) throws BusinessException {
		log.debug("inizio metodo getContiByUtente, idUtente={}", idUtente);
		try {
			// riservato all'operatore: autenticazione + ruolo ADMIN
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(), emailChiamante.trim());
			if (AutorizzazioneValidator.verificaOperatore(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			// 404 se l'utente non esiste, invece di una lista vuota che mente
			new UtenteRepository().findById(getSqlSession(), idUtente);
			List<Conto> listaConti = new ContoRepository().findByUtente(getSqlSession(), idUtente);
			log.debug("trovati {} conti per l'utente {}", listaConti.size(), idUtente);
			return ContoConverter.convertiListaInResponse(listaConti);
		} catch (BusinessException eccezione) {
			log.error("errore di business in getContiByUtente", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getContiByUtente", eccezione);
			throw new BusinessException("Errore durante l'operazione getContiByUtente", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getContiByUtente");
		}
	}

	/** INTERNO: sessione di chi chiama. */
	public List<ContoResponseDTO> findAll(SqlSession sessione) throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<Conto> listaConti = new ContoRepository().findAll(sessione);
			log.debug("trovati {}", listaConti);
			return ContoConverter.convertiListaInResponse(listaConti);
		} catch (BusinessException eccezione) {
			log.error("errore di business in findAll", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findAll", eccezione);
			throw new BusinessException("Errore durante il recupero dei conti", eccezione);
		} finally {
			log.debug("uscita dal metodo findAll");
		}
	}

	/**
	 * CROSS-ENTITA' (usato dall'orchestrazione del BONIFICO nella testa): carica
	 * l'aggregato Conto del MITTENTE per id (404 se non esiste - qualcuno potrebbe
	 * averlo chiuso mentre l'ordine partiva). Ritorna l'ENTITY, non il DTO: alla
	 * testa serve il saldo per la verifica di capienza.
	 */
	public Conto caricaPerId(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo caricaPerId, id={}", id);
		try {
			Conto conto = new ContoRepository().findById(sessione, id);
			log.debug("caricato {}", conto);
			return conto;
		} catch (BusinessException eccezione) {
			log.error("errore di business in caricaPerId", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in caricaPerId", eccezione);
			throw new BusinessException("Errore durante il recupero del conto", eccezione);
		} finally {
			log.debug("uscita dal metodo caricaPerId");
		}
	}

	/**
	 * CROSS-ENTITA' (usato dall'orchestrazione del BONIFICO nella testa): carica
	 * l'aggregato Conto del DESTINATARIO per IBAN (404 se l'IBAN non corrisponde a
	 * nessun conto). Ritorna l'ENTITY per lo stesso motivo di {@link #caricaPerId}.
	 */
	public Conto caricaPerIban(SqlSession sessione, String iban) throws BusinessException {
		log.debug("inizio metodo caricaPerIban, iban={}", iban);
		try {
			Conto conto = new ContoRepository().findByIban(sessione, iban);
			log.debug("caricato {}", conto);
			return conto;
		} catch (BusinessException eccezione) {
			log.error("errore di business in caricaPerIban", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in caricaPerIban", eccezione);
			throw new BusinessException("Errore durante il recupero del conto per IBAN", eccezione);
		} finally {
			log.debug("uscita dal metodo caricaPerIban");
		}
	}

	/**
	 * INTERNO (cascata da disattivaUtente/riattivaUtente nella testa): porta TUTTI
	 * i conti di un utente allo stato indicato, con un solo UPDATE. Sulla sessione
	 * di chi chiama, NIENTE commit: sta nella stessa transazione dell'utente.
	 */
	public void aggiornaStatoPerUtente(SqlSession sessione, Integer idUtente, Integer idStato)
			throws BusinessException {
		log.debug("inizio metodo aggiornaStatoPerUtente, idUtente={}, idStato={}", idUtente, idStato);
		try {
			new ContoRepository().aggiornaStatoPerUtente(sessione, idUtente, idStato);
			log.debug("conti dell'utente {} portati allo stato {}", idUtente, idStato);
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaStatoPerUtente", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaStatoPerUtente", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dello stato dei conti dell'utente", eccezione);
		} finally {
			log.debug("uscita dal metodo aggiornaStatoPerUtente");
		}
	}

	/**
	 * CROSS-ENTITA' (usato dall'orchestrazione dei Movimenti nella testa): APPLICA
	 * l'effetto del movimento sul saldo del suo conto. Verifica che il conto sia
	 * OPERATIVO (disattivato -> 409), calcola il nuovo saldo (fondi insufficienti
	 * -> 409), lo scrive nell'aggregato in memoria (cosi' la response mostra il
	 * saldo nuovo) e aggiorna saldo+timestamp del conto. NIENTE commit: lo fa la
	 * testa.
	 *
	 * La regola del conto attivo sta QUI, e non nella testa, perche' questo e' uno
	 * dei due soli metodi da cui passa ogni scrittura del saldo: e' il tentacolo
	 * Conto a possedere l'aggregato e le sue regole, come ContoController.insert
	 * possiede ContoValidation.validaConto. La testa orchestra e non deve
	 * ricordarsi nulla: un'orchestrazione futura che muova un saldo trova la
	 * guardia gia' qui.
	 */
	public void applicaMovimentoAlSaldo(SqlSession sessione, Movimento movimento) throws BusinessException {
		log.debug("inizio metodo applicaMovimentoAlSaldo, idMovimento={}", movimento.getId());
		List<String> erroriValidazione = new ArrayList<>();
		try {
			Conto conto = movimento.getConto();
			// lancia da sola (409) se il conto e' disattivato: niente isEmpty() qui
			ContoValidation.validaContoAttivo(conto, erroriValidazione);
			Double nuovoSaldo = calcoloSaldo.saldoDopoApplicazione(conto.getSaldo(), movimento.getImporto(),
					movimento.getTipoTransazione().getDescrizione());
			conto.setSaldo(nuovoSaldo);
			conto.setDataUltimoAggiornamento(LocalDateTime.now());
			new ContoRepository().aggiornaSaldo(sessione, conto);
			log.debug("saldo applicato, nuovoSaldo={}", nuovoSaldo);
		} catch (BusinessException eccezione) {
			log.error("errore di business in applicaMovimentoAlSaldo", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in applicaMovimentoAlSaldo", eccezione);
			throw new BusinessException("Errore durante l'applicazione del movimento al saldo", eccezione);
		} finally {
			log.debug("uscita dal metodo applicaMovimentoAlSaldo");
		}
	}

	/**
	 * CROSS-ENTITA' (usato dall'orchestrazione dei Movimenti nella testa): STORNA
	 * l'effetto del movimento sul saldo (rimette il delta) prima di eliminarlo.
	 * Verifica che il conto sia OPERATIVO (disattivato -> 409, niente
	 * eliminazione), calcola il saldo post-storno (sotto zero -> 409) e aggiorna
	 * saldo+timestamp del conto. NIENTE commit: lo fa la testa.
	 *
	 * L'altro dei due metodi che scrivono il saldo, quindi l'altra meta' della
	 * guardia: anche uno storno e' movimento, e un conto chiuso non si muove
	 * nemmeno per correggere. Vedi {@link #applicaMovimentoAlSaldo}.
	 */
	public void stornaMovimentoDalSaldo(SqlSession sessione, Movimento movimento) throws BusinessException {
		log.debug("inizio metodo stornaMovimentoDalSaldo, idMovimento={}", movimento.getId());
		List<String> erroriValidazione = new ArrayList<>();
		try {
			Conto conto = movimento.getConto();
			// lancia da sola (409) se il conto e' disattivato: niente isEmpty() qui
			ContoValidation.validaContoAttivo(conto, erroriValidazione);
			Double nuovoSaldo = calcoloSaldo.saldoDopoStorno(conto.getSaldo(), movimento.getImporto(),
					movimento.getTipoTransazione().getDescrizione());
			conto.setSaldo(nuovoSaldo);
			conto.setDataUltimoAggiornamento(LocalDateTime.now());
			new ContoRepository().aggiornaSaldo(sessione, conto);
			log.debug("saldo stornato, nuovoSaldo={}", nuovoSaldo);
		} catch (BusinessException eccezione) {
			log.error("errore di business in stornaMovimentoDalSaldo", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in stornaMovimentoDalSaldo", eccezione);
			throw new BusinessException("Errore durante lo storno del movimento dal saldo", eccezione);
		} finally {
			log.debug("uscita dal metodo stornaMovimentoDalSaldo");
		}
	}
}
