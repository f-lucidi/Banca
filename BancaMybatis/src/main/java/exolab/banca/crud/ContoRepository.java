package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.ContoMapper;
import exolab.banca.model.Conto;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Repository dell'entita' Conto.
 *
 * NON possiede la SqlSession: NON e' piu' un campo. La sessione arriva come
 * PARAMETRO ai metodi da chi ha aperto la transazione (la testa CommonController).
 * L'oggetto e' senza stato; lo si istanzia al volo. Le SCRITTURE catturano la
 * PersistenceException (vincolo unico/FK/NOT NULL) -> TipoErrore.VIOLAZIONE_VINCOLO
 * (409), il resto -> BusinessException (500); le LETTURE -> BusinessException (500).
 */
public class ContoRepository {
	private static final Logger log = LogManager.getLogger(ContoRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private ContoMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(ContoMapper.class);
	}

	/**
	 * Lookup per id: se il conto non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public Conto findById(SqlSession sessione, Integer id) throws BusinessException {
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

	/**
	 * Lookup per IBAN (serve al bonifico: il destinatario si indica per IBAN). Se il
	 * conto non esiste LANCIA EntitaNonTrovataException (404), come findById.
	 */
	public Conto findByIban(SqlSession sessione, String iban) throws BusinessException {
		log.debug("[ContoRepository] findByIban - START, iban={}", iban);
		try {
			Conto conto = getMapper(sessione).findByIban(iban);
			if (null == conto) {
				log.debug("[ContoRepository] findByIban - conto inesistente con iban {}", iban);
				throw new EntitaNonTrovataException("Conto non trovato con iban " + iban);
			}
			return conto;
		} catch (BusinessException eccezione) {
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[ContoRepository] findByIban - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del conto con iban " + iban, eccezione);
		}
	}

	/**
	 * Esistenza di un conto con quell'IBAN via COUNT: ritorna 0/1, mai null e senza
	 * caricare l'aggregato. A differenza di findByIban (che sul non trovato da' 404),
	 * qui l'assenza e' un esito normale. Serve al pre-check anti-duplicato in creaConto.
	 */
	public boolean esisteConIban(SqlSession sessione, String iban) throws BusinessException {
		log.debug("[ContoRepository] esisteConIban - START, iban={}", iban);
		try {
			return getMapper(sessione).countByIban(iban) > 0;
		} catch (Exception eccezione) {
			log.error("[ContoRepository] esisteConIban - ERRORE", eccezione);
			throw new BusinessException("Errore durante la verifica dell'IBAN " + iban, eccezione);
		}
	}

	/**
	 * Lookup del conto per ID_CARTA (dalla carta si risale al conto da addebitare).
	 * ID_CARTA e' UNIQUE -> al piu' un conto. Come findById/findByIban, sul non trovato
	 * LANCIA EntitaNonTrovataException (404): il chiamante ha gia' verificato le
	 * credenziali carta, quindi il 404 non fa da oracolo. Gli errori tecnici diventano
	 * BusinessException (500).
	 */
	public Conto findByIdCarta(SqlSession sessione, Integer idCarta) throws BusinessException {
		log.debug("[ContoRepository] findByIdCarta - START, idCarta={}", idCarta);
		try {
			Conto conto = getMapper(sessione).findByIdCarta(idCarta);
			if (null == conto) {
				log.debug("[ContoRepository] findByIdCarta - nessun conto per la carta {}", idCarta);
				throw new EntitaNonTrovataException("Nessun conto associato alla carta " + idCarta);
			}
			return conto;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[ContoRepository] findByIdCarta - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del conto per carta " + idCarta, eccezione);
		}
	}

	/** Elenco completo. Gli errori tecnici diventano BusinessException (500). */
	public List<Conto> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[ContoRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[ContoRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei conti", eccezione);
		}
	}

