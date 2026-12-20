-- 1. Create the Root System Tenant
INSERT IGNORE INTO tenants (tenant_id, company_name, primary_contact_name, primary_contact_email, active, account_status)
VALUES ('hoosiercoder', 'HoosierCoder', 'System Administrator', 'admin@hoosiercoder.com', true, 'ACTIVE');

-- 2. Create the System Administrator User (belongs to HoosierCoder Tenant)
INSERT IGNORE INTO users (user_id, first_name, last_name, username, hashed_password, user_role, is_active, tenant_id)
VALUES (1, 'System', 'Admin', 'sysadmin', '$2a$10$Stxw1MMNrCRIx83v5q1Ll.py1Av6J7byFlEskmGueScqxVyLN/Elm', 'SYSTEM_ADMIN', true, 'hoosiercoder');

-- 3. Initialize Ticket Counter for Root Tenant
INSERT IGNORE INTO ticket_counter (tenant_id, counter)
VALUES ('hoosiercoder', 0);