# Avvio Banca — guida per i colleghi

Per far girare il backend Banca (DB + API) ti serve **solo Docker Desktop** installato e in esecuzione. Niente codice da scaricare, niente git, niente Maven: le immagini sono già pronte su Docker Hub.

## 1. Crea il file `docker-compose.yml`

In una cartella vuota, crea un file chiamato **`docker-compose.yml`** con questo contenuto:

```yaml
services:
  oracle:
    image: fraluc96/banca-oracle:1.0
    shm_size: "2gb"
    ports:
      - "1522:1521"
    healthcheck:
      test: ["CMD", "healthcheck.sh"]
      interval: 10s
      timeout: 5s
      retries: 30
  banca:
    image: fraluc96/banca-backend:1.0
    depends_on:
      oracle:
        condition: service_healthy
    ports:
      - "8080:8080"
```

## 2. Avvia

Nella stessa cartella:

```bash
docker compose up
```

La **prima** volta Docker scarica le immagini da Hub (~4 GB in totale, poi restano in cache). È pronto quando nei log compare `WildFly ... started`.

## 3. Verifica che risponda

Un pagamento con la carta demo già presente nel DB:

```bash
curl -X POST http://localhost:8080/banca/api/pagamentiCarta/createPagamentoCarta -H "Content-Type: application/json" -d "{\"numeroCarta\":\"4539678912345678\",\"pin\":\"12345\",\"cvv\":\"123\",\"dataScadenza\":\"12/2030\",\"nomeIntestatario\":\"Mario\",\"cognomeIntestatario\":\"Rossi\",\"importo\":1.00}"
```

Atteso: `HTTP 201` con un `idTransazione` nel corpo. Se lo ottieni, il backend è pronto per le tue chiamate.

## Porte

| Porta host | Servizio                      | Note                                                                                                                          |
| ---------- | ----------------------------- | ----------------------------------------------------------------------------------------------------------------------------- |
| **8080**   | API backend                   | Endpoint pagamento: `http://localhost:8080/banca/api/pagamentiCarta/createPagamentoCarta`                                     |
| **1522**   | Oracle (→ 1521 nel container) | Solo se vuoi ispezionare il DB da SQL Developer: host `localhost`, porta `1522`, service `FREEPDB1`, utente `banca` / `banca` |

La console di management WildFly (9990) non è esposta.

### Se la porta 8080 è già occupata

(es. hai un WildFly locale). Nella sezione `banca` del compose, cambia la mappatura porta in:

```yaml
ports:
  - "8081:8080"
```

Da quel momento l'endpoint risponde su `http://localhost:8081/...` (adegua l'URL nelle chiamate).

## Comandi utili

```bash
docker compose logs -f banca     # segui i log del backend
docker compose down              # ferma tutto
docker compose down -v           # ferma e AZZERA il DB (al riavvio ricrea schema + carta demo)
docker compose pull              # aggiorna alle ultime immagini pubblicate
```

Il DB è **effimero**: a ogni riavvio pulito ricrea schema e dati demo.

## Dettaglio del pagamento con carta

Formati dei campi, risposta ed errori sono nella guida di integrazione dedicata: **[Pagamento con carta — guida integrazione](integrazione-pagamento-carta.md)**.
