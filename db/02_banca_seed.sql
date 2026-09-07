-- ============================================================================
-- Banca - SEED (dati iniziali di test). Eseguito DOPO lo schema.
-- Dialetto: Oracle. Password IN CHIARO: e' un DB demo, il login le confronta
-- cosi' com'e' (UtenteValidation.validaCongruenza -> password.equals()).
--
-- IBAN conformi alla regex del backend (RegexCostanti.IBAN):
--   IT + 2 cifre + 1 lettera + 10 cifre + 12 alfanumerici.
-- ============================================================================

-- gvenzl esegue questo script come SYS nel CDB ROOT: entriamo nella PDB e nello
-- schema BANCA, altrimenti scriveremmo nel container sbagliato (vedi 01_banca_schema).
ALTER SESSION SET CONTAINER = FREEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = BANCA;

-- ── TIPOLOGICHE (id = contratto col codice) ─────────────────────────────────
INSERT INTO stato (id, descrizione_stato) VALUES (1, 'attivo');
INSERT INTO stato (id, descrizione_stato) VALUES (2, 'disattivato');

INSERT INTO ruolo (id, descrizione) VALUES (1, 'ADMIN');
INSERT INTO ruolo (id, descrizione) VALUES (2, 'CLIENTE');

-- Tipi transazione "classici". RICARICA/F24/BOLLETTINO li aggiunge 03_.
INSERT INTO tipo_transazione (id, descrizione) VALUES (1, 'DEPOSITO');
INSERT INTO tipo_transazione (id, descrizione) VALUES (2, 'PRELIEVO');
INSERT INTO tipo_transazione (id, descrizione) VALUES (3, 'BONIFICO_ENTRATA');
INSERT INTO tipo_transazione (id, descrizione) VALUES (4, 'BONIFICO_USCITA');
INSERT INTO tipo_transazione (id, descrizione) VALUES (5, 'PAGAMENTO');

-- ── UTENTI ──────────────────────────────────────────────────────────────────
-- id_stato non indicato -> DEFAULT 1 (attivo). id lo genera il DB (IDENTITY).
-- numero_telefono, indirizzo_residenza, professione: obbligatori (NOT NULL).
-- operatore (ADMIN)
-- codice_account: identificatore opaco NUMERICO (05428 codice istituto + 14 cifre). Qui e'
-- precalcolato con lo stesso algoritmo di UtenteController.generaCodiceAccount (SHA-256 del
-- cf -> mod 10^14), col prefisso RegexCostanti.CODICE_ACCOUNT_PREFISSO, perche' il seed
-- inserisce via SQL saltando il controller.
INSERT INTO utente (nome, cognome, email, cf, codice_account, data_nascita, numero_telefono, indirizzo_residenza, professione, password, id_ruolo)
VALUES ('Admin', 'Banca', 'admin@banca.it', 'DMNBNC80A01H501A', '0542809565779904460', DATE '1980-01-01', '+39 06 1234567', 'Via Roma 1, 00100 Roma', 'Operatore di banca', 'admin', 1);
-- clienti (CLIENTE)
INSERT INTO utente (nome, cognome, email, cf, codice_account, data_nascita, numero_telefono, indirizzo_residenza, professione, password, id_ruolo)
VALUES ('Mario', 'Rossi', 'mario.rossi@example.com', 'RSSMRA85M01H501Z', '0542893104079629996', DATE '1985-08-01', '+39 333 1112233', 'Via Verdi 12, 20100 Milano', 'Ingegnere', 'password', 2);
INSERT INTO utente (nome, cognome, email, cf, codice_account, data_nascita, numero_telefono, indirizzo_residenza, professione, password, id_ruolo)
VALUES ('Luisa', 'Bianchi', 'luisa.bianchi@example.com', 'BNCLSU90A41H501Y', '0542887376046830536', DATE '1990-01-01', '+39 348 4455667', 'Corso Italia 45, 50100 Firenze', 'Architetto', 'password', 2);

-- ── CONTI ───────────────────────────────────────────────────────────────────
-- id_utente risolto per email (l'id IDENTITY non e' noto a priori). id_carta si
-- valorizza DOPO (in fondo al file), quando la carta esiste. Mario ha DUE conti
-- (per fare un bonifico fra i suoi); Luisa uno (buon destinatario del bonifico).
INSERT INTO conto (iban, saldo, data_ultimo_aggiornamento, id_utente)
VALUES ('IT60X0542811101000000123456', 1000, SYSTIMESTAMP,
        (SELECT id FROM utente WHERE email = 'mario.rossi@example.com'));

INSERT INTO conto (iban, saldo, data_ultimo_aggiornamento, id_utente)
VALUES ('IT30A1234567890ABCDEF123456', 500, SYSTIMESTAMP,
        (SELECT id FROM utente WHERE email = 'mario.rossi@example.com'));

INSERT INTO conto (iban, saldo, data_ultimo_aggiornamento, id_utente)
VALUES ('IT12B0987654321000000999888', 250, SYSTIMESTAMP,
        (SELECT id FROM utente WHERE email = 'luisa.bianchi@example.com'));

-- ── CARTA ───────────────────────────────────────────────────────────────────
-- Una carta intestata a Mario, per poter provare eseguiPagamentoCarta con i dati
-- demo. Formati conformi alle regex (numero 13-19 cifre, pin 5, cvv 3, scadenza
-- MM/AAAA) e scadenza FUTURA: controlloCredenzialiValide respinge una carta scaduta.
-- Credenziali per il pagamento: numero 4539678912345678, pin 12345, cvv 123,
-- scadenza 12/2030, intestatario "Mario Rossi".
INSERT INTO carta (numero_carta, pin, cvv, data_scadenza, id_utente_intestatario)
VALUES ('4539678912345678', '12345', '123', DATE '2030-12-31',
        (SELECT id FROM utente WHERE email = 'mario.rossi@example.com'));

-- Aggancio la carta al PRIMO conto di Mario (id_carta e' UNIQUE, 1-a-1). Cosi'
-- caricaPerCarta risale dal numero carta al conto da addebitare.
UPDATE conto
   SET id_carta = (SELECT id FROM carta WHERE numero_carta = '4539678912345678')
 WHERE iban = 'IT60X0542811101000000123456';

COMMIT;
