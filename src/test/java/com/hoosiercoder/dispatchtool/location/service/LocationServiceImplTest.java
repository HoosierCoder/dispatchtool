package com.hoosiercoder.dispatchtool.location.service;

import com.hoosiercoder.dispatchtool.context.TenantContext;
import com.hoosiercoder.dispatchtool.customer.entity.Customer;
import com.hoosiercoder.dispatchtool.customer.repository.CustomerRepository;
import com.hoosiercoder.dispatchtool.location.dto.LocationDTO;
import com.hoosiercoder.dispatchtool.location.entity.Location;
import com.hoosiercoder.dispatchtool.location.mapper.LocationMapper;
import com.hoosiercoder.dispatchtool.location.repository.LocationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Author: HoosierCoder
 *
 */
@ExtendWith(MockitoExtension.class)
public class LocationServiceImplTest {

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private LocationMapper locationMapper;

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private LocationServiceImpl locationService;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldFindLocationOnlyByTenantId() {
        // Arrange
        String tenantId = "dispatch-pro-99";
        Long locationId = 500L;
        TenantContext.setTenantId(tenantId);

        Location location = new Location();
        location.setId(locationId);
        location.setTenantId(tenantId);

        LocationDTO dto = new LocationDTO();
        dto.setId(locationId);

        when(locationRepository.findByTenantIdAndId(tenantId, locationId))
                .thenReturn(Optional.of(location));
        when(locationMapper.locationToLocationDto(location)).thenReturn(dto);

        // Act
        Optional<LocationDTO> result = locationService.getLocationById(locationId);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(locationId, result.get().getId());
        verify(locationRepository).findByTenantIdAndId(tenantId, locationId);
    }

    @Test
    void shouldCreateLocationWithCustomerAssociation() {
        // Arrange
        String tenantId = "plumbing-co";
        TenantContext.setTenantId(tenantId);

        Long customerId = 42L;
        LocationDTO inputDto = new LocationDTO();
        inputDto.setLocationName("Residence");
        inputDto.setStreetAddress("100 Elm St");
        inputDto.setCustomerId(customerId);

        Location locationEntity = new Location();
        locationEntity.setLocationName("Residence");
        locationEntity.setStreetAddress("100 Elm St");

        Customer customerEntity = new Customer();
        customerEntity.setId(customerId);
        customerEntity.setFirstName("Alice");
        customerEntity.setLastName("Smith");
        customerEntity.setTenantId(tenantId);

        when(locationMapper.locationDtoToLocation(inputDto)).thenReturn(locationEntity);
        when(customerRepository.findByTenantIdAndId(tenantId, customerId)).thenReturn(Optional.of(customerEntity));
        when(locationRepository.save(locationEntity)).thenReturn(locationEntity);
        when(locationMapper.locationToLocationDto(locationEntity)).thenReturn(inputDto);

        // Act
        LocationDTO result = locationService.createLocation(inputDto);

        // Assert
        assertNotNull(result);
        assertEquals(tenantId, locationEntity.getTenantId());
        assertEquals(customerEntity, locationEntity.getCustomer());
        verify(customerRepository).findByTenantIdAndId(tenantId, customerId);
        verify(locationRepository).save(locationEntity);
    }

    @Test
    void shouldCreateInternalLocationWhenNoCustomerProvided() {
        // Arrange
        String tenantId = "plumbing-co";
        TenantContext.setTenantId(tenantId);

        LocationDTO inputDto = new LocationDTO();
        inputDto.setLocationName("Main Headquarters");
        inputDto.setStreetAddress("500 Corporate Way");
        inputDto.setCustomerId(null); // Internal

        Location locationEntity = new Location();
        locationEntity.setLocationName("Main Headquarters");
        locationEntity.setStreetAddress("500 Corporate Way");

        when(locationMapper.locationDtoToLocation(inputDto)).thenReturn(locationEntity);
        when(locationRepository.save(locationEntity)).thenReturn(locationEntity);
        when(locationMapper.locationToLocationDto(locationEntity)).thenReturn(inputDto);

        // Act
        LocationDTO result = locationService.createLocation(inputDto);

        // Assert
        assertNotNull(result);
        assertEquals(tenantId, locationEntity.getTenantId());
        assertNull(locationEntity.getCustomer());
        verifyNoInteractions(customerRepository);
        verify(locationRepository).save(locationEntity);
    }

    @Test
    void shouldThrowExceptionWhenCustomerDoesNotExistOrBelongsToDifferentTenant() {
        // Arrange
        String tenantId = "plumbing-co";
        TenantContext.setTenantId(tenantId);

        Long attackerCustomerId = 999L;
        LocationDTO inputDto = new LocationDTO();
        inputDto.setCustomerId(attackerCustomerId);

        Location locationEntity = new Location();

        when(locationMapper.locationDtoToLocation(inputDto)).thenReturn(locationEntity);
        when(customerRepository.findByTenantIdAndId(tenantId, attackerCustomerId)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException ex = assertThrows(RuntimeException.class, () -> locationService.createLocation(inputDto));
        assertTrue(ex.getMessage().contains("Customer not found or access denied"));
        verify(locationRepository, never()).save(any());
    }

    @Test
    void shouldUpdateLocationCustomerAssociation() {
        // Arrange
        String tenantId = "plumbing-co";
        TenantContext.setTenantId(tenantId);

        Long locationId = 10L;
        Long customerId = 55L;

        Location existingLocation = new Location();
        existingLocation.setId(locationId);
        existingLocation.setTenantId(tenantId);

        LocationDTO updateDto = new LocationDTO();
        updateDto.setLocationName("Updated Site");
        updateDto.setCustomerId(customerId);

        Location updatedEntity = new Location();
        updatedEntity.setLocationName("Updated Site");

        Customer customer = new Customer();
        customer.setId(customerId);
        customer.setTenantId(tenantId);

        when(locationRepository.findByTenantIdAndId(tenantId, locationId)).thenReturn(Optional.of(existingLocation));
        when(locationMapper.locationDtoToLocation(updateDto)).thenReturn(updatedEntity);
        when(customerRepository.findByTenantIdAndId(tenantId, customerId)).thenReturn(Optional.of(customer));
        when(locationRepository.save(updatedEntity)).thenReturn(updatedEntity);
        when(locationMapper.locationToLocationDto(updatedEntity)).thenReturn(updateDto);

        // Act
        LocationDTO result = locationService.updateLocation(locationId, updateDto);

        // Assert
        assertEquals(locationId, updatedEntity.getId());
        assertEquals(tenantId, updatedEntity.getTenantId());
        assertEquals(customer, updatedEntity.getCustomer());
        verify(locationRepository).save(updatedEntity);
    }

    @Test
    void shouldListOnlyLocationsForCurrentTenant() {
        // Arrange
        String tenantId = "plumbing-co";
        TenantContext.setTenantId(tenantId);

        Location loc = new Location();
        loc.setId(1L);
        loc.setTenantId(tenantId);

        LocationDTO dto = new LocationDTO();
        dto.setId(1L);

        when(locationRepository.findByTenantId(tenantId)).thenReturn(List.of(loc));
        when(locationMapper.locationToLocationDto(loc)).thenReturn(dto);

        // Act
        List<LocationDTO> list = locationService.listLocations();

        // Assert
        assertEquals(1, list.size());
        assertEquals(1L, list.get(0).getId());
        verify(locationRepository).findByTenantId(tenantId);
    }
}
