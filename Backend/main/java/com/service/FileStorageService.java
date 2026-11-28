package com.service;

import com.config.UploadUtils;
import com.exceptionhandling.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * All file-system work for uploaded images lives here (previously copy-pasted
 * into AdminController, HotelController and ProfileController).
 * Each method keeps the exact validation rules and messages of the original endpoint.
 * Returns the public URL (/uploads/...) of the stored file.
 */
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_IMAGE_EXTS = Set.copyOf(List.of("jpg", "jpeg", "png", "webp", "gif"));
    private static final String HOTEL_IMG_PREFIX  = "/uploads/hotels/";
    private static final String AVATAR_URL_PREFIX = "/uploads/avatars/";

    /**
     * Admin uploads (destination / souvenir images).
     * @param folder  sub-folder under uploads/ ("destinations", "souvenirs")
     * @param prefix  file-name prefix ("dest_", "souv_")
     */
    public String storeAdminImage(MultipartFile file, String folder, String prefix) {
        if (file.isEmpty()) throw ApiException.badRequest("No file provided");

        String original = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "image");
        String ext = (original.contains(".") ? original.substring(original.lastIndexOf(".") + 1) : "").toLowerCase();
        if (!ALLOWED_IMAGE_EXTS.contains(ext)) {
            throw ApiException.badRequest("Invalid file type. Only JPG, PNG, WebP and GIF images are allowed.");
        }
        String filename = prefix + System.currentTimeMillis() + "." + ext;

        try {
            Path dir = UploadUtils.resolve(folder);
            Files.createDirectories(dir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, dir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + folder + "/" + filename;
        } catch (IOException e) {
            throw ApiException.serverError("Failed to save image: " + e.getMessage());
        }
    }

    /** Hotel cover photo; replaces (deletes) the previous upload. */
    public String storeHotelImage(MultipartFile file, Integer hotelId, String previousUrl) {
        if (file.isEmpty()) throw ApiException.badRequest("No file uploaded");
        String ct = file.getContentType();
        if (ct == null || !ct.startsWith("image/")) throw ApiException.badRequest("File must be an image");
        if (file.getSize() > 5 * 1024 * 1024) throw ApiException.badRequest("Image must be under 5 MB");

        try {
            Path dir = UploadUtils.resolve("hotels");
            Files.createDirectories(dir);

            // Delete old image if one exists
            if (previousUrl != null && !previousUrl.isBlank()) {
                try {
                    Files.deleteIfExists(dir.resolve(previousUrl.replace(HOTEL_IMG_PREFIX, "")));
                } catch (Exception ignored) {}
            }

            String orig = file.getOriginalFilename();
            String ext  = (orig != null && orig.contains(".")) ? orig.substring(orig.lastIndexOf(".")) : ".jpg";
            String filename = "hotel_" + hotelId + "_" + System.currentTimeMillis() + ext;
            Files.copy(file.getInputStream(), dir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            return HOTEL_IMG_PREFIX + filename;
        } catch (IOException e) {
            throw ApiException.serverError("Failed to save image");
        }
    }

    /** Profile picture (JPG/PNG, max 2 MB); replaces (deletes) the previous upload. */
    public String storeAvatar(MultipartFile file, Integer userId, String previousUrl) {
        String contentType = file.getContentType();
        if (contentType == null || (!contentType.equals("image/jpeg") && !contentType.equals("image/png"))) {
            throw ApiException.badRequest("Only JPG and PNG images are allowed.");
        }
        if (file.getSize() > 2 * 1024 * 1024) {
            throw ApiException.badRequest("Image must be smaller than 2MB.");
        }

        try {
            Path dir = UploadUtils.resolve("avatars");
            Files.createDirectories(dir);

            String ext = contentType.equals("image/png") ? ".png" : ".jpg";
            String filename = userId + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;

            // Delete old avatar if exists
            if (previousUrl != null && !previousUrl.isBlank()) {
                try {
                    Files.deleteIfExists(UploadUtils.resolve("avatars").resolve(previousUrl.replace(AVATAR_URL_PREFIX, "")));
                } catch (Exception ignored) {}
            }

            Files.copy(file.getInputStream(), dir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            return AVATAR_URL_PREFIX + filename;
        } catch (IOException e) {
            throw ApiException.serverError("Failed to save image. Please try again.");
        }
    }
}
