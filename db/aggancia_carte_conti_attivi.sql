-- ============================================================================
-- Aggancia una CARTA a ogni CONTO con saldo attivo (>0) che non ne abbia una.
-- I conti a saldo 0 restano intoccati. Per ogni conto candidato:
--   1) se esiste gia' una carta orfana (non agganciata ad alcun conto)
--      intestata allo STESSO titolare del conto -> la riusa;
--   2) altrimenti crea una carta nuova, intestata al titolare del conto.
-- Poi valorizza conto.id_carta (UNIQUE, 1-a-1).
--
-- id_carta/id_conto sono IDENTITY: usiamo RETURNING per riagganciare la carta
-- appena creata al conto giusto (una INSERT+UPDATE set-based non basterebbe con
-- piu' conti dello stesso utente). Dialetto Oracle.
-- ============================================================================
ALTER SESSION SET CONTAINER = FREEPDB1;
ALTER SESSION SET CURRENT_SCHEMA = BANCA;

DECLARE
    v_id_carta carta.id%TYPE;
BEGIN
    FOR conto_rec IN (
        SELECT c.id, c.id_utente
          FROM conto c
         WHERE c.saldo > 0
           AND c.id_carta IS NULL
         ORDER BY c.id
    ) LOOP
        -- 1) carta orfana dello stesso intestatario, se c'e'
        BEGIN
            SELECT id
              INTO v_id_carta
              FROM (
                  SELECT ca.id
                    FROM carta ca
                   WHERE ca.id_utente_intestatario = conto_rec.id_utente
                     AND NOT EXISTS (SELECT 1 FROM conto co WHERE co.id_carta = ca.id)
                   ORDER BY ca.id
              )
             WHERE ROWNUM = 1;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                -- 2) nessuna orfana: creo una carta nuova per il titolare del conto.
                -- numero_carta deterministico e UNIVOCO dall'id del conto (16 cifre).
                INSERT INTO carta (numero_carta, pin, cvv, data_scadenza, id_utente_intestatario)
                VALUES ('4000' || LPAD(TO_CHAR(conto_rec.id), 12, '0'),
                        '12345', '123', DATE '2030-12-31', conto_rec.id_utente)
                RETURNING id INTO v_id_carta;
        END;

        UPDATE conto
           SET id_carta = v_id_carta,
               data_ultimo_aggiornamento = SYSTIMESTAMP
         WHERE id = conto_rec.id;
    END LOOP;
END;
/

COMMIT;
