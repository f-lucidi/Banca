package exolab.banca.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import exolab.banca.model.Conto;

/**
 * Mapper MyBatis dell'entita' Conto.
 * Le 5 firme CRUD sono collegate agli id delle query in conto.xml
 * (namespace = exolab.banca.mapper.ContoMapper).
 */
public interface ContoMapper {

	void insert(Conto conto);

	void update(Conto conto);

	/**
	 * Aggiorna il SOLO saldo del conto (id + saldo dell'oggetto passato). E' l'UNICO
	 * punto in cui la colonna SALDO viene scritta: insert/update del conto la escludono.
	 * Lo usano i Movimenti per applicare/stornare l'effetto sul saldo.
	 */
	void aggiornaSaldo(Conto conto);

	/**
	 * Aggiorna il SOLO stato del conto. E' l'UNICO punto in cui la colonna ID_STATO
	 * viene scritta: insert/update del conto la escludono. Lo usa disattivaConto, che
	 * disattiva invece di cancellare.
	 */
	void aggiornaStato(@Param("id") Integer id, @Param("idStato") Integer idStato);

	/**
	 * Aggiorna lo stato di TUTTI i conti di un utente: serve alla cascata di
	 * disattivaUtente/riattivaUtente (un solo UPDATE invece di N).
	 */
	void aggiornaStatoPerUtente(@Param("idUtente") Integer idUtente, @Param("idStato") Integer idStato);

	Conto findById(Integer id);

	/** Lookup per IBAN (serve al bonifico: il destinatario si indica per IBAN). */
	Conto findByIban(String iban);

	/** Esistenza per IBAN senza caricare l'aggregato: per il pre-check anti-duplicato. */
	int countByIban(String iban);

	/** Lookup per ID_CARTA (serve al pagamento con carta: dalla carta al conto da addebitare). */
	Conto findByIdCarta(Integer idCarta);

	List<Conto> findAll();

	/**
	 * I conti di UN utente, chiusi compresi. La usa la dashboard dell'operatore quando
	 * espande la riga: al mount i conti non si caricano, di ogni utente basta il
	 * conteggio. Un solo parametro scalare -> nessun @Param necessario.
	 */
	List<Conto> findByUtente(Integer idUtente);
}
