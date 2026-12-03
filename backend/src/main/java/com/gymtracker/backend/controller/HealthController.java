package com.gymtracker.backend.controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController //classe che riceve richieste HTTP, ciò che restituisce viene mandato al client
public class HealthController {
    @GetMapping ("/health")
    public String healt(){
        return "Ciao";
    }
}
