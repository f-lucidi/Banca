package exolab.banca.controller.converter;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Mandato;
import exolab.banca.utility.dto.MandatoResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Convertitore per il Mandato. Converter PURO (nessuna SqlSession): copia i campi
 * scalari.
 *
 * La costruzione dell'entity Mandato per l'INSERT NON sta piu' qui: avviene alla
 * CONFERMA della prima rata (CommonController.costruisciMandatoAttivo), dove i dati
 * arrivano dal movimento gia' pagato. Qui resta la sola conversione dell'entity nel
 * DTO di risposta della sottoscrizione (il RUM che il client conservera').
 */
public class MandatoConverter {
	private static final Logger log = LogManager.getLogger(MandatoConverter.class);

	private MandatoConverter() {
		// utility class: solo metodi statici
	}

	/**
	 * Entity -> DTO di risposta della sottoscrizione: espone il RUM e la data di
	 * sottoscrizione. NON l'importo mensile (lo conosce gia' il client) ne' i dati
	 * carta.
	 */
	public static MandatoResponseDTO convertiMandatoInResponse(Mandato mandatoEntity) throws BusinessException {
		log.debug("inizio metodo convertiMandatoInResponse, entity={}", mandatoEntity);
		if (null == mandatoEntity) {
			throw new BusinessException("Mandato da convertire non valorizzato");
		}
		MandatoResponseDTO mandatoResponseDTO = new MandatoResponseDTO();
		mandatoResponseDTO.setRum(mandatoEntity.getRum());
		mandatoResponseDTO.setDataSottoscrizione(mandatoEntity.getDataSottoscrizione());
		log.debug("response convertita: {}", mandatoResponseDTO);
		return mandatoResponseDTO;
	}
}
