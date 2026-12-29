package com.gymtracker.backend.service;

import com.gymtracker.backend.dto.exercise.ParsedExercise;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Service
public class ExerciseParserService {
    // """ ->per avere una stringa su più righe
    private static final String PROMPT= """ 
            Messaggio che descrive un esercizio di palestra.
            Rispondi solo in JSON in questo formato:
            {
            "esercizioInInglese": "..." ,  
            "serie": [{"weightKg":60, "reps":8}]
            Ogni serie è un elemento separato dell'array "serie".
             Se il numero di serie non è indicato, è una sola serie.
            Esempio: 3x8 60kg vuol dire 3 serie da 8 ripetizioni a 60kg, se il peso non c'è, weightKg è null
            Se il messaggio non descrive un esercizio, rispondi
            {"esercizioInInglese": null, "serie":[]}
            """;
    private final RestClient client;
    private final String model;
    private final String apiKey;
    private final ObjectMapper json;

    public ExerciseParserService(RestClient.Builder builder, ObjectMapper json, @Value("${app.groq.api-key}") String apiKey, @Value("${app.groq.model}") String model) {
        this.json=json;
        this.apiKey=apiKey;
        this.model=model;
        client =builder.baseUrl( "https://api.groq.com/openai/v1").build();
    }
    public ParsedExercise parse(String text) {
        /*
        metodo che riceve il messaggio dell'utente("es. panca piana manubri 3x8 60kg)
        e restituisce un ParsedExercise, cioè il record con nome inglese, nome italiano e serie
         */
        //ora costruiamo la richhiesta POST con il RestClient creato nel costruttore
        GroqResponse response=client.post()
                .uri("/chat/completions")
                .header("Authorization","Bearer "+apiKey)
                //se manca la chiave o è sbagliata ->401
                //Map.of crea una mappa chiave->valore, e spring la trasforma in JSON da solo
                .body(Map.of(
                        "model",model,
                        /*
                        messages è la conversazione da mandare al modello, che è una lista di messaggi
                        -il primo ha ruolo sysyem, sono le istruzioni, cioè cosa estrarre e in che formato rispondere
                        -il secondo ha ruolo user: è il testo scritto dall'utente
                        Il modello legge le istruzioni e le applica al messaggio dell'utente
                         */
                        "messages", List.of(
                                Map.of("role","system","content",PROMPT),
                                Map.of("role","user","content", text)),
                        //response format obbliga il modello a rispondere con un JSON valido
                        "response_format", Map.of("type","json_object"),
                        //chiediamo al modello di ragionare poco: il compito è semplice e così la risposta arriva prima
                        "reasoning_effort","low"))
                        //retrive invia avvero la richiesta. se groq risponde con un errore viene lanciata una restclientException
                        .retrieve()
                        .body(GroqResponse.class); //prende il JSON della risposta e lo trasforma nel record GroqResponse
        String content=response.choices().get(0).message().content();
        /*
        choices()->lista delle risposte
        .message()-messaggio del modello
        .content()->testo del messaggio
         */
        return json.readValue(content, ParsedExercise.class);
        //trasforma quella stringa in un oggtto parsedExercise e lo restituisce
    }
    private record GroqResponse(List<Choice> choices) {
        record Choice(Message message) {}
        record Message(String content) {}
    }

}