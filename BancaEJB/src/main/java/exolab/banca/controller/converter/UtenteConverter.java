package exolab.banca.controller.converter;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Ruolo;
import exolab.banca.model.Utente;
import exolab.banca.utility.dto.RuoloResponseDTO;
import exolab.banca.utility.dto.StatoResponseDTO;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Convertitore {@code DTO <-> entity} per l'Utente. Converter PURO (nessuna SqlSession):
 * copia i campi scalari e valorizza il ruolo come "scheletro" (solo id), come
 * fa UtenteConverter di Libreria.
 *
 * L'esistenza del ruolo NON viene verificata qui: se ruoloId e' inesistente (o
 * nullo, con ID_RUOLO NOT NULL) il vincolo FK al salvataggio produce una
 * errore di tipo VIOLAZIONE_VINCOLO (-> 409). L'id dell'utente non c'e' in input:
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
	 *
	 * NON valida la richiesta: la non-nullita' del DTO la garantisce
	 * {@code UtenteValidation.validaUtente} (o validaUtenteUpdate), che il controller
	 * chiama PRIMA di arrivare qui.
	 */
	public static Utente convertiRichiestaInUtente(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo convertiRichiestaInUtente, dto={}", richiestaUtenteDTO);
		Utente utenteEntity = new Utente();
		// id presente solo in update; in create resta null (l'INSERT lo ignora, useGeneratedKeys)
		utenteEntity.setId(richiestaUtenteDTO.getId());
		utenteEntity.setNome(richiestaUtenteDTO.getNome());
		utenteEntity.setCognome(richiestaUtenteDTO.getCognome());
		utenteEntity.setEmail(richiestaUtenteDTO.getEmail());
		utenteEntity.setCf(richiestaUtenteDTO.getCf());
		// data di nascita: la scrive solo l'INSERT (editabile=no, l'update la esclude nel
		// mapper). Puo' essere null finche' la colonna e' nullable e la validazione la lascia
		// facoltativa
		utenteEntity.setDataNascita(richiestaUtenteDTO.getDataNascita());
		// anagrafica di contatto: la scrivono sia insert sia update (editabile)
		utenteEntity.setNumeroTelefono(richiestaUtenteDTO.getNumeroTelefono());
		utenteEntity.setIndirizzoResidenza(richiestaUtenteDTO.getIndirizzoResidenza());
		utenteEntity.setProfessione(richiestaUtenteDTO.getProfessione());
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
	 *
	 * Ricopia anche numeroConti, che pero' e' valorizzato dalla sola
	 * findPaginaUtenti della dashboard: da ogni altra select arriva null e null
	 * resta, quindi getUtenteById e il login rispondono come prima.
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
		// codice account: il client lo rimanda come identita' primaria (con l'email a
		// fare da cross-check di congruenza). Il mapper lo carica sempre.
		utenteResponseDTO.setCodiceAccount(utenteEntity.getCodiceAccount());
		// data di nascita: null per i vecchi utenti (colonna aggiunta dopo), e va bene -
		// il frontend gestisce l'assenza. Le select la leggono (utente.xml, dashboard.xml)
		utenteResponseDTO.setDataNascita(utenteEntity.getDataNascita());
		// anagrafica di contatto: esposta in risposta (non e' sensibile come la password)
		utenteResponseDTO.setNumeroTelefono(utenteEntity.getNumeroTelefono());
		utenteResponseDTO.setIndirizzoResidenza(utenteEntity.getIndirizzoResidenza());
		utenteResponseDTO.setProfessione(utenteEntity.getProfessione());
		// password NON copiata nella response (dato sensibile), come Libreria

		// valore DERIVATO, non una colonna: copiato senza controlli perche' null e' il
		// suo caso NORMALE - lo valorizza solo la query della dashboard, e altrove
		// l'assenza del conteggio e' esattamente cio' che si vuole in risposta
		utenteResponseDTO.setNumeroConti(utenteEntity.getNumeroConti());

		if (null != utenteEntity.getRuolo()) {
			RuoloResponseDTO ruoloResponseDTO = new RuoloResponseDTO();
			ruoloResponseDTO.setId(utenteEntity.getRuolo().getId());
			ruoloResponseDTO.setDescrizione(utenteEntity.getRuolo().getDescrizione());
			utenteResponseDTO.setRuolo(ruoloResponseDTO);
		} else {
			log.debug("ruolo nullo, response senza ruolo");
		}

		// stato annidato, come il ruolo: e' il dato su cui il frontend disegna il flag
		// "disattivato" nelle liste dell'operatore
		if (null != utenteEntity.getStato()) {
			StatoResponseDTO statoResponseDTO = new StatoResponseDTO();
			statoResponseDTO.setId(utenteEntity.getStato().getId());
			statoResponseDTO.setDescrizioneStato(utenteEntity.getStato().getDescrizioneStato());
			utenteResponseDTO.setStato(statoResponseDTO);
		} else {
			log.debug("stato nullo, response senza stato");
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
