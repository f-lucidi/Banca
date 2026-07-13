package exolab.banca.crud;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mybatis.SqlMapFactory;

/**
 * Gestore del ciclo di vita della SqlSession e della transazione.
 *
 * Lo ESTENDE la sola TESTA ({@code CommonController}), che possiede la sessione: la
 * SqlSession e' un CAMPO D'ISTANZA dell'handler. getSqlSession() la crea pigramente
 * dalla SqlSessionFactory (singleton condiviso in {@link SqlMapFactory}) e la riusa
 * per tutta l'operazione; chiudiInSicurezza() la chiude nel finally, cosi' la prossima
 * operazione ne apre una fresca ("nasce e muore a ogni operazione"). La transazione la
 * demarca la testa: commit() a fine scrittura, rollbackSeAttiva() nel catch.
 *
 * NB: i tentacoli NON estendono piu' questa classe: ricevono la sessione dalla testa
 * come PARAMETRO dei metodi e la girano ai Repository (statici), a loro volta senza
 * stato di sessione.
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
