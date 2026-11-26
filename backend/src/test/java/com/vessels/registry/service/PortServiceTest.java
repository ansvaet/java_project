package com.vessels.registry.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vessels.registry.domain.Port;
import com.vessels.registry.repository.PortRepository;
import com.vessels.registry.repository.VesselRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PortServiceTest {

    @Mock
    PortRepository ports;

    @Mock
    VesselRepository vessels;

    @InjectMocks
    PortService service;

    @Test
    void unlocodeMustStartWithCountry() {
        PortForm form = new PortForm();
        form.setName("Новороссийск");
        form.setCountry("ru");
        form.setUnlocode("DEHAM");

        RuleViolationException e = assertThrows(RuleViolationException.class, () -> service.create(form));

        assertEquals("unlocode", e.getField());
    }

    @Test
    void portWithVesselsCannotBeDeleted() {
        when(ports.findById(1L)).thenReturn(Optional.of(new Port("Мурманск", "RU")));
        when(vessels.existsByHomePortId(1L)).thenReturn(true);

        assertThrows(RuleViolationException.class, () -> service.delete(1L));

        verify(ports, never()).delete(any());
    }
}
