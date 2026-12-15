package com.gymtracker.backend.exception;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/*
Evita :
-codice di stato sbagliati. Un dato duplicato rifiutato dal db non esce più 500 ma 409("conflitto)
-risposta di errore con forme diverse -> ogni errore esce sempre come detail : , quindi il frontend deve saper leggere una sola forma
 */
import java.util.Map;
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class) //dice a spring: "quando un controller lancia l'errore X, esegui questo metodo
    public ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException e) {  //Response entity è una risposta HTTP completa: il codice più il corpo
        return ResponseEntity.status(e.getStatusCode())
                .body(Map.of("detail", e.getReason()));
        //map.of crea una mappa. Quando la restituisce come corpo della risposta, spring la trasforma da solo nel formato json
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrity(DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("detail", "Resource already exists" )); //Java restituisce 409 invece del 500
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String,String>> handleValidation(MethodArgumentNotValidException e) {
        FieldError error = e.getBindingResult().getFieldError();
        String message = error.getField() + ": " + error.getDefaultMessage();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("detail",message));
    }


}
