package exolab.banca.mapper;

import exolab.banca.model.Carta;

/**
 * Mapper MyBatis dell'entita' Carta.
 * Solo la lettura per id (findById), collegata alla query in carta.xml
 * (namespace = exolab.banca.mapper.CartaMapper).
 */
public interface CartaMapper {

	Carta findById(Integer id);
}
