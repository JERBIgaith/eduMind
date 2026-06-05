package org.example.edumind_ai.utils;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.io.IOException;

/**
 * Extracts plain text from PDF files using Apache PDFBox 3.x.
 */
public class PDFImporter {

    /**
     * Extracts all text from the given PDF file.
     *
     * @param pdfFile  The PDF file to read
     * @return         Extracted text content
     * @throws IOException if the file cannot be read
     */
    public static String extractText(File pdfFile) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }
}
