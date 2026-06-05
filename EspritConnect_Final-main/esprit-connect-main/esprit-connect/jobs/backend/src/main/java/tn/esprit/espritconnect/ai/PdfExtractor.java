package tn.esprit.espritconnect.ai;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

/**
 * Extrait le texte brut depuis un PDF (CV uploade ou stocke).
 * Utilise par :
 *  - S-IA1 (extraction skills depuis CV)
 *  - R-IA3 (resume CV par recruteur)
 */
@Service
public class PdfExtractor {

    private static final Logger log = LoggerFactory.getLogger(PdfExtractor.class);
    private static final int MAX_CHARS = 15_000; // limite pour controler les couts LLM

    /** Depuis un MultipartFile uploade. */
    public String extractText(MultipartFile file) {
        try (InputStream in = file.getInputStream();
             PDDocument doc = Loader.loadPDF(in.readAllBytes())) {
            return strip(doc);
        } catch (IOException e) {
            log.error("Erreur extraction PDF (multipart)", e);
            throw new RuntimeException("PDF illisible: " + e.getMessage(), e);
        }
    }

    /** Depuis un fichier deja stocke sur disque. */
    public String extractText(File pdfFile) {
        try (PDDocument doc = Loader.loadPDF(pdfFile)) {
            return strip(doc);
        } catch (IOException e) {
            log.error("Erreur extraction PDF (file)", e);
            throw new RuntimeException("PDF illisible: " + e.getMessage(), e);
        }
    }

    private String strip(PDDocument doc) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setSortByPosition(true);
        String text = stripper.getText(doc);
        if (text == null) return "";
        if (text.length() > MAX_CHARS) {
            log.warn("PDF texte tronque a {} chars (etait {})", MAX_CHARS, text.length());
            text = text.substring(0, MAX_CHARS);
        }
        return text.trim();
    }
}
