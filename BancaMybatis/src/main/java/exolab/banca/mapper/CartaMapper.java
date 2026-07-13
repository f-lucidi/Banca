package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.Carta;

/**
 * Mapper MyBatis dell'entita' Carta.
 * Le 5 firme CRUD sono collegate agli id delle query in carta.xml
 * (namespace = exolab.banca.mapper.CartaMapper).
 */
public interface CartaMapper {

	void insert(Carta carta);

	void update(Carta carta);

	void delete(Integer id);

	Carta findById(Integer id);

	List<Carta> findAll();
}
