package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.UtenteMapper;
import exolab.banca.model.Chiamante;
import exolab.banca.model.Utente;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Repository dell'entita' Utente.
 *
 * NON possiede la SqlSession: NON e' piu' un campo. La sessione arriva come
 * PARAMETRO ai metodi da chi ha aperto la transazione (la testa CommonController).
 * L'oggetto e' senza stato; lo si istanzia al volo. Le SCRITTURE catturano la
 * PersistenceException (vincolo unico/FK/NOT NULL) -> TipoErrore.VIOLAZIONE_VINCOLO
 * (409), il resto -> BusinessException (500); le LETTURE -> BusinessException (500).
 */
public class UtenteRepository {
	private static final Logger log = LogManager.getLogger(UtenteRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private UtenteMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(UtenteMapper.class);
	}

	/**
	 * Lookup per id: se l'utente non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public Utente findById(SqlSession sessione, Integer id) throws BusinessException {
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
	public List<Utente> findAll(SqlSession sessione) throws BusinessException {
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
	public Utente findByEmail(SqlSession sessione, String email) throws BusinessException {
		log.debug("[UtenteRepository] findByEmail - START, email={}", email);
		try {
			return getMapper(sessione).findByEmail(email);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] findByEmail - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dell'utente per email", eccezione);
		}
	}

	/**
	 * Lookup per cf. Come findByEmail: ritorna {@code null} se il cf non esiste,
	 * NON lancia EntitaNonTrovataException. La validazione lo usa per rifiutare un cf
	 * gia' registrato. Solo gli errori tecnici diventano BusinessException (500).
	 */
	public Utente findByCf(SqlSession sessione, String cf) throws BusinessException {
		log.debug("[UtenteRepository] findByCf - START, cf={}", cf);
		try {
			return getMapper(sessione).findByCf(cf);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] findByCf - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dell'utente per cf", eccezione);
		}
	}

	/**
	 * IDENTIFICAZIONE del chiamante per codice account, con congruenza dell'email:
	 * ritorna il {@link Chiamante} (id, ruolo, stato) SOLO se codice ed email
	 * appartengono allo stesso utente, altrimenti {@code null} (opaco). Proiezione
	 * minima: niente PII, niente password. Come findByEmail NON lancia
	 * EntitaNonTrovataException; solo gli errori tecnici diventano BusinessException
	 * (500).
	 */
	public Chiamante findChiamanteByCodiceAccountEmail(SqlSession sessione, String codiceAccount, String email)
			throws BusinessException {
		log.debug("[UtenteRepository] findChiamanteByCodiceAccountEmail - START, codiceAccount={}", codiceAccount);
		try {
			return getMapper(sessione).findChiamanteByCodiceAccountEmail(codiceAccount, email);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] findChiamanteByCodiceAccountEmail - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'identificazione del chiamante per codice account", eccezione);
		}
	}

	/**
	 * Inserisce l'utente e lo ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato.
	 */
	public Utente insert(SqlSession sessione, Utente utente) throws BusinessException {
		log.debug("[UtenteRepository] insert - START, utente={}", utente);
		try {
			getMapper(sessione).insert(utente);
			log.debug("[UtenteRepository] insert - OK");
			return utente;
		} catch (PersistenceException eccezione) {
			log.error("[UtenteRepository] insert - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Violazione di vincolo durante il salvataggio dell'utente", eccezione);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio dell'utente", eccezione);
		}
	}

	/** Aggiorna l'utente (gia' modificato dal chiamante) e lo ritorna. */
	public Utente update(SqlSession sessione, Utente utente) throws BusinessException {
		log.debug("[UtenteRepository] update - START, utente={}", utente);
		try {
			getMapper(sessione).update(utente);
			log.debug("[UtenteRepository] update - OK");
			return utente;
		} catch (PersistenceException eccezione) {
			log.error("[UtenteRepository] update - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Violazione di vincolo durante l'aggiornamento dell'utente", eccezione);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] update - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dell'utente", eccezione);
		}
	}

	/** Elimina l'utente per id. */
	/**
	 * Aggiorna il SOLO stato dell'utente (1 attivo / 2 disattivato). Unico punto in cui
	 * ID_STATO viene scritto: insert/update lo escludono. Lo usano disattivaUtente e
	 * riattivaUtente.
	 */
	public void aggiornaStato(SqlSession sessione, Integer id, Integer idStato) throws BusinessException {
		log.debug("[UtenteRepository] aggiornaStato - START, id={}, idStato={}", id, idStato);
		try {
			getMapper(sessione).aggiornaStato(id, idStato);
			log.debug("[UtenteRepository] aggiornaStato - OK");
		} catch (PersistenceException eccezione) {
			log.error("[UtenteRepository] aggiornaStato - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Violazione di vincolo durante l'aggiornamento dello stato dell'utente",
					eccezione);
		} catch (Exception eccezione) {
			log.error("[UtenteRepository] aggiornaStato - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dello stato dell'utente", eccezione);
		}
	}

}
