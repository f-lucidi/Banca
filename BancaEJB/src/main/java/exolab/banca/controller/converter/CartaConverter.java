package exolab.banca.controller.converter;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Carta;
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

	private CartaConverter() {
		// utility class: solo metodi statici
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
