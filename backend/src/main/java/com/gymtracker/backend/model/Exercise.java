package com.gymtracker.backend.model;

import jakarta.persistence.*; //importa tutte le annotazioni JPA
import org.hibernate.annotations.CreationTimestamp;
import java.time.OffsetDateTime;

@Entity
@Table(name="exercises") //questa classe corrisponde alla tabella exercises
public class Exercise {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) //il numero lo assegna il db
    private  Long id;
    private String name;
    private boolean isWeighted=true; //in java un boolean non inizializzato vale false
    @CreationTimestamp
    @Column(name = "created_at", updatable = false) //serve se il nome nel db è diverso
    private OffsetDateTime createdAt;
    protected Exercise() {} //JPA ne ha bisogno per creare l'oggetto quando legge una riga del database. protected vuol dire che tu, da fuori, non lo puoi usare per sbaglio.
    public Exercise(String name, boolean isWeighted) { //costruttore che sarà usato nel service per creare un esercizio nuovo
        this.name=name;
        this.isWeighted=isWeighted;
    }

    public Long getId() {
        return id;
    }

    public boolean isWeighted() {
        return isWeighted;
    }

    public String getName() {
        return name;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setWeighted(boolean weighted) {
        isWeighted = weighted;
    }
}
