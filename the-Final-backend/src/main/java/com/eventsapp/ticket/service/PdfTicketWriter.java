package com.eventsapp.ticket.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Writes the e-ticket as a one-page A4 PDF.
 * The PDF is written by hand (it only needs text, boxes and the QR picture), so no PDF library is needed.
 * Fonts are the standard Helvetica fonts every PDF reader has; letters outside Latin-1 are printed as "?".
 */
@Service
public class PdfTicketWriter {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private static final int WIDTH = 595;   // A4 in points
    private static final int HEIGHT = 842;

    private final String currency;

    public PdfTicketWriter(@Value("${app.currency:EGP}") String currency) {
        this.currency = currency;
    }

    public byte[] write(TicketInfo t, boolean[][] qr) {
        StringBuilder page = new StringBuilder();

        // header band
        fill(page, 0.20, 0.22, 0.55);
        page.append("0 742 ").append(WIDTH).append(" 100 re f\n");
        text(page, "F2", 28, 50, 795, "EventHub", 1, 1, 1);
        text(page, "F1", 13, 50, 770, "E-TICKET  |  Admit " + t.attendees() + (t.attendees() == 1 ? " person" : " people"), 1, 1, 1);
        text(page, "F2", 13, 400, 795, "Ticket #" + t.ticketId(), 1, 1, 1);
        text(page, "F1", 11, 400, 775, t.ticketCode(), 1, 1, 1);

        // event name (wrapped)
        int y = 700;
        for (String row : wrap(t.eventName(), 34)) {
            text(page, "F2", 22, 50, y, row, 0.1, 0.1, 0.1);
            y -= 28;
        }

        // details on the left
        y -= 10;
        y = field(page, y, "DATE", t.start().format(DAY));
        String time = t.start().format(TIME) + " - " + t.end().format(TIME);
        if (!t.start().toLocalDate().equals(t.end().toLocalDate())) {
            time = t.start().format(TIME) + " - " + t.end().format(DAY) + ", " + t.end().format(TIME);
        }
        y = field(page, y, "TIME", time);
        y = field(page, y, "VENUE", t.venueName());
        y = field(page, y, "LOCATION", t.venueLocation());
        y = field(page, y, "ATTENDEE", t.attendeeName());

        // QR code on the right
        int qrSize = 190;
        int qrX = 360;
        int qrY = 455;
        page.append("q 0.85 0.85 0.85 RG 1 w ").append(qrX - 6).append(' ').append(qrY - 6).append(' ')
                .append(qrSize + 12).append(' ').append(qrSize + 12).append(" re S Q\n");
        page.append("q ").append(qrSize).append(" 0 0 ").append(qrSize).append(' ').append(qrX).append(' ')
                .append(qrY).append(" cm /Qr Do Q\n");
        text(page, "F2", 12, qrX + 40, qrY - 25, t.ticketCode(), 0.1, 0.1, 0.1);
        text(page, "F1", 9, qrX + 2, qrY - 40, "Show this QR code at the entrance", 0.4, 0.4, 0.4);

        // tickets table
        y = Math.min(y, qrY - 60) - 10;
        line(page, 50, y + 18, WIDTH - 50);
        text(page, "F2", 10, 50, y, "TICKET TYPE", 0.45, 0.45, 0.45);
        text(page, "F2", 10, 330, y, "QTY", 0.45, 0.45, 0.45);
        text(page, "F2", 10, 390, y, "PRICE", 0.45, 0.45, 0.45);
        text(page, "F2", 10, 470, y, "AMOUNT", 0.45, 0.45, 0.45);
        y -= 20;
        for (TicketInfo.Line l : t.lines()) {
            BigDecimal amount = l.unitPrice().multiply(BigDecimal.valueOf(l.quantity()));
            text(page, "F1", 11, 50, y, cut(l.ticketType(), 40), 0.1, 0.1, 0.1);
            text(page, "F1", 11, 330, y, String.valueOf(l.quantity()), 0.1, 0.1, 0.1);
            text(page, "F1", 11, 390, y, money(l.unitPrice()), 0.1, 0.1, 0.1);
            text(page, "F1", 11, 470, y, money(amount), 0.1, 0.1, 0.1);
            y -= 18;
        }
        line(page, 50, y + 8, WIDTH - 50);
        y -= 12;
        text(page, "F2", 12, 390, y, "TOTAL", 0.1, 0.1, 0.1);
        text(page, "F2", 12, 470, y, money(t.total()), 0.1, 0.1, 0.1);

        // footer
        line(page, 50, 95, WIDTH - 50);
        text(page, "F1", 9, 50, 78, "This ticket is personal. The QR code works once: it is checked in when it is scanned at the door.", 0.4, 0.4, 0.4);
        text(page, "F1", 9, 50, 64, "Booked by " + t.attendeeEmail() + "  |  Ticket code " + t.ticketCode(), 0.4, 0.4, 0.4);

        return build(page.toString(), qr);
    }

    // ---------- page drawing helpers ----------

