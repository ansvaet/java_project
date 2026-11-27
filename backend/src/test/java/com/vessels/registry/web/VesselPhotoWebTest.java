package com.vessels.registry.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselPhoto;
import com.vessels.registry.ml.MlClient;
import com.vessels.registry.repository.VesselPhotoRepository;
import com.vessels.registry.repository.VesselRepository;
import com.vessels.registry.repository.VesselTypeRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "app.photos.dir=target/test-uploads")
@AutoConfigureMockMvc
@Transactional
class VesselPhotoWebTest {

    static final Path UPLOADS = Path.of("target/test-uploads");
    static final byte[] IMAGE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};

    @Autowired
    MockMvc mvc;

    @Autowired
    VesselRepository vessels;

    @Autowired
    VesselTypeRepository types;

    @Autowired
    VesselPhotoRepository photos;

    @MockitoBean
    MlClient ml;

    Vessel vessel;

    @BeforeEach
    void createVessel() {
        vessel = vessels.save(new Vessel("Фото-тест", types.findByCode("CARGO").orElseThrow()));
    }

    @AfterAll
    static void cleanUploads() throws IOException {
        if (Files.exists(UPLOADS)) {
            try (Stream<Path> files = Files.walk(UPLOADS)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    MockMultipartFile jpeg() {
        return new MockMultipartFile("file", "ship.jpg", "image/jpeg", IMAGE);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void uploadStoresFileAndPrediction() throws Exception {
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.of(
                new MlClient.Prediction("TANKER", new BigDecimal("0.9812"), List.of())));

        mvc.perform(multipart("/vessels/{id}/photos", vessel.getId()).file(jpeg()).with(csrf()))
                .andExpect(redirectedUrl("/vessels/" + vessel.getId()))
                .andExpect(flash().attribute("message", "Фото загружено. Модель считает: Танкер (98%)"));

        VesselPhoto photo = photos.findAllByVesselIdOrderByUploadedAtDesc(vessel.getId()).getFirst();
        assertEquals("TANKER", photo.getPredictedTypeCode());
        assertTrue(Files.exists(UPLOADS.resolve(photo.getFilePath())));

        mvc.perform(get("/vessels/{id}/photos/{pid}", vessel.getId(), photo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(IMAGE));

        mvc.perform(post("/vessels/{id}/photos/{pid}/apply-type", vessel.getId(), photo.getId()).with(csrf()))
                .andExpect(flash().attribute("message", "Тип судна изменён на «Танкер»"));
        assertEquals("TANKER", vessels.findById(vessel.getId()).orElseThrow().getType().getCode());

        mvc.perform(get("/vessels/{id}", vessel.getId())).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void uploadWorksWhenMlServiceIsDown() throws Exception {
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.empty());

        mvc.perform(multipart("/vessels/{id}/photos", vessel.getId()).file(jpeg()).with(csrf()))
                .andExpect(flash().attribute("message", "Фото загружено. ML-сервис недоступен, тип не определён"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void wrongFileTypeShowsError() throws Exception {
        MockMultipartFile text = new MockMultipartFile("file", "notes.txt", "text/plain", new byte[]{1});

        mvc.perform(multipart("/vessels/{id}/photos", vessel.getId()).file(text).with(csrf()))
                .andExpect(flash().attribute("error", "Поддерживаются только JPEG, PNG и WebP"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCannotUpload() throws Exception {
        mvc.perform(multipart("/vessels/{id}/photos", vessel.getId()).file(jpeg()).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/vessels/{id}", vessel.getId())).andExpect(status().isOk());
    }
}
