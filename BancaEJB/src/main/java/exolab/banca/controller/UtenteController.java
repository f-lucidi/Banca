package exolab.banca.controller;

import java.util.List;

import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.UtenteConverter;
import exolab.banca.controller.validations.UtenteValidation;
import exolab.banca.crud.UtenteRepository;
import exolab.banca.model.Utente;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sugli Utenti (DTO al confine, conversione qui). TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: NON possiede la
 * sessione ne' la transazione. La {@link SqlSession} gli arriva come PARAMETRO dai
 * metodi (aperta e governata dalla testa) e viene solo girata ai repository statici.
 */
@Stateful
public class UtenteController {
	private static final Logger log = LogManager.getLogger(UtenteController.class);

	public List<UtenteResponseDTO> findAll(SqlSession sessione) throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<Utente> listaUtenti = new UtenteRepository().findAll(sessione);
			log.debug("trovati {}", listaUtenti);
			return UtenteConverter.convertiListaInResponse(listaUtenti);
		} finally {
			log.debug("uscita dal metodo findAll");
		}
	}

	/**
	 * Login: valida la presenza delle credenziali, legge l'utente per email, poi delega
	 * la congruenza (utente esistente + password corretta); entrambe lanciano
	 * CredenzialiNonValideException -> 401. Sola lettura: nessun commit.
	 */
	public UtenteResponseDTO login(SqlSession sessione, String email, String password) throws BusinessException {
		log.debug("inizio metodo login, email={}", email);
		try {
			UtenteValidation.validaCredenziali(email, password);
			Utente utenteTrovato = new UtenteRepository().findByEmail(sessione, email);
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
	public UtenteResponseDTO insert(SqlSession sessione, UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo insert, dto={}", richiestaUtenteDTO);
		try {
			// 1) validazione strutturale (no DB)
			List<String> erroriValidazione = UtenteValidation.validaUtente(richiestaUtenteDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// 2) validazione sostanziale: esistenza a DB del ruolo referenziato
			erroriValidazione = UtenteValidation.validaSostanziale(richiestaUtenteDTO, sessione);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			Utente utenteDaInserire = UtenteConverter.convertiRichiestaInUtente(richiestaUtenteDTO);
			new UtenteRepository().insert(sessione, utenteDaInserire);
			Utente utenteRicaricato = new UtenteRepository().findById(sessione, utenteDaInserire.getId());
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
	public UtenteResponseDTO update(SqlSession sessione, UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo update, dto={}", richiestaUtenteDTO);
		try {
			// 1) validazione strutturale (id + campi, SENZA password)
			List<String> erroriValidazione = UtenteValidation.validaUtenteUpdate(richiestaUtenteDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// 2) validazione sostanziale: esistenza a DB del ruolo
			erroriValidazione = UtenteValidation.validaSostanziale(richiestaUtenteDTO, sessione);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// esistenza: se manca lancia EntitaNonTrovataException prima di aggiornare
			new UtenteRepository().findById(sessione, richiestaUtenteDTO.getId());
			Utente utenteDaAggiornare = UtenteConverter.convertiRichiestaInUtente(richiestaUtenteDTO);
			new UtenteRepository().update(sessione, utenteDaAggiornare);
			Utente utenteRicaricato = new UtenteRepository().findById(sessione, richiestaUtenteDTO.getId());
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
	public void delete(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo delete, id={}", id);
		try {
			// esistenza: se manca lancia EntitaNonTrovataException prima di toccare il DB
			new UtenteRepository().findById(sessione, id);
			new UtenteRepository().delete(sessione, id);
			log.debug("eliminato utente con id {}", id);
		} finally {
			log.debug("uscita dal metodo delete");
		}
	}
}
