package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.UtenteMapper;
import exolab.banca.model.Utente;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Repository dell'entita' Utente.
 *
 * Classe di soli metodi STATICI: NON possiede la SqlSession, che le arriva come
 * PARAMETRO da chi ha aperto la transazione (la testa CommonController). Nessuno
 * stato d'istanza, nessun costruttore. Le SCRITTURE catturano la PersistenceException
 * (vincolo unico/FK/NOT NULL) -> ViolazioneVincoloException (409), il resto ->
 * BusinessException (500); le LETTURE -> BusinessException (500).
 */
public final class UtenteRepository {
	private static final Logger log = LogManager.getLogger(UtenteRepository.class);

	private UtenteRepository() {
		// utility class: solo metodi statici, nessuna istanza
	}

	// recupera il mapper dalla sessione passata dal chiamante
	private static UtenteMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(UtenteMapper.class);
	}

	/**
	 * Lookup per id: se l'utente non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public static Utente findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[UtenteRepository] findById - START, id={}", id);
		try {
			Utente utente = getMapper(sessione).findById(id);
			if (null == utente) {
				log.debug("[UtenteRepository] findById - utente inesistente con id {}", id);
				throw new EntitaNonTrovataException("Utente non trovato con id " + id);
			}
			return utente;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] findById - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dell'utente con id " + id, eccezione);
		}
	}

	/** Elenco completo. Gli errori tecnici diventano BusinessException (500). */
	public static List<Utente> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[UtenteRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero degli utenti", eccezione);
		}
	}

	/**
	 * Lookup per email (login). A differenza di findById NON lancia
	 * EntitaNonTrovataException se l'email non esiste: ritorna {@code null} e lascia
	 * decidere al controller (che risponde 401 uniforme). Solo gli errori tecnici
	 * diventano BusinessException (500).
	 */
	public static Utente findByEmail(SqlSession sessione, String email) throws BusinessException {
		log.debug("[UtenteRepository] findByEmail - START, email={}", email);
		try {
			return getMapper(sessione).findByEmail(email);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] findByEmail - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dell'utente per email", eccezione);
		}
	}

	/**
	 * Inserisce l'utente e lo ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato.
	 */
	public static Utente insert(SqlSession sessione, Utente utente) throws BusinessException {
		log.debug("[UtenteRepository] insert - START, utente={}", utente);
		try {
			getMapper(sessione).insert(utente);
			log.debug("[UtenteRepository] insert - OK");
			return utente;
		} catch (PersistenceException eccezione) {
			log.error("[UtenteRepository] insert - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante il salvataggio dell'utente", eccezione);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio dell'utente", eccezione);
		}
	}

	/** Aggiorna l'utente (gia' modificato dal chiamante) e lo ritorna. */
	public static Utente update(SqlSession sessione, Utente utente) throws BusinessException {
		log.debug("[UtenteRepository] update - START, utente={}", utente);
		try {
			getMapper(sessione).update(utente);
			log.debug("[UtenteRepository] update - OK");
			return utente;
		} catch (PersistenceException eccezione) {
			log.error("[UtenteRepository] update - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'aggiornamento dell'utente", eccezione);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] update - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dell'utente", eccezione);
		}
	}

	/** Elimina l'utente per id. */
	public static void delete(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[UtenteRepository] delete - START, id={}", id);
		try {
			getMapper(sessione).delete(id);
			log.debug("[UtenteRepository] delete - OK");
		} catch (PersistenceException eccezione) {
			log.error("[UtenteRepository] delete - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'eliminazione dell'utente", eccezione);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] delete - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'eliminazione dell'utente", eccezione);
		}
	}
}
