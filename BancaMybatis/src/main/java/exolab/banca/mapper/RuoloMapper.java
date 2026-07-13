package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.Ruolo;

/**
 * Mapper MyBatis dell'entita' Ruolo.
 * Le firme di sola lettura sono collegate agli id delle query in ruolo.xml
 * (namespace = exolab.banca.mapper.RuoloMapper).
 */
public interface RuoloMapper {

	Ruolo findById(Integer id);

	List<Ruolo> findAll();
}
