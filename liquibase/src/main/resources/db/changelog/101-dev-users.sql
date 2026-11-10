--liquibase formatted sql

--changeset ahmadk47:101-dev-users context:dev
INSERT INTO app_user (username, password_hash, role) VALUES
    ('admin',     '$2a$10$PoQv2eIzRgq1AQ4NXdJ9ueTPhBhhkrKhbRDDzLstsbf7YKOBjaYeK', 'ADMIN'),
    ('customer1', '$2a$10$cKvdeigDsdGGeQoHyz/fbOdHLwPLKrldEO4vi6Y/6Y06gf/9WMwhC', 'CUSTOMER'),
    ('customer2', '$2a$10$cKvdeigDsdGGeQoHyz/fbOdHLwPLKrldEO4vi6Y/6Y06gf/9WMwhC', 'CUSTOMER');
