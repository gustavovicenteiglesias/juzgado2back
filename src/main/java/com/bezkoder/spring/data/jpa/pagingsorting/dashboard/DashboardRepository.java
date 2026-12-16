package com.bezkoder.spring.data.jpa.pagingsorting.dashboard;

import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DashboardRepository {
    private final NamedParameterJdbcTemplate db;

    public DashboardRepository(NamedParameterJdbcTemplate db) {
        this.db = db;
    }

    private record Scope(String clause, Map<String, Object> params) {}

    private Scope scope(DashboardFilter f, LocalDate today, boolean resolution) {
        var params = new HashMap<String,Object>();
        params.put("today", today);
        String where = " WHERE 1=1";
        if (f.desde() != null) {
            String field = resolution ? "i.fecha_resolucion" : "i.fecha";
            where += " AND " + field + " BETWEEN :start AND :end";
            params.put("start", f.desde());
            params.put("end", f.hasta());
        }
        if (f.organismo() != null) {
            where += " AND (" + DashboardRules.ORG + ")=:org";
            params.put("org", f.organismo());
        }
        if (f.tipo() != null) {
            where += " AND (" + DashboardRules.TYPE + ")=:type";
            params.put("type", f.tipo());
        }
        if (f.acto() != null) {
            where += " AND (" + DashboardRules.ACT + ")=:act";
            params.put("act", f.acto());
        }
        return new Scope(where, params);
    }

    private static final String CASES = " FROM infracciones i ";
    private static final String PLANS = CASES + " JOIN convenio c ON c.fk_infracciones=i.id ";
    private static final String QUOTAS = PLANS + " JOIN pagos_cuotas p ON p.fk_convenio=c.id ";

    private Map<String,Long> counts(String sql, Scope scope) {
        var result = new LinkedHashMap<String,Long>();
        db.queryForMap(sql + scope.clause(), scope.params()).forEach((k,v) ->
                result.put(k, v == null ? 0L : ((Number) v).longValue()));
        return result;
    }

    Map<String,Long> metrics(DashboardFilter f, LocalDate today) {
        Scope cases = scope(f, today, false);
        var result = counts("""
                SELECT COUNT(*) infracciones,
                  SUM(i.fecha IS NULL) sinFecha,
                  SUM(i.fecha IS NOT NULL AND NOT (i.fecha BETWEEN '1000-01-01' AND '9999-12-31'
                      AND LAST_DAY(i.fecha) IS NOT NULL AND DAY(i.fecha)>0)) fechaInvalida,
                  SUM(i.fecha > :today) fechaFutura,
                  SUM(i.fecha_resolucion IS NULL) sinResolucion,
                  SUM(i.fecha_resolucion IS NOT NULL AND NOT (i.fecha_resolucion BETWEEN '1000-01-01' AND '9999-12-31'
                      AND LAST_DAY(i.fecha_resolucion) IS NOT NULL AND DAY(i.fecha_resolucion)>0)) resolucionInvalida,
                  SUM(i.fecha_resolucion > :today) resolucionFutura,
                  SUM(i.fecha_resolucion >= '1000-01-01' AND i.fecha_resolucion < i.fecha
                      AND LAST_DAY(i.fecha_resolucion) IS NOT NULL AND LAST_DAY(i.fecha) IS NOT NULL
                      AND DAY(i.fecha_resolucion)>0 AND DAY(i.fecha)>0) anteriores,
                  SUM(TRIM(COALESCE(i.acta,''))='' OR TRIM(COALESCE(i.causa,''))=''
                      OR i.fecha IS NULL) incompletas
                """ + CASES, cases);
        result.putAll(counts("""
                SELECT COUNT(*) convenios, SUM(c.cant_cuotas) declaradas,
                  SUM(c.cant_cuotas IS NULL OR c.cant_cuotas<=0 OR c.cant_cuotas<>COALESCE(q.n,0)) planesInconsistentes,
                  SUM(q.n=c.cant_cuotas AND q.n=q.marcadas) todasMarcadas
                """ + PLANS + """
                LEFT JOIN (SELECT fk_convenio, COUNT(*) n, SUM(estado=1) marcadas
                  FROM pagos_cuotas GROUP BY fk_convenio) q ON q.fk_convenio=c.id
                """, cases));
        result.putAll(counts("""
                SELECT COUNT(*) registradas, SUM(p.estado=1) marcadas, SUM(p.estado=0) sinMarcar,
                  SUM(p.estado IS NULL) sinEstado,
                  SUM(p.estado=1 AND COALESCE(p.nro_recibo,0)<=0) sinRecibo,
                  SUM(p.estado=0 AND p.nro_recibo>0) reciboSinMarca,
                  SUM(p.fecha_pago IS NULL) sinVencimiento,
                  SUM(p.fecha_pago IS NOT NULL AND (p.fecha_pago<'1000-01-01'
                    OR LAST_DAY(p.fecha_pago) IS NULL OR DAY(p.fecha_pago)=0)) vencimientoInvalido
                """ + QUOTAS, cases));
        var resolutions = scope(f, today, true);
        result.putAll(counts("SELECT COUNT(*) resoluciones" + CASES,
                new Scope(resolutions.clause() + " AND i.fecha_resolucion BETWEEN '1000-01-01' AND :today"
                        + " AND LAST_DAY(i.fecha_resolucion) IS NOT NULL AND DAY(i.fecha_resolucion)>0", resolutions.params())));
        return result;
    }

    private Map<String,Long> distribution(String column, String from, Scope scope, boolean chronological) {
        String sql = "SELECT " + column + " AS bucket, COUNT(*) AS n " + from + scope.clause()
                + " GROUP BY bucket ORDER BY " + (chronological ? "bucket" : "n DESC, bucket");
        var result = new LinkedHashMap<String,Long>();
        db.query(sql, scope.params(), (org.springframework.jdbc.core.RowCallbackHandler)
                rs -> result.put(rs.getString(1), rs.getLong(2)));
        return result;
    }

    Map<String,Long> series(DashboardFilter f, LocalDate today, String date) {
        boolean due = date.equals("p.fecha_pago");
        var scope = scope(f,today,date.equals("i.fecha_resolucion"));
        String valid = " AND " + date + " >= '1000-01-01' AND LAST_DAY(" + date + ") IS NOT NULL AND DAY("
                + date + ")>0" + (due ? "" : " AND " + date + "<=:today");
        return distribution("DATE_FORMAT(" + date + ",'%Y-%m')", due ? QUOTAS : CASES,
                new Scope(scope.clause()+valid,scope.params()),true);
    }

    Map<String,Long> categories(DashboardFilter f, LocalDate today, String expression) {
        return distribution(expression, CASES, scope(f,today,false),false);
    }

    List<Long> ids(DashboardFilter f, LocalDate today, int page) {
        var scope = scope(f,today,false);
        scope.params().put("offset",page*20);
        return db.queryForList("SELECT i.id" + CASES + scope.clause() +
                " ORDER BY i.id DESC LIMIT 20 OFFSET :offset", scope.params(), Long.class);
    }
}
