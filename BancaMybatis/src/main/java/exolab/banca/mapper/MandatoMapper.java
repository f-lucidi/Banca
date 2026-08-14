package exolab.banca.mapper;

import org.apache.ibatis.annotations.Param;

import exolab.banca.model.Mandato;

/**
 * Mapper MyBatis dell'entita' Mandato (namespace = exolab.banca.mapper.MandatoMapper,
 * collegato a mandato.xml).
 *
 * insert alla sottoscrizione, findByRum come entrypoint dell'addebito mensile (il
 * client manda solo il RUM).
 */
public interface MandatoMapper {

	/**
	 * Inserisce un mandato. useGeneratedKeys valorizza l'id generato sull'oggetto
	 * passato. ultimo_mese_addebitato non si scrive qui: colonna nullable non mappata.
	 */
	void insert(Mandato mandato);

	/** Lookup per RUM: entrypoint dell'addebito. Porta con se' la carta associata. */
	Mandato findByRum(String rum);

	/**
	 * Aggiorna il SOLO stato del mandato individuato per RUM. E' l'UNICO punto in cui
	 * la colonna ID_STATO_MANDATO viene scritta dopo l'insert. Gemello di
	 * ContoMapper.aggiornaStato, ma la chiave qui e' il RUM (univoco), non l'id numerico.
	 */
	void aggiornaStato(@Param("rum") String rum, @Param("idStato") Integer idStato);
}