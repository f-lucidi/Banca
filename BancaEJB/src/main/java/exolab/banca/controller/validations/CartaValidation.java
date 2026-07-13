package exolab.banca.controller.validations;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.dto.CartaRequestDTO;

/**
 * Validazione della richiesta di Carta. SOLO strutturale (Carta non ha FK, niente
 * validaSostanziale):
 * <ul>
 *   <li>{@link #validaCarta} - CREATE: numero, pin, cvv, data scadenza;</li>
 *   <li>{@link #validaCartaUpdate} - UPDATE (full replace): id obbligatorio + gli
 *       stessi campi.</li>
 * </ul>
 * I Pattern sono compilati una volta dalle regex centralizzate in {@link RegexCostanti}.
 */
public class CartaValidation {
	private static final Logger log = LogManager.getLogger(CartaValidation.class);

	// --- Pattern di FORMATO (compilati una sola volta) dalle regex di RegexCostanti ---
	private static final Pattern NUMERO_CARTA = Pattern.compile(RegexCostanti.NUMERO_CARTA);
	private static final Pattern PIN = Pattern.compile(RegexCostanti.PIN);
	private static final Pattern CVV = Pattern.compile(RegexCostanti.CVV);

	private CartaValidation() {
		// utility class: solo metodi statici
	}

	/** CREATE: campi della carta. */
	public static List<String> validaCarta(CartaRequestDTO richiestaCartaDTO) {
		List<String> errori = new ArrayList<>();
		if (null == richiestaCartaDTO) {
			log.debug("[CartaValidation] validaCarta - richiesta null: respinta");
			errori.add("Richiesta carta non valorizzata");
			return errori;
		}
		validaCampi(richiestaCartaDTO, errori);
		return errori.isEmpty() ? null : errori;
	}

	/** UPDATE (full replace): id obbligatorio + campi della carta. */
	public static List<String> validaCartaUpdate(CartaRequestDTO richiestaCartaDTO) {
		List<String> errori = new ArrayList<>();
		if (null == richiestaCartaDTO) {
			log.debug("[CartaValidation] validaCartaUpdate - richiesta null: respinta");
			errori.add("Richiesta carta non valorizzata");
			return errori;
		}
		if (null == richiestaCartaDTO.getId()) {
			errori.add("carta: id non valorizzato");
		}
		validaCampi(richiestaCartaDTO, errori);
		return errori.isEmpty() ? null : errori;
	}

	/** Campi comuni a create e update: numero carta, pin, cvv, data scadenza. */
	private static void validaCampi(CartaRequestDTO richiestaCartaDTO, List<String> errori) {
		// numeroCarta: prima presenza, poi formato (13-19 cifre)
		if (null == richiestaCartaDTO.getNumeroCarta()) {
			errori.add("carta: numero carta non valorizzato");
		} else if (!NUMERO_CARTA.matcher(richiestaCartaDTO.getNumeroCarta()).matches()) {
			errori.add("carta: numero carta in formato non valido (13-19 cifre)");
		}
		// pin: prima presenza, poi formato (4 cifre)
		if (null == richiestaCartaDTO.getPin()) {
			errori.add("carta: pin non valorizzato");
		} else if (!PIN.matcher(richiestaCartaDTO.getPin()).matches()) {
			errori.add("carta: pin in formato non valido (4 cifre)");
		}
		// cvv: prima presenza, poi formato (3 cifre, come il CHECK sul DB)
		if (null == richiestaCartaDTO.getCvv()) {
			errori.add("carta: cvv non valorizzato");
		} else if (!CVV.matcher(richiestaCartaDTO.getCvv()).matches()) {
			errori.add("carta: cvv in formato non valido (3 cifre)");
		}
		// dataScadenza: presenza (il tipo LocalDate garantisce gia' la forma della data)
		if (null == richiestaCartaDTO.getDataScadenza()) {
			errori.add("carta: data scadenza non valorizzata");
		}
	}
}
