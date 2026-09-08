package exolab.banca.concurrency;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

import org.apache.ibatis.session.SqlSession;

import exolab.banca.crud.LockRepository;
import exolab.banca.mybatis.SqlMapFactory;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Lock dell'applicazione in DIFESA IN PROFONDITA': un {@link ReentrantLock} in-JVM
 * (veloce, coordina i thread di QUESTA JVM) PIU' il lock globale a DB via
 * {@link LockRepository} (DBMS_LOCK, coordina sessioni e NODI diversi). Ogni operazione
 * prende entrambi; se un domani ci fossero due WildFly, il lock in-JVM non basterebbe e
 * il lock a DB farebbe da rete.
 *
 * ORDINE per evitare deadlock tra i due lock: acquisizione JVM -> DB, rilascio DB ->
 * JVM (sempre lo stesso ovunque).
 *
 * SESSIONE del lock DB: DEDICATA e {@link ThreadLocal}, NON quella di lavoro. Il
 * DBMS_LOCK e' legato alla sessione/connessione che fa la REQUEST, quindi dev'essere la
 * STESSA per REQUEST e RELEASE; usarne una dedicata la rende indipendente dal ciclo di
 * vita della sessione di lavoro (che i metodi branch chiudono prima che il dispatcher
 * rilasci il lock). Acquisizione e rilascio girano sullo stesso thread, quindi il
 * ThreadLocal restituisce la stessa sessione anche a istanze diverse di LockManager.
 *
 * <ul>
 * <li>{@link #eseguiLockBloccante()}: entrambi BLOCCANTI (JVM lock(), DB MAXWAIT). Solo
 * dove serve la CERTEZZA di esecuzione (lo scheduler): non si arrende mai.</li>
 * <li>{@link #eseguiLockConTimeout()}: entrambi con timeout di
 * {@link #TIMEOUT_30_SECONDI}s. I controller: se non prendono il turno -> 503.</li>
 * <li>{@link #rilasciaLock()}: DB poi JVM; da chiamare SEMPRE nel finally.</li>
 * </ul>
 */
public class LockManager {

	public static final ReentrantLock LOCK = new ReentrantLock();
	public static final Integer TIMEOUT_30_SECONDI = 30;

	// sessione DEDICATA al lock DB, una per thread (vedi javadoc di classe)
	private static final ThreadLocal<SqlSession> SESSIONE_LOCK = new ThreadLocal<>();

	private final LockRepository lockRepository = new LockRepository();

	// ATTESA BLOCCANTE (JVM + DB), SENZA TIMEOUT: DA USARE SOLO DOVE SERVE LA CERTEZZA CHE L'OPERAZIONE VENGA ESEGUITA
	public void eseguiLockBloccante() {
		LOCK.lock();
		lockRepository.richiediLockEsclusivoBloccante(apriSessioneLock());
	}

	// ATTESA CON TIMEOUT (JVM + DB): SE NON RIESCE A PRENDERE IL LOCK ENTRO TOT SECONDI LANCIA ECCEZIONE (503)
	public void eseguiLockConTimeout() throws BusinessException {
		// 1) JVM per primo
		try {
			boolean isPreso = LOCK.tryLock(TIMEOUT_30_SECONDI, TimeUnit.SECONDS);
			if (!isPreso) {
				throw new BusinessException(TipoErrore.SERVIZIO_NON_DISPONIBILE,
						"Sistema in elaborazione, riprovare a breve");
			}
		} catch (InterruptedException interrotto) {
			Thread.currentThread().interrupt();
			throw new BusinessException(TipoErrore.TECNICO, "attesa del lock interrotta", interrotto);
		}
		// 2) DB con lo stesso timeout. Se non lo prende, chiudo la sessione dedicata e
		// rilascio SUBITO il JVM (gia' preso), poi 503.
		int esito = lockRepository.richiediLockEsclusivoConTimeout(apriSessioneLock(), TIMEOUT_30_SECONDI);
		if (LockRepository.ESITO_OK != esito && LockRepository.ESITO_GIA_POSSEDUTO != esito) {
			chiudiSessioneLock();
			LOCK.unlock();
			throw new BusinessException(TipoErrore.SERVIZIO_NON_DISPONIBILE,
					"Sistema in elaborazione, riprovare a breve");
		}
	}

	// DA CHIAMARE SEMPRE NEL finally PER SBLOCCARE (DB prima, JVM poi)
	public void rilasciaLock() {
		try {
			// rilascio il DB solo se questo thread possiede il lock (li prende insieme)
			if (LOCK.isHeldByCurrentThread()) {
				SqlSession sessione = SESSIONE_LOCK.get();
				if (null != sessione) {
					lockRepository.rilasciaLock(sessione);
				}
			}
		} finally {
			chiudiSessioneLock();
			if (LOCK.isHeldByCurrentThread()) {
				LOCK.unlock();
			}
		}
	}

	/** Apre (una volta per thread) la sessione dedicata al lock DB e la memorizza. */
	private SqlSession apriSessioneLock() {
		SqlSession sessione = SESSIONE_LOCK.get();
		if (null == sessione) {
			sessione = SqlMapFactory.getSqlSessionFactory().openSession();
			SESSIONE_LOCK.set(sessione);
		}
		return sessione;
	}

	/** Chiude e dimentica la sessione dedicata del thread (rilascio connessione). */
	private void chiudiSessioneLock() {
		SqlSession sessione = SESSIONE_LOCK.get();
		if (null != sessione) {
			sessione.close();
			SESSIONE_LOCK.remove();
		}
	}
}
