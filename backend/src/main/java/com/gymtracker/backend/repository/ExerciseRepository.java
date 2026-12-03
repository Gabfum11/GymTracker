package com.gymtracker.backend.repository;

import com.gymtracker.backend.model.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

//interfaccia ->elenco di metodi senza codice
public interface ExerciseRepository extends JpaRepository<Exercise, Long> {
    //vuol dire "eredita tutti i metodi già pronti. Tra le parentesi angolari si indica su quale entity lavora e il tipo del suo id
    boolean existsByName(String name);
    boolean existsByNameAndIdNot(String name, Long id);
    List<Exercise> findAllByOrderByNameAsc();
}


