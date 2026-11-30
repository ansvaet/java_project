package com.vessels.registry.web;

import com.vessels.registry.domain.VesselPhoto;
import com.vessels.registry.domain.VesselType;
import com.vessels.registry.service.RuleViolationException;
import com.vessels.registry.service.VesselPhotoService;
import com.vessels.registry.service.VesselPhotoService.PhotoFile;
import java.math.RoundingMode;
import java.time.Duration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/vessels/{vesselId}/photos")
public class VesselPhotoController {

    private final VesselPhotoService photos;

    public VesselPhotoController(VesselPhotoService photos) {
        this.photos = photos;
    }

    @PostMapping
    public String upload(@PathVariable Long vesselId,
                         @RequestParam(name = "file", required = false) MultipartFile file,
                         RedirectAttributes redirect) {
        try {
            VesselPhoto photo = photos.upload(vesselId, file);
            String message;
            if (photo.getPredictedTypeCode() == null) {
                message = "Фото загружено. ML-сервис недоступен, тип не определён";
            } else {
                String percent = photo.getPredictedConfidence().movePointRight(2)
                        .setScale(0, RoundingMode.HALF_UP).toPlainString();
                message = "Фото загружено. Модель считает: " + photos.typeName(photo.getPredictedTypeCode())
                        + " (" + percent + "%)";
            }
            if (photo.getDetectedImo() != null) {
                message += ". На фото найден IMO " + photo.getDetectedImo();
            }
            redirect.addFlashAttribute("message", message);
        } catch (RuleViolationException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vessels/" + vesselId;
    }

    @GetMapping("/{photoId}")
    public ResponseEntity<Resource> image(@PathVariable Long vesselId, @PathVariable Long photoId) {
        PhotoFile file = photos.load(vesselId, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate())
                .body(new FileSystemResource(file.path()));
    }

    @PostMapping("/{photoId}/apply-type")
    public String applyType(@PathVariable Long vesselId, @PathVariable Long photoId, RedirectAttributes redirect) {
        try {
            VesselType type = photos.applyPredictedType(vesselId, photoId);
            redirect.addFlashAttribute("message", "Тип судна изменён на «" + type.getName() + "»");
        } catch (RuleViolationException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vessels/" + vesselId;
    }

    @PostMapping("/{photoId}/apply-imo")
    public String applyImo(@PathVariable Long vesselId, @PathVariable Long photoId, RedirectAttributes redirect) {
        try {
            String imo = photos.applyDetectedImo(vesselId, photoId);
            redirect.addFlashAttribute("message", "Номер IMO " + imo + " записан в реестр");
        } catch (RuleViolationException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vessels/" + vesselId;
    }

    @PostMapping("/{photoId}/delete")
    public String delete(@PathVariable Long vesselId, @PathVariable Long photoId, RedirectAttributes redirect) {
        photos.delete(vesselId, photoId);
        redirect.addFlashAttribute("message", "Фото удалено");
        return "redirect:/vessels/" + vesselId;
    }
}
