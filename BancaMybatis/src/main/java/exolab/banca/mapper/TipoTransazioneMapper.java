package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.TipoTransazione;

/**
 * Mapper MyBatis dell'entita' TipoTransazione.
 * Le 5 firme CRUD sono collegate agli id delle query in tipoTransazione.xml
 * (namespace = exolab.banca.mapper.TipoTransazioneMapper).
 */
public interface TipoTransazioneMapper {

	void insert(TipoTransazione tipoTransazione);

	void update(TipoTransazione tipoTransazione);

	void delete(Integer id);

	TipoTransazione findById(Integer id);

	List<TipoTransazione> findAll();
}
