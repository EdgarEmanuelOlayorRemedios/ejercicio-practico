package com.transport.driver.service;

import com.transport.driver.dto.CreateDriverRequest;
import com.transport.driver.dto.DriverResponse;
import com.transport.driver.exception.DriverNotFoundException;
import com.transport.driver.exception.DuplicateLicenseException;
import com.transport.driver.mapper.DriverMapper;
import com.transport.driver.model.Driver;
import com.transport.driver.repository.DriverRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DriverServiceTest {
    @Mock
    private DriverRepository driverRepository;

    @Mock
    private DriverMapper driverMapper;

    @InjectMocks
    private DriverService driverService;

    @Test
    void shouldCreateActiveDriverByDefault() {

        // Arrange
        CreateDriverRequest request =
                new CreateDriverRequest(
                        "Julanito de Tal", "LIC-001", null
                );

        DriverResponse expected = new DriverResponse(
                UUID.randomUUID(),
                "Julanito de Tal",
                "LIC-001",
                true
        );

        when(driverRepository.existsByLicenseNumber("LIC-001"))
                .thenReturn(false);

        when(driverRepository.saveAndFlush(any(Driver.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(driverMapper.toResponse(any(Driver.class)))
                .thenReturn(expected);

        DriverResponse result = driverService.create(request);

        assertEquals(expected, result);

        verify(driverRepository).saveAndFlush(argThat(driver ->
                driver.isActive()
                        && "Julanito de Tal".equals(driver.getName())
                        && "LIC-001".equals(driver.getLicenseNumber())
        ));
    }

    @Test
    void shouldRespectExplicitInactiveStatus() {

        CreateDriverRequest request =
                new CreateDriverRequest(
                        "Julanito de Tal", "LIC-002", false
                );

        DriverResponse expected = new DriverResponse(
                UUID.randomUUID(),
                "Julanito de Tal",
                "LIC-002",
                false
        );

        when(driverRepository.saveAndFlush(any(Driver.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(driverMapper.toResponse(any(Driver.class)))
                .thenReturn(expected);

        DriverResponse result = driverService.create(request);

        assertFalse(result.active());

        verify(driverRepository).saveAndFlush(argThat(driver ->
                !driver.isActive()
        ));
    }

    @Test
    void shouldRejectDuplicateLicense() {

        CreateDriverRequest request =
                new CreateDriverRequest(
                        "Julanito de Tal", "LIC-001", true
                );

        when(driverRepository.existsByLicenseNumber("LIC-001"))
                .thenReturn(true);

        assertThrows(
                DuplicateLicenseException.class,
                () -> driverService.create(request)
        );

        verify(driverRepository, never())
                .saveAndFlush(any(Driver.class));

        verifyNoInteractions(driverMapper);
    }

    @Test
    void shouldTranslateDatabaseUniqueConstraintViolation() {

        CreateDriverRequest request =
                new CreateDriverRequest(
                        "Julanito de Tal", "LIC-001", true
                );

        ConstraintViolationException constraint =
                mock(ConstraintViolationException.class);

        when(constraint.getConstraintName())
                .thenReturn("uk_drivers_license_number");

        when(driverRepository.saveAndFlush(any(Driver.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Unique constraint violation",
                        constraint
                ));

        assertThrows(
                DuplicateLicenseException.class,
                () -> driverService.create(request)
        );

        verifyNoInteractions(driverMapper);
    }

    @Test
    void shouldFindDriverById() {

        UUID id = UUID.randomUUID();

        Driver driver = new Driver(
                "Julanito de Tal", "LIC-001", true
        );

        DriverResponse expected = new DriverResponse(
                id, "Julanito de Tal", "LIC-001", true
        );

        when(driverRepository.findById(id))
                .thenReturn(Optional.of(driver));

        when(driverMapper.toResponse(driver))
                .thenReturn(expected);

        DriverResponse result = driverService.findById(id);

        assertEquals(expected, result);

        verify(driverRepository).findById(id);
    }

    @Test
    void shouldThrowExceptionWhenDriverDoesNotExist() {

        UUID id = UUID.randomUUID();

        when(driverRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThrows(
                DriverNotFoundException.class,
                () -> driverService.findById(id)
        );

        verifyNoInteractions(driverMapper);
    }

    @Test
    void shouldReturnActiveDrivers() {

        Driver driver = new Driver(
                "Julanito de Tal", "LIC-001", true
        );

        List<Driver> drivers = List.of(driver);

        List<DriverResponse> expected = List.of(
                new DriverResponse(
                        UUID.randomUUID(),
                        "Julanito de Tal",
                        "LIC-001",
                        true
                )
        );

        when(driverRepository.findAllByActiveTrue())
                .thenReturn(drivers);

        when(driverMapper.toResponseList(drivers))
                .thenReturn(expected);

        List<DriverResponse> result =
                driverService.findAllActive();

        assertEquals(expected, result);

        verify(driverRepository).findAllByActiveTrue();
    }
}
