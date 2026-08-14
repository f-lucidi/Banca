package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.GestoreTelefonico;

/**
 * Mapper MyBatis dell'entita' GestoreTelefonico (sola lettura).
 * Le firme sono collegate agli id delle query in gestoreTelefonico.xml
 * (namespace = exolab.banca.mapper.GestoreTelefonicoMapper).
 */
public interface GestoreTelefonicoMapper {

	List<GestoreTelefonico> findAll();
}
