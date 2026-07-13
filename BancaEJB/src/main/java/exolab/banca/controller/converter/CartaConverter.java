package exolab.banca.controller.converter;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Carta;
import exolab.banca.utility.dto.CartaRequestDTO;
import exolab.banca.utility.dto.CartaResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Convertitore DTO <-> entity per la Carta. Converter PURO (nessuna SqlSession):
 * copia i campi scalari. Carta non ha FK, quindi nessuno "scheletro" di associazione.
 *
 * In risposta pin e cvv NON vengono esposti (dati sensibili), come UtenteConverter
 * di Libreria non espone la password.
 */
public class CartaConverter {
	private static final Logger log = LogManager.getLogger(CartaConverter.class);

	private CartaConverter() {
		// utility class: solo metodi statici
	}

	/** DTO di richiesta -> entity. L'id non c'e' in input: in creazione lo genera il DB. */
	public static Carta convertiRichiestaInCarta(CartaRequestDTO richiestaCartaDTO) throws BusinessException {
		log.debug("inizio metodo convertiRichiestaInCarta, dto={}", richiestaCartaDTO);
		if (null == richiestaCartaDTO) {
			throw new ValidazioneException("Richiesta carta non valorizzata");
		}
		Carta cartaEntity = new Carta();
		// id presente solo in update; in create resta null (l'INSERT lo ignora, useGeneratedKeys)
		cartaEntity.setId(richiestaCartaDTO.getId());
		cartaEntity.setNumeroCarta(richiestaCartaDTO.getNumeroCarta());
		cartaEntity.setPin(richiestaCartaDTO.getPin());
		cartaEntity.setCvv(richiestaCartaDTO.getCvv());
		cartaEntity.setDataScadenza(richiestaCartaDTO.getDataScadenza());
		log.debug("entity convertita: {}", cartaEntity);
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

	/** Converte una lista di entity Carta in lista di CartaResponseDTO. */
	public static List<CartaResponseDTO> convertiListaInResponse(List<Carta> carteEntity) throws BusinessException {
		log.debug("inizio metodo convertiListaInResponse");
		List<CartaResponseDTO> carteResponseDTO = new ArrayList<>();
		if (null != carteEntity) {
			for (Carta cartaEntity : carteEntity) {
				carteResponseDTO.add(convertiCartaInResponse(cartaEntity));
			}
		}
		log.debug("convertite {} carte in response", carteResponseDTO.size());
		return carteResponseDTO;
	}
}
