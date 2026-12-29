package com.gymtracker.backend;

import com.gymtracker.backend.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.core.StringContains.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import org.springframework.web.client.RestClientException;

import java.lang.module.ResolutionException;

public class EmailServiceTest {
    MockRestServiceServer server;
    EmailService service;
    @BeforeEach
    void set_up(){
        RestClient.Builder builder=RestClient.builder();
         server = MockRestServiceServer.bindTo(builder).build();
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        service = new EmailService(builder, "chiave-finta", "from@test.com", messages);

    }
    @Test
    void request_built_correctly() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "chiave-finta"))
                .andExpect(jsonPath("$.to[0].email").value("test@gmail.com"))
                .andExpect(jsonPath("$.htmlContent").value(containsString("123456")))
                .andRespond(MockRestResponseCreators.withSuccess());
        //expect non controlla subito. Prepara le itruzioni per il server finto:quando arriva una richiesta, deve avere queste caratteristiche
        service.sendOtp("test@gmail.com", "123456", "it", "email.otp");
        server.verify();
    }
    @Test
    void Brevo_exception() throws Exception{
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andRespond(MockRestResponseCreators.withServerError());
        assertThrows(RestClientException.class,()->service.sendOtp("test@gmail.com", "123456", "it", "email.otp"));
    }

}