    /** A small grey label with a value under it. Empty values are skipped. Returns the next y. */
    private int field(StringBuilder page, int y, String label, String value) {
        if (value == null || value.isBlank()) return y;
        text(page, "F2", 9, 50, y, label, 0.45, 0.45, 0.45);
        y -= 16;
        for (String row : wrap(value, 45)) {
            text(page, "F1", 13, 50, y, row, 0.1, 0.1, 0.1);
            y -= 16;
        }
        return y - 10;
    }

    private static void text(StringBuilder page, String font, int size, int x, int y, String value,
                             double r, double g, double b) {
        page.append("BT ");
        color(page, r, g, b);
        page.append('/').append(font).append(' ').append(size).append(" Tf ")
                .append(x).append(' ').append(y).append(" Td (").append(pdfText(value)).append(") Tj ET\n");
    }

    private static void line(StringBuilder page, int x1, int y, int x2) {
        page.append("q 0.85 0.85 0.85 RG 1 w ").append(x1).append(' ').append(y).append(" m ")
                .append(x2).append(' ').append(y).append(" l S Q\n");
    }

    private static void fill(StringBuilder page, double r, double g, double b) {
        color(page, r, g, b);
    }

    private static void color(StringBuilder page, double r, double g, double b) {
        page.append(String.format(Locale.ROOT, "%.2f %.2f %.2f rg ", r, g, b));
    }

    private String money(BigDecimal value) {
        return (value == null ? "0.00" : value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()) + " " + currency;
    }

    private static String cut(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max - 3) + "...";
    }

    /** Splits text into rows of about max characters, at spaces. */
    static List<String> wrap(String value, int max) {
        List<String> rows = new ArrayList<>();
        StringBuilder row = new StringBuilder();
        for (String word : value.trim().split("\\s+")) {
            if (row.length() > 0 && row.length() + 1 + word.length() > max) {
                rows.add(row.toString());
                row.setLength(0);
            }
            if (row.length() > 0) row.append(' ');
            row.append(word.length() > max ? word.substring(0, max) : word);
        }
        if (row.length() > 0) rows.add(row.toString());
        return rows.size() > 3 ? List.of(rows.get(0), rows.get(1), cut(rows.get(2) + "...", max)) : rows;
    }

    /** PDF text: escape \ ( ) and replace letters the standard fonts cannot show. */
    static String pdfText(String value) {
        StringBuilder out = new StringBuilder();
        for (char c : (value == null ? "" : value).toCharArray()) {
            if (c == '\\' || c == '(' || c == ')') out.append('\\').append(c);
            else if (c < 32) out.append(' ');
            else if (c > 255) out.append('?');
            else out.append(c);
        }
        return out.toString();
    }

    // ---------- the PDF file itself ----------

    /** Objects: 1 catalog, 2 pages, 3 page, 4 Helvetica, 5 Helvetica-Bold, 6 QR picture, 7 page content. */
    private static byte[] build(String content, boolean[][] qr) {
        byte[] contentBytes = content.getBytes(StandardCharsets.ISO_8859_1);
        byte[] qrBytes = qrPixels(qr);
        int size = qr.length;

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        write(out, "%PDF-1.4\n%âãÏÓ\n");

        offsets.add(out.size());
        write(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        offsets.add(out.size());
        write(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");
        offsets.add(out.size());
        write(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + WIDTH + " " + HEIGHT + "]"
                + " /Resources << /Font << /F1 4 0 R /F2 5 0 R >> /XObject << /Qr 6 0 R >> >>"
                + " /Contents 7 0 R >>\nendobj\n");
        offsets.add(out.size());
        write(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n");
        offsets.add(out.size());
        write(out, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n");
        offsets.add(out.size());
        write(out, "6 0 obj\n<< /Type /XObject /Subtype /Image /Width " + size + " /Height " + size
                + " /ColorSpace /DeviceGray /BitsPerComponent 1 /Interpolate false /Length " + qrBytes.length
                + " >>\nstream\n");
        out.writeBytes(qrBytes);
        write(out, "\nendstream\nendobj\n");
        offsets.add(out.size());
        write(out, "7 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        out.writeBytes(contentBytes);
        write(out, "\nendstream\nendobj\n");

        int xref = out.size();
        StringBuilder table = new StringBuilder("xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
        for (int offset : offsets) {
            table.append(String.format(Locale.ROOT, "%010d 00000 n \n", offset));
        }
        table.append("trailer\n<< /Size ").append(offsets.size() + 1).append(" /Root 1 0 R >>\nstartxref\n")
                .append(xref).append("\n%%EOF\n");
        write(out, table.toString());
        return out.toByteArray();
    }

    /** 1 bit per square, rows from the top, each row padded to a full byte. Bit 0 = black, 1 = white. */
    private static byte[] qrPixels(boolean[][] qr) {
        int size = qr.length;
        int rowBytes = (size + 7) / 8;
        byte[] data = new byte[rowBytes * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (!qr[y][x]) {
                    data[y * rowBytes + x / 8] |= (byte) (0x80 >> (x % 8));
                }
            }
            for (int x = size; x < rowBytes * 8; x++) {
                data[y * rowBytes + x / 8] |= (byte) (0x80 >> (x % 8)); // padding stays white
            }
        }
        return data;
    }

    private static void write(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.ISO_8859_1));
    }
}
