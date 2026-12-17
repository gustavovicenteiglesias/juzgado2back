package com.bezkoder.spring.data.jpa.pagingsorting.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.bezkoder.spring.data.jpa.pagingsorting.model.Infraccione;



public interface InfracionesRepository extends JpaRepository<Infraccione,Long> {
	Page<Infraccione> findByNombreContaining(String nombre, Pageable pageable);
	Page<Infraccione> findByDniContaining(String dni, Pageable pageable);
	Page<Infraccione> findByActaContaining(String acta, Pageable pageable);
	Page<Infraccione> findByDominioContaining(String dominio, Pageable pageable);
	Page<Infraccione> findByCausaContaining(String causa, Pageable pageable);
	Page<Infraccione> findByNombreTitularContaining(String nombreTitular, Pageable pageable);
	Page<Infraccione> findByDniTitularContaining(String dniTitular, Pageable pageable);
	List<Infraccione> findByNombreContaining(String nombre, Sort sort);
	List<Infraccione> findByDniContaining(String dni, Sort sort);
	List<Infraccione> findByActaContaining(String acta, Sort sort);
	List<Infraccione> findByDominioContaining(String dominio, Sort sort);
	List<Infraccione> findByCausaContaining(String causa, Sort sort);
	
    @Query(value = "SELECT id FROM infracciones ORDER BY id LIMIT 1 FOR UPDATE", nativeQuery = true)
    Optional<Long> bloquearNumeracion();

    // Compare canonical digits by length and then lexically, without a lossy SQL numeric cast.
    @Query(value = """
            SELECT TRIM(LEADING '0' FROM TRIM(causa)) AS numero
            FROM infracciones
            WHERE TRIM(causa) NOT REGEXP '[^0-9]' AND TRIM(causa) REGEXP '[1-9]'
            ORDER BY CHAR_LENGTH(numero) DESC, numero DESC
            LIMIT 1
            """, nativeQuery = true)
    Optional<String> mayorCausaNumerica();

    @EntityGraph(attributePaths = {"entregas"})
    Optional<Infraccione> findWithEntregasById(Long id);


}
