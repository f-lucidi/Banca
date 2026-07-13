package exolab.banca.controller.converter;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Ruolo;
import exolab.banca.model.Utente;
import exolab.banca.utility.dto.RuoloResponseDTO;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Convertitore DTO <-> entity per l'Utente. Converter PURO (nessuna SqlSession):
 * copia i campi scalari e valorizza il ruolo come "scheletro" (solo id), come
 * fa UtenteConverter di Libreria.
 *
 * L'esistenza del ruolo NON viene verificata qui: se ruoloId e' inesistente (o
 * nullo, con ID_RUOLO NOT NULL) il vincolo FK al salvataggio produce una
 * ViolazioneVincoloException (-> 409). L'id dell'utente non c'e' in input:
 * in creazione lo genera il DB.
 */
public class UtenteConverter {
	private static final Logger log = LogManager.getLogger(UtenteConverter.class);

	private UtenteConverter() {
		// utility class: solo metodi statici
	}

	/**
	 * DTO di richiesta -> entity "scheletro". Il ruolo viene sempre istanziato con
	 * il solo id (anche null): cosi' nel mapper #{ruolo.id} non va in NPE e un
	 * ruoloId mancante finisce sul vincolo FK NOT NULL (409) invece che su un 500.
	 */
	public static Utente convertiRichiestaInUtente(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo convertiRichiestaInUtente, dto={}", richiestaUtenteDTO);
		if (null == richiestaUtenteDTO) {
			throw new ValidazioneException("Richiesta utente non valorizzata");
		}
		Utente utenteEntity = new Utente();
		// id presente solo in update; in create resta null (l'INSERT lo ignora, useGeneratedKeys)
		utenteEntity.setId(richiestaUtenteDTO.getId());
		utenteEntity.setNome(richiestaUtenteDTO.getNome());
		utenteEntity.setCognome(richiestaUtenteDTO.getCognome());
		utenteEntity.setEmail(richiestaUtenteDTO.getEmail());
		utenteEntity.setCf(richiestaUtenteDTO.getCf());
		// password copiata dal DTO all'entity (in chiaro, solo a scopo didattico)
		utenteEntity.setPassword(richiestaUtenteDTO.getPassword());

		// ruolo come scheletro: solo id (la descrizione non serve per l'INSERT)
		Ruolo ruoloScheletro = new Ruolo();
		ruoloScheletro.setId(richiestaUtenteDTO.getRuoloId());
		utenteEntity.setRuolo(ruoloScheletro);

		log.debug("entity convertita: {}", utenteEntity);
		return utenteEntity;
	}

	/**
	 * Entity -> DTO di risposta: espone id, campi scalari e il ruolo annidato come
	 * RuoloResponseDTO (id + descrizione, popolati dal JOIN nel mapper).
	 */
	public static UtenteResponseDTO convertiUtenteInResponse(Utente utenteEntity) throws BusinessException {
		log.debug("inizio metodo convertiUtenteInResponse, entity={}", utenteEntity);
		if (null == utenteEntity) {
			throw new BusinessException("Utente da convertire non valorizzato");
		}
		UtenteResponseDTO utenteResponseDTO = new UtenteResponseDTO();
		utenteResponseDTO.setId(utenteEntity.getId());
		utenteResponseDTO.setNome(utenteEntity.getNome());
		utenteResponseDTO.setCognome(utenteEntity.getCognome());
		utenteResponseDTO.setEmail(utenteEntity.getEmail());
		utenteResponseDTO.setCf(utenteEntity.getCf());
		// password NON copiata nella response (dato sensibile), come Libreria

		if (null != utenteEntity.getRuolo()) {
			RuoloResponseDTO ruoloResponseDTO = new RuoloResponseDTO();
			ruoloResponseDTO.setId(utenteEntity.getRuolo().getId());
			ruoloResponseDTO.setDescrizione(utenteEntity.getRuolo().getDescrizione());
			utenteResponseDTO.setRuolo(ruoloResponseDTO);
		} else {
			log.debug("ruolo nullo, response senza ruolo");
		}

		log.debug("response convertita: {}", utenteResponseDTO);
		return utenteResponseDTO;
	}

	/** Converte una lista di entity Utente in lista di UtenteResponseDTO. */
	public static List<UtenteResponseDTO> convertiListaInResponse(List<Utente> utentiEntity) throws BusinessException {
		log.debug("inizio metodo convertiListaInResponse");
		List<UtenteResponseDTO> utentiResponseDTO = new ArrayList<>();
		if (null != utentiEntity) {
			for (Utente utenteEntity : utentiEntity) {
				utentiResponseDTO.add(convertiUtenteInResponse(utenteEntity));
			}
		}
		log.debug("convertiti {} utenti in response", utentiResponseDTO.size());
		return utentiResponseDTO;
	}
}
