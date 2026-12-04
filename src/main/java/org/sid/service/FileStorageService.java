package org.sid.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Stockage des justificatifs PDF sur le disque. La base ne garde que le nom du fichier. */
@Service
public class FileStorageService {

    private final Path folder;

    public FileStorageService(@Value("${app.storage.payments-dir}") String folder) {
        this.folder = Path.of(folder);
    }

    /** Enregistre le contenu sous un nom unique et renvoie ce nom. */
    public String savePdf(byte[] content) throws IOException {
        Files.createDirectories(folder);
        String fileName = UUID.randomUUID() + ".pdf";
        Files.write(folder.resolve(fileName), content);
        return fileName;
    }

    public byte[] read(String fileName) throws IOException {
        return Files.readAllBytes(folder.resolve(fileName));
    }
}
