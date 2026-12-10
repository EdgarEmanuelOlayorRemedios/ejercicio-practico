package com.transport.driver.service;

import com.transport.driver.dto.CreateDriverRequest;
import com.transport.driver.dto.DriverResponse;
import com.transport.driver.exception.DriverNotFoundException;
import com.transport.driver.exception.DuplicateLicenseException;
import com.transport.driver.mapper.DriverMapper;
import com.transport.driver.model.Driver;
import com.transport.driver.repository.DriverRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class DriverService {
    private final DriverRepository driverRepository;
    private final DriverMapper driverMapper;

    public DriverService(
            DriverRepository driverRepository,
            DriverMapper driverMapper
    ) {
        this.driverRepository = driverRepository;
        this.driverMapper = driverMapper;
    }

    @Transactional
    public DriverResponse create(CreateDriverRequest request) {

        String licenseNumber = request.licenseNumber().strip();

        if (driverRepository.existsByLicenseNumber(licenseNumber)) {
            throw new DuplicateLicenseException();
        }

        boolean active = request.active() == null || request.active();

        Driver driver = new Driver(
                request.name().strip(),
                licenseNumber,
                active
        );

        try {
            Driver savedDriver = driverRepository.saveAndFlush(driver);

            return driverMapper.toResponse(savedDriver);

        } catch (DataIntegrityViolationException exception) {

            if (isDuplicateLicense(exception)) {
                throw new DuplicateLicenseException(exception);
            }

            throw exception;
        }
    }

    public DriverResponse findById(UUID id) {

        Driver driver = driverRepository.findById(id)
                .orElseThrow(() -> new DriverNotFoundException(id));

        return driverMapper.toResponse(driver);
    }

    public List<DriverResponse> findAllActive() {

        List<Driver> drivers = driverRepository.findAllByActiveTrue();

        return driverMapper.toResponseList(drivers);
    }

    private boolean isDuplicateLicense(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof ConstraintViolationException violationE
                    && "uk_drivers_license_number"
                    .equals(violationE.getConstraintName())) {

                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }
}
