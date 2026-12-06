package com.eventsapp.user.service;

import com.eventsapp.common.exception.BadRequestException;
import com.eventsapp.common.exception.ConflictException;
import com.eventsapp.common.util.InputValidator;
import com.eventsapp.user.model.EmailVerification;
import com.eventsapp.user.model.User;
import com.eventsapp.user.repository.EmailVerificationRepository;
import com.eventsapp.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/** Makes, sends and checks the 6-digit email codes: 10 minutes, 5 wrong tries, a new code once per minute. */
@Service
public class EmailVerificationService {

    private static final int CODE_MINUTES = 10;
    private static final int MAX_ATTEMPTS = 5;
    private static final int RESEND_SECONDS = 60;

    private final SecureRandom random = new SecureRandom();
    private final EmailVerificationRepository codes;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final EmailService mail;

    public EmailVerificationService(EmailVerificationRepository codes, UserRepository users,
                                    PasswordEncoder encoder, EmailService mail) {
        this.codes = codes;
        this.users = users;
        this.encoder = encoder;
        this.mail = mail;
    }

    /** Creates a fresh code (replacing the old one) and emails it. */
    @Transactional
    public void sendNewCode(User user) {
        String code = String.format("%06d", random.nextInt(1_000_000));
        LocalDateTime now = LocalDateTime.now();
        codes.save(new EmailVerification(user.getId(), encoder.encode(code), now.plusMinutes(CODE_MINUTES), now));
        mail.sendVerificationCode(user.getEmail(), user.getFullName(), code, CODE_MINUTES);
    }

    @Transactional
    public void resend(String email) {
        User user = users.findByEmailIgnoreCase(InputValidator.requireValidEmail(email)).orElse(null);
        if (user == null || user.isEmailVerified()) {
            return; // same answer as always, so nobody can use this to find out which emails exist
        }
        EmailVerification old = codes.findById(user.getId()).orElse(null);
        if (old != null && old.getLastSentAt().plusSeconds(RESEND_SECONDS).isAfter(LocalDateTime.now())) {
            throw new ConflictException("Please wait a minute before asking for another code.");
        }
        sendNewCode(user);
    }

    /**
     * noRollbackFor: a wrong code throws, but the attempt counter must still be saved,
     * otherwise someone could try unlimited codes.
     */
    @Transactional(noRollbackFor = BadRequestException.class)
    public User verify(String email, String code) {
        User user = users.findByEmailIgnoreCase(InputValidator.requireValidEmail(email))
                .orElseThrow(() -> new BadRequestException("Wrong email or code."));
        if (user.isEmailVerified()) {
            return user;
        }
        EmailVerification pending = codes.findById(user.getId())
                .orElseThrow(() -> new BadRequestException("No code was requested. Ask for a new code."));
        if (pending.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("This code has expired. Ask for a new one.");
        }
        if (pending.getAttempts() >= MAX_ATTEMPTS) {
            throw new BadRequestException("Too many wrong attempts. Ask for a new code.");
        }
        if (code == null || !encoder.matches(code.trim(), pending.getCodeHash())) {
            pending.addAttempt();
            codes.save(pending);
            throw new BadRequestException("Wrong code.");
        }
        user.setEmailVerified(true);
        users.save(user);
        codes.delete(pending);
        return user;
    }
}