	/**
	 * I conti di UN utente, chiusi compresi. Lista VUOTA se l'utente non ne ha: non e'
	 * un 404, e non lo e' nemmeno se l'utente non esiste - l'esistenza la verifica il
	 * controller prima di arrivare qui. Gli errori tecnici diventano BusinessException
	 * (500).
	 */
	public List<Conto> findByUtente(SqlSession sessione, Integer idUtente) throws BusinessException {
		log.debug("[ContoRepository] findByUtente - START, idUtente={}", idUtente);
		try {
			return getMapper(sessione).findByUtente(idUtente);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] findByUtente - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei conti dell'utente " + idUtente, eccezione);
		}
	}

	/**
	 * Inserisce il conto e lo ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato. Il SALDO lo mette il DB (DEFAULT 0).
	 */
	public Conto insert(SqlSession sessione, Conto conto) throws BusinessException {
		log.debug("[ContoRepository] insert - START, conto={}", conto);
		try {
			getMapper(sessione).insert(conto);
			log.debug("[ContoRepository] insert - OK");
			return conto;
		} catch (PersistenceException eccezione) {
			log.error("[ContoRepository] insert - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Violazione di vincolo durante il salvataggio del conto", eccezione);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio del conto", eccezione);
		}
	}

	/** Aggiorna il conto (gia' modificato dal chiamante) e lo ritorna. Il SALDO non viene toccato. */
	public Conto update(SqlSession sessione, Conto conto) throws BusinessException {
		log.debug("[ContoRepository] update - START, conto={}", conto);
		try {
			getMapper(sessione).update(conto);
			log.debug("[ContoRepository] update - OK");
			return conto;
		} catch (PersistenceException eccezione) {
			log.error("[ContoRepository] update - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Violazione di vincolo durante l'aggiornamento del conto", eccezione);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] update - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento del conto", eccezione);
		}
	}

	/**
	 * Aggiorna il SOLO stato del conto (1 attivo / 2 disattivato). Unico punto in cui
	 * ID_STATO viene scritto: insert/update lo escludono. Lo usa disattivaConto, che
	 * disattiva invece di cancellare.
	 */
	public void aggiornaStato(SqlSession sessione, Integer id, Integer idStato) throws BusinessException {
		log.debug("[ContoRepository] aggiornaStato - START, id={}, idStato={}", id, idStato);
		try {
			getMapper(sessione).aggiornaStato(id, idStato);
			log.debug("[ContoRepository] aggiornaStato - OK");
		} catch (PersistenceException eccezione) {
			log.error("[ContoRepository] aggiornaStato - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Violazione di vincolo durante l'aggiornamento dello stato del conto",
					eccezione);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] aggiornaStato - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dello stato del conto", eccezione);
		}
	}

	/**
	 * Aggiorna lo stato di TUTTI i conti di un utente: cascata di disattivaUtente e
	 * riattivaUtente. Un solo UPDATE, sulla sessione di chi chiama (quindi nella stessa
	 * transazione dell'utente): o cambiano stato utente e conti, o non cambia niente.
	 */
	public void aggiornaStatoPerUtente(SqlSession sessione, Integer idUtente, Integer idStato)
			throws BusinessException {
		log.debug("[ContoRepository] aggiornaStatoPerUtente - START, idUtente={}, idStato={}", idUtente, idStato);
		try {
			getMapper(sessione).aggiornaStatoPerUtente(idUtente, idStato);
			log.debug("[ContoRepository] aggiornaStatoPerUtente - OK");
		} catch (PersistenceException eccezione) {
			log.error("[ContoRepository] aggiornaStatoPerUtente - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, 
					"Violazione di vincolo durante l'aggiornamento dello stato dei conti dell'utente", eccezione);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] aggiornaStatoPerUtente - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dello stato dei conti dell'utente", eccezione);
		}
	}

	/**
	 * Aggiorna il SOLO saldo del conto (id + saldo dell'oggetto passato). Usato dai
	 * Movimenti: applica o storna l'effetto sul saldo. Il nuovo saldo lo calcola il
	 * chiamante (CalcoloSaldo), che garantisce SALDO &gt;= 0 prima di arrivare qui.
	 */
	public void aggiornaSaldo(SqlSession sessione, Conto conto) throws BusinessException {
		log.debug("[ContoRepository] aggiornaSaldo - START, id={}, saldo={}", conto.getId(), conto.getSaldo());
		try {
			getMapper(sessione).aggiornaSaldo(conto);
			log.debug("[ContoRepository] aggiornaSaldo - OK");
		} catch (PersistenceException eccezione) {
			log.error("[ContoRepository] aggiornaSaldo - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Violazione di vincolo durante l'aggiornamento del saldo del conto",
					eccezione);
		} catch (Exception eccezione) {
			log.error("[ContoRepository] aggiornaSaldo - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento del saldo del conto", eccezione);
		}
	}

}
