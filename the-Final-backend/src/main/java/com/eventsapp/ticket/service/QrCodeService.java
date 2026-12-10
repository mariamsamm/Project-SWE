package com.eventsapp.ticket.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Makes the QR code of a ticket with ZXing. It holds only the ticket code (e.g. EH-3F2A-91C0),
 * the same text the website QR code holds, so the ushers' scanner reads both the same way.
 */
@Service
public class QrCodeService {

    /** true = black square. [row][column], row 0 is the top. Includes a 2-square white border. */
    public boolean[][] squares(String text) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 2));
            boolean[][] squares = new boolean[matrix.getHeight()][matrix.getWidth()];
            for (int y = 0; y < matrix.getHeight(); y++) {
                for (int x = 0; x < matrix.getWidth(); x++) {
                    squares[y][x] = matrix.get(x, y);
                }
            }
            return squares;
        } catch (WriterException e) {
            throw new IllegalStateException("Could not make the QR code", e);
        }
    }
}
