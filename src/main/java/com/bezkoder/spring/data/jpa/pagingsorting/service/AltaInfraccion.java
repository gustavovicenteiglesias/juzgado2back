package com.bezkoder.spring.data.jpa.pagingsorting.service;

import com.bezkoder.spring.data.jpa.pagingsorting.model.Infraccione;
import com.bezkoder.spring.data.jpa.pagingsorting.repository.InfracionesRepository;
import java.math.BigInteger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class AltaInfraccion {
    private final InfracionesRepository repository;
    private final TransactionTemplate transaction;

    public AltaInfraccion(InfracionesRepository repository, PlatformTransactionManager manager) {
        this.repository = repository;
        this.transaction = new TransactionTemplate(manager);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
    }

    // Serialize locally through commit, including the first insert when no row exists to lock.
    public synchronized Infraccione guardar(Infraccione nueva) {
        return transaction.execute(status -> {
            // InnoDB locks the first PK (or the empty range) before the first consistent read.
            repository.bloquearNumeracion();
            String siguiente = new BigInteger(repository.mayorCausaNumerica().orElse("0"))
                    .add(BigInteger.ONE).toString();
            if (siguiente.length() > 255) throw new NumeracionAgotada();
            nueva.setCausa(siguiente);
            return repository.saveAndFlush(nueva);
        });
    }

    public static final class NumeracionAgotada extends RuntimeException {}
}
