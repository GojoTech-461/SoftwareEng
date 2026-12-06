package ma.um6p.confsub.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Stores uploaded PDF files on the server disk (NFR-SEC-05: outside the public "static" folder).
 * The folder is set by "confsub.upload-dir" in application.properties.
 */
@Service
public class FileStorageService {

    public static final long MAX_PDF_SIZE = 10L * 1024 * 1024;   // 10 MB (FR-SUB-02)

    private final Path root;

    public FileStorageService(@Value("${confsub.upload-dir:uploads}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create the upload folder " + root, e);
        }
    }

    /** FR-SUB-02: only real PDF files of at most 10 MB. */
    public void checkPdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Choose the PDF file of your paper.");
        }
        if (file.getSize() > MAX_PDF_SIZE) {
            throw new BusinessRuleException("The PDF must be at most 10 MB.");
        }
        // A PDF file always starts with the 4 characters "%PDF"
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(4);
            if (header.length < 4 || header[0] != '%' || header[1] != 'P' || header[2] != 'D' || header[3] != 'F') {
                throw new BusinessRuleException("The file is not a PDF.");
            }
        } catch (IOException e) {
            throw new BusinessRuleException("The file could not be read. Try again.");
        }
    }

    /** Saves the file under a random name and returns that name. */
    public String storePdf(MultipartFile file) {
        checkPdf(file);
        String storedName = UUID.randomUUID() + ".pdf";
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store the file", e);
        }
        return storedName;
    }

    public Resource load(String storedName) {
        Path file = root.resolve(storedName).normalize();
        if (!file.startsWith(root) || !Files.exists(file)) {
            throw new NotFoundException("File not found");
        }
        return new FileSystemResource(file);
    }

    public void delete(String storedName) {
        try {
            Files.deleteIfExists(root.resolve(storedName).normalize());
        } catch (IOException e) {
            // Not blocking: an old file that stays on disk is not a problem for the user
        }
    }
}
