package com.vessels.registry.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselStatus;
import com.vessels.registry.repository.CompanyRepository;
import com.vessels.registry.repository.PortRepository;
import com.vessels.registry.repository.VesselPhotoRepository;
import com.vessels.registry.repository.VesselRepository;
import com.vessels.registry.repository.VesselTypeRepository;
import java.math.BigDecimal;
import java.time.Year;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VesselServiceTest {

    @Mock
    VesselRepository vessels;

    @Mock
    VesselTypeRepository types;

    @Mock
    CompanyRepository companies;

    @Mock
    PortRepository ports;

    @Mock
    VesselPhotoRepository photos;

    @Mock
    PhotoStorage storage;

    @InjectMocks
    VesselService service;

    @Test
    void buildYearInFutureIsRejected() {
        VesselForm form = form();
        form.setBuildYear((short) (Year.now().getValue() + 1));

        RuleViolationException e = assertThrows(RuleViolationException.class, () -> service.create(form));

        assertEquals("buildYear", e.getField());
        verify(vessels, never()).save(any());
    }

    @Test
    void beamMustBeLessThanLength() {
        VesselForm form = form();
        form.setLengthM(new BigDecimal("50.00"));
        form.setBeamM(new BigDecimal("50.00"));

        RuleViolationException e = assertThrows(RuleViolationException.class, () -> service.create(form));

        assertEquals("beamM", e.getField());
    }

    @Test
    void duplicateImoIsRejected() {
        VesselForm form = form();
        form.setImo("9074729");
        when(vessels.existsByImo("9074729")).thenReturn(true);

        RuleViolationException e = assertThrows(RuleViolationException.class, () -> service.create(form));

        assertEquals("imo", e.getField());
    }

    @Test
    void scrappedVesselCannotBeReactivated() {
        Vessel scrapped = new Vessel("Старик", null);
        scrapped.setStatus(VesselStatus.SCRAPPED);
        when(vessels.findById(1L)).thenReturn(Optional.of(scrapped));
        VesselForm form = form();
        form.setStatus(VesselStatus.ACTIVE);

        RuleViolationException e = assertThrows(RuleViolationException.class, () -> service.update(1L, form));

        assertEquals("status", e.getField());
    }

    private static VesselForm form() {
        VesselForm form = new VesselForm();
        form.setName("Тест");
        form.setTypeId(1L);
        return form;
    }
}
