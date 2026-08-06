package exolab.banca.controller.converter;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Carta;
import exolab.banca.model.Utente;
import exolab.banca.utility.dto.CartaRequestDTO;
import exolab.banca.utility.dto.CartaResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Convertitore entity -> DTO di risposta per la Carta. Converter PURO (nessuna
 * SqlSession): copia i campi scalari. Carta non ha piu' un CRUD standalone;
 * l'unico uso residuo e' annidare la carta dentro la risposta del Conto
 * ({@link ContoConverter}), quindi resta solo la conversione in response.
 *
 * pin e cvv NON vengono esposti (dati sensibili).
 */
public class CartaConverter {
	private static final Logger log = LogManager.getLogger(CartaConverter.class);

	/** MM/AAAA della scadenza inviata dal client (stessa forma della regex DATA_SCADENZA). */
	private static final DateTimeFormatter SCADENZA_MM_AAAA = DateTimeFormatter.ofPattern("MM/yyyy");

	private CartaConverter() {
		// utility class: solo metodi statici
	}

	/**
	 * DTO di richiesta -> entity "scheletro" per l'INSERT. L'intestatario e' il
	 * titolare del conto (idIntestatario, deciso dal controller): entity con solo id,
	 * come ContoConverter fa con utente/carta. La scadenza arriva come String MM/AAAA
	 * e diventa un LocalDate al primo giorno del mese (il confronto a valle e' su
	 * mese/anno, il giorno non conta). Il pin NON viene raccolto dal form: resta null.
	 *
	 * NON valida: presenza e formato li garantisce CartaValidation.validaCreazione,
	 * chiamata dal controller PRIMA di arrivare qui. numeroCarta si assume gia'
	 * normalizzato (sole cifre) dal controller.
	 */
	public static Carta convertiRichiestaInCarta(CartaRequestDTO richiestaCartaDTO, Integer idIntestatario)
			throws BusinessException {
		log.debug("inizio metodo convertiRichiestaInCarta, dto={}", richiestaCartaDTO);
		if (null == richiestaCartaDTO) {
			throw new BusinessException("Richiesta carta da convertire non valorizzata");
		}
		Carta cartaEntity = new Carta();
		cartaEntity.setNumeroCarta(richiestaCartaDTO.getNumeroCarta());
		cartaEntity.setPin(richiestaCartaDTO.getPin());
		cartaEntity.setCvv(richiestaCartaDTO.getCvv());
		YearMonth meseAnno = YearMonth.parse(richiestaCartaDTO.getDataScadenza().trim(), SCADENZA_MM_AAAA);
		cartaEntity.setDataScadenza(meseAnno.atDay(1));

		// intestatario (titolare del conto) come scheletro: solo id (colonna NOT NULL)
		Utente intestatarioScheletro = new Utente();
		intestatarioScheletro.setId(idIntestatario);
		cartaEntity.setIntestatario(intestatarioScheletro);

		log.debug("entity carta convertita (numero/cvv esclusi dal log): id intestatario={}", idIntestatario);
		return cartaEntity;
	}

	/**
	 * Entity -> DTO di risposta: espone id, numero carta e data scadenza. pin e cvv
	 * NON vengono copiati (dati sensibili).
	 */
	public static CartaResponseDTO convertiCartaInResponse(Carta cartaEntity) throws BusinessException {
		log.debug("inizio metodo convertiCartaInResponse, entity={}", cartaEntity);
		if (null == cartaEntity) {
			throw new BusinessException("Carta da convertire non valorizzata");
		}
		CartaResponseDTO cartaResponseDTO = new CartaResponseDTO();
		cartaResponseDTO.setId(cartaEntity.getId());
		cartaResponseDTO.setNumeroCarta(cartaEntity.getNumeroCarta());
		cartaResponseDTO.setDataScadenza(cartaEntity.getDataScadenza());
		log.debug("response convertita: {}", cartaResponseDTO);
		return cartaResponseDTO;
	}
}
