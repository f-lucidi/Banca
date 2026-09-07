package exolab.banca.controller;

import exolab.banca.controller.interfaces.IContoController;
import java.util.ArrayList;
import java.util.List;

import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.ContoConverter;
import exolab.banca.controller.policy.AutorizzazioneValidator;
import exolab.banca.controller.validations.ContoValidation;
import exolab.banca.controller.validations.UtenteValidation;
import exolab.banca.crud.ContoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.crud.UtenteRepository;
import exolab.banca.model.Conto;
import exolab.banca.model.Movimento;
import exolab.banca.model.Chiamante;
import exolab.banca.utility.constants.StatoCostanti;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.utils.CalcoloSaldo;

/**
 * Logica di business sui Conti (DTO al confine, conversione qui). TENTACOLO del
 * polipo, AUTONOMO sulle operazioni che riguardano il solo conto (elenco,
 * apertura, modifica, chiusura): quelle partono e finiscono qui, quindi la
 * sessione la gestisce lui e ContoApiImpl si inietta questo controller invece
 * della testa.
 *
 * Ospita anche la logica del SALDO, che INVECE e' sempre guidata dalla testa:
 * nelle operazioni sui Movimenti e' {@link CommonController} a registrare il
 * movimento e poi a chiedere qui di applicare l'effetto
 * ({@link #applicaMovimentoAlSaldo}), tutto sulla SUA sessione -> atomico, un
 * solo commit.
 *
 * Di qui la divisione, da non confondere:
 * <ul>
 * <li>AUTONOMI (senza SqlSession in firma, es. {@link #creaConto}): aprono la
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

	/** AUTONOMO: apertura conto, riservata all'operatore. Scrittura: commit qui. */
	public ContoResponseDTO creaConto(ContoRequestDTO richiestaContoDTO) throws BusinessException {
		log.debug("inizio metodo creaConto");
		try {
			// inizio validazioni
			// apertura conto riservata all'operatore: autenticazione + ADMIN, PRIMA di
			// begin()
			List<String> erroriAutorizzazione = new ArrayList<>();
			// identita' del chiamante (400) col validatore UNICO condiviso, PRIMA di
			// risolverla
			if (UtenteValidation.validaSintatticaIdentitaChiamante(richiestaContoDTO.getCodiceAccount(),
					richiestaContoDTO.getEmailChiamante(), erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriAutorizzazione));
			}
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					richiestaContoDTO.getCodiceAccount().trim(), richiestaContoDTO.getEmailChiamante().trim());
			if (AutorizzazioneValidator.verificaOperatore(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			begin();
			// validazione: strutturale (iban/intestatario/idUtente) + sostanziale
			// (esistenza
			// utente, e carta se valorizzata). Lanciano da sole, niente isEmpty() qui.
			List<String> erroriValidazione = new ArrayList<>();
			ContoValidation.validaConto(richiestaContoDTO, erroriValidazione);
			ContoValidation.validaSostanziale(richiestaContoDTO, getSqlSession(), erroriValidazione);
			// converto, inserisco e RICARICO. Il timestamp lo mette il DB (SYSTIMESTAMP nel
			// mapper), non il layer Java. FK inesistente / carta gia' associata ->
			// VIOLAZIONE_VINCOLO (409)
			Conto contoDaInserire = ContoConverter.convertiRichiestaInConto(richiestaContoDTO);
			// pre-check anti-duplicato: IBAN e' UNIQUE. Lo intercetto QUI per un messaggio
			// chiaro (409) invece della violazione di vincolo grezza dal repository. La UNIQUE
			// sul DB resta la rete di sicurezza contro le race (due insert sullo stesso IBAN).
			if (new ContoRepository().esisteConIban(getSqlSession(), contoDaInserire.getIban())) {
				throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "IBAN già esistente");
			}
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
			// modifica conto riservata all'operatore: autenticazione + ADMIN, PRIMA di
			// begin()
			List<String> erroriAutorizzazione = new ArrayList<>();
			// identita' del chiamante (400) col validatore UNICO condiviso, PRIMA di
			// risolverla
			if (UtenteValidation.validaSintatticaIdentitaChiamante(richiestaContoDTO.getCodiceAccount(),
					richiestaContoDTO.getEmailChiamante(), erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriAutorizzazione));
			}
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					richiestaContoDTO.getCodiceAccount().trim(), richiestaContoDTO.getEmailChiamante().trim());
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
			// converto e aggiorno; il timestamp (ogni update e' un'attivita') e il SALDO
			// non
			// li tocca il layer Java: il timestamp lo mette il DB (SYSTIMESTAMP nel
			// mapper),
			// il saldo resta fuori dall'update. Poi RICARICO. iban duplicato / carta gia'
			// associata -> VIOLAZIONE_VINCOLO (409)
			Conto contoDaAggiornare = ContoConverter.convertiRichiestaInConto(richiestaContoDTO);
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
	public void disattivaConto(Integer id, String codiceAccount, String emailChiamante) throws BusinessException {
		log.debug("inizio metodo disattivaConto, id={}", id);
		try {
			// chiusura conto riservata all'operatore: identita' (400) col validatore UNICO
			// condiviso, poi risoluzione e ruolo ADMIN, PRIMA di begin()
			List<String> erroriAutorizzazione = new ArrayList<>();
			if (UtenteValidation.validaSintatticaIdentitaChiamante(codiceAccount, emailChiamante, erroriAutorizzazione)
					.size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriAutorizzazione));
			}
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					codiceAccount.trim(), emailChiamante.trim());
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
	 * ({@code verificaPuoOperareSu}): al cliente i propri conti li da' gia'
	 * getDashboard, filtrati con isVisibileAlCliente. Aprire qui una seconda strada
	 * allo stesso dato significherebbe dover ricordare in due posti che al cliente
	 * i conti chiusi non si mostrano - e questo metodo non li filtra.
	 *
	 * L'esistenza dell'utente si verifica PRIMA di leggere i conti: senza, un id
	 * inesistente tornerebbe una lista vuota indistinguibile da "utente senza
	 * conti".
	 */
	public List<ContoResponseDTO> getContiByUtente(Integer idUtente, String codiceAccount, String emailChiamante)
			throws BusinessException {
		log.debug("inizio metodo getContiByUtente, idUtente={}", idUtente);
		try {
			// riservato all'operatore: SINTATTICA identita' (400, validatore UNICO
			// condiviso)
			// PRIMA del lookup - chiude anche il 500 latente (trim su null) - poi ruolo
			// ADMIN
			List<String> erroriAutorizzazione = new ArrayList<>();
			if (UtenteValidation.validaSintatticaIdentitaChiamante(codiceAccount, emailChiamante, erroriAutorizzazione)
					.size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", erroriAutorizzazione));
			}
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					codiceAccount.trim(), emailChiamante.trim());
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
		}
	}

	/**
	 * CROSS-ENTITA' (usato dall'orchestrazione del PAGAMENTO CON CARTA nella testa
	 * e dalla verifica del mandato): carica il Conto da ADDEBITARE a partire
	 * dall'id della carta. Se nessun conto e' associato a quella carta LANCIA
	 * EntitaNonTrovataException (404): a quel punto l'auth carta e' gia' passata,
	 * quindi il 404 non fa da oracolo. Ritorna l'ENTITY: al chiamante servono saldo
	 * (capienza) e stato del conto.
	 */
	public Conto caricaPerCarta(SqlSession sessione, Integer idCarta) throws BusinessException {
		log.debug("inizio metodo caricaPerCarta, idCarta={}", idCarta);
		try {
			Conto conto = new ContoRepository().findByIdCarta(sessione, idCarta);
			log.debug("caricato {}", conto);
			return conto;
		} catch (BusinessException eccezione) {
			log.error("errore di business in caricaPerCarta", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in caricaPerCarta", eccezione);
			throw new BusinessException("Errore durante il recupero del conto per carta", eccezione);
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
	 * CROSS-ENTITA' (usato dall'orchestrazione dei Movimenti nella testa): PREPARA
	 * il saldo del conto dopo il movimento, SENZA persistere. Verifica che il conto
	 * sia OPERATIVO (disattivato -> 409), calcola il nuovo saldo (fondi
	 * insufficienti -> 409) e lo scrive IN MEMORIA con {@code conto.setSaldo(...)}.
	 *
	 * Il {@code conto} arriva come PARAMETRO ed e' {@code movimento.getConto()}, la
	 * STESSA istanza che il movimento porta con se': mutando quell'aggregato in
	 * loco, la response costruita dal movimento (via convertiMovimentoInResponse)
	 * espone gia' il saldo nuovo, senza rileggere il conto. La scrittura IN MEMORIA
	 * non tocca il DB - la PERSISTENZA e' un passo a se': la testa chiama subito
	 * dopo {@link #aggiornaSaldo}, cosi' la scrittura sul repo e' esplicita
	 * nell'orchestrazione e non nascosta qui dentro.
	 *
	 * La regola del conto attivo sta QUI, e non nella testa: e' il tentacolo Conto
	 * a possedere l'aggregato e le sue regole, come ContoController.insert possiede
	 * ContoValidation.validaConto. NIENTE SqlSession in firma: guardia e calcolo
	 * non toccano il DB; la sessione serve solo alla scrittura, che ora fa la testa
	 * via {@link #aggiornaSaldo}.
	 */
	private void calcolaSaldoDopoMovimento(Conto conto, Movimento movimento) throws BusinessException {
		log.debug("inizio metodo calcolaSaldoDopoMovimento, idMovimento={}", movimento.getId());
		try {
			// guardia (409): lancia da se' se il conto e' disattivato
			ContoValidation.validaContoAttivo(conto);
			Double nuovoSaldo = calcoloSaldo.saldoDopoApplicazione(conto.getSaldo(), movimento.getImporto(),
					movimento.getTipoTransazione().getDescrizione());
			conto.setSaldo(nuovoSaldo);
			log.debug("saldo calcolato in memoria, nuovoSaldo={}", nuovoSaldo);
		} catch (BusinessException eccezione) {
			log.error("errore di business in calcolaSaldoDopoMovimento", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in calcolaSaldoDopoMovimento", eccezione);
			throw new BusinessException("Errore durante l'applicazione del movimento al saldo", eccezione);
		} finally {
			log.debug("uscita dal metodo calcolaSaldoDopoMovimento");
		}
	}

	/**
	 * INTERNO: scrive il SOLO saldo del conto (il timestamp lo mette il DB via
	 * SYSTIMESTAMP nel mapper aggiornaSaldo). Sulla sessione di chi chiama, NIENTE
	 * commit: sta nella transazione del movimento.
	 *
	 * Wrapper SOTTILE del repository, gemello di {@link #aggiornaStatoPerUtente}:
	 * esiste per dare un nome alla scrittura del saldo, cosi' la chiamata al repo
	 * e' un metodo NOMINATO del tentacolo invece di un
	 * {@code new ContoRepository()} annidato dentro
	 * {@link #calcolaSaldoDopoMovimento}. Cosi' la testa (Common) legge
	 * l'operazione sul repo senza scendere nello stack dei metodi.
	 */
	private void aggiornaSaldo(SqlSession sessione, Conto conto) throws BusinessException {
		log.debug("inizio metodo aggiornaSaldo, idConto={}", conto.getId());
		try {
			new ContoRepository().aggiornaSaldo(sessione, conto);
			log.debug("saldo del conto {} aggiornato", conto.getId());
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaSaldo", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaSaldo", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento del saldo del conto", eccezione);
		} finally {
			log.debug("uscita dal metodo aggiornaSaldo");
		}
	}

	/**
	 * CROSS-ENTITA' (usato dall'orchestrazione dei Movimenti nella testa): applica
	 * l'effetto di un movimento sul saldo del conto in UN passo solo - prepara il
	 * nuovo saldo IN MEMORIA ({@link #calcolaSaldoDopoMovimento}: conto attivo 409
	 * + fondi insufficienti 409) e poi lo PERSISTE ({@link #aggiornaSaldo}).
	 * Riunisce i due passi che la testa (Common) chiamava in fila, cosi' l'ordine
	 * calcola->persiste resta dentro il tentacolo che possiede il saldo. INTERNO:
	 * lavora sulla sessione di CHI chiama, NIENTE begin()/commit() ne
	 * getSqlSession() - i due passi restano nella transazione del movimento ->
	 * atomico.
	 *
	 * Il {@code conto} lo passa il chiamante (e' {@code movimento.getConto()}, la
	 * STESSA istanza che il movimento porta con se'): il nuovo saldo si scrive su
	 * quell'aggregato, cosi' la response costruita dal movimento mostra il saldo
	 * aggiornato senza una rilettura.
	 */
	public void applicaMovimentoAlSaldo(SqlSession sessione, Conto conto, Movimento movimento)
			throws BusinessException {
		log.debug("inizio metodo applicaMovimentoAlSaldo, idMovimento={}", movimento.getId());
		try {
			// valida (conto attivo) e calcola il nuovo saldo IN MEMORIA
			calcolaSaldoDopoMovimento(conto, movimento);
			// persiste il saldo sulla sessione della testa
			aggiornaSaldo(sessione, conto);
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
	 * CROSS-ENTITA' (usato dal RIACCREDITO R1 in fase 2 del pagamento carta OTP):
	 * STORNA l'effetto di un movimento sul saldo del conto - l'inverso di
	 * {@link #applicaMovimentoAlSaldo}. Calcola il nuovo saldo IN MEMORIA (effetto
	 * inverso via {@link CalcoloSaldo#saldoDopoStorno}) e lo PERSISTE riusando
	 * {@link #aggiornaSaldo}. INTERNO: lavora sulla sessione di CHI chiama, NIENTE
	 * begin()/commit() ne getSqlSession() - resta nella transazione del chiamante.
	 *
	 * Un solo metodo (niente split calcolo/persistenza come nell'applica): qui non
	 * c'e' la guardia sul conto attivo - un riaccredito deve passare anche su un
	 * conto disattivato nel frattempo, altrimenti i soldi resterebbero intrappolati
	 * - e lo storno di un addebito somma denaro, quindi la guardia sul sotto-zero
	 * non scatta mai. Restava solo una riga di calcolo, non vale un helper a se'.
	 */
	public void stornaMovimentoDalSaldo(SqlSession sessione, Conto conto, Movimento movimento)
			throws BusinessException {
		log.debug("inizio metodo stornaMovimentoDalSaldo, idMovimento={}", movimento.getId());
		try {
			Double nuovoSaldo = calcoloSaldo.saldoDopoStorno(conto.getSaldo(), movimento.getImporto(),
					movimento.getTipoTransazione().getDescrizione());
			conto.setSaldo(nuovoSaldo);
			aggiornaSaldo(sessione, conto);
			log.debug("saldo stornato e persistito, nuovoSaldo={}", nuovoSaldo);
		} catch (BusinessException eccezione) {
			log.error("errore di business in stornaMovimentoDalSaldo", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in stornaMovimentoDalSaldo", eccezione);
			throw new BusinessException("Errore durante lo storno del movimento dal saldo", eccezione);
		}
	}

}
