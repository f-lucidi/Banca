package exolab.banca.controller.converter;

import java.time.LocalDateTime;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Carta;
import exolab.banca.model.Mandato;
import exolab.banca.utility.constants.StatoMandatoCostanti;
import exolab.banca.utility.dto.MandatoResponseDTO;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Convertitore per il Mandato. Converter PURO (nessuna SqlSession): copia i
 * campi scalari.
 *
 * Il RUM NON lo genera qui: e' un'identita' di business che possiede il
 * controller (che puo' rigenerarlo su collisione), quindi arriva come
 * parametro. idStatoMandato (ATTIVO) e dataSottoscrizione (now) li mette il
 * converter, cosi' l'entity esce pronta per l'insert. La carta e' uno scheletro
 * col solo id (FK ID_CARTA NOT NULL), come CartaConverter fa con
 * l'intestatario.
 */
public class MandatoConverter {
	private static final Logger log = LogManager.getLogger(MandatoConverter.class);

	private MandatoConverter() {
		// utility class: solo metodi statici
	}

	/**
	 * DTO di richiesta + id carta (gia' verificata dal controller) + RUM generato
	 * -> entity "scheletro" per l'INSERT. Stato ATTIVO e data di sottoscrizione
	 * (now) decisi qui.
	 *
	 * NON valida: presenza e formato li garantisce
	 * MandatoValidation.validaSottoscrizione, chiamata dal controller PRIMA di
	 * arrivare qui.
	 */
	public static Mandato convertiRichiestaInMandato(PagamentoRequestDTO richiestaDTO, Integer idCarta, String rum)
			throws BusinessException {
		log.debug("inizio metodo convertiRichiestaInMandato, dto={}, idCarta={}", richiestaDTO, idCarta);
		if (null == richiestaDTO) {
			throw new BusinessException("Richiesta mandato da convertire non valorizzata");
		}
		Mandato mandatoEntity = new Mandato();
		mandatoEntity.setRum(rum);
		// per il RID l'importo del fat DTO e' la rata MENSILE
		mandatoEntity.setImportoMensile(richiestaDTO.getImporto());
		mandatoEntity.setIdStatoMandato(StatoMandatoCostanti.ATTIVO);
		mandatoEntity.setDataSottoscrizione(LocalDateTime.now());

		// carta scheletro: solo id (colonna NOT NULL), come CartaConverter con
		// l'intestatario
		Carta cartaScheletro = new Carta();
		cartaScheletro.setId(idCarta);
		mandatoEntity.setCarta(cartaScheletro);

		log.debug("entity mandato convertita: rum={}, idCarta={}", rum, idCarta);
		return mandatoEntity;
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