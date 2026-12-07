package com.eventsapp.user.service;

import com.eventsapp.common.exception.BadRequestException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sends the verification emails. It picks the first way that is set up:
 *
 *   1. BREVO_API_KEY set   -> Brevo email API over HTTPS. Use this on Railway: Railway's free/trial/hobby
 *                             plans block SMTP, but HTTPS works. MAIL_FROM must be a sender verified in Brevo.
 *   2. MAIL_USERNAME set   -> Gmail SMTP with an app password. Works on a laptop, NOT on Railway.
 *   3. neither             -> no email is sent; the code is printed in the backend console (development).
 *
 * Emails are sent in the background, so the sign up / resend answer comes back at once
 * instead of waiting for Gmail or Brevo. If sending fails, it is written in the log and the
 * user can press "Resend code".
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";

    private final ObjectProvider<JavaMailSender> smtp;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ExecutorService background = Executors.newFixedThreadPool(2, task -> {
        Thread thread = new Thread(task, "email-sender");
        thread.setDaemon(true);
        return thread;
    });

    private final String brevoApiKey;
    private final String smtpUsername;
    private final String fromEmail;
    private final String fromName;

    public EmailService(ObjectProvider<JavaMailSender> smtp,
                        ObjectMapper json,
                        @Value("${app.mail.brevo-api-key:}") String brevoApiKey,
                        @Value("${spring.mail.username:}") String smtpUsername,
                        @Value("${app.mail.from:}") String fromEmail,
                        @Value("${app.mail.from-name:EventHub}") String fromName) {
        this.smtp = smtp;
        this.json = json;
        this.brevoApiKey = brevoApiKey;
        this.smtpUsername = smtpUsername;
        // Without MAIL_FROM, Gmail sends from its own address
        this.fromEmail = fromEmail.isBlank() ? smtpUsername : fromEmail;
        this.fromName = fromName;
    }

    public void sendVerificationCode(String to, String name, String code, int minutes) {
        String subject = "Your EventHub verification code: " + code;
        String text = "Hello " + name + ",\n\n"
                + "Your EventHub verification code is: " + code + "\n\n"
                + "It expires in " + minutes + " minutes. If you did not create an account, ignore this email.\n\n"
                + "EventHub";

        if (brevoApiKey.isBlank() && smtpUsername.isBlank()) {
            log.warn("No email service is set up, so no email was sent. Verification code for {} is {}", to, code);
            return;
        }

        Runnable send = () -> {
            try {
                if (!brevoApiKey.isBlank()) {
                    sendWithBrevo(to, name, subject, text);
                } else {
                    sendWithSmtp(to, subject, text);
                }
                log.info("Verification email sent to {}", to);
            } catch (Exception e) {
                log.error("The verification email to {} was not sent (the user can press Resend code). Reason: {}", to, e.getMessage());
            }
        };

        // Inside a database transaction (sign up): send only after the new account is really saved
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    background.execute(send);
                }
            });
        } else {
            background.execute(send);
        }
    }

    private void sendWithBrevo(String to, String name, String subject, String text) {
        try {
            String body = json.writeValueAsString(Map.of(
                    "sender", Map.of("name", fromName, "email", fromEmail),
                    "to", List.of(Map.of("email", to, "name", name)),
                    "subject", subject,
                    "textContent", text));
            HttpRequest request = HttpRequest.newBuilder(URI.create(BREVO_URL))
                    .timeout(Duration.ofSeconds(10))
                    .header("api-key", brevoApiKey)
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                log.error("Brevo refused the verification email to {}: HTTP {} {}", to, response.statusCode(), response.body());
                throw couldNotSend();
            }
        } catch (BadRequestException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Sending the verification email to {} was interrupted", to, e);
            throw couldNotSend();
        } catch (Exception e) {
            log.error("Could not reach Brevo to send the verification email to {}", to, e);
            throw couldNotSend();
        }
    }

    private void sendWithSmtp(String to, String subject, String text) {
        JavaMailSender sender = smtp.getIfAvailable();
        if (sender == null) {
            log.error("MAIL_USERNAME is set but no mail sender is configured.");
            throw couldNotSend();
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            sender.send(message);
        } catch (Exception e) {
            log.error("Could not send the verification email to {} with SMTP", to, e);
            throw couldNotSend();
        }
    }

    private static BadRequestException couldNotSend() {
        return new BadRequestException("We could not send the verification email. Check the address and try again later.");
    }
}
