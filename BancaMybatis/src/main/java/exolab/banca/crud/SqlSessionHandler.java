package exolab.banca.crud;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mybatis.SqlMapFactory;

/**
 * Gestore del ciclo di vita della SqlSession e della transazione.
 *
 * Lo ESTENDONO tutti i Controller - la TESTA ({@code CommonController}) e ogni
 * tentacolo - perche' ciascuno di essi ha operazioni AUTONOME, per le quali possiede
 * la propria sessione. La SqlSession e' un CAMPO D'ISTANZA dell'handler:
 * getSqlSession() la crea pigramente dalla SqlSessionFactory (singleton condiviso in
 * {@link SqlMapFactory}) e la riusa per tutta l'operazione; chiudiInSicurezza() la
 * chiude nel finally, cosi' la prossima operazione ne apre una fresca ("nasce e muore
 * a ogni operazione"). La transazione la demarca il Controller: begin() in cima alla
 * scrittura, commit() alla fine, rollbackSeAttiva() nel catch.
 *
 * NB: ereditare questa classe NON significa che ogni metodo apra una sessione. Nei
 * Controller convivono due tipi di metodi:
 * <ul>
 * <li>AUTONOMI (senza SqlSession in firma): usano i metodi di questo handler -
 * begin()/commit() in scrittura, getSqlSession() in sola lettura, chiudiInSicurezza()
 * nel finally. Li chiama l'ApiImpl;</li>
 * <li>INTERNI (con SqlSession come PRIMO parametro): lavorano sulla sessione di CHI li
 * chiama e la girano ai Repository (statici, senza stato di sessione). NON devono MAI
 * usare getSqlSession() ne' committare: aprirebbero una seconda transazione e
 * l'operazione del chiamante smetterebbe di essere atomica. E' cosi' che la testa puo'
 * comporre piu' tentacoli sotto un solo commit (vedi
 * {@code CommonController#disattivaUtente}).</li>
 * </ul>
 */
public class SqlSessionHandler {
	private static final Logger log = LogManager.getLogger(SqlSessionHandler.class);

	// SqlSession dell'operazione in corso: creata pigramente, chiusa alla fine
	private SqlSession sqlSession;

	/**
	 * Ritorna la SqlSession dell'operazione, creandola se non esiste ancora. La
	 * STESSA sessione viene riusata per tutte le chiamate del metodo, cosi' lettura,
	 * scritture e commit lavorano sulla stessa transazione.
	 */
	public SqlSession getSqlSession() {
		if (null == sqlSession) {
			sqlSession = SqlMapFactory.getSqlSessionFactory().openSession();
		}
		return sqlSession;
	}

	/**
	 * Apre la transazione. Da chiamare dal Controller in cima ai metodi di scrittura,
	 * a fare da contraltare esplicito al commit().
	 *
	 * MyBatis non ha un begin(): e' openSession() ad aprire la sessione con l'autocommit
	 * DISATTIVATO, ed e' da li' che la transazione esiste. Questo metodo quindi non
	 * "inizia" nulla che getSqlSession() non farebbe da solo alla prima query: forza
	 * l'apertura SUBITO, in un punto dichiarato, invece di lasciarla accadere per effetto
	 * collaterale della prima lettura. Il beneficio e' di leggibilita': la scrittura si
	 * legge begin() ... commit() come nei controller JPA della Libreria, e il commit non
	 * sembra piu' orfano.
	 */
	public void begin() {
		getSqlSession();
		log.debug("[{}] transazione aperta", SqlSessionHandler.class.getSimpleName());
	}

	/** Conferma la transazione. Da chiamare dal Controller a fine scrittura. */
	public void commit() {
		if (null != sqlSession) {
			sqlSession.commit();
		}
	}

	/**
	 * Da chiamare nei CATCH dei metodi di scrittura: annulla il lavoro pendente quando
	 * il commit non e' stato raggiunto per un errore.
	 *
	 * Nel catch e non nel finally: nel finally girerebbe anche dopo un commit riuscito,
	 * e un rollback su una transazione gia' confermata non annulla nulla ma e' lavoro
	 * inutile su una sessione che sta per chiudersi. Il finally resta il posto di
	 * {@link #chiudiInSicurezza()}, che invece deve girare SEMPRE.
	 *
	 * @param contestoMetodo nome del metodo chiamante, solo per il log
	 */
	public void rollbackSeAttiva(String contestoMetodo) {
		if (null != sqlSession) {
			sqlSession.rollback();
			log.debug("[{}] {} - rollback eseguito", SqlSessionHandler.class.getSimpleName(), contestoMetodo);
		}
	}

	/**
	 * Da chiamare SEMPRE nel finally del metodo di servizio: chiude la SqlSession
	 * (rilascio della connessione) e la azzera, cosi' la prossima operazione ne apre
	 * una fresca (obbligatorio: pena connection leak o riuso di una sessione chiusa).
	 */
	public void chiudiInSicurezza() {
		if (null == sqlSession) {
			log.debug("[SqlSessionHandler] SqlSession nulla");
		} else {
			sqlSession.close();
			sqlSession = null;
			log.debug("[SqlSessionHandler] SqlSession chiusa");
		}
	}
}
