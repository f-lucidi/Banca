-- ============================================================================
-- Banca - MIGRAZIONE: OTP / 3DS su MOVIMENTO. Aggiunge alla tabella esistente le
-- colonne per il pagamento con carta a verifica OTP, gestito come STATO sul
-- movimento (niente tabella "in sospeso" separata).
--
-- Modello addebito-prima: alla disposizione il movimento PAGAMENTO nasce
-- IN_ELABORAZIONE con i soldi GIA' detratti; alla conferma OTP -> CONFERMATO;
-- a tentativi esauriti -> ANNULLATO con riaccredito (storno saldo). SCADUTO lo
-- marchera' uno scheduler futuro.
--
-- Da eseguire su un DB gia' popolato. Per gli init da ZERO le stesse colonne sono
-- gia' nella CREATE TABLE movimento di 01_banca_schema.sql: NON rieseguire questo
-- script dopo un init pulito (le colonne esisterebbero gia').
-- ============================================================================

ALTER SESSION SET CONTAINER = FREEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = BANCA;

-- 1) Colonne nuove. id_stato_movimento NOT NULL DEFAULT 2 (CONFERMATO): le righe
--    gia' presenti vengono valorizzate a 2 (accettate) in automatico. Le colonne
--    OTP restano NULL sui movimenti esistenti (non erano pagamenti con verifica).
ALTER TABLE movimento ADD (
    codice_otp          CHAR(6),
    data_scadenza       TIMESTAMP,
    tentativi           NUMBER(1),
    id_stato_movimento  NUMBER DEFAULT 2 NOT NULL
);

-- 2) Vincoli (aggiunti a parte: su una tabella con dati e' piu' leggibile e
--    l'eventuale errore dice ESATTAMENTE quale CHECK e' violato).
ALTER TABLE movimento ADD CONSTRAINT chk_mov_otp_codice
    CHECK (codice_otp IS NULL OR REGEXP_LIKE(codice_otp, '^[0-9]{6}$'));

ALTER TABLE movimento ADD CONSTRAINT chk_mov_otp_tentativi
    CHECK (tentativi IS NULL OR tentativi >= 0);

ALTER TABLE movimento ADD CONSTRAINT chk_mov_stato
    CHECK (id_stato_movimento IN (1, 2, 3, 4));
