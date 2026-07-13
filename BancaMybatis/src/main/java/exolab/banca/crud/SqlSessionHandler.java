package exolab.banca.crud;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mybatis.SqlMapFactory;

/**
 * Gestore del ciclo di vita della SqlSession e della transazione.
 *
 * Equivalente MyBatis dell'EntityManagerHandler di Libreria: i Controller lo
 * ESTENDONO ed ereditano la sessione. La SqlSession e' un CAMPO D'ISTANZA
 * dell'handler (come l'EntityManager in Libreria): getSqlSession() la crea
 * pigramente dalla {@link SqlSessionFactory} (singleton condiviso in
 * {@link SqlMapFactory}) e la riusa per tutta l'operazione; chiudiInSicurezza()
 * la chiude nel finally, cosi' la prossima operazione ne apre una fresca
 * ("nasce e muore a ogni operazione"). La transazione la demarca il Controller:
 * commit() a fine scrittura, rollbackSeAttiva() nel catch.
 *
 * NB: i metodi CRUD NON stanno qui: sono nei Repository, che ricevono la
 * SqlSession dal costruttore.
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
	 * Condivide una SqlSession APERTA ALTROVE (dalla testa {@code CommonController}) con
	 * questo bean-tentacolo. Il tentacolo lavora cosi' sulla STESSA sessione/transazione
	 * della testa - non ne apre una propria e non la chiude: apertura, commit, rollback e
	 * chiusura restano di competenza della testa. E' il meccanismo che tiene ATOMICHE le
	 * operazioni cross-controller (movimento+saldo, bonifico): un solo commit.
	 */
	public void impostaSessione(SqlSession sqlSession) {
		this.sqlSession = sqlSession;
	}

	/** Conferma la transazione. Da chiamare dal Controller a fine scrittura. */
	public void commit() {
		if (null != sqlSession) {
			sqlSession.commit();
		}
	}

	/**
	 * Da chiamare nel finally dei metodi di scrittura, PRIMA di chiudiInSicurezza():
	 * annulla il lavoro pendente se il commit non e' stato raggiunto (per un errore).
	 * Dopo un commit andato a buon fine non c'e' nulla da annullare.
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
			return;
		}
		sqlSession.close();
		sqlSession = null;
		log.debug("[SqlSessionHandler] SqlSession chiusa");
	}
}
