package exolab.banca.mapper;

import exolab.banca.model.Ruolo;

/**
 * Mapper MyBatis dell'entita' Ruolo.
 * Sola lettura per id (findById), collegata alla query in ruolo.xml
 * (namespace = exolab.banca.mapper.RuoloMapper).
 */
public interface RuoloMapper {

	Ruolo findById(Integer id);
}
