package exolab.banca.mapper;

import java.util.Map;

/**
 * Mapper del lock GLOBALE a DB (DBMS_LOCK). Le firme sono collegate agli id delle
 * statement in lock.xml (namespace = exolab.banca.mapper.LockMapper).
 *
 * Ogni metodo riceve una Map con {@code lockId} (e {@code timeout} dove serve) come
 * parametri IN; l'esito di DBMS_LOCK viene scritto DALLA statement CALLABLE nella
 * stessa Map sotto la chiave {@code esito} (parametro OUT). Niente valore di ritorno:
 * si rilegge {@code esito} dalla Map dopo la chiamata.
 */
public interface LockMapper {

	void richiediLockEsclusivoConTimeout(Map<String, Object> parametri);

	void richiediLockEsclusivoBloccante(Map<String, Object> parametri);

	void rilasciaLock(Map<String, Object> parametri);
}
