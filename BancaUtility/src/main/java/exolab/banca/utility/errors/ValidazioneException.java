package exolab.banca.utility.errors;

import java.util.List;

/**
 * L'eccezione delle VALIDAZIONI: la lanciano tutte le {@code *Validation} quando la
 * richiesta viene respinta, ognuna con la natura del proprio esito.
 *
 * SECONDA sottoclasse di {@link BusinessException} ammessa, accanto a
 * {@link EntitaNonTrovataException}, e per lo stesso genere di motivo: e' un tipo
 * che serve DENTRO la logica, non solo allo strato REST. Qui pero' non serve a
 * essere catturata ma a essere LANCIATA - dalle {@code *Validation}, che prima
 * ritornavano la lista degli errori e lasciavano al controller il compito di
 * decidere se e cosa lanciare. Quel compito era ripetuto in 20 punti identici, e
 * ogni punto poteva sbagliare tipo o dimenticare il controllo. Ora il controller non
 * fa nessun {@code isEmpty()}: chiama e basta.
 *
 * IL TIPO NON E' FISSO. Il default e' {@link TipoErrore#VALIDAZIONE} (400), che e' il
 * caso di gran lunga piu' frequente - dati mandati male - ma i costruttori con
 * {@link TipoErrore} esplicito servono alle validazioni il cui esito e' un altro:
 * <ul>
 * <li>{@code ContoValidation.validaContoAttivo} / {@code validaContiAttivi} ->
 * VIOLAZIONE_VINCOLO (409);</li>
 * <li>{@code UtenteValidation.validaCredenziali} / {@code validaCongruenza} ->
 * CREDENZIALI_NON_VALIDE (401).</li>
 * </ul>
 * In quei due casi la richiesta e' ben formata e non c'e' nessun campo da correggere:
 * a impedire l'operazione sono lo STATO della risorsa o l'identita' del chiamante.
 * Sono validazioni a tutti gli effetti - il posto delle regole di dominio e' nelle
 * *Validation - ma la RISPOSTA che meritano non e' un 400, e il tipo lo dice.
 *
 * Il tipo viene comunque letto da {@code CostruttoreRisposta}, che sceglie lo status:
 * lo strato REST NON cambia, il suo {@code catch (BusinessException)} la prende come
 * tutte le altre. Vale la nota di {@link TipoErrore}: una sottoclasse si giustifica
 * solo se qualcuno la usa come TIPO Java - qui, per lanciarla da un posto solo - mai
 * per scegliere uno status HTTP, che resta mestiere del campo.
 *
 * ACCUMULO GARANTITO: i costruttori che prendono la lista esistono perche' il throw
 * avvenga in fondo al metodo, sugli errori COMPLETI, mai al primo campo sbagliato.
 * Chi compila un form con tre campi errati deve vederseli dire tutti e tre insieme.
 */
public class ValidazioneException extends BusinessException {

	private static final long serialVersionUID = 1L;

	/**
	 * Guasto TECNICO avvenuto DENTRO una *Validation (-> 500): la regola si
	 * appoggiava a una risorsa (tipicamente un repository) che e' fallita mentre
	 * validava. NON e' una richiesta respinta - quella si lancia come
	 * {@link BusinessException} col {@link TipoErrore} giusto (VALIDAZIONE,
	 * ACCESSO_NEGATO, ...). Qui il tipo non si sceglie: e' sempre TECNICO, e' il
	 * senso della classe.
	 *
	 * TRANSITORIO: i costruttori-lista qui sotto reggono ancora le respinte finche'
	 * non e' completato lo sweep che le sposta tutte su BusinessException.
	 */
	public ValidazioneException(String message) {
		super(TipoErrore.TECNICO, message);
	}

	/** Come sopra, incartando la causa tecnica per preservarne lo stack. */
	public ValidazioneException(String message, Throwable cause) {
		super(TipoErrore.TECNICO, message, cause);
	}

	/**
	 * Costruttore da lista di errori ACCUMULATI: unisce i messaggi con "; ", la
	 * stessa forma che i controller componevano a mano in ogni punto di lancio.
	 * Sta qui e non nei chiamanti perche' il formato del messaggio d'errore e' un
	 * dettaglio dell'eccezione, non di chi la lancia.
	 */
	public ValidazioneException(List<String> errori) {
		super(TipoErrore.VALIDAZIONE, String.join("; ", errori));
	}

	/**
	 * Validazione respinta con una natura DIVERSA dal 400: la richiesta e' ben
	 * formata, ma lo stato della risorsa o l'identita' del chiamante non permettono
	 * l'operazione. Vedi l'elenco nel javadoc di classe.
	 */
	public ValidazioneException(TipoErrore tipo, String message) {
		super(tipo, message);
	}

	/** Come sopra, da lista di errori accumulati. */
	public ValidazioneException(TipoErrore tipo, List<String> errori) {
		super(tipo, String.join("; ", errori));
	}
}
