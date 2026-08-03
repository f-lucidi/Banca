package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.Stato;

/**
 * Mapper MyBatis dell'entita' Stato (tipologica, sola lettura).
 * Le firme sono collegate agli id delle query in stato.xml
 * (namespace = exolab.banca.mapper.StatoMapper).
 *
 * Niente insert/update/delete: la tipologica la popola la migrazione, non
 * l'applicazione.
 */
public interface StatoMapper {

	Stato findById(Integer id);

	List<Stato> findAll();
}
