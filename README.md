# Banca — API

Backend della Banca (WildFly 26 + Oracle) impacchettato in Docker, così i colleghi
possono avviarlo con un comando e chiamare l'API (es. dalla loro Libreria per
approvare i pagamenti).

## Avvio rapido

Requisito: **Docker Desktop** installato e in esecuzione.

```bash
git clone git@github.com:f-lucidi/Banca.git
cd Banca
docker compose up --build
```

Il primo avvio è lento (Docker scarica l'immagine Oracle ~2 GB e compila l'EAR con
Maven). Quando nei log vedi WildFly "started", l'API è pronta.

## Dove risponde l'API

Base URL: **`http://localhost:8080/banca/api`**

Tutte le chiamate sono in **POST con corpo JSON**, anche le letture: chi chiama
viaggia nel body (`emailChiamante`), mai in query string — un'email negli access
log è un dato personale che non deve finire lì.

| Risorsa | Endpoint | A cosa serve |
|---|---|---|
| Utenti | `POST /utenti/login` | autenticazione (email + password nel body) |
| | `POST /utenti/createUtente` | crea utente (operatore) |
| | `POST /utenti/updateUtente` | aggiorna il proprio profilo (o chiunque, se operatore) |
| | `POST /utenti/disattivaUtente` | disattiva utente **e a cascata i suoi conti** |
| | `POST /utenti/riattivaUtente` | riattiva utente e conti |
| Conti | `POST /conti/createConto` | apre un conto (operatore) |
| | `POST /conti/updateConto` | aggiorna un conto |
| | `POST /conti/disattivaConto` | porta il conto allo stato "disattivato" |
| Dashboard | `POST /dashboard/getDashboard` | vista di apertura, **contenuto deciso dal ruolo** |
| | `POST /dashboard/getContiByUtente` | i conti di un utente (l'operatore espande una riga) |
| Movimenti | `POST /movimenti/createMovimento` | deposito / prelievo su un conto |
| | `POST /movimenti/createPagamento` | **dispatcher** pagamenti (bonifico, ricarica, F24, bollettino…) |
| | `POST /movimenti/getAllMovimenti` | elenco movimenti (filtrato per ruolo) |
| | `POST /movimenti/getMovimentoById` | dettaglio movimento |
| Carte | `POST /carte/creaCarta` | crea una carta e la associa a un conto (operatore) |
| Pagamento carta | `POST /pagamentiCarta/createPagamentoCarta` | **endpoint esterno** server-to-server, addebito su carta |

## Dati demo (dal seed)

Al primo avvio il DB viene popolato con utenti, conti e una carta di test.

| Ruolo | Email | Password |
|---|---|---|
| Operatore (ADMIN) | `admin@banca.it` | `admin` |
| Cliente | `mario.rossi@example.com` | `password` |
| Cliente | `luisa.bianchi@example.com` | `password` |

- **Conti di Mario**: `IT60X0542811101000000123456` (saldo 1000) e `IT30A1234567890ABCDEF123456` (saldo 500).
- **Conto di Luisa**: `IT12B0987654321000000999888` (saldo 250) — buon destinatario per un bonifico.
- **Carta di Mario** (legata al primo conto): numero `4539678912345678`, pin `12345`, cvv `123`, scadenza `12/2030`, intestatario `Mario Rossi`.

## Com'è organizzato il codice

Progetto Maven multi-modulo, impacchettato in un EAR. I moduli riflettono gli strati:

| Modulo | Strato | Contenuto |
|---|---|---|
| **BancaWeb** | REST (JAX-RS) | interfacce `*Api` + endpoint `*ApiImpl`; traducono l'esito in HTTP |
| **BancaEJB** | logica di business | controller, validazioni, autorizzazione, converter |
| **BancaMybatis** | persistenza | repository CRUD, mapper XML MyBatis, model |
| **BancaUtility** | contratti condivisi | DTO, costanti (path, regex, tipi), eccezioni |
| **BancaEAR** | packaging | assembla i moduli nell'`.ear` deployato su WildFly |

```mermaid
flowchart LR
    Client["Client / Libreria"] -->|POST JSON| Web["BancaWeb\n(*ApiImpl)"]
    Web --> EJB["BancaEJB\n(controller + validazioni)"]
    EJB --> My["BancaMybatis\n(repository + mapper)"]
    My --> DB[("Oracle\nFREEPDB1")]
```

### Il pattern "polipo": una testa e i tentacoli

La logica dei controller è divisa così:

- I **tentacoli** (`UtenteController`, `ContoController`, `MovimentoController`,
  `TipoTransazioneController`) sono **autonomi** e ciascuno governa **un solo
  aggregato**. Possiedono la propria sessione DB.
- La **testa** (`CommonController`) coordina le sole operazioni **cross-aggregato**,
  quelle che toccano più tentacoli e devono restare **atomiche**: i movimenti
  (scrivi il movimento **e** muovi il saldo), il cambio di stato utente→conti a
  cascata, e la dashboard di sola lettura.

Nelle operazioni della testa la **SqlSession la possiede la testa**: la apre
(`begin()`), la passa ai metodi interni dei tentacoli, poi committa e chiude lei.
Una sola sessione, un solo commit → mai un movimento scritto senza la sua
variazione di saldo. In caso di errore, rollback.

## Autenticazione e autorizzazione

Non c'è token/sessione: ogni richiesta porta nel body l'**`emailChiamante`**, e il
backend **rilegge il ruolo dal DB** (mai dal client: scrivere "ADMIN" nel body non
basta a diventarlo). Il tutto vive in `AutorizzazioneValidator`:

- **`verificaChiamanteAttivo`** — il chiamante esiste, non è disattivato, ha un
  ruolo leggibile. È l'equivalente dell'autenticazione (email sconosciuta → 403).
- **`verificaTitolareOOperatore`** — può operare **su questa risorsa**? L'operatore
  sempre, il cliente solo se ne è il titolare.
- **`isOperatore`** — decisione (non respinta): quale metà dei dati comporre.

L'ordine è una scelta di sicurezza: prima si autentica, poi si carica la risorsa,
poi si verifica la proprietà — così a un ignoto non si rivela via 404 se un
conto/IBAN esiste (enumerazione), e a un non-titolare non si mostrano stato/saldo.

## Come vengono riportati gli errori

La logica lancia una `BusinessException` che porta una **natura di dominio**
(`TipoErrore`); è lo strato REST a tradurla in HTTP, in un posto solo. Le
validazioni **accumulano** tutti gli errori e li riportano insieme (chi sbaglia più
campi se li vede dire tutti in una volta), non al primo errore.

| TipoErrore | HTTP | Quando |
|---|---|---|
| `VALIDAZIONE` | 400 | campo mancante, formato errato, tipo pagamento non valido |
| `CREDENZIALI_NON_VALIDE` | 401 | email/password errate al login |
| `ACCESSO_NEGATO` | 403 | non autenticato, o opera su dati altrui |
| `NON_TROVATO` | 404 | risorsa inesistente a DB |
| `VIOLAZIONE_VINCOLO` / `SALDO_INSUFFICIENTE` | 409 | stato del conto o fondi non permettono l'operazione |
| `NON_IMPLEMENTATO` | 501 | tipo pagamento riconosciuto ma ancora da costruire |
| `TECNICO` | 500 | errore imprevisto |

## I flussi principali

### Login
`POST /utenti/login` con email + password. Il confronto è in chiaro (DB demo).
Credenziali errate → 401. In risposta l'utente col suo ruolo, che il frontend usa
per decidere cosa mostrare.

### Dashboard (una chiamata, contenuto per ruolo)
`POST /dashboard/getDashboard`. Autentica il chiamante, poi compone in base al ruolo:

- **Operatore**: una **pagina** di utenti (con conteggio conti) + totale. I conti
  veri non si caricano al mount; si chiedono con `getContiByUtente` quando si
  espande una riga. `offset`/`limite` valgono solo qui.
- **Cliente**: i **suoi** conti attivi + i tipi transazione (per tradurre
  deposito/prelievo/pagamento nel rispettivo id).

È di sola lettura: nessun `begin()`/`commit()`.

### Deposito / prelievo
`POST /movimenti/createMovimento`. Autentica, carica il conto bersaglio, verifica
che il chiamante ne sia titolare (o operatore), poi **in un'unica transazione**
registra il movimento e applica l'effetto sul saldo. Fondi insufficienti → 409 →
rollback.

### Pagamenti — l'endpoint unico (dispatcher)
`POST /movimenti/createPagamento` con un **DTO "grasso"**: il campo `tipo` decide
l'operazione, i campi specifici del tipo sono nullable. La testa smista con uno
switch:

```mermaid
flowchart TD
    P["createPagamento\n(tipo nel DTO)"] --> V{tipo valido?}
    V -- no --> E400["400 VALIDAZIONE"]
    V -- sì --> S{quale tipo}
    S -- BONIFICO --> B["eseguiBonifico\n2 movimenti (uscita+entrata)"]
    S -- RICARICA --> R["eseguiRicarica\n1 movimento (addebito)"]
    S -- "F24 / BOLLETTINO / RID / ACCREDITO" --> N["501 NON_IMPLEMENTATO"]
```

- **Bonifico**: valida la forma (IBAN incluso), autentica, carica mittente (per id)
  e destinatario (per IBAN), verifica proprietà del mittente, poi non-uguaglianza +
  capienza + operatività dei due conti. In transazione crea **due** movimenti
  (`BONIFICO_USCITA` sul mittente, `BONIFICO_ENTRATA` sul destinatario) — l'importo
  è sempre positivo, il segno lo mette il tipo. Ritorna il movimento di uscita.
- **Ricarica**: valida la forma (gestore in whitelist, numero mobile), stesso
  prologo di autenticazione/autorizzazione, poi un solo movimento di addebito.
- **F24 / bollettino / RID / accredito**: riconosciuti ma non ancora implementati →
  501 (la richiesta è valida, manca il codice dietro).

### Pagamento con carta (endpoint esterno)

> **Integri un client che deve solo inviare pagamenti con carta?** Ti serve solo
> questo endpoint: vai alla guida dedicata **[docs/integrazione-pagamento-carta.md](docs/integrazione-pagamento-carta.md)**.

`POST /pagamentiCarta/createPagamentoCarta`. È **server-to-server** (lo chiama un
sistema terzo, es. la Libreria), quindi **non** si autentica per `emailChiamante`
ma **per carta**: numero + pin + cvv + scadenza + nome/cognome intestatario.
La verifica delle credenziali ha esito **opaco** — carta inesistente e credenziali
errate danno lo stesso messaggio, per non fare da oracolo. Se tutto combacia, in
transazione addebita il conto legato alla carta (tipo `PAGAMENTO`).

### Disattivazione / riattivazione utente (a cascata)
`POST /utenti/disattivaUtente` (operatore). Non cancella nulla: porta l'utente **e
tutti i suoi conti** allo stato "disattivato", nella **stessa transazione** (un solo
commit) — mai un utente spento con i conti ancora operabili da terzi.
`riattivaUtente` è simmetrico.

## Comandi utili

```bash
docker compose logs -f banca     # segui i log del backend
docker compose down              # ferma tutto (i dati restano nel container)
docker compose down -v           # ferma e AZZERA il DB (al prossimo up ri-esegue schema+seed)
```

> Il DB è **effimero**: non c'è un volume di persistenza, quindi ogni `down`
> rimuove i dati e il successivo `up` ricrea schema + seed. È voluto, per ripartire
> sempre da uno stato pulito e riproducibile.

## Com'è fatta l'infrastruttura Docker

- `docker-compose.yml` — due servizi: `oracle` (DB) e `banca` (WildFly + EAR).
  `banca` non parte finché Oracle non è *healthy*.
- `docker/Dockerfile` — build multi-stage: Maven compila l'`.ear` (con cache `.m2`
  di BuildKit), WildFly 26 lo riceve nella `deployments/`.
- `docker/banca-ds.xml` — datasource `java:/BancaDS` verso il servizio `oracle`
  (`FREEPDB1`, utente `banca`).
- `db/01_banca_schema.sql`, `db/02_banca_seed.sql`, `db/03_seed_tipi_pagamento.sql`
  — schema + dati, eseguiti in ordine alfabetico al primo avvio del DB.
