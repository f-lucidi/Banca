package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.ContoMapper;
import exolab.banca.model.Conto;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Repository dell'entita' Conto.
 *
 * Classe di soli metodi STATICI: NON possiede la SqlSession, che le arriva come
 * PARAMETRO da chi ha aperto la transazione (la testa CommonController). Nessuno
 * stato d'istanza, nessun costruttore. Le SCRITTURE catturano la PersistenceException
 * (vincolo unico/FK/NOT NULL) -> ViolazioneVincoloException (409), il resto ->
 * BusinessException (500); le LETTURE -> BusinessException (500).
 */
public final class ContoRepository {
	private static final Logger log = LogManager.getLogger(ContoRepository.class);

	private ContoRepository() {
		// utility class: solo metodi statici, nessuna istanza
	}

	// recupera il mapper dalla sessione passata dal chiamante
	private static ContoMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(ContoMapper.class);
	}

	/**
	 * Lookup per id: se il conto non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public static Conto findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[ContoRepository] findById - START, id={}", id);
		try {
			Conto conto = getMapper(sessione).findById(id);
			if (null == conto) {
				log.debug("[ContoRepository] findById - conto inesistente con id {}", id);
				throw new EntitaNonTrovataException("Conto non trovato con id " + id);
			}
			return conto;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[ContoRepository] findById - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del conto con id " + id, eccezione);
		}
	}

	/** Elenco completo. Gli errori tecnici diventano BusinessException (500). */
	public static List<Conto> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[ContoRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[ContoRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei conti", eccezione);
		}
	}

	/**
	 * Inserisce il conto e lo ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato. Il SALDO lo mette il DB (DEFAULT 0).
	 */
	public static Conto insert(SqlSession sessione, Conto conto) throws BusinessException {
		log.debug("[ContoRepository] insert - START, conto={}", conto);
		try {
			getMapper(sessione).insert(conto);
			log.debug("[ContoRepository] insert - OK");
			return conto;
		} catch (PersistenceException eccezione) {
			log.error("[ContoRepository] insert - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante il salvataggio del conto", eccezione);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio del conto", eccezione);
		}
	}

	/** Aggiorna il conto (gia' modificato dal chiamante) e lo ritorna. Il SALDO non viene toccato. */
	public static Conto update(SqlSession sessione, Conto conto) throws BusinessException {
		log.debug("[ContoRepository] update - START, conto={}", conto);
		try {
			getMapper(sessione).update(conto);
			log.debug("[ContoRepository] update - OK");
			return conto;
		} catch (PersistenceException eccezione) {
			log.error("[ContoRepository] update - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'aggiornamento del conto", eccezione);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] update - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento del conto", eccezione);
		}
	}

	/**
	 * Aggiorna il SOLO saldo del conto (id + saldo dell'oggetto passato). Usato dai
	 * Movimenti: applica o storna l'effetto sul saldo. Il nuovo saldo lo calcola il
	 * chiamante (CalcoloSaldo), che garantisce SALDO &gt;= 0 prima di arrivare qui.
	 */
	public static void aggiornaSaldo(SqlSession sessione, Conto conto) throws BusinessException {
		log.debug("[ContoRepository] aggiornaSaldo - START, id={}, saldo={}", conto.getId(), conto.getSaldo());
		try {
			getMapper(sessione).aggiornaSaldo(conto);
			log.debug("[ContoRepository] aggiornaSaldo - OK");
		} catch (PersistenceException eccezione) {
			log.error("[ContoRepository] aggiornaSaldo - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'aggiornamento del saldo del conto",
					eccezione);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] aggiornaSaldo - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento del saldo del conto", eccezione);
		}
	}

	/** Elimina il conto per id. */
	public static void delete(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[ContoRepository] delete - START, id={}", id);
		try {
			getMapper(sessione).delete(id);
			log.debug("[ContoRepository] delete - OK");
		} catch (PersistenceException eccezione) {
			log.error("[ContoRepository] delete - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'eliminazione del conto", eccezione);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] delete - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'eliminazione del conto", eccezione);
		}
	}
}
