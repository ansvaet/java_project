package com.vessels.registry.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselPhoto;
import com.vessels.registry.ml.MlClient;
import com.vessels.registry.repository.VesselPhotoRepository;
import com.vessels.registry.repository.VesselRepository;
import com.vessels.registry.repository.VesselTypeRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VesselPhotoServiceTest {

    @Mock
    VesselRepository vessels;

    @Mock
    VesselPhotoRepository photos;

    @Mock
    VesselTypeRepository types;

    @Mock
    PhotoStorage storage;

    @Mock
    MlClient ml;

    @InjectMocks
    VesselPhotoService service;

    final MockMultipartFile jpeg = new MockMultipartFile("file", "ship.jpg", "image/jpeg", new byte[]{1, 2, 3});

    @BeforeEach
    void setUp() {
        when(vessels.findById(1L)).thenReturn(Optional.of(new Vessel("Нева", null)));
        when(storage.save(any(), anyString())).thenReturn("stored.jpg");
        when(photos.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void predictionIsSavedWithPhoto() {
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.of(
                new MlClient.Prediction("TANKER", new BigDecimal("0.97"), List.of())));

        VesselPhoto photo = service.upload(1L, jpeg);

        assertEquals("stored.jpg", photo.getFilePath());
        assertEquals("TANKER", photo.getPredictedTypeCode());
        assertEquals(new BigDecimal("0.97"), photo.getPredictedConfidence());
    }

    @Test
    void detectedImoIsSavedWithPhoto() {
        when(ml.recognizeImo(any(), anyString(), anyString())).thenReturn(Optional.of(
                new MlClient.ImoResult("9074729", List.of())));

        assertEquals("9074729", service.upload(1L, jpeg).getDetectedImo());
    }

    @Test
    void imoOfAnotherVesselIsNotApplied() {
        Vessel vessel = new Vessel("Нева", null);
        VesselPhoto photo = new VesselPhoto(vessel, "a.jpg", "a.jpg", "image/jpeg");
        photo.setDetectedImo("9074729");
        when(photos.findByIdAndVesselId(5L, 1L)).thenReturn(Optional.of(photo));
        when(vessels.existsByImoAndIdNot("9074729", 1L)).thenReturn(true);

        assertThrows(RuleViolationException.class, () -> service.applyDetectedImo(1L, 5L));
        assertNull(vessel.getImo());
    }

    @Test
    void photoIsSavedWhenMlServiceIsDown() {
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.empty());

        VesselPhoto photo = service.upload(1L, jpeg);

        assertNull(photo.getPredictedTypeCode());
        verify(photos).save(any());
    }

    @Test
    void unsupportedFileIsRejectedBeforeStoring() {
        MockMultipartFile pdf = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[]{1});

        RuleViolationException e = assertThrows(RuleViolationException.class, () -> service.upload(1L, pdf));

        assertEquals("file", e.getField());
        verify(storage, never()).save(any(), anyString());
    }

    @Test
    void storedFileIsRemovedWhenDatabaseFails() {
        when(ml.predict(any(), anyString(), anyString())).thenReturn(Optional.empty());
        when(photos.save(any())).thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> service.upload(1L, jpeg));

        verify(storage).delete("stored.jpg");
    }
}
