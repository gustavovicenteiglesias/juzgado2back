package com.bezkoder.spring.data.jpa.pagingsorting.dashboard;

import java.util.List;

final class DashboardRules {
    static final List<String> ACTS = List.of("Multa", "Prescripción", "Nulidad", "Anulación",
            "Amonestación", "Absolución", "Paralización", "Pago declarado", "Ambiguo",
            "Sin clasificar", "Sin información");

    // Static SQL fragments only. An accent-sensitive binary comparison preserves the reviewed vocabulary.
    static final String ACT = """
            CASE CAST(UPPER(REGEXP_REPLACE(COALESCE(i.acto_resolutorio,''),
                '^[[:space:]]+|[[:space:]]+$','')) AS BINARY)
              WHEN '' THEN 'Sin información'
              WHEN 'MULTA' THEN 'Multa'
              WHEN 'PRESCRIPTA' THEN 'Prescripción'
              WHEN 'CAUSA PRESCRIPTA' THEN 'Prescripción'
              WHEN 'PRESCRIPCION' THEN 'Prescripción'
              WHEN 'PRESCRIPCIÓN' THEN 'Prescripción'
              WHEN 'ACTA NULA' THEN 'Nulidad'
              WHEN 'ANULACION DE ACTA' THEN 'Anulación'
              WHEN 'ANULACIÓN DE ACTA' THEN 'Anulación'
              WHEN 'AMONESTADO' THEN 'Amonestación'
              WHEN 'AMONESTACION' THEN 'Amonestación'
              WHEN 'AMONESTACIÓN' THEN 'Amonestación'
              WHEN 'ABSOLUCION' THEN 'Absolución'
              WHEN 'ABSOLUCIÓN' THEN 'Absolución'
              WHEN 'ABSUELTO' THEN 'Absolución'
              WHEN 'CAUSA PARALIZADA' THEN 'Paralización'
              WHEN 'PAGADO' THEN 'Pago declarado'
              WHEN 'PAGO' THEN 'Ambiguo'
              WHEN 'ANULADA' THEN 'Ambiguo'
              WHEN 'ACTA SIN EFECTO' THEN 'Ambiguo'
              WHEN 'AMONESTAR' THEN 'Ambiguo'
              WHEN 'MULTA - PARADERO' THEN 'Ambiguo'
              WHEN 'MULTA - PARALIZADA' THEN 'Ambiguo'
              ELSE 'Sin clasificar' END
            """;

    static final List<String> ORGANISMS = List.of("Policía", "Policía comunal", "Secretaría de Seguridad",
            "Tránsito", "Inspección general", "Gendarmería", "Policía vial", "Sin información", "Sin catalogar");
    static final String ORG = """
            CASE UPPER(TRIM(COALESCE(i.intervino,'')))
              WHEN '' THEN 'Sin información'
              WHEN 'POLICIA' THEN 'Policía'
              WHEN 'POLICIA COMUNAL' THEN 'Policía comunal'
              WHEN 'SECRETARIA DE SEGURIDAD' THEN 'Secretaría de Seguridad'
              WHEN 'TRANSITO' THEN 'Tránsito'
              WHEN 'INSPECCION GENERAL' THEN 'Inspección general'
              WHEN 'GENDARMERIA' THEN 'Gendarmería'
              WHEN 'POLICIA VIAL' THEN 'Policía vial'
              ELSE 'Sin catalogar' END
            """;
    private static final String LAW = "[0-9]{1,5}(/[0-9]{2,4})?";
    private static final String ARTICLE = "[0-9]{1,4}[A-Z]?";
    static final String TYPE = """
            CASE WHEN TRIM(COALESCE(i.ley_ordenanza,''))='' OR TRIM(COALESCE(i.articulo,''))=''
              THEN 'Sin información'
              WHEN REGEXP_LIKE(TRIM(i.ley_ordenanza),'^%s$', 'c')
               AND REGEXP_LIKE(UPPER(TRIM(i.articulo)),'^%s$', 'c')
               AND NOT REGEXP_LIKE(CONCAT(i.ley_ordenanza,i.articulo),'[[:cntrl:]]')
              THEN CONCAT(TRIM(i.ley_ordenanza),' · Art. ',UPPER(TRIM(i.articulo)))
              ELSE 'Sin catalogar' END
            """.formatted(LAW, ARTICLE);

    static boolean validType(String value) {
        return value.equals("Sin información") || value.equals("Sin catalogar")
                || value.matches(LAW + " · Art[.] " + ARTICLE);
    }
}
