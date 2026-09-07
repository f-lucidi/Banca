# Integrazione — Pagamento con carta

Guida per chi sviluppa un **client** (la libreria) che deve **solo inviare pagamenti
con carta** alla Banca. Tutto il resto dell'API non ti serve: qui c'è **un solo
endpoint**.

È una chiamata **server-to-server**: la disponi tu dal tuo backend, non un utente da
un browser. Non c'è login né token: **la carta stessa è la credenziale**.

---

## L'endpoint

```
POST http://localhost:8080/banca/api/pagamentiCarta/createPagamentoCarta
Content-Type: application/json
Accept: application/json
```

> `localhost:8080` vale se giri sulla stessa macchina della Banca. Se la Banca è su
> un altro host/container, sostituisci host e porta; il path resta identico.

Effetto: la Banca verifica la carta, risale al conto ad essa collegato e vi
**addebita** l'importo (un movimento di tipo `PAGAMENTO`). O va a buon fine tutto, o
non viene scritto niente.

---

## Corpo della richiesta

Le credenziali carta sono **annidate** nell'oggetto `carta`; `importo` e `causale`
stanno al livello superiore. Tutti i campi carta sono stringhe, `importo` è un numero.
I formati sono **validati**: se sbagli, torna 400 (vedi sotto).

| Campo | Tipo | Obblig. | Regola |
|---|---|:---:|---|
| `carta` | object | ✅ | blocco con le credenziali della carta |
| `carta.numeroCarta` | string | ✅ | 13–19 cifre, senza spazi |
| `carta.pin` | string | ✅ | esattamente 5 cifre |
| `carta.cvv` | string | ✅ | esattamente 3 cifre |
| `carta.dataScadenza` | string | ✅ | formato `MM/AAAA` (es. `12/2030`) |
| `carta.nomeIntestatario` | string | ✅ | lettere, spazi, apostrofo (deve combaciare con l'intestatario a DB) |
| `carta.cognomeIntestatario` | string | ✅ | lettere, spazi, apostrofo |
| `importo` | number | ✅ | strettamente maggiore di 0 |
| `causale` | string | ➖ | opzionale; se assente il server mette "Pagamento con carta" |

`pin` e `cvv` sono stringhe (non numeri) per preservare eventuali zeri iniziali.

### Esempio

```bash
curl -X POST http://localhost:8080/banca/api/pagamentiCarta/createPagamentoCarta \
  -H "Content-Type: application/json" \
  -d '{
    "carta": {
      "numeroCarta": "4539678912345678",
      "pin": "12345",
      "cvv": "123",
      "dataScadenza": "12/2030",
      "nomeIntestatario": "Mario",
      "cognomeIntestatario": "Rossi"
    },
    "importo": 49.90,
    "causale": "Acquisto libro"
  }'
```

---

## La risposta (envelope)

**Ogni** risposta ha lo stesso involucro JSON, e lo **status HTTP è reale** (201, 400,
409, 500), quindi puoi ramificare sia sullo status HTTP sia sui campi del body:

```jsonc
{
  "data":       …,      // presente solo al successo; null in caso di errore
  "message":    "…",    // presente solo in caso di errore; null al successo
  "statusCode": 201,    // eco dello status HTTP nel body
  "success":    true    // false quando statusCode >= 400
}
```

### Successo → `HTTP 201 Created`

```jsonc
{
  "data": {
    "idTransazione": 42,               // riferimento della banca all'addebito
    "dataMovimento": "2026-08-06T14:31:00",
    "importo": 49.90
  },
  "message": null,
  "statusCode": 201,
  "success": true
}
```

**Salva `idTransazione`**: è il riferimento con cui potrai chiedere uno storno /
rimborso in futuro. La risposta è volutamente **magra**: nessun saldo, conto, IBAN o
dato di carta.

---

## Gli errori

Al fallimento `data` è `null`, `success` è `false`, e `message` descrive il problema.
Quando gli errori di formato sono più d'uno, sono **concatenati con "; "** nello
stesso `message`.

| HTTP | `message` (esempio) | Causa | Cosa fare |
|---:|---|---|---|
| **400** | `dati carta non validi` | Carta inesistente **oppure** credenziali errate (numero/pin/cvv/scadenza/nome/cognome non combaciano, o carta scaduta) | Messaggio **opaco di proposito**: non ti diciamo *quale* dato è sbagliato. Ricontrolla le credenziali. |
| **400** | `carta: numero non valido; carta: cvv non valorizzato` | Il payload non rispetta i formati della tabella sopra | Correggi i campi elencati nel messaggio |
| **400** | `carta: importo deve essere positivo` | `importo` ≤ 0 o assente | Invia un importo > 0 |
| **409** | `nessun conto associato alla carta` | La carta esiste ma non è agganciata a nessun conto | Problema di configurazione lato Banca: segnalacelo |
| **409** | (saldo/stato conto) | Fondi insufficienti o conto disattivato | L'addebito non è possibile ora; non ritentare identico |
| **500** | `errore lato server` | Errore tecnico imprevisto | Riprova più tardi; se persiste, segnalacelo |

---

## Da sapere prima di andare in produzione

- **Nessuna idempotenza (ancora).** Oggi non esiste un identificativo di richiesta:
  se vai in **timeout** e **ritenti** la stessa chiamata, rischi di **addebitare due
  volte**. Finché non introduciamo un `riferimentoEsterno` univoco, **non ritentare
  ciecamente**: in caso di timeout, verifica prima l'esito con noi.
- **Non loggare pin e cvv** dalla tua parte: sono dati sensibili (noi non li
  restituiamo e non li mettiamo nei log).
- Un **timeout** non significa "fallito": l'addebito potrebbe essere passato. Tratta il
  timeout come "esito ignoto", non come "riprova".

---

## Carta demo per i test

Avviando la Banca in locale (`docker compose up --build`), il DB contiene già una
carta di test intestata a **Mario Rossi**, agganciata a un conto con saldo 1000:

| Campo | Valore |
|---|---|
| `numeroCarta` | `4539678912345678` |
| `pin` | `12345` |
| `cvv` | `123` |
| `dataScadenza` | `12/2030` |
| `nomeIntestatario` | `Mario` |
| `cognomeIntestatario` | `Rossi` |

Con questi dati la chiamata d'esempio qui sopra va a buon fine (finché il saldo
copre l'importo). Per provare il ramo d'errore, cambia una cifra del `pin`: otterrai
`400 dati carta non validi`.

---

## Checklist rapida

- [ ] `POST` su `…/banca/api/pagamentiCarta/createPagamentoCarta` con `Content-Type: application/json`
- [ ] Tutti i campi obbligatori valorizzati e nei formati indicati
- [ ] Leggo lo **status HTTP** (201 = ok) **e** `success`/`message` dal body
- [ ] Salvo `data.idTransazione` sugli esiti positivi
- [ ] **Non** ritento automaticamente su timeout (rischio doppio addebito)
