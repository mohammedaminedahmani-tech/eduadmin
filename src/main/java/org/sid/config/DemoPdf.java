package org.sid.config;

import java.nio.charset.StandardCharsets;

/** Fabrique un petit PDF d'une page, pour que les paiements de démonstration aient un justificatif. */
final class DemoPdf {

    private DemoPdf() {
    }

    static byte[] create(String title, String detail) {
        String text = "BT /F1 18 Tf 60 760 Td (" + escape(title) + ") Tj "
                + "/F1 12 Tf 0 -32 Td (" + escape(detail) + ") Tj ET";
        String[] objects = {
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R "
                        + "/Resources << /Font << /F1 5 0 R >> >> >>",
                "<< /Length " + text.length() + " >>\nstream\n" + text + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"
        };

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        StringBuilder xref = new StringBuilder("0000000000 65535 f \n");
        for (int i = 0; i < objects.length; i++) {
            xref.append("%010d 00000 n \n".formatted(pdf.length()));
            pdf.append(i + 1).append(" 0 obj\n").append(objects[i]).append("\nendobj\n");
        }
        int xrefPosition = pdf.length();
        int size = objects.length + 1;
        pdf.append("xref\n0 ").append(size).append('\n').append(xref)
                .append("trailer\n<< /Size ").append(size).append(" /Root 1 0 R >>\n")
                .append("startxref\n").append(xrefPosition).append("\n%%EOF\n");
        // ISO-8859-1 : un caractère = un octet, donc les positions calculées restent exactes
        return pdf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }
}
