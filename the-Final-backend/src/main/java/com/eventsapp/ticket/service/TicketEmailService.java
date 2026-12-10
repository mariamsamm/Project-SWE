package com.eventsapp.ticket.service;

import com.eventsapp.ticket.dto.EmailTicketResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Emails the e-ticket: the PDF and the .ics calendar file are attached.
 * Uses the same email settings as the verification codes (see user/service/EmailService.java):
 *   1. BREVO_API_KEY set  -> Brevo email API over HTTPS (works on Railway). MAIL_FROM = a sender verified in Brevo.
 *   2. MAIL_USERNAME set  -> Gmail SMTP with an app password (works on a laptop, not on Railway).
 *   3. neither            -> nothing is sent and the answer says so.
 * Booking a ticket never fails because of email.
 */
@Service
public class TicketEmailService {

    private static final Logger log = LoggerFactory.getLogger(TicketEmailService.class);
    private static final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy, h:mm a", Locale.ENGLISH);

    private final TicketDocuments documents;
    private final ObjectProvider<JavaMailSender> smtp;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private final String brevoApiKey;
    private final String smtpUsername;
    private final String fromEmail;
    private final String fromName;

    public TicketEmailService(TicketDocuments documents, ObjectProvider<JavaMailSender> smtp, ObjectMapper json,
                              @Value("${app.mail.brevo-api-key:}") String brevoApiKey,
                              @Value("${spring.mail.username:}") String smtpUsername,
                              @Value("${app.mail.from:}") String fromEmail,
                              @Value("${app.mail.from-name:EventHub}") String fromName) {
        this.documents = documents;
        this.smtp = smtp;
        this.json = json;
        this.brevoApiKey = brevoApiKey;
        this.smtpUsername = smtpUsername;
        // Without MAIL_FROM, Gmail sends from its own address
        this.fromEmail = fromEmail.isBlank() ? smtpUsername : fromEmail;
        this.fromName = fromName;
    }

    public EmailTicketResponse send(TicketInfo t) {
        String to = t.attendeeEmail();
        if (brevoApiKey.isBlank() && smtpUsername.isBlank()) {
            log.info("No email service is set up, the e-ticket of booking {} was not emailed.", t.ticketId());
            return new EmailTicketResponse(false, "NONE", to,
                    "Email is not set up on the server. Download the PDF instead.");
        }
        String method = brevoApiKey.isBlank() ? "SMTP" : "BREVO";
        try {
            byte[] pdf = documents.pdf(t);
            byte[] ics = documents.ics(t).getBytes(StandardCharsets.UTF_8);
            String subject = "Your ticket for " + t.eventName();
            if (!brevoApiKey.isBlank()) {
                sendWithBrevo(t, to, subject, body(t), pdf, ics);
            } else {
                sendWithSmtp(t, to, subject, body(t), pdf, ics);
            }
            return new EmailTicketResponse(true, method, to, "The e-ticket was sent to " + to + ".");
        } catch (Exception e) {
            log.warn("Could not email the e-ticket of booking {}: {}", t.ticketId(), e.getMessage());
            return new EmailTicketResponse(false, method, to,
                    "The email could not be sent. Download the PDF instead.");
        }
    }

    // ---------- the two ways ----------

    /** Brevo takes the attachments as Base64 text. */
    private void sendWithBrevo(TicketInfo t, String to, String subject, String html, byte[] pdf, byte[] ics)
            throws IOException, InterruptedException {
        Base64.Encoder base64 = Base64.getEncoder();
        String body = json.writeValueAsString(Map.of(
                "sender", Map.of("name", fromName, "email", fromEmail),
                "to", List.of(Map.of("email", to, "name", t.attendeeName())),
                "subject", subject,
                "htmlContent", html,
                "attachment", List.of(
                        Map.of("name", pdfName(t), "content", base64.encodeToString(pdf)),
                        Map.of("name", "add-to-calendar.ics", "content", base64.encodeToString(ics)))));
        HttpRequest request = HttpRequest.newBuilder(URI.create(BREVO_URL))
                .timeout(Duration.ofSeconds(15))
                .header("api-key", brevoApiKey)
                .header("accept", "application/json")
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IOException("Brevo answered " + response.statusCode() + ": " + response.body());
        }
    }

    private void sendWithSmtp(TicketInfo t, String to, String subject, String html, byte[] pdf, byte[] ics)
            throws MessagingException {
        JavaMailSender sender = smtp.getIfAvailable();
        if (sender == null) {
            throw new MessagingException("MAIL_USERNAME is set but no mail sender is configured.");
        }
        MimeMessage message = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(html, true);
        helper.addAttachment(pdfName(t), new ByteArrayResource(pdf), "application/pdf");
        helper.addAttachment("add-to-calendar.ics", new ByteArrayResource(ics), "text/calendar");
        sender.send(message);
    }

    // ---------- the email text ----------

    private String body(TicketInfo t) {
        return "<div style=\"font-family:Arial,sans-serif;max-width:560px\">"
                + "<h2 style=\"color:#333a8c\">Your ticket is ready</h2>"
                + "<p>Hi " + html(t.attendeeName()) + ",</p>"
                + "<p>Your booking for <b>" + html(t.eventName()) + "</b> is confirmed.</p>"
                + "<p><b>When:</b> " + html(t.start().format(WHEN)) + "<br>"
                + "<b>Where:</b> " + html(t.place()) + "<br>"
                + "<b>Ticket code:</b> " + html(t.ticketCode()) + "<br>"
                + "<b>Admits:</b> " + t.attendees() + (t.attendees() == 1 ? " person" : " people") + "</p>"
                + "<p>Your e-ticket is attached as a PDF. Show its QR code at the entrance.<br>"
                + "Open <b>add-to-calendar.ics</b> to add the event to Apple Calendar, Google Calendar or Outlook.</p>"
                + "<p style=\"color:#888;font-size:12px\">EventHub</p></div>";
    }

    private static String pdfName(TicketInfo t) {
        return "eventhub-ticket-" + t.ticketCode() + ".pdf";
    }

    private static String html(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}




