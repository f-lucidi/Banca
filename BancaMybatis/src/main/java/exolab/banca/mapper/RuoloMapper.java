package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.Ruolo;

/**
 * Mapper MyBatis dell'entita' Ruolo.
 * Le 5 firme CRUD sono collegate agli id delle query in ruolo.xml
 * (namespace = exolab.banca.mapper.RuoloMapper).
 */
public interface RuoloMapper {

	void insert(Ruolo ruolo);

	void update(Ruolo ruolo);

	void delete(Integer id);

	Ruolo findById(Integer id);

	List<Ruolo> findAll();
}
