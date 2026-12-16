package com.bezkoder.spring.data.jpa.pagingsorting.dashboard;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private final DashboardRepository repo;

    public DashboardService(DashboardRepository repo) {
        this.repo = repo;
    }

    private LocalDate today() {
        return LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
    }

    public DashboardResult report(DashboardFilter f) {
        var today = today();
        var previous = f.previous();
        var metrics = repo.metrics(f,today);
        var acts = repo.categories(f,today,DashboardRules.ACT);
        var classified = metrics.get("infracciones") - acts.getOrDefault("Ambiguo",0L)
                - acts.getOrDefault("Sin clasificar",0L) - acts.getOrDefault("Sin información",0L);
        metrics.put("clasificadas",classified);
        return new DashboardResult(f,today,metrics,
                previous == null ? Map.of() : repo.metrics(previous,today),
                repo.series(f,today,"i.fecha"),repo.series(f,today,"i.fecha_resolucion"),
                repo.series(f,today,"p.fecha_pago"), acts,
                repo.categories(f,today,DashboardRules.ORG),repo.categories(f,today,DashboardRules.TYPE));
    }

    public Map<String,List<String>> options() {
        var all = new DashboardFilter(null,null,null,null,null);
        return Map.of("organismo", DashboardRules.ORGANISMS, "acto", DashboardRules.ACTS,
                "tipo", repo.categories(all,today(),DashboardRules.TYPE).keySet().stream().sorted().toList());
    }

    public List<Long> cases(DashboardFilter f, int page) {
        return repo.ids(f,today(),page);
    }
}
