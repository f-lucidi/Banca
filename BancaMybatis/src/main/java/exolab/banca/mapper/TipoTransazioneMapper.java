package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.TipoTransazione;

/**
 * Mapper MyBatis dell'entita' TipoTransazione.
 * Le firme di sola lettura sono collegate agli id delle query in tipoTransazione.xml
 * (namespace = exolab.banca.mapper.TipoTransazioneMapper).
 */
public interface TipoTransazioneMapper {

	TipoTransazione findById(Integer id);

	/** Lookup per descrizione (serve al bonifico: risolve BONIFICO_USCITA/BONIFICO_ENTRATA). */
	TipoTransazione findByDescrizione(String descrizione);

	List<TipoTransazione> findAll();
}
