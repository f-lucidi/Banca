package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.Movimento;

/**
 * Mapper MyBatis dell'entita' Movimento.
 * Le 5 firme CRUD sono collegate agli id delle query in movimento.xml
 * (namespace = exolab.banca.mapper.MovimentoMapper). L'update tocca la SOLA
 * causale: importo/conto/tipo di un movimento sono immutabili.
 */
public interface MovimentoMapper {

	void insert(Movimento movimento);

	void update(Movimento movimento);

	void delete(Integer id);

	Movimento findById(Integer id);

	List<Movimento> findAll();
}
