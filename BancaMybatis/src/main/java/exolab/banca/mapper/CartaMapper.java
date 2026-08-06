package exolab.banca.mapper;

import exolab.banca.model.Carta;

/**
 * Mapper MyBatis dell'entita' Carta.
 * Letture per id (findById) e per numero carta (findByNumeroCarta, entrypoint del
 * pagamento con carta), collegate alle query in carta.xml
 * (namespace = exolab.banca.mapper.CartaMapper).
 */
public interface CartaMapper {

	Carta findById(Integer id);

	/** Lookup per numero carta (serve al pagamento con carta). */
	Carta findByNumeroCarta(String numeroCarta);

	/**
	 * Inserisce una carta. useGeneratedKeys valorizza l'id generato sull'oggetto
	 * passato (serve al chiamante per scriverlo su CONTO.ID_CARTA).
	 */
	void insert(Carta carta);
}
