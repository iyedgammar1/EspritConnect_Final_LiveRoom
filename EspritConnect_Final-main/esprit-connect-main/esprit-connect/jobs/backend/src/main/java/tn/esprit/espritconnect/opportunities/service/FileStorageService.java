package tn.esprit.espritconnect.opportunities.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
@RequiredArgsConstructor
public class FileStorageService {

    @Value("${app.upload.cv-dir}")
    private String cvDir;

    private static final long MAX_SIZE = 5 * 1024 * 1024;
    private static final String ALLOWED_TYPE = "application/pdf";

    public String storeCv(MultipartFile file, Long candidateId) {
        if (file == null || file.isEmpty())
            throw new IllegalArgumentException("CV manquant");
        if (file.getSize() > MAX_SIZE)
            throw new IllegalArgumentException("CV > 5 Mo");
        if (!ALLOWED_TYPE.equals(file.getContentType()))
            throw new IllegalArgumentException("Format CV invalide (PDF requis)");

        try {
            Path dir = Paths.get(cvDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String filename = "cv_" + candidateId + "_" + System.currentTimeMillis() + ".pdf";
            Path target = dir.resolve(filename);
            file.transferTo(target.toFile());
            return "/api/files/cvs/" + filename;
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de l'upload du CV", e);
        }
    }
}
