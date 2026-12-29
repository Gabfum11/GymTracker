package com.gymtracker.backend.repository;

import com.gymtracker.backend.model.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

//interfaccia ->elenco di metodi senza codice
public interface ExerciseRepository extends JpaRepository<Exercise, Long> {
    //vuol dire "eredita tutti i metodi già pronti. Tra le parentesi angolari si indica su quale entity lavora e il tipo del suo id
    boolean existsByName(String name);
    boolean existsByNameAndIdNot(String name, Long id);
    List<Exercise> findAllByOrderByNameAsc();
    @Query(value = """
        SELECT * FROM exercises
        WHERE name % :q 
        ORDER BY similarity(name, :q) DESC
        LIMIT 1            
    """, nativeQuery = true) //è sql di Postgres, non JPQL
    //where name % :q ->operatore di pg_trgm che vuol dire "abbastanza simile", cioè simililarità sopra 0,3. Usa l'indice, ed è lui a scartare i testi senza senso
   //ORDER BY similarity(name, :q) DESC: mette per primo l'esercizio più simile.
    Optional<Exercise> findMostSimilar(@Param("q") String q);
}


