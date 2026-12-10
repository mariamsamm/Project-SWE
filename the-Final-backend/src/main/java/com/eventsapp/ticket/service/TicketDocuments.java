package com.eventsapp.ticket.service;

import org.springframework.stereotype.Service;

/** Makes the two files of a ticket: the PDF e-ticket and the .ics calendar file. */
@Service
public class TicketDocuments {

    private final QrCodeService qr;
    private final PdfTicketWriter pdfWriter;
    private final CalendarService calendar;

    public TicketDocuments(QrCodeService qr, PdfTicketWriter pdfWriter, CalendarService calendar) {
        this.qr = qr;
        this.pdfWriter = pdfWriter;
        this.calendar = calendar;
    }

    public byte[] pdf(TicketInfo t) {
        return pdfWriter.write(t, qr.squares(t.ticketCode()));
    }

    public String ics(TicketInfo t) {
        return calendar.ics(t);
    }
}
