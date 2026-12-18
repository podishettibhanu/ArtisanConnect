package com.artisanconnect.service;

import com.artisanconnect.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    /** Validates and stores an image, returning the public URL used by product cards. */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Please choose an image file");
        if (file.getSize() > MAX_BYTES) throw new BadRequestException("Image must be smaller than 5 MB");

        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Only JPG, PNG, WEBP and GIF images are allowed");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!contentType.startsWith("image/")) throw new BadRequestException("File type must be an image");

        String filename = UUID.randomUUID() + "." + extension;
        try {
            Path directory = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            Files.copy(file.getInputStream(), directory.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store uploaded image", ex);
        }
        return "/images/uploads/" + filename;
    }

    /** Stores a base64 data URL produced by the browser's FileReader as a real file. */
    public String storeBase64(String dataUrl) {
        if (dataUrl == null || !dataUrl.startsWith("data:image/")) return dataUrl;
        try {
            int comma = dataUrl.indexOf(',');
            if (comma < 0) throw new BadRequestException("Invalid image data");
            String header = dataUrl.substring(0, comma);
            String extension = header.replace("data:image/", "").replace(";base64", "").toLowerCase(Locale.ROOT);
            if (extension.equals("svg+xml")) extension = "svg";
            if (!ALLOWED_EXTENSIONS.contains(extension)) {
                throw new BadRequestException("Only JPG, PNG, WEBP and GIF images are allowed");
            }
            byte[] bytes = java.util.Base64.getDecoder().decode(dataUrl.substring(comma + 1));
            if (bytes.length > MAX_BYTES) throw new BadRequestException("Image must be smaller than 5 MB");
            String filename = UUID.randomUUID() + "." + extension;
            Path directory = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            Files.write(directory.resolve(filename), bytes);
            return "/images/uploads/" + filename;
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid image data");
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store uploaded image", ex);
        }
    }

    public void delete(String publicUrl) {
        if (publicUrl == null || !publicUrl.startsWith("/images/uploads/")) return;
        String filename = publicUrl.substring("/images/uploads/".length());
        if (filename.contains("/") || filename.contains("..")) return;
        try {
            Files.deleteIfExists(Paths.get(uploadDir).toAbsolutePath().normalize().resolve(filename));
        } catch (IOException ignored) {
            // A missing file must not block a database delete.
        }
    }
}
