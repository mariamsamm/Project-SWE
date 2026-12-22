package com.eventsapp.ticket.service;

import com.google.zxing.qrcode.decoder.Decoder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UNIT TEST (nothing is faked) - the files of an e-ticket: QR code, PDF and calendar.
 * The QR code is read back with a real decoder, the way the usher's scanner does.
 */
class ETicketFilesTest {

    private static final String CODE = "EH-3F2A-91C0";

    private final QrCodeService qr = new QrCodeService();
    private final CalendarService calendar = new CalendarService("Africa/Cairo");
    private final TicketDocuments documents = new TicketDocuments(qr, new PdfTicketWriter("EGP"), calendar);

    private static TicketInfo ticket(String eventName) {
        return new TicketInfo(9L, CODE, 1L, eventName, "Live jazz",
                LocalDateTime.of(2027, 1, 20, 19, 0), LocalDateTime.of(2027, 1, 20, 22, 0),
                "Zed Park", "Sheikh Zayed", 20L, "Layla Shaheen", "layla@eventhub.com",
                List.of(new TicketInfo.Line("VIP", 2, new BigDecimal("400"))), new BigDecimal("800"));
    }

    private String pdf(String eventName) {
        return new String(documents.pdf(ticket(eventName)), StandardCharsets.ISO_8859_1);
    }

    @Test
    @DisplayName("Scanning the QR code gives exactly the ticket code")
    void qrCode() throws Exception {
        boolean[][] squares = qr.squares(CODE);
        int size = squares.length;
        boolean[][] withoutBorder = new boolean[size - 4][]; // the white border is 2 squares on each side
        for (int row = 2; row < size - 2; row++) {
            withoutBorder[row - 2] = Arrays.copyOfRange(squares[row], 2, size - 2);
        }

        assertThat(new Decoder().decode(withoutBorder).getText()).isEqualTo(CODE);
    }

    @Test
    @DisplayName("The PDF is a complete file with the event, code, price and total")
    void pdfTicket() {
        String pdf = pdf("Cairo Jazz Night");

        assertThat(pdf).startsWith("%PDF-1.4");
        assertThat(pdf).endsWith("%%EOF\n");
        assertThat(pdf).contains("(Cairo Jazz Night)");
        assertThat(pdf).contains("(" + CODE + ")");
        assertThat(pdf).contains("Admit 2 people");
        assertThat(pdf).contains("(400.00 EGP)");
        assertThat(pdf).contains("(800.00 EGP)");
    }

    @Test
    @DisplayName("Brackets and Arabic letters in the event name don't break the PDF")
    void pdfSpecialLetters() {
        assertThat(pdf("Jazz (Live)")).contains("(Jazz \\(Live\\))");
        assertThat(PdfTicketWriter.pdfText("ليلة")).isEqualTo("????");
    }

    @Test
    @DisplayName("A very long event name is cut to 3 lines")
    void pdfLongName() {
        List<String> lines = PdfTicketWriter.wrap("word ".repeat(50), 34);

        assertThat(lines).hasSize(3);
        assertThat(lines.get(2)).endsWith("...");
    }

    @Test
    @DisplayName("The calendar file has the event in UTC: 7 pm in Cairo is 5 pm UTC in January")
    void calendarFile() {
        String ics = calendar.ics(ticket("Cairo Jazz Night"));

        assertThat(ics).startsWith("BEGIN:VCALENDAR\r\n");
        assertThat(ics).contains("DTSTART:20270120T170000Z\r\n");
        assertThat(ics).contains("DTEND:20270120T200000Z\r\n");
        assertThat(ics).contains("LOCATION:Zed Park\\, Sheikh Zayed\r\n");
    }

    @Test
    @DisplayName("Calendar lines are never longer than 75 bytes")
    void calendarLongLines() {
        String ics = calendar.ics(ticket("Night ".repeat(20).trim()));

        for (String line : ics.split("\r\n")) {
            assertThat(line.getBytes(StandardCharsets.UTF_8).length <= 75).isTrue();
        }
    }

    @Test
    @DisplayName("The Google Calendar link has the name, time and place filled in")
    void googleLink() {
        String url = calendar.googleCalendarUrl(ticket("Rock & Roll"));

        assertThat(url).contains("&text=Rock%20%26%20Roll");
        assertThat(url).contains("&dates=20270120T170000Z/20270120T200000Z");
        assertThat(url).contains("&location=Zed%20Park%2C%20Sheikh%20Zayed");
    }

    @Test
    @DisplayName("The download name is made from the event name, also when it has only Arabic letters")
    void fileName() {
        assertThat(calendar.fileName(ticket("Christmas Celebration!"))).isEqualTo("christmas-celebration.ics");
        assertThat(calendar.fileName(ticket("ليلة"))).isEqualTo("event.ics");
    }
}
