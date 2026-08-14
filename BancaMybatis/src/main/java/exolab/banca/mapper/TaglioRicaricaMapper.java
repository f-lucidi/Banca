package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.TaglioRicarica;

/**
 * Mapper MyBatis dell'entita' TaglioRicarica (sola lettura).
 * Le firme sono collegate agli id delle query in taglioRicarica.xml
 * (namespace = exolab.banca.mapper.TaglioRicaricaMapper).
 */
public interface TaglioRicaricaMapper {

	List<TaglioRicarica> findAll();
}
