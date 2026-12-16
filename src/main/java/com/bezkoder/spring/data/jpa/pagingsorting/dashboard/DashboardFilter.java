package com.bezkoder.spring.data.jpa.pagingsorting.dashboard;

import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public record DashboardFilter(LocalDate desde, LocalDate hasta, String organismo, String tipo, String acto) {
    public DashboardFilter {
        if ((desde == null) != (hasta == null) || desde != null &&
                (desde.isAfter(hasta) || desde.getYear() < 2012 || hasta.getYear() > 2100)
                || organismo != null && !DashboardRules.ORGANISMS.contains(organismo)
                || tipo != null && !DashboardRules.validType(tipo)
                || acto != null && !DashboardRules.ACTS.contains(acto)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros inválidos");
        }
    }

    DashboardFilter previous() {
        return desde == null || desde.getYear() <= 2012 ? null :
                new DashboardFilter(desde.minusYears(1), hasta.minusYears(1), organismo, tipo, acto);
    }
}
