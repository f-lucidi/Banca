package exolab.banca.controller.validations;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.CartaRepository;
import exolab.banca.crud.UtenteRepository;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Validazione della richiesta di Conto. Schema di Libreria:
 * <ul>
 *   <li>{@link #validaConto} - CREATE: campi comuni (iban formato, intestatario, idUtente);</li>
 *   <li>{@link #validaContoUpdate} - UPDATE: id obbligatorio + campi comuni;</li>
 *   <li>{@link #validaSostanziale} - esistenza a DB di utente (obbligatorio) e
 *       carta (solo se valorizzata).</li>
 * </ul>
 * Il saldo NON si valida (lo gestisce il server). Accumulano gli errori e
 * ritornano {@code null} (valido) o la lista.
 */
public class ContoValidation {
	private static final Logger log = LogManager.getLogger(ContoValidation.class);

	private static final Pattern IBAN = Pattern.compile(RegexCostanti.IBAN);

	private ContoValidation() {
		// utility class: solo metodi statici
	}

	/** CREATE: campi comuni. */
	public static List<String> validaConto(ContoRequestDTO richiestaContoDTO) {
		List<String> errori = new ArrayList<>();
		if (null == richiestaContoDTO) {
			log.debug("[ContoValidation] validaConto - richiesta null: respinta");
			errori.add("Richiesta conto non valorizzata");
			return errori;
		}
		validaCampiComuni(richiestaContoDTO, errori);
		return errori.isEmpty() ? null : errori;
	}

	/** UPDATE: id obbligatorio + campi comuni. */
	public static List<String> validaContoUpdate(ContoRequestDTO richiestaContoDTO) {
		List<String> errori = new ArrayList<>();
		if (null == richiestaContoDTO) {
			log.debug("[ContoValidation] validaContoUpdate - richiesta null: respinta");
			errori.add("Richiesta conto non valorizzata");
			return errori;
		}
		if (null == richiestaContoDTO.getId()) {
			errori.add("conto: id non valorizzato");
		}
		validaCampiComuni(richiestaContoDTO, errori);
		return errori.isEmpty() ? null : errori;
	}

	/** Campi comuni: iban (presenza + formato), intestatario (presenza), idUtente (presenza). */
	private static void validaCampiComuni(ContoRequestDTO richiestaContoDTO, List<String> errori) {
		if (null == richiestaContoDTO.getIban()) {
			errori.add("conto: iban non valorizzato");
		} else if (!IBAN.matcher(richiestaContoDTO.getIban()).matches()) {
			errori.add("conto: iban in formato non valido");
		}
		if (null == richiestaContoDTO.getIntestatario()) {
			errori.add("conto: intestatario non valorizzato");
		}
		// idUtente e' obbligatorio (FK NOT NULL); idCarta e' opzionale
		if (null == richiestaContoDTO.getIdUtente()) {
			errori.add("conto: idUtente non valorizzato");
		}
	}

	/** Validazione sostanziale (DB): esistenza di utente (obbligatorio) e carta (se valorizzata). */
	public static List<String> validaSostanziale(ContoRequestDTO richiestaContoDTO, SqlSession sqlSession)
			throws BusinessException {
		List<String> errori = new ArrayList<>();
		// utente titolare (se l'id manca lo segnala gia' validaCampiComuni; qui verifica esistenza)
		if (null != richiestaContoDTO.getIdUtente()) {
			try {
				new UtenteRepository().findById(sqlSession, richiestaContoDTO.getIdUtente());
			} catch (EntitaNonTrovataException eccezione) {
				errori.add("utente inesistente con id " + richiestaContoDTO.getIdUtente());
			}
		}
		// carta: opzionale, si verifica solo se valorizzata
		if (null != richiestaContoDTO.getIdCarta()) {
			try {
				new CartaRepository().findById(sqlSession, richiestaContoDTO.getIdCarta());
			} catch (EntitaNonTrovataException eccezione) {
				errori.add("carta inesistente con id " + richiestaContoDTO.getIdCarta());
			}
		}
		return errori.isEmpty() ? null : errori;
	}
}
