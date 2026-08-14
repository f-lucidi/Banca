-- ============================================================================
-- Banca - Seed dei TIPI TRANSAZIONE per i nuovi pagamenti
--   RICARICA, F24, BOLLETTINO (tutti ADDEBITI, il segno lo mette CalcoloSaldo).
--
-- Le descrizioni qui DEVONO combaciare con exolab.banca.utility.constants
-- .TipoTransazioneCostanti: il codice risolve il tipo per DESCRIZIONE
-- (findByDescrizione), quindi l'id assegnato qui e' libero, conta la stringa.
--
-- Idempotente: rieseguibile senza creare duplicati (NOT EXISTS sulla descrizione).
-- Dialetto: Oracle. Eseguito in coda al popolamento di TIPO_TRANSAZIONE.
-- ============================================================================

-- gvenzl esegue questo script come SYS nel CDB ROOT: entriamo nella PDB e nello
-- schema BANCA, altrimenti scriveremmo nel container sbagliato (vedi 01_banca_schema).
ALTER SESSION SET CONTAINER = FREEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = BANCA;

INSERT INTO tipo_transazione (id, descrizione)
SELECT (SELECT NVL(MAX(id), 0) + 1 FROM tipo_transazione), 'RICARICA' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM tipo_transazione WHERE descrizione = 'RICARICA');

INSERT INTO tipo_transazione (id, descrizione)
SELECT (SELECT NVL(MAX(id), 0) + 1 FROM tipo_transazione), 'F24' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM tipo_transazione WHERE descrizione = 'F24');

INSERT INTO tipo_transazione (id, descrizione)
SELECT (SELECT NVL(MAX(id), 0) + 1 FROM tipo_transazione), 'BOLLETTINO' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM tipo_transazione WHERE descrizione = 'BOLLETTINO');

-- RID: tipo del movimento generato dall'addebito mensile su mandato (ADDEBITO -)
INSERT INTO tipo_transazione (id, descrizione)
SELECT (SELECT NVL(MAX(id), 0) + 1 FROM tipo_transazione), 'RID' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM tipo_transazione WHERE descrizione = 'RID');

COMMIT;
