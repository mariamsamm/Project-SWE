package com.eventsapp.user.service;

import com.eventsapp.common.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/** Sends the emails. If MAIL_USERNAME is not set, the code is only printed in the console (development). */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender sender;
    private final String from;

    public EmailService(JavaMailSender sender, @Value("${spring.mail.username:}") String from) {
        this.sender = sender;
        this.from = from;
    }

    public void sendVerificationCode(String to, String name, String code, int minutes) {
        if (from == null || from.isBlank()) {
            log.warn("MAIL_USERNAME is not set, so no email was sent. Verification code for {} is {}", to, code);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Your EventHub verification code");
            message.setText("Hello " + name + ",\n\n"
                    + "Your EventHub verification code is: " + code + "\n\n"
                    + "It expires in " + minutes + " minutes. If you did not create an account, ignore this email.\n\n"
                    + "EventHub");
            sender.send(message);
        } catch (MailException e) {
            log.error("Could not send the verification email to {}", to, e);
            throw new BadRequestException(
                    "We could not send the verification email. Check the address and try again later.");
        }
    }
}
