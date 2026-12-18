package com.job.jobsearch.candidate.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CvTextExtractor {
    // returns the text of a PDF, or null if it isn't a PDF or can't be read (a scanned image, a broken file)
    public String extract(byte[] bytes, String contentType) {
        if (!"application/pdf".equals(contentType)) {
            return null;                          // DOCX: later (Apache POI), the CV is still saved
        }
        try (PDDocument pdf = Loader.loadPDF(bytes)) {
            String text = new PDFTextStripper().getText(pdf).trim();
            return text.isEmpty() ? null : text;
        } catch (IOException e) {
            return null;                          // the AI scoring will mark it SKIPPED
        }
    }
}
