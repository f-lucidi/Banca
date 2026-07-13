package exolab.banca.controller;

import java.util.List;

import javax.ejb.EJB;
import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.MovimentoConverter;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Movimento;
import exolab.banca.model.Ruolo;
import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.dto.CartaRequestDTO;
import exolab.banca.utility.dto.CartaResponseDTO;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * TESTA del polipo: unico EJB chiamato dagli endpoint.
 *
 * POSSIEDE la SqlSession (il "persistence context") e la transazione: la apre
 * ({@code getSqlSession()}), la CONDIVIDE con i tentacoli che servono
 * ({@code impostaSessione(...)}), poi committa e chiude LEI ({@code commit()} /
 * {@code chiudiInSicurezza()} nel finally). I tentacoli - iniettati via @EJB, tutti
 * @Stateful - contengono solo la logica di dominio e lavorano sulla STESSA sessione
 * della testa: cosi' le operazioni cross-controller (creaMovimento, bonifico) restano
 * ATOMICHE con un solo commit.
 *
 * La cerimonia transazionale e' ripetuta in ogni metodo (lettura: nessun commit;
 * scrittura: commit, rollback nel catch): niente template ne' interfacce funzionali,
 * ogni operazione e' leggibile dall'alto in basso.
 */
@Stateful
public class CommonController extends SqlSessionHandler {
	private static final Logger log = LogManager.getLogger(CommonController.class);

	@EJB
	private RuoloController ruoloController;
	@EJB
	private TipoTransazioneController tipoTransazioneController;
	@EJB
	private CartaController cartaController;
	@EJB
	private UtenteController utenteController;
	@EJB
	private ContoController contoController;
	@EJB
	private MovimentoController movimentoController;

	// ═══════════════════════════════════════════ RUOLO ═══════════════════════════════════════════

