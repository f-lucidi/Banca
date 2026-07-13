package exolab.banca.mapper;

import exolab.banca.model.Movimento;

/**
 * Mapper MyBatis dell'entita' Movimento.
 * Solo le operazioni previste dai casi d'uso: insert (create), delete (storno) e
 * findById (rilettura post-insert e caricamento per lo storno).
 * (namespace = exolab.banca.mapper.MovimentoMapper).
 */
public interface MovimentoMapper {

	void insert(Movimento movimento);

	void delete(Integer id);

	Movimento findById(Integer id);
}
