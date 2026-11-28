package com.controller.admin;

import com.dto.request.SouvenirRequest;
import com.dto.response.AdminSouvenirResponse;
import com.dto.response.ImageUrlResponse;
import com.dto.response.MessageResponse;
import com.service.CurrentUserService;
import com.service.SouvenirService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Admin: souvenir catalogue per destination. */
@RestController
@RequestMapping("/api/admin/souvenirs")
@CrossOrigin(origins = "*")
public class AdminSouvenirController {

    private final SouvenirService    souvenirService;
    private final CurrentUserService currentUser;

    public AdminSouvenirController(SouvenirService souvenirService, CurrentUserService currentUser) {
        this.souvenirService = souvenirService;
        this.currentUser     = currentUser;
    }

    @PostMapping("/upload-image")
    public ImageUrlResponse uploadSouvenirImage(@RequestParam("file") MultipartFile file, Authentication auth) {
        currentUser.requireAdmin(auth);
        return ImageUrlResponse.of(souvenirService.uploadImage(file));
    }

    /** GET /api/admin/souvenirs?destId= — all souvenirs (incl. inactive) of a destination */
    @GetMapping
    public List<AdminSouvenirResponse> getSouvenirs(@RequestParam Integer destId, Authentication auth) {
        currentUser.requireAdmin(auth);
        return souvenirService.listForAdmin(destId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminSouvenirResponse addSouvenir(@RequestBody SouvenirRequest body, Authentication auth) {
        currentUser.requireAdmin(auth);
        return souvenirService.add(body);
    }

    @PutMapping("/{id}")
    public AdminSouvenirResponse updateSouvenir(@PathVariable Integer id, @RequestBody SouvenirRequest body,
                                                Authentication auth) {
        currentUser.requireAdmin(auth);
        return souvenirService.update(id, body);
    }

    @DeleteMapping("/{id}")
    public MessageResponse deleteSouvenir(@PathVariable Integer id, Authentication auth) {
        currentUser.requireAdmin(auth);
        souvenirService.delete(id);
        return MessageResponse.of("Souvenir deleted");
    }
}
