package exolab.banca.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import exolab.banca.model.Movimento;

/**
 * Mapper MyBatis dell'entita' Movimento.
 * Casi d'uso base: insert (create), findById (rilettura post-insert e dettaglio) e
 * findAll (estratto conto).
 *
 * OTP / 3DS (pagamento carta a verifica, gestito come stato sul movimento):
 * insertInElaborazione apre il PAGAMENTO IN_ELABORAZIONE col codice; findById porta
 * anche i campi OTP + stato (per conferma/polling); incrementaTentativi e
 * aggiornaStato sono le primitive del ciclo di vita (CONFERMATO / RIFIUTATO).
 * (namespace = exolab.banca.mapper.MovimentoMapper).
 */
public interface MovimentoMapper {

	void insert(Movimento movimento);

	Movimento findById(Integer id);

	/** Elenco completo: lo screma poi il controller (l'operatore vede tutto, il cliente i propri). */
	List<Movimento> findAll();

	/**
	 * Apre un PAGAMENTO con carta IN_ELABORAZIONE (fase 1, addebito-prima): scrive
	 * l'intento (conto, importo, causale, tipo) + il codice OTP. data_scadenza =
	 * SYSTIMESTAMP + 5 min, tentativi = 0, id_stato_movimento = 1 (IN_ELABORAZIONE)
	 * li fissa l'insert. useGeneratedKeys riporta l'id (= il riferimento).
	 */
	void insertInElaborazione(Movimento movimento);
	
	void deleteMovimento(Integer idMovimento);

	/**
	 * Incrementa di 1 i tentativi del movimento (codice OTP errato). Incremento a DB
	 * (SET tentativi = tentativi + 1): un solo statement, nessuna read-modify-write.
	 */
	void incrementaTentativi(Integer id);

	/**
	 * Aggiorna il SOLO stato del movimento: CONFERMATO (2) a conferma riuscita,
	 * RIFIUTATO (4) a tentativi esauriti (col riaccredito), SCADUTO (3) dallo
	 * scheduler. Gemello di mandato.aggiornaStato, chiave l'id.
	 */
	void aggiornaStato(@Param("id") Integer id, @Param("idStato") Integer idStato);

	/**
	 * Tetto tentativi: incrementa i tentativi E porta lo stato (RIFIUTATO) in un
	 * SOLO update. E' l'unico caso in cui incremento e cambio stato vanno insieme;
	 * sotto soglia c'e' {@link #incrementaTentativi}, a conferma/scadenza
	 * {@link #aggiornaStato}.
	 */
	void incrementaTentativiEAggiornaStato(@Param("id") Integer id, @Param("idStato") Integer idStato);

	/**
	 * Il pagamento IN_ELABORAZIONE del titolare, individuato per EMAIL (join
	 * conto->utente, usato SOLO come filtro). Grazie all'invariante
	 * "1-pending-per-utente" e' al massimo uno. Ritorna un movimento MAGRO: solo
	 * id, codice OTP e tentativi (quanto serve alla decisione di conferma); conto e
	 * tipo NON sono caricati - allo storno (raro) si rilegge il movimento completo
	 * con findById. Ritorna null se non c'e' un pagamento in attesa.
	 */
	Movimento findInElaborazioneByNumeroCarta(@Param("numeroCarta")String numeroCarta);

	/**
	 * Conta i pagamenti IN_ELABORAZIONE del titolare (per email). Serve all'invariante
	 * 1-pending in fase 1: il controller ne ricava un boolean, senza confronti su null.
	 */
	int contaInElaborazioneByNumeroCarta(String numeroCarta);

	/**
	 * BATCH scaduti-OTP: i pagamenti con carta rimasti IN_ELABORAZIONE con OTP gia'
	 * scaduto (codice_otp non nullo, stato 1, SYSTIMESTAMP >= data_scadenza). Ritorna
	 * movimenti MAGRI (id/otp/tentativi): allo storno lo scheduler rilegge il completo
	 * con findById. Lista vuota se non ce ne sono.
	 */
	List<Movimento> findPagamentiCartaScaduti();
}
