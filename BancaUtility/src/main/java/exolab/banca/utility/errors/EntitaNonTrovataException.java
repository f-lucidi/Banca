package exolab.banca.utility.errors;

/**
 * Errore di business: la risorsa richiesta non esiste a DB (lookup per id fallito).
 *
 * Prima sottoclasse di {@link BusinessException} sopravvissuta alla rimozione delle
 * altre, e per un motivo preciso: e' la sola che venga CATTURATA dentro la logica,
 * non solo agli endpoint.
 * ContoValidation, MovimentoValidation e UtenteValidation la catturano per trattare
 * l'assenza come esito NORMALE ("ruolo inesistente con id X" finisce fra gli errori
 * di validazione, non fra i 500), e quel dispatch selettivo lo sa fare solo un catch
 * su un tipo Java: con la sola BusinessException ogni punto dovrebbe catturare tutto,
 * guardare getTipo() e rilanciare a mano quello che non gli compete.
 *
 * Le altre cinque sottoclassi (Validazione, AccessoNegato, ViolazioneVincolo,
 * SaldoInsufficiente, CredenzialiNonValide) erano state eliminate: nessuno le catturava
 * se non l'endpoint per scegliere uno status, e per quello ora c'e' {@link TipoErrore}.
 * {@link ValidazioneException} e' poi tornata, ma per l'uso opposto - viene LANCIATA
 * dalle *Validation - e non per scegliere uno status: il criterio non e' cambiato.
 *
 * Porta comunque il suo tipo ({@link TipoErrore#NON_TROVATO}), quindi l'endpoint la
 * gestisce con lo stesso catch di tutte le altre e la traduce in 404.
 */
public class EntitaNonTrovataException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public EntitaNonTrovataException(String message) {
		super(TipoErrore.NON_TROVATO, message);
	}

	public EntitaNonTrovataException(String message, Throwable cause) {
		super(TipoErrore.NON_TROVATO, message, cause);
	}
}
