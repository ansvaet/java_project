package com.vessels.registry.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
class VesselPhotoApiTest {

    static final Path UPLOADS = Path.of("target/test-uploads");
    static final byte[] IMAGE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};
    static final String FREE_IMO = "9176187";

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
    void uploadStoresFileAndPredictionThenApplyType() throws Exception {
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.of(
                new MlClient.Prediction("TANKER", new BigDecimal("0.9812"), List.of())));
        when(ml.recognizeImo(any(), anyString(), anyString())).thenReturn(Optional.empty());

        mvc.perform(multipart("/api/vessels/{id}/photos", vessel.getId()).file(jpeg()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.predictedTypeCode").value("TANKER"))
                .andExpect(jsonPath("$.predictedTypeName").value("Танкер"))
                .andExpect(jsonPath("$.predictedConfidence").value(0.9812));

        VesselPhoto photo = photos.findAllByVesselIdOrderByUploadedAtDesc(vessel.getId()).getFirst();
        assertTrue(Files.exists(UPLOADS.resolve(photo.getFilePath())));

        mvc.perform(get("/api/vessels/{id}/photos", vessel.getId()))
                .andExpect(jsonPath("$[0].id").value(photo.getId()))
                .andExpect(jsonPath("$[0].url").value("/api/vessels/" + vessel.getId() + "/photos/" + photo.getId()));

        mvc.perform(get("/api/vessels/{id}/photos/{pid}", vessel.getId(), photo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(IMAGE));

        mvc.perform(post("/api/vessels/{id}/photos/{pid}/apply-type", vessel.getId(), photo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type.code").value("TANKER"));
        assertEquals("TANKER", vessels.findById(vessel.getId()).orElseThrow().getType().getCode());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void detectedImoCanBeApplied() throws Exception {
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.empty());
        when(ml.recognizeImo(any(), anyString(), anyString()))
                .thenReturn(Optional.of(new MlClient.ImoResult(FREE_IMO, List.of())));

        String id = mvc.perform(multipart("/api/vessels/{id}/photos", vessel.getId()).file(jpeg()))
                .andExpect(jsonPath("$.detectedImo").value(FREE_IMO))
                .andExpect(jsonPath("$.imoOwner").isEmpty())
                .andReturn().getResponse().getContentAsString().replaceAll("^\\{\"id\":(\\d+).*", "$1");

        mvc.perform(post("/api/vessels/{id}/photos/{pid}/apply-imo", vessel.getId(), id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imo").value(FREE_IMO));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void uploadWorksWhenMlServiceIsDown() throws Exception {
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.empty());
        when(ml.recognizeImo(any(), anyString(), anyString())).thenReturn(Optional.empty());

        mvc.perform(multipart("/api/vessels/{id}/photos", vessel.getId()).file(jpeg()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.predictedTypeCode").isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void wrongFileTypeIsRejected() throws Exception {
        MockMultipartFile text = new MockMultipartFile("file", "notes.txt", "text/plain", new byte[]{1});

        mvc.perform(multipart("/api/vessels/{id}/photos", vessel.getId()).file(text))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.file").value("Поддерживаются только JPEG, PNG и WebP"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteRemovesPhoto() throws Exception {
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.empty());
        when(ml.recognizeImo(any(), anyString(), anyString())).thenReturn(Optional.empty());
        mvc.perform(multipart("/api/vessels/{id}/photos", vessel.getId()).file(jpeg()));
        VesselPhoto photo = photos.findAllByVesselIdOrderByUploadedAtDesc(vessel.getId()).getFirst();

        mvc.perform(delete("/api/vessels/{id}/photos/{pid}", vessel.getId(), photo.getId()))
                .andExpect(status().isNoContent());
        assertFalse(photos.findById(photo.getId()).isPresent());
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCanSeeButNotUpload() throws Exception {
        mvc.perform(multipart("/api/vessels/{id}/photos", vessel.getId()).file(jpeg()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/vessels/{id}/photos", vessel.getId())).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void photosOfMissingVesselAre404() throws Exception {
        mvc.perform(get("/api/vessels/{id}/photos", 999_999)).andExpect(status().isNotFound());
    }
}