	public List<Ruolo> getAllRuoli() throws BusinessException {
		log.debug("inizio metodo getAllRuoli");
		SqlSession sessione = getSqlSession();
		try {
			ruoloController.impostaSessione(sessione);
			return ruoloController.findAll();
		} catch (BusinessException eccezione) {
			log.error("errore di business in getAllRuoli", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getAllRuoli", eccezione);
			throw new BusinessException("Errore durante l'operazione getAllRuoli", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getAllRuoli");
		}
	}

	public Ruolo getRuolo(Integer id) throws BusinessException {
		log.debug("inizio metodo getRuolo, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			ruoloController.impostaSessione(sessione);
			return ruoloController.findById(id);
		} catch (BusinessException eccezione) {
			log.error("errore di business in getRuolo", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getRuolo", eccezione);
			throw new BusinessException("Errore durante l'operazione getRuolo", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getRuolo");
		}
	}

	public Ruolo creaRuolo(Ruolo ruolo) throws BusinessException {
		log.debug("inizio metodo creaRuolo");
		SqlSession sessione = getSqlSession();
		try {
			ruoloController.impostaSessione(sessione);
			Ruolo ruoloInserito = ruoloController.insert(ruolo);
			commit();
			return ruoloInserito;
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaRuolo, eseguo rollback", eccezione);
			rollbackSeAttiva("creaRuolo");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaRuolo, eseguo rollback", eccezione);
			rollbackSeAttiva("creaRuolo");
			throw new BusinessException("Errore durante l'operazione creaRuolo", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaRuolo");
		}
	}

	public Ruolo aggiornaRuolo(Ruolo ruolo) throws BusinessException {
		log.debug("inizio metodo aggiornaRuolo");
		SqlSession sessione = getSqlSession();
		try {
			ruoloController.impostaSessione(sessione);
			Ruolo ruoloAggiornato = ruoloController.update(ruolo);
			commit();
			return ruoloAggiornato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaRuolo, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaRuolo");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaRuolo, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaRuolo");
			throw new BusinessException("Errore durante l'operazione aggiornaRuolo", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo aggiornaRuolo");
		}
	}

	public void eliminaRuolo(Integer id) throws BusinessException {
		log.debug("inizio metodo eliminaRuolo, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			ruoloController.impostaSessione(sessione);
			ruoloController.delete(id);
			commit();
		} catch (BusinessException eccezione) {
			log.error("errore di business in eliminaRuolo, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaRuolo");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eliminaRuolo, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaRuolo");
			throw new BusinessException("Errore durante l'operazione eliminaRuolo", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eliminaRuolo");
		}
	}

	// ══════════════════════════════════════ TIPO TRANSAZIONE ══════════════════════════════════════

	public List<TipoTransazione> getAllTipiTransazione() throws BusinessException {
		log.debug("inizio metodo getAllTipiTransazione");
		SqlSession sessione = getSqlSession();
		try {
			tipoTransazioneController.impostaSessione(sessione);
			return tipoTransazioneController.findAll();
		} catch (BusinessException eccezione) {
			log.error("errore di business in getAllTipiTransazione", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getAllTipiTransazione", eccezione);
			throw new BusinessException("Errore durante l'operazione getAllTipiTransazione", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getAllTipiTransazione");
		}
	}

	public TipoTransazione getTipoTransazione(Integer id) throws BusinessException {
		log.debug("inizio metodo getTipoTransazione, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			tipoTransazioneController.impostaSessione(sessione);
			return tipoTransazioneController.findById(id);
		} catch (BusinessException eccezione) {
			log.error("errore di business in getTipoTransazione", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getTipoTransazione", eccezione);
			throw new BusinessException("Errore durante l'operazione getTipoTransazione", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getTipoTransazione");
		}
	}

	public TipoTransazione creaTipoTransazione(TipoTransazione tipoTransazione) throws BusinessException {
		log.debug("inizio metodo creaTipoTransazione");
		SqlSession sessione = getSqlSession();
		try {
			tipoTransazioneController.impostaSessione(sessione);
			TipoTransazione tipoInserito = tipoTransazioneController.insert(tipoTransazione);
			commit();
			return tipoInserito;
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaTipoTransazione, eseguo rollback", eccezione);
			rollbackSeAttiva("creaTipoTransazione");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaTipoTransazione, eseguo rollback", eccezione);
			rollbackSeAttiva("creaTipoTransazione");
			throw new BusinessException("Errore durante l'operazione creaTipoTransazione", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaTipoTransazione");
		}
	}

	public TipoTransazione aggiornaTipoTransazione(TipoTransazione tipoTransazione) throws BusinessException {
		log.debug("inizio metodo aggiornaTipoTransazione");
		SqlSession sessione = getSqlSession();
		try {
			tipoTransazioneController.impostaSessione(sessione);
			TipoTransazione tipoAggiornato = tipoTransazioneController.update(tipoTransazione);
			commit();
			return tipoAggiornato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaTipoTransazione, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaTipoTransazione");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaTipoTransazione, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaTipoTransazione");
			throw new BusinessException("Errore durante l'operazione aggiornaTipoTransazione", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo aggiornaTipoTransazione");
		}
	}

	public void eliminaTipoTransazione(Integer id) throws BusinessException {
		log.debug("inizio metodo eliminaTipoTransazione, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			tipoTransazioneController.impostaSessione(sessione);
			tipoTransazioneController.delete(id);
			commit();
		} catch (BusinessException eccezione) {
			log.error("errore di business in eliminaTipoTransazione, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaTipoTransazione");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eliminaTipoTransazione, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaTipoTransazione");
			throw new BusinessException("Errore durante l'operazione eliminaTipoTransazione", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eliminaTipoTransazione");
		}
	}

	// ═══════════════════════════════════════════ CARTA ═══════════════════════════════════════════

	public List<CartaResponseDTO> getAllCarte() throws BusinessException {
		log.debug("inizio metodo getAllCarte");
		SqlSession sessione = getSqlSession();
		try {
			cartaController.impostaSessione(sessione);
			return cartaController.findAll();
		} catch (BusinessException eccezione) {
			log.error("errore di business in getAllCarte", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getAllCarte", eccezione);
			throw new BusinessException("Errore durante l'operazione getAllCarte", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getAllCarte");
		}
	}

	public CartaResponseDTO getCarta(Integer id) throws BusinessException {
		log.debug("inizio metodo getCarta, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			cartaController.impostaSessione(sessione);
			return cartaController.findById(id);
		} catch (BusinessException eccezione) {
			log.error("errore di business in getCarta", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getCarta", eccezione);
			throw new BusinessException("Errore durante l'operazione getCarta", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getCarta");
		}
	}

	public CartaResponseDTO creaCarta(CartaRequestDTO richiestaCartaDTO) throws BusinessException {
		log.debug("inizio metodo creaCarta");
		SqlSession sessione = getSqlSession();
		try {
			cartaController.impostaSessione(sessione);
			CartaResponseDTO cartaInserita = cartaController.insert(richiestaCartaDTO);
			commit();
			return cartaInserita;
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("creaCarta");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("creaCarta");
			throw new BusinessException("Errore durante l'operazione creaCarta", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaCarta");
		}
	}

	public CartaResponseDTO aggiornaCarta(CartaRequestDTO richiestaCartaDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaCarta");
		SqlSession sessione = getSqlSession();
		try {
			cartaController.impostaSessione(sessione);
			CartaResponseDTO cartaAggiornata = cartaController.update(richiestaCartaDTO);
			commit();
			return cartaAggiornata;
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaCarta");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaCarta");
			throw new BusinessException("Errore durante l'operazione aggiornaCarta", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo aggiornaCarta");
		}
	}

	public void eliminaCarta(Integer id) throws BusinessException {
		log.debug("inizio metodo eliminaCarta, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			cartaController.impostaSessione(sessione);
			cartaController.delete(id);
			commit();
		} catch (BusinessException eccezione) {
			log.error("errore di business in eliminaCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaCarta");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eliminaCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaCarta");
			throw new BusinessException("Errore durante l'operazione eliminaCarta", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eliminaCarta");
		}
	}

	// ═══════════════════════════════════════════ UTENTE ══════════════════════════════════════════

	public List<UtenteResponseDTO> getAllUtenti() throws BusinessException {
		log.debug("inizio metodo getAllUtenti");
		SqlSession sessione = getSqlSession();
		try {
			utenteController.impostaSessione(sessione);
			return utenteController.findAll();
		} catch (BusinessException eccezione) {
			log.error("errore di business in getAllUtenti", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getAllUtenti", eccezione);
			throw new BusinessException("Errore durante l'operazione getAllUtenti", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getAllUtenti");
		}
	}

	public UtenteResponseDTO getUtente(Integer id) throws BusinessException {
		log.debug("inizio metodo getUtente, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			utenteController.impostaSessione(sessione);
			return utenteController.findById(id);
		} catch (BusinessException eccezione) {
			log.error("errore di business in getUtente", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getUtente", eccezione);
			throw new BusinessException("Errore durante l'operazione getUtente", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getUtente");
		}
	}

	public UtenteResponseDTO login(String email, String password) throws BusinessException {
		log.debug("inizio metodo login, email={}", email);
		SqlSession sessione = getSqlSession();
		try {
			utenteController.impostaSessione(sessione);
			return utenteController.login(email, password);
		} catch (BusinessException eccezione) {
			log.error("errore di business in login", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in login", eccezione);
			throw new BusinessException("Errore durante l'operazione login", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo login");
		}
	}

	public UtenteResponseDTO creaUtente(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo creaUtente");
		SqlSession sessione = getSqlSession();
		try {
			utenteController.impostaSessione(sessione);
			UtenteResponseDTO utenteInserito = utenteController.insert(richiestaUtenteDTO);
			commit();
			return utenteInserito;
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("creaUtente");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("creaUtente");
			throw new BusinessException("Errore durante l'operazione creaUtente", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaUtente");
		}
	}

	public UtenteResponseDTO aggiornaUtente(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaUtente");
		SqlSession sessione = getSqlSession();
		try {
			utenteController.impostaSessione(sessione);
			UtenteResponseDTO utenteAggiornato = utenteController.update(richiestaUtenteDTO);
			commit();
			return utenteAggiornato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaUtente");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaUtente");
			throw new BusinessException("Errore durante l'operazione aggiornaUtente", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo aggiornaUtente");
		}
	}

	public void eliminaUtente(Integer id) throws BusinessException {
		log.debug("inizio metodo eliminaUtente, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			utenteController.impostaSessione(sessione);
			utenteController.delete(id);
			commit();
		} catch (BusinessException eccezione) {
			log.error("errore di business in eliminaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaUtente");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eliminaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaUtente");
			throw new BusinessException("Errore durante l'operazione eliminaUtente", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eliminaUtente");
		}
	}

	// ═══════════════════════════════════════════ CONTO ═══════════════════════════════════════════

	public List<ContoResponseDTO> getAllConti() throws BusinessException {
		log.debug("inizio metodo getAllConti");
		SqlSession sessione = getSqlSession();
		try {
			contoController.impostaSessione(sessione);
			return contoController.findAll();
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

	public ContoResponseDTO getConto(Integer id) throws BusinessException {
		log.debug("inizio metodo getConto, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			contoController.impostaSessione(sessione);
			return contoController.findById(id);
		} catch (BusinessException eccezione) {
			log.error("errore di business in getConto", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getConto", eccezione);
			throw new BusinessException("Errore durante l'operazione getConto", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getConto");
		}
	}

	public ContoResponseDTO creaConto(ContoRequestDTO richiestaContoDTO) throws BusinessException {
		log.debug("inizio metodo creaConto");
		SqlSession sessione = getSqlSession();
		try {
			contoController.impostaSessione(sessione);
			ContoResponseDTO contoInserito = contoController.insert(richiestaContoDTO);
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

	public ContoResponseDTO aggiornaConto(ContoRequestDTO richiestaContoDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaConto");
		SqlSession sessione = getSqlSession();
		try {
			contoController.impostaSessione(sessione);
			ContoResponseDTO contoAggiornato = contoController.update(richiestaContoDTO);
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

	public void eliminaConto(Integer id) throws BusinessException {
		log.debug("inizio metodo eliminaConto, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			contoController.impostaSessione(sessione);
			contoController.delete(id);
			commit();
		} catch (BusinessException eccezione) {
			log.error("errore di business in eliminaConto, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaConto");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eliminaConto, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaConto");
			throw new BusinessException("Errore durante l'operazione eliminaConto", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eliminaConto");
		}
	}

	// ═════════════════════════════════════════ MOVIMENTO ═════════════════════════════════════════

	public List<MovimentoResponseDTO> getAllMovimenti() throws BusinessException {
		log.debug("inizio metodo getAllMovimenti");
		SqlSession sessione = getSqlSession();
		try {
			movimentoController.impostaSessione(sessione);
			return movimentoController.findAll();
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

	public MovimentoResponseDTO getMovimento(Integer id) throws BusinessException {
		log.debug("inizio metodo getMovimento, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			movimentoController.impostaSessione(sessione);
			return movimentoController.findById(id);
		} catch (BusinessException eccezione) {
			log.error("errore di business in getMovimento", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getMovimento", eccezione);
			throw new BusinessException("Errore durante l'operazione getMovimento", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getMovimento");
		}
	}

	/**
	 * ORCHESTRAZIONE cross-controller: la testa registra il movimento (tentacolo
	 * Movimento) e poi fa APPLICARE l'effetto sul saldo del conto (tentacolo Conto), sulla
	 * STESSA sessione. Un solo commit -> atomico. Fondi insufficienti -> 409 -> rollback.
	 */
	public MovimentoResponseDTO creaMovimento(MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException {
		log.debug("inizio metodo creaMovimento");
		SqlSession sessione = getSqlSession();
		try {
			movimentoController.impostaSessione(sessione);
			contoController.impostaSessione(sessione);
			Movimento movimento = movimentoController.registra(richiestaMovimentoDTO);
			contoController.applicaMovimentoAlSaldo(movimento);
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

	/** Aggiorna la SOLA causale: non tocca il saldo, quindi un solo tentacolo. */
	public MovimentoResponseDTO aggiornaMovimento(MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaMovimento");
		SqlSession sessione = getSqlSession();
		try {
			movimentoController.impostaSessione(sessione);
			MovimentoResponseDTO movimentoAggiornato = movimentoController.aggiornaCausale(richiestaMovimentoDTO);
			commit();
			return movimentoAggiornato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaMovimento, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaMovimento");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaMovimento, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaMovimento");
			throw new BusinessException("Errore durante l'operazione aggiornaMovimento", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo aggiornaMovimento");
		}
	}

	/**
	 * ORCHESTRAZIONE cross-controller: la testa carica l'aggregato (tentacolo Movimento),
	 * fa STORNARE l'effetto sul saldo (tentacolo Conto) e poi elimina la riga del
	 * movimento, sulla STESSA sessione. Un solo commit -> atomico. Storno sotto zero ->
	 * 409 -> rollback, niente eliminazione.
	 */
	public void eliminaMovimento(Integer id) throws BusinessException {
		log.debug("inizio metodo eliminaMovimento, id={}", id);
		SqlSession sessione = getSqlSession();
		try {
			movimentoController.impostaSessione(sessione);
			contoController.impostaSessione(sessione);
			Movimento movimento = movimentoController.caricaPerStorno(id);
			contoController.stornaMovimentoDalSaldo(movimento);
			movimentoController.rimuovi(id);
			commit();
		} catch (BusinessException eccezione) {
			log.error("errore di business in eliminaMovimento, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaMovimento");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in eliminaMovimento, eseguo rollback", eccezione);
			rollbackSeAttiva("eliminaMovimento");
			throw new BusinessException("Errore durante l'operazione eliminaMovimento", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo eliminaMovimento");
		}
	}
}
