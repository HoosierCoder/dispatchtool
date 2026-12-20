package com.hoosiercoder.dispatchtool.customer.service;

import com.hoosiercoder.dispatchtool.context.TenantContext;
import com.hoosiercoder.dispatchtool.customer.dto.CustomerDTO;
import com.hoosiercoder.dispatchtool.customer.entity.Customer;
import com.hoosiercoder.dispatchtool.customer.mapper.CustomerMapper;
import com.hoosiercoder.dispatchtool.customer.repository.CustomerRepository;
import com.hoosiercoder.dispatchtool.location.entity.Location;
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
public class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerMapper customerMapper;

    @InjectMocks
    private CustomerServiceImpl customerService;

    @AfterEach
    void tearDown() {
        // Essential: Clear the context so one test doesn't pollute the next
        TenantContext.clear();
    }

    @Test
    void shouldReturnOnlyTenantsCustomers() {
        // Arrange
        String tenantId = "seattle-dispatch-hub";
        TenantContext.setTenantId(tenantId);

        Customer customer = new Customer();
        customer.setFirstName("Lia");
        customer.setTenantId(tenantId);

        CustomerDTO dto = new CustomerDTO();
        dto.setFirstName("Lia");

        when(customerRepository.findByTenantId(tenantId)).thenReturn(List.of(customer));
        when(customerMapper.customerToCustomerDto(customer)).thenReturn(dto);

        // Act
        List<CustomerDTO> results = customerService.listCustomers();

        // Assert
        assertEquals(1, results.size());
        assertEquals("Lia", results.get(0).getFirstName());
        verify(customerRepository).findByTenantId(tenantId);
    }

    @Test
    void shouldReturnEmptyWhenAccessingCustomerOfDifferentTenant() {
        // Arrange
        String attackerTenant = "malicious-corp";
        String victimTenant = "seattle-dispatch-hub";
        Long targetCustomerId = 999L;

        // The "Attacker" is logged in
        TenantContext.setTenantId(attackerTenant);

        // Even if the ID exists in the DB, the query includes the tenantId
        // so the repository will return empty for this specific combination
        when(customerRepository.findByTenantIdAndId(attackerTenant, targetCustomerId))
                .thenReturn(Optional.empty());

        // Act
        Optional<CustomerDTO> result = customerService.getCustomerById(targetCustomerId);

        // Assert
        assertTrue(result.isEmpty());
        verify(customerRepository).findByTenantIdAndId(attackerTenant, targetCustomerId);
        verifyNoInteractions(customerMapper); // Should never even try to map the data
    }

    @Test
    void shouldCreateCustomerWithCorrectTenantId() {
        // Arrange
        String tenantId = "seattle-dispatch-hub";
        TenantContext.setTenantId(tenantId);

        CustomerDTO inputDto = new CustomerDTO();
        inputDto.setFirstName("Jules");

        Customer customerEntity = new Customer();
        customerEntity.setFirstName("Jules");

        when(customerMapper.customerDtoToCustomer(inputDto)).thenReturn(customerEntity);
        when(customerRepository.save(any(Customer.class))).thenAnswer(i -> i.getArguments()[0]);
        when(customerMapper.customerToCustomerDto(any(Customer.class))).thenReturn(inputDto);

        // Act
        customerService.createCustomer(inputDto);

        // Assert
        assertEquals(tenantId, customerEntity.getTenantId());
        verify(customerRepository).save(customerEntity);
    }

    @Test
    void shouldSetTenantIdOnBillingAddressWhenPresent() {
        // Arrange
        String tenantId = "seattle-dispatch-hub";
        TenantContext.setTenantId(tenantId);

        CustomerDTO inputDto = new CustomerDTO();
        Customer customerEntity = new Customer();
        Location billingLocation = new Location();
        billingLocation.setStreetAddress("123 Main St");
        billingLocation.setCity("Indianapolis");
        billingLocation.setState("IN");
        billingLocation.setZipCode("46204");
        customerEntity.setBillingAddress(billingLocation);

        when(customerMapper.customerDtoToCustomer(inputDto)).thenReturn(customerEntity);
        when(customerRepository.save(any(Customer.class))).thenAnswer(i -> i.getArguments()[0]);
        when(customerMapper.customerToCustomerDto(any(Customer.class))).thenReturn(inputDto);

        // Act
        customerService.createCustomer(inputDto);

        // Assert
        assertEquals(tenantId, customerEntity.getTenantId());
        assertNotNull(customerEntity.getBillingAddress());
        assertEquals(tenantId, customerEntity.getBillingAddress().getTenantId());
        verify(customerRepository).save(customerEntity);
    }

    @Test
    void shouldSetBillingAddressToNullWhenBillingAddressFieldsAreEmpty() {
        // Arrange
        String tenantId = "seattle-dispatch-hub";
        TenantContext.setTenantId(tenantId);

        CustomerDTO inputDto = new CustomerDTO();
        Customer customerEntity = new Customer();
        Location emptyBillingLocation = new Location();
        emptyBillingLocation.setStreetAddress("");
        emptyBillingLocation.setCity("   ");
        emptyBillingLocation.setState("");
        emptyBillingLocation.setZipCode(null);
        customerEntity.setBillingAddress(emptyBillingLocation);

        when(customerMapper.customerDtoToCustomer(inputDto)).thenReturn(customerEntity);
        when(customerRepository.save(any(Customer.class))).thenAnswer(i -> i.getArguments()[0]);
        when(customerMapper.customerToCustomerDto(any(Customer.class))).thenReturn(inputDto);

        // Act
        customerService.createCustomer(inputDto);

        // Assert
        assertEquals(tenantId, customerEntity.getTenantId());
        assertNull(customerEntity.getBillingAddress());
        verify(customerRepository).save(customerEntity);
    }

    @Test
    void shouldPreserveBillingAddressIdOnUpdate() {
        // Arrange
        String tenantId = "seattle-dispatch-hub";
        TenantContext.setTenantId(tenantId);

        Long customerId = 10L;
        Long existingLocationId = 55L;

        Location existingLocation = new Location();
        existingLocation.setId(existingLocationId);
        existingLocation.setTenantId(tenantId);

        Customer existingCustomer = new Customer();
        existingCustomer.setId(customerId);
        existingCustomer.setTenantId(tenantId);
        existingCustomer.setBillingAddress(existingLocation);

        CustomerDTO updateDto = new CustomerDTO();
        Customer updatedCustomerEntity = new Customer();
        Location newLocationData = new Location();
        newLocationData.setStreetAddress("456 New St");
        newLocationData.setCity("Columbus");
        newLocationData.setState("OH");
        newLocationData.setZipCode("43215");
        updatedCustomerEntity.setBillingAddress(newLocationData);

        when(customerRepository.findByTenantIdAndId(tenantId, customerId)).thenReturn(Optional.of(existingCustomer));
        when(customerMapper.customerDtoToCustomer(updateDto)).thenReturn(updatedCustomerEntity);
        when(customerRepository.save(any(Customer.class))).thenAnswer(i -> i.getArguments()[0]);
        when(customerMapper.customerToCustomerDto(any(Customer.class))).thenReturn(updateDto);

        // Act
        customerService.updateCustomer(customerId, updateDto);

        // Assert
        assertEquals(customerId, updatedCustomerEntity.getId());
        assertEquals(tenantId, updatedCustomerEntity.getTenantId());
        assertEquals(existingLocationId, updatedCustomerEntity.getBillingAddress().getId());
        assertEquals(tenantId, updatedCustomerEntity.getBillingAddress().getTenantId());
        verify(customerRepository).save(updatedCustomerEntity);
    }

    @Test
    void shouldSetTenantIdOnServiceAddressWhenPresent() {
        // Arrange
        String tenantId = "seattle-dispatch-hub";
        TenantContext.setTenantId(tenantId);

        CustomerDTO inputDto = new CustomerDTO();
        Customer customerEntity = new Customer();
        Location serviceLocation = new Location();
        serviceLocation.setStreetAddress("789 Work Site Rd");
        serviceLocation.setCity("Fort Wayne");
        serviceLocation.setState("IN");
        serviceLocation.setZipCode("46802");
        customerEntity.setAddress(serviceLocation);

        when(customerMapper.customerDtoToCustomer(inputDto)).thenReturn(customerEntity);
        when(customerRepository.save(any(Customer.class))).thenAnswer(i -> i.getArguments()[0]);
        when(customerMapper.customerToCustomerDto(any(Customer.class))).thenReturn(inputDto);

        // Act
        customerService.createCustomer(inputDto);

        // Assert
        assertEquals(tenantId, customerEntity.getTenantId());
        assertNotNull(customerEntity.getAddress());
        assertEquals(tenantId, customerEntity.getAddress().getTenantId());
        verify(customerRepository).save(customerEntity);
    }

    @Test
    void shouldPreserveServiceAddressIdOnUpdate() {
        // Arrange
        String tenantId = "seattle-dispatch-hub";
        TenantContext.setTenantId(tenantId);

        Long customerId = 10L;
        Long existingLocationId = 77L;

        Location existingLocation = new Location();
        existingLocation.setId(existingLocationId);
        existingLocation.setTenantId(tenantId);

        Customer existingCustomer = new Customer();
        existingCustomer.setId(customerId);
        existingCustomer.setTenantId(tenantId);
        existingCustomer.setAddress(existingLocation);

        CustomerDTO updateDto = new CustomerDTO();
        Customer updatedCustomerEntity = new Customer();
        Location newLocationData = new Location();
        newLocationData.setStreetAddress("100 Tech Park Way");
        newLocationData.setCity("Indianapolis");
        newLocationData.setState("IN");
        newLocationData.setZipCode("46204");
        updatedCustomerEntity.setAddress(newLocationData);

        when(customerRepository.findByTenantIdAndId(tenantId, customerId)).thenReturn(Optional.of(existingCustomer));
        when(customerMapper.customerDtoToCustomer(updateDto)).thenReturn(updatedCustomerEntity);
        when(customerRepository.save(any(Customer.class))).thenAnswer(i -> i.getArguments()[0]);
        when(customerMapper.customerToCustomerDto(any(Customer.class))).thenReturn(updateDto);

        // Act
        customerService.updateCustomer(customerId, updateDto);

        // Assert
        assertEquals(customerId, updatedCustomerEntity.getId());
        assertEquals(tenantId, updatedCustomerEntity.getTenantId());
        assertEquals(existingLocationId, updatedCustomerEntity.getAddress().getId());
        assertEquals(tenantId, updatedCustomerEntity.getAddress().getTenantId());
        verify(customerRepository).save(updatedCustomerEntity);
    }
}
