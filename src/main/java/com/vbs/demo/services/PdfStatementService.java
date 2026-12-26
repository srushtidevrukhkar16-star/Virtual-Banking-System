package com.vbs.demo.services;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;
import com.vbs.demo.models.Transactions;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class PdfStatementService {
    public byte[] generateStatement(
            String username,
            int userId,
            List<Transactions> transactions) throws IOException {

        try (PDDocument document = new PDDocument()) {

            PDPage page = new PDPage();
            document.addPage(page);

            PDType1Font boldFont =
                    new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            PDType1Font normalFont =
                    new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            try (PDPageContentStream content =
                         new PDPageContentStream(document, page)) {

                // Statement heading
                content.beginText();
                content.setFont(boldFont, 20);
                content.newLineAtOffset(180, 750);
                content.showText("VIRTUAL BANKING SYSTEM");
                content.endText();

                // Customer details
                content.beginText();
                content.setFont(normalFont, 12);
                content.newLineAtOffset(50, 710);
                content.showText("Account Holder: " + username);
                content.newLineAtOffset(0, -20);
                content.showText("Account ID: " + userId);
                content.newLineAtOffset(0, -20);
                content.showText("Total Transactions: " + transactions.size());
                content.endText();

                // Table headings

                content.beginText();
                content.setFont(boldFont, 11);
                content.newLineAtOffset(50, 640);
                content.showText("ID");
                content.endText();

                content.beginText();
                content.setFont(boldFont, 11);
                content.newLineAtOffset(100, 640);
                content.showText("Description");
                content.endText();

                content.beginText();
                content.setFont(boldFont, 11);
                content.newLineAtOffset(350, 640);
                content.showText("Amount");
                content.endText();

                content.beginText();
                content.setFont(boldFont, 11);
                content.newLineAtOffset(425, 640);
                content.showText("Balance");
                content.endText();

                content.beginText();
                content.setFont(boldFont, 11);
                content.newLineAtOffset(495, 640);
                content.showText("Date");
                content.endText();

                // Horizontal line
                content.moveTo(50, 630);
                content.lineTo(550, 630);
                content.stroke();

                // Transaction records
                float y = 610;

                for (Transactions t : transactions) {

                    if (y < 60) break;

                    // ID
                    content.beginText();
                    content.setFont(normalFont, 9);
                    content.newLineAtOffset(50, y);
                    content.showText(String.valueOf(t.getId()));
                    content.endText();

                    // Description
                    content.beginText();
                    content.setFont(normalFont, 9);
                    content.newLineAtOffset(100, y);
                    content.showText(safeText(t.getDescription(), 35));
                    content.endText();

                    // Amount
                    content.beginText();
                    content.setFont(normalFont, 9);
                    content.newLineAtOffset(350, y);
                    content.showText("Rs. " + t.getAmount());
                    content.endText();

                    // Balance
                    content.beginText();
                    content.setFont(normalFont, 9);
                    content.newLineAtOffset(425, y);
                    content.showText("Rs. " + String.format("%,.2f", t.getCurrBalance()));
                    content.endText();

                    // Date and time
                    content.beginText();
                    content.setFont(normalFont, 8);
                    content.newLineAtOffset(495, y);
                    content.showText(t.getDate().format(
                            java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
                    ));
                    content.endText();

                    y -= 25;
                }
            }

            ByteArrayOutputStream outputStream =
                    new ByteArrayOutputStream();

            document.save(outputStream);

            return outputStream.toByteArray();
        }
    }

    private String safeText(String text, int maxLength) {

        if (text == null) {
            return "";
        }

        String result = text.replaceAll("[^\\x20-\\x7E]", "?");

        if (result.length() > maxLength) {
            return result.substring(0, maxLength);
        }

        return result;
    }
}
