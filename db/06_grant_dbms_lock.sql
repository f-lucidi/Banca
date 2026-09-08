-- ============================================================================
-- Banca - GRANT su DBMS_LOCK per l'utente applicativo BANCA.
--
-- Il lock GLOBALE a DB (difesa in profondita', gemello del ReentrantLock del
-- LockManager) usa il package DBMS_LOCK, sul quale l'utente BANCA NON ha per
-- default il privilegio di esecuzione. Senza questo grant le REQUEST/RELEASE del
-- lock falliscono con ORA-00942 / PLS-00201 (identificatore DBMS_LOCK non
-- dichiarato).
--
-- Come gli altri script di init, gvenzl lo esegue come SYS nel CDB root: entriamo
-- nella PDB applicativa e concediamo l'EXECUTE nello schema giusto.
-- ============================================================================
ALTER SESSION SET CONTAINER = FREEPDB1;

GRANT EXECUTE ON DBMS_LOCK TO BANCA;
