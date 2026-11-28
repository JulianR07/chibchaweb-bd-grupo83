-- =============================================================================
-- PROYECTO CHIBCHAWEB - 02_funciones_triggers.sql
-- Funciones de apoyo y triggers que protegen reglas de negocio en la propia BD.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- FUNCIÓN: fn_meses_plan_pago
-- Convierte el plan de pago (mensual, trimestral, semestral, anual) en número de
-- meses. Es IMMUTABLE porque el resultado depende solo del parámetro.
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_meses_plan_pago(p_plan_pago VARCHAR)
RETURNS INT
LANGUAGE sql IMMUTABLE
AS $$
    SELECT CASE p_plan_pago
               WHEN 'mensual'    THEN 1
               WHEN 'trimestral' THEN 3
               WHEN 'semestral'  THEN 6
               WHEN 'anual'      THEN 12
           END;
$$;

-- -----------------------------------------------------------------------------
-- FUNCIÓN: fn_monto_hosting
-- Calcula el valor a cobrar por un hosting: precio mensual del plan x meses del
-- plan de pago. Usada por el caso de uso "Contratar hosting" (POST /hosting/contratar)
-- y por los datos de prueba. Devuelve NULL si el plan no existe.
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_monto_hosting(p_num_plan INT, p_plan_pago VARCHAR)
RETURNS NUMERIC
LANGUAGE sql STABLE
AS $$
    SELECT ph.precio * fn_meses_plan_pago(p_plan_pago)
    FROM   plan_hosting ph
    WHERE  ph.num_plan = p_num_plan;
$$;

-- -----------------------------------------------------------------------------
-- TRIGGER: trg_ticket_control (BEFORE INSERT OR UPDATE ON ticket)
-- 1. Un ticket Cerrado no se puede volver a modificar (RF-21).
-- 2. Al pasar a 'Cerrado' registra automáticamente la fecha de cierre; si el
--    ticket no está cerrado, la fecha de cierre queda en NULL.
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_ticket_control()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'UPDATE' AND OLD.estado = 'Cerrado' THEN
        RAISE EXCEPTION 'El ticket % ya está cerrado y no puede modificarse', OLD.id_ticket
            USING ERRCODE = 'P0001';
    END IF;

    IF NEW.estado = 'Cerrado' THEN
        NEW.fecha_cierre := COALESCE(NEW.fecha_cierre, CURRENT_TIMESTAMP);
    ELSE
        NEW.fecha_cierre := NULL;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ticket_control ON ticket;
CREATE TRIGGER trg_ticket_control
    BEFORE INSERT OR UPDATE ON ticket
    FOR EACH ROW EXECUTE FUNCTION fn_ticket_control();

-- -----------------------------------------------------------------------------
-- TRIGGER: trg_cobro_control (BEFORE UPDATE ON solicitud_cobro)
-- 1. Un cobro PAGADO no puede revertirse ni cambiar de monto.
-- 2. Al marcarse PAGADO se registra la fecha de pago automáticamente.
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_cobro_control()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.estado = 'PAGADO' AND (NEW.estado <> 'PAGADO' OR NEW.monto <> OLD.monto) THEN
        RAISE EXCEPTION 'El cobro % ya fue pagado y no puede modificarse', OLD.num_solicitud
            USING ERRCODE = 'P0001';
    END IF;

    IF NEW.estado = 'PAGADO' AND OLD.estado <> 'PAGADO' THEN
        NEW.fecha_pago := CURRENT_TIMESTAMP;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_cobro_control ON solicitud_cobro;
CREATE TRIGGER trg_cobro_control
    BEFORE UPDATE ON solicitud_cobro
    FOR EACH ROW EXECUTE FUNCTION fn_cobro_control();
