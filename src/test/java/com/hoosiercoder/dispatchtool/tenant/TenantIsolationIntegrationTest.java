package com.hoosiercoder.dispatchtool.tenant;

import com.hoosiercoder.dispatchtool.context.TenantContext;
import com.hoosiercoder.dispatchtool.customer.entity.Customer;
import com.hoosiercoder.dispatchtool.customer.repository.CustomerRepository;
import com.hoosiercoder.dispatchtool.location.entity.Location;
import com.hoosiercoder.dispatchtool.location.repository.LocationRepository;
import com.hoosiercoder.dispatchtool.tenant.entity.Tenant;
import com.hoosiercoder.dispatchtool.ticket.entity.Ticket;
import com.hoosiercoder.dispatchtool.ticket.repository.TicketRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
public class TenantIsolationIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @BeforeEach
    void setUp() {
        Tenant tenantA = new Tenant();
        tenantA.setTenantId("tenant-alpha");
        tenantA.setCompanyName("Alpha Corp");
        tenantA.setPrimaryContactName("Alpha Admin");
        tenantA.setPrimaryContactEmail("admin@alpha.com");
        entityManager.persist(tenantA);

        Tenant tenantB = new Tenant();
        tenantB.setTenantId("tenant-beta");
        tenantB.setCompanyName("Beta Corp");
        tenantB.setPrimaryContactName("Beta Admin");
        tenantB.setPrimaryContactEmail("admin@beta.com");
        entityManager.persist(tenantB);

        entityManager.flush();
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    public void whenQueryingAsTenantAlpha_shouldNotSeeTenantBetaData() {
        // Arrange - Persist data belonging to tenant-alpha
        Customer customerA = new Customer();
        customerA.setTenantId("tenant-alpha");
        customerA.setFirstName("Customer");
        customerA.setLastName("Alpha");
        customerA.setCompanyName("Alpha Corp");
        customerA.setEmail("cust@alpha.com");
        customerA.setPhoneNumber("555-0100");
        entityManager.persist(customerA);

        Location locationA = new Location();
        locationA.setTenantId("tenant-alpha");
        locationA.setStreetAddress("100 Alpha St");
        locationA.setCity("Indianapolis");
        locationA.setState("IN");
        locationA.setZipCode("46204");
        entityManager.persist(locationA);

        Ticket ticketA = new Ticket();
        ticketA.setTicketId("TKT-ALPHA-1");
        ticketA.setTenantId("tenant-alpha");
        ticketA.setSummary("Alpha Service Ticket");
        ticketA.setCustomer(customerA);
        ticketA.setLocation(locationA);
        entityManager.persist(ticketA);

        // Arrange - Persist data belonging to tenant-beta
        Customer customerB = new Customer();
        customerB.setTenantId("tenant-beta");
        customerB.setFirstName("Customer");
        customerB.setLastName("Beta");
        customerB.setCompanyName("Beta Industries");
        customerB.setEmail("cust@beta.com");
        customerB.setPhoneNumber("555-0200");
        entityManager.persist(customerB);

        Ticket ticketB = new Ticket();
        ticketB.setTicketId("TKT-BETA-1");
        ticketB.setTenantId("tenant-beta");
        ticketB.setSummary("Beta Service Ticket");
        ticketB.setCustomer(customerB);
        entityManager.persist(ticketB);

        entityManager.flush();

        // Act - Query repositories explicitly scoped to tenant-alpha
        List<Customer> alphaCustomers = customerRepository.findByTenantId("tenant-alpha");
        List<Ticket> alphaTickets = ticketRepository.findByTenantId("tenant-alpha");
        Optional<Ticket> betaTicketAttempt = ticketRepository.findByTenantIdAndTicketId("tenant-alpha", "TKT-BETA-1");

        // Assert - Verify tenant-alpha cannot see tenant-beta data
        assertThat(alphaCustomers).hasSize(1);
        assertThat(alphaCustomers.get(0).getLastName()).isEqualTo("Alpha");
        assertThat(alphaCustomers.get(0).getCompanyName()).isEqualTo("Alpha Corp");

        assertThat(alphaTickets).hasSize(1);
        assertThat(alphaTickets.get(0).getTicketId()).isEqualTo("TKT-ALPHA-1");

        assertThat(betaTicketAttempt).isEmpty();
    }

    @Test
    public void whenTenantContextIsCleared_shouldReturnNull() {
        TenantContext.setTenantId("tenant-alpha");
        assertThat(TenantContext.getTenantId()).isEqualTo("tenant-alpha");

        TenantContext.clear();
        assertThat(TenantContext.getTenantId()).isNull();
    }

    @Test
    public void whenCustomerSavedWithBillingAddress_shouldCascadePersistLocationWithTenant() {
        Customer customer = new Customer();
        customer.setTenantId("tenant-alpha");
        customer.setFirstName("Billing");
        customer.setLastName("Customer");
        customer.setEmail("billing@alpha.com");
        customer.setPhoneNumber("555-9999");

        Location billing = new Location();
        billing.setTenantId("tenant-alpha");
        billing.setStreetAddress("789 Alpha Way");
        billing.setApartmentNumber("Ste 100");
        billing.setCity("Indianapolis");
        billing.setState("IN");
        billing.setZipCode("46204");
        customer.setBillingAddress(billing);

        Customer saved = customerRepository.save(customer);
        entityManager.flush();
        entityManager.clear();

        Customer retrieved = customerRepository.findByTenantIdAndId("tenant-alpha", saved.getId()).orElseThrow();
        assertThat(retrieved.getBillingAddress()).isNotNull();
        assertThat(retrieved.getBillingAddress().getStreetAddress()).isEqualTo("789 Alpha Way");
        assertThat(retrieved.getBillingAddress().getApartmentNumber()).isEqualTo("Ste 100");
        assertThat(retrieved.getBillingAddress().getCity()).isEqualTo("Indianapolis");
        assertThat(retrieved.getBillingAddress().getState()).isEqualTo("IN");
        assertThat(retrieved.getBillingAddress().getZipCode()).isEqualTo("46204");
        assertThat(retrieved.getBillingAddress().getTenantId()).isEqualTo("tenant-alpha");
    }

    @Test
    public void whenCustomerSavedWithServiceAndBillingAddress_shouldCascadePersistLocationsWithTenant() {
        Customer customer = new Customer();
        customer.setTenantId("tenant-alpha");
        customer.setFirstName("JobSite");
        customer.setLastName("Customer");
        customer.setEmail("jobsite@alpha.com");
        customer.setPhoneNumber("555-8888");

        Location serviceAddress = new Location();
        serviceAddress.setTenantId("tenant-alpha");
        serviceAddress.setStreetAddress("123 Service Rd");
        serviceAddress.setApartmentNumber("Bldg A");
        serviceAddress.setCity("Fort Wayne");
        serviceAddress.setState("IN");
        serviceAddress.setZipCode("46802");
        customer.setAddress(serviceAddress);

        Location billingAddress = new Location();
        billingAddress.setTenantId("tenant-alpha");
        billingAddress.setStreetAddress("456 Billing Ave");
        billingAddress.setApartmentNumber("Ste 200");
        billingAddress.setCity("Indianapolis");
        billingAddress.setState("IN");
        billingAddress.setZipCode("46204");
        customer.setBillingAddress(billingAddress);

        Customer saved = customerRepository.save(customer);
        entityManager.flush();
        entityManager.clear();

        Customer retrieved = customerRepository.findByTenantIdAndId("tenant-alpha", saved.getId()).orElseThrow();
        assertThat(retrieved.getAddress()).isNotNull();
        assertThat(retrieved.getAddress().getStreetAddress()).isEqualTo("123 Service Rd");
        assertThat(retrieved.getAddress().getApartmentNumber()).isEqualTo("Bldg A");
        assertThat(retrieved.getAddress().getCity()).isEqualTo("Fort Wayne");
        assertThat(retrieved.getAddress().getTenantId()).isEqualTo("tenant-alpha");

        assertThat(retrieved.getBillingAddress()).isNotNull();
        assertThat(retrieved.getBillingAddress().getStreetAddress()).isEqualTo("456 Billing Ave");
        assertThat(retrieved.getBillingAddress().getTenantId()).isEqualTo("tenant-alpha");
    }

    @Test
    public void whenLocationSavedWithCustomerAndName_shouldPersistAndIsolateAcrossTenants() {
        // Arrange - customer and customer-linked location in tenant-alpha
        Customer customerAlpha = new Customer();
        customerAlpha.setTenantId("tenant-alpha");
        customerAlpha.setFirstName("Sarah");
        customerAlpha.setLastName("Bakery");
        customerAlpha.setEmail("sarah@bakery.com");
        customerAlpha.setPhoneNumber("555-1234");
        entityManager.persist(customerAlpha);

        Location locAlpha = new Location();
        locAlpha.setTenantId("tenant-alpha");
        locAlpha.setLocationName("Sarah's Bakery Shop #1");
        locAlpha.setCustomer(customerAlpha);
        locAlpha.setStreetAddress("123 Bakery Lane");
        locAlpha.setCity("Indianapolis");
        locAlpha.setState("IN");
        locAlpha.setZipCode("46204");
        entityManager.persist(locAlpha);

        // Internal location in tenant-alpha
        Location internalLocAlpha = new Location();
        internalLocAlpha.setTenantId("tenant-alpha");
        internalLocAlpha.setLocationName("Plumbing Co Main Garage");
        internalLocAlpha.setCustomer(null); // Internal
        internalLocAlpha.setStreetAddress("500 Fleet Way");
        internalLocAlpha.setCity("Indianapolis");
        internalLocAlpha.setState("IN");
        internalLocAlpha.setZipCode("46204");
        entityManager.persist(internalLocAlpha);

        // Location in tenant-beta
        Location locBeta = new Location();
        locBeta.setTenantId("tenant-beta");
        locBeta.setLocationName("Beta Site");
        locBeta.setStreetAddress("999 Beta St");
        locBeta.setCity("Columbus");
        locBeta.setState("OH");
        locBeta.setZipCode("43215");
        entityManager.persist(locBeta);

        entityManager.flush();
        entityManager.clear();

        // Act - Query locations scoped to tenant-alpha
        List<Location> alphaLocations = locationRepository.findByTenantId("tenant-alpha");
        List<Location> betaLocations = locationRepository.findByTenantId("tenant-beta");

        // Assert
        assertThat(alphaLocations).hasSize(2);
        Location retrievedCustomerLoc = alphaLocations.stream()
                .filter(l -> "Sarah's Bakery Shop #1".equals(l.getLocationName()))
                .findFirst().orElseThrow();
        assertThat(retrievedCustomerLoc.getCustomer()).isNotNull();
        assertThat(retrievedCustomerLoc.getCustomer().getLastName()).isEqualTo("Bakery");

        Location retrievedInternalLoc = alphaLocations.stream()
                .filter(l -> "Plumbing Co Main Garage".equals(l.getLocationName()))
                .findFirst().orElseThrow();
        assertThat(retrievedInternalLoc.getCustomer()).isNull();

        assertThat(betaLocations).hasSize(1);
        assertThat(betaLocations.get(0).getLocationName()).isEqualTo("Beta Site");

        // Verify cross-tenant fetch returns empty
        Optional<Location> crossTenantLookup = locationRepository.findByTenantIdAndId("tenant-alpha", locBeta.getId());
        assertThat(crossTenantLookup).isEmpty();
    }
}
