package exolab.banca.crud;

import java.util.HashMap;
import java.util.Map;

import org.apache.ibatis.session.SqlSession;

import exolab.banca.mapper.LockMapper;

/**
 * Repository del lock GLOBALE a DB (DBMS_LOCK). Come gli altri repository NON possiede
 * la SqlSession: la riceve come parametro da chi ha aperto l'operazione, cosi' la
 * REQUEST/RELEASE del lock girano sulla STESSA sessione (connessione) del lavoro.
 *
 * Un solo id numerico ({@link #LOCK_ID}) = il lock unico dell'applicazione, chiesto da
 * tutti in X_MODE (esclusivo).
 */
public class LockRepository {

	/** Nome numerico del lock globale unico (arbitrario ma fisso e condiviso). */
	public static final int LOCK_ID = 1000;

	// codici di ritorno di DBMS_LOCK.REQUEST
	public static final int ESITO_OK = 0;
	public static final int ESITO_TIMEOUT = 1;
	public static final int ESITO_GIA_POSSEDUTO = 4;

	private LockMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(LockMapper.class);
	}

	/** REQUEST esclusiva con attesa limitata (secondi). Ritorna l'esito DBMS_LOCK. */
	public int richiediLockEsclusivoConTimeout(SqlSession sessione, int timeoutSecondi) {
		Map<String, Object> parametri = new HashMap<>();
		parametri.put("lockId", LOCK_ID);
		parametri.put("timeout", timeoutSecondi);
		getMapper(sessione).richiediLockEsclusivoConTimeout(parametri);
		return leggiEsito(parametri);
	}

	/** REQUEST esclusiva bloccante (MAXWAIT): aspetta finche' non lo ottiene. */
	public int richiediLockEsclusivoBloccante(SqlSession sessione) {
		Map<String, Object> parametri = new HashMap<>();
		parametri.put("lockId", LOCK_ID);
		getMapper(sessione).richiediLockEsclusivoBloccante(parametri);
		return leggiEsito(parametri);
	}

	/** RELEASE del lock globale sulla sessione corrente. */
	public int rilasciaLock(SqlSession sessione) {
		Map<String, Object> parametri = new HashMap<>();
		parametri.put("lockId", LOCK_ID);
		getMapper(sessione).rilasciaLock(parametri);
		return leggiEsito(parametri);
	}

	private int leggiEsito(Map<String, Object> parametri) {
		Object esito = parametri.get("esito");
		return null == esito ? -1 : ((Number) esito).intValue();
	}
}
