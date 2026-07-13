package exolab.banca.controller;

import java.util.List;

import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.UtenteConverter;
import exolab.banca.controller.validations.UtenteValidation;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.crud.UtenteRepository;
import exolab.banca.model.Utente;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sugli Utenti (DTO al confine, conversione qui). TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: riceve la sessione
 * dalla testa (via {@code impostaSessione}) e ci lavora con {@code getSqlSession()},
 * senza gestire la transazione.
 */
@Stateful
public class UtenteController extends SqlSessionHandler {
	private static final Logger log = LogManager.getLogger(UtenteController.class);

	public List<UtenteResponseDTO> findAll() throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<Utente> listaUtenti = new UtenteRepository(getSqlSession()).findAll();
			log.debug("trovati {}", listaUtenti);
			return UtenteConverter.convertiListaInResponse(listaUtenti);
		} finally {
			log.debug("uscita dal metodo findAll");
		}
	}

	/**
	 * Lookup per id. L'UtenteRepository lancia EntitaNonTrovataException (404) se l'id
	 * non esiste.
	 */
	public UtenteResponseDTO findById(Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			Utente utenteTrovato = new UtenteRepository(getSqlSession()).findById(id);
			log.debug("trovato {}", utenteTrovato);
			return UtenteConverter.convertiUtenteInResponse(utenteTrovato);
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}

	/**
	 * Login: valida la presenza delle credenziali, legge l'utente per email, poi delega
	 * la congruenza (utente esistente + password corretta); entrambe lanciano
	 * CredenzialiNonValideException -> 401. Sola lettura: nessun commit.
	 */
	public UtenteResponseDTO login(String email, String password) throws BusinessException {
		log.debug("inizio metodo login, email={}", email);
		try {
			UtenteValidation.validaCredenziali(email, password);
			Utente utenteTrovato = new UtenteRepository(getSqlSession()).findByEmail(email);
			UtenteValidation.validaCongruenza(password, utenteTrovato);
			log.debug("login riuscito per {}", email);
			return UtenteConverter.convertiUtenteInResponse(utenteTrovato);
		} finally {
			log.debug("uscita dal metodo login");
		}
	}

	/**
	 * Inserisce un nuovo utente dal DTO. Valida (strutturale + sostanziale del ruolo),
	 * converte, delega l'INSERT (useGeneratedKeys valorizza l'id), poi RICARICA con il
	 * ruolo dal JOIN; il commit lo fa la testa. ID_RUOLO inesistente/nullo ->
	 * ViolazioneVincoloException (409).
	 */
	public UtenteResponseDTO insert(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo insert, dto={}", richiestaUtenteDTO);
		try {
			// 1) validazione strutturale (no DB)
			List<String> erroriValidazione = UtenteValidation.validaUtente(richiestaUtenteDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// 2) validazione sostanziale: esistenza a DB del ruolo referenziato
			erroriValidazione = UtenteValidation.validaSostanziale(richiestaUtenteDTO, getSqlSession());
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			UtenteRepository utenteRepository = new UtenteRepository(getSqlSession());
			Utente utenteDaInserire = UtenteConverter.convertiRichiestaInUtente(richiestaUtenteDTO);
			utenteRepository.insert(utenteDaInserire);
			Utente utenteRicaricato = utenteRepository.findById(utenteDaInserire.getId());
			log.debug("inserito {}", utenteRicaricato);
			return UtenteConverter.convertiUtenteInResponse(utenteRicaricato);
		} finally {
			log.debug("uscita dal metodo insert");
		}
	}

	/**
	 * Aggiorna un utente esistente (id nel DTO). Valida (strutturale SENZA password +
	 * sostanziale del ruolo), verifica l'esistenza (404 se manca), converte e aggiorna;
	 * la PASSWORD non viene toccata e il commit lo fa la testa. Poi ricarica.
	 * email/cf duplicati -> ViolazioneVincoloException (409).
	 */
	public UtenteResponseDTO update(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo update, dto={}", richiestaUtenteDTO);
		try {
			// 1) validazione strutturale (id + campi, SENZA password)
			List<String> erroriValidazione = UtenteValidation.validaUtenteUpdate(richiestaUtenteDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// 2) validazione sostanziale: esistenza a DB del ruolo
			erroriValidazione = UtenteValidation.validaSostanziale(richiestaUtenteDTO, getSqlSession());
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			UtenteRepository utenteRepository = new UtenteRepository(getSqlSession());
			// esistenza: se manca lancia EntitaNonTrovataException prima di aggiornare
			utenteRepository.findById(richiestaUtenteDTO.getId());
			Utente utenteDaAggiornare = UtenteConverter.convertiRichiestaInUtente(richiestaUtenteDTO);
			utenteRepository.update(utenteDaAggiornare);
			Utente utenteRicaricato = utenteRepository.findById(richiestaUtenteDTO.getId());
			log.debug("aggiornato {}", utenteRicaricato);
			return UtenteConverter.convertiUtenteInResponse(utenteRicaricato);
		} finally {
			log.debug("uscita dal metodo update");
		}
	}

	/**
	 * Elimina un utente per id. Prima verifica l'esistenza (404 se manca), poi elimina;
	 * il commit lo fa la testa. Utente ancora referenziato (FK) ->
	 * ViolazioneVincoloException (409).
	 */
	public void delete(Integer id) throws BusinessException {
		log.debug("inizio metodo delete, id={}", id);
		try {
			UtenteRepository utenteRepository = new UtenteRepository(getSqlSession());
			// esistenza: se manca lancia EntitaNonTrovataException prima di toccare il DB
			utenteRepository.findById(id);
			utenteRepository.delete(id);
			log.debug("eliminato utente con id {}", id);
		} finally {
			log.debug("uscita dal metodo delete");
		}
	}
}
