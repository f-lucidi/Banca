package exolab.banca.mybatis;

import java.io.Reader;

import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

/**
 * Provider del SINGLETON {@link SqlSessionFactory}.
 *
 * La factory e' costosa (legge datasource.xml e costruisce l'intera config
 * MyBatis) ed e' thread-safe: va costruita UNA sola volta e condivisa, come la
 * EntityManagerFactory in Libreria. Le {@code SqlSession} (per-operazione,
 * economiche) NON stanno piu' qui: le crea e le possiede
 * {@link exolab.banca.crud.SqlSessionHandler}, come l'EntityManagerHandler
 * possiede l'EntityManager.
 *
 * Classe di soli metodi statici: non si istanzia, niente piu' ThreadLocal.
 */
public final class SqlMapFactory {

	private static final String RESOURCE = "datasource.xml";

	// volatile + double-checked locking: costruita una sola volta, poi condivisa
	private static volatile SqlSessionFactory sqlSessionFactory;

	private SqlMapFactory() {
		// utility class: solo metodi statici
	}

	/** Ritorna la SqlSessionFactory singleton, costruendola al primo accesso. */
	public static SqlSessionFactory getSqlSessionFactory() {
		if (null == sqlSessionFactory) {
			synchronized (SqlMapFactory.class) {
				if (null == sqlSessionFactory) {
					try (Reader reader = Resources.getResourceAsReader(RESOURCE)) {
						sqlSessionFactory = new SqlSessionFactoryBuilder().build(reader);
					} catch (Exception eccezione) {
						throw new IllegalStateException(
								"Impossibile costruire la SqlSessionFactory da " + RESOURCE, eccezione);
					}
				}
			}
		}
		return sqlSessionFactory;
	}
}
