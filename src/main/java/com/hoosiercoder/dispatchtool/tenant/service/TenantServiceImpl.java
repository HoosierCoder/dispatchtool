package com.hoosiercoder.dispatchtool.tenant.service;

import com.hoosiercoder.dispatchtool.counter.entity.TicketCounter;
import com.hoosiercoder.dispatchtool.counter.repository.TicketCounterRepository;
import com.hoosiercoder.dispatchtool.email.service.EmailService;
import com.hoosiercoder.dispatchtool.tenant.dto.TenantDTO;
import com.hoosiercoder.dispatchtool.tenant.entity.Tenant;
import com.hoosiercoder.dispatchtool.tenant.mapper.TenantMapper;
import com.hoosiercoder.dispatchtool.tenant.repository.TenantRepository;
import com.hoosiercoder.dispatchtool.user.entity.User;
import com.hoosiercoder.dispatchtool.user.entity.UserRole;
import com.hoosiercoder.dispatchtool.user.repository.UserRepository;
import com.hoosiercoder.dispatchtool.util.SecurePasswordGenerator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Author: HoosierCoder
 *
 */
@Service
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final TenantMapper tenantMapper;
    private final UserRepository userRepository;
    private final TicketCounterRepository ticketCounterRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public TenantServiceImpl(TenantRepository tenantRepository,
                             TenantMapper tenantMapper,
                             UserRepository userRepository,
                             TicketCounterRepository ticketCounterRepository,
                             PasswordEncoder passwordEncoder,
                             EmailService emailService) {
        this.tenantRepository = tenantRepository;
        this.tenantMapper = tenantMapper;
        this.userRepository = userRepository;
        this.ticketCounterRepository = ticketCounterRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public TenantDTO createTenant(TenantDTO tenantDto) {
        Tenant tenant = tenantMapper.tenantDtoToTenant(tenantDto);
        String tenantId = tenantDto.getTenantId().toLowerCase().trim();
        tenant.setTenantId(tenantId);

        Tenant saved = tenantRepository.save(tenant);

        // 1. Generate 10-character cryptographically secure temporary password
        String temporaryPassword = SecurePasswordGenerator.generateTemporaryPassword(10);

        // 2. Automatically provision the primary ADMIN user account for the new tenant
        User adminUser = new User();
        String contactName = saved.getPrimaryContactName() != null ? saved.getPrimaryContactName() : "Tenant";
        String[] nameParts = contactName.split(" ", 2);
        adminUser.setFirstName(nameParts[0]);
        adminUser.setLastName(nameParts.length > 1 ? nameParts[1] : "Admin");
        adminUser.setUsername("admin");
        adminUser.setHashedPassword(passwordEncoder.encode(temporaryPassword));
        adminUser.setUserRole(UserRole.ADMIN);
        adminUser.setActive(true);
        adminUser.setTenantId(tenantId);
        userRepository.save(adminUser);

        // 3. Initialize ticket counter for the new tenant
        TicketCounter counter = new TicketCounter();
        counter.setTenantId(tenantId);
        counter.setCounter(0L);
        ticketCounterRepository.save(counter);

        // 4. Dispatch welcome email directly to the primary contact email
        String recipientEmail = saved.getPrimaryContactEmail() != null ? saved.getPrimaryContactEmail() : "admin@" + tenantId + ".com";
        emailService.sendTenantWelcomeEmail(recipientEmail, saved.getCompanyName(), tenantId, "admin", temporaryPassword);

        return tenantMapper.tenantToTenantDto(saved);
    }

    @Override
    @Transactional
    public TenantDTO updateTenant(TenantDTO tenantDto) {
        Tenant tenant = tenantMapper.tenantDtoToTenant(tenantDto);
        if (tenant.getTenantId() != null) {
            tenant.setTenantId(tenant.getTenantId().toLowerCase().trim());
        }
        Tenant saved = tenantRepository.save(tenant);
        return tenantMapper.tenantToTenantDto(saved);
    }

    @Override
    @Transactional
    public void toggleTenantStatus(String tenantId) {
        String normalizedId = tenantId.toLowerCase().trim();
        Tenant tenant = tenantRepository.findById(normalizedId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid tenant Id:" + normalizedId));
        tenant.setActive(!tenant.isActive());
        tenantRepository.save(tenant);
    }

    @Override
    public List<TenantDTO> listAllTenants() {
        return tenantRepository.findAll().stream()
                .map(tenantMapper::tenantToTenantDto)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<TenantDTO> getTenantById(String tenantId) {
        return tenantRepository.findById(tenantId.toLowerCase().trim())
                .map(tenantMapper::tenantToTenantDto);
    }

    @Override
    @Transactional
    public void deleteTenant(String tenantId) {
        tenantRepository.deleteById(tenantId.toLowerCase().trim());
    }
}
