CREATE TABLE platform_accounts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(60) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(15),
    role VARCHAR(20) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    library_id BIGINT,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_platform_accounts_email UNIQUE (email),
    CONSTRAINT ck_platform_accounts_role CHECK (role IN ('SUPER_ADMIN', 'ADMIN', 'OWNER', 'STAFF')),
    KEY idx_platform_accounts_library_role (library_id, role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE libraries
    ADD COLUMN owner_account_id BIGINT,
    ADD COLUMN approval_status VARCHAR(16),
    ADD COLUMN reviewed_at DATETIME(6),
    ADD COLUMN reviewed_by BIGINT,
    ADD KEY idx_libraries_owner (owner_account_id),
    ADD KEY idx_libraries_approval_status (approval_status),
    ADD CONSTRAINT fk_libraries_owner FOREIGN KEY (owner_account_id) REFERENCES platform_accounts (id),
    ADD CONSTRAINT fk_libraries_reviewer FOREIGN KEY (reviewed_by) REFERENCES platform_accounts (id),
    ADD CONSTRAINT ck_libraries_approval_status
        CHECK (approval_status IS NULL OR approval_status IN ('PENDING', 'APPROVED', 'REJECTED'));

ALTER TABLE platform_accounts
    ADD CONSTRAINT fk_platform_accounts_library FOREIGN KEY (library_id) REFERENCES libraries (id);

CREATE TABLE library_seats (
    id BIGINT NOT NULL AUTO_INCREMENT,
    library_id BIGINT NOT NULL,
    seat_number VARCHAR(30) NOT NULL,
    seat_type VARCHAR(30) NOT NULL DEFAULT 'STANDARD',
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_library_seat_number UNIQUE (library_id, seat_number),
    KEY idx_library_seats_active (library_id, active),
    CONSTRAINT fk_library_seats_library FOREIGN KEY (library_id) REFERENCES libraries (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

ALTER TABLE seat_bookings
    ADD COLUMN seat_id BIGINT,
    ADD KEY idx_seat_bookings_seat (seat_id),
    ADD CONSTRAINT fk_seat_bookings_seat FOREIGN KEY (seat_id) REFERENCES library_seats (id);

CREATE TABLE membership_plans (
    id BIGINT NOT NULL AUTO_INCREMENT,
    library_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    duration_days INT NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_membership_plan_name UNIQUE (library_id, name),
    CONSTRAINT ck_membership_plan_duration CHECK (duration_days > 0),
    CONSTRAINT ck_membership_plan_price CHECK (price >= 0),
    KEY idx_membership_plans_active (library_id, active),
    CONSTRAINT fk_membership_plans_library FOREIGN KEY (library_id) REFERENCES libraries (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE student_memberships (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    library_id BIGINT NOT NULL,
    plan_id BIGINT NOT NULL,
    valid_from DATE NOT NULL,
    valid_until DATE NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_student_memberships_student (student_id, status),
    KEY idx_student_memberships_library (library_id, status),
    CONSTRAINT ck_student_membership_status CHECK (status IN ('ACTIVE', 'PENDING', 'EXPIRED', 'CANCELLED')),
    CONSTRAINT ck_student_membership_dates CHECK (valid_until >= valid_from),
    CONSTRAINT fk_student_memberships_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_student_memberships_library FOREIGN KEY (library_id) REFERENCES libraries (id),
    CONSTRAINT fk_student_memberships_plan FOREIGN KEY (plan_id) REFERENCES membership_plans (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE payment_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    library_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    membership_id BIGINT,
    recorded_by BIGINT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    paid_at DATETIME(6) NOT NULL,
    payment_method VARCHAR(10) NOT NULL,
    status VARCHAR(16) NOT NULL,
    note VARCHAR(255),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT ck_payment_amount CHECK (amount >= 0),
    CONSTRAINT ck_payment_method CHECK (payment_method IN ('CASH', 'UPI')),
    CONSTRAINT ck_payment_status CHECK (status IN ('PAID', 'PENDING', 'FAILED', 'REFUNDED')),
    KEY idx_payment_records_library_paid_at (library_id, paid_at),
    KEY idx_payment_records_student (student_id, paid_at),
    CONSTRAINT fk_payment_records_library FOREIGN KEY (library_id) REFERENCES libraries (id),
    CONSTRAINT fk_payment_records_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_payment_records_membership FOREIGN KEY (membership_id) REFERENCES student_memberships (id),
    CONSTRAINT fk_payment_records_account FOREIGN KEY (recorded_by) REFERENCES platform_accounts (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE study_materials (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(150) NOT NULL,
    description VARCHAR(1000),
    category VARCHAR(10) NOT NULL,
    subject VARCHAR(100) NOT NULL,
    topic VARCHAR(150),
    original_filename VARCHAR(255) NOT NULL,
    storage_key VARCHAR(100) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    rights_confirmed BIT(1) NOT NULL DEFAULT b'0',
    active BIT(1) NOT NULL DEFAULT b'1',
    uploaded_by BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_study_material_storage_key UNIQUE (storage_key),
    CONSTRAINT ck_study_material_category CHECK (category IN ('UPSC', 'MPSC')),
    CONSTRAINT ck_study_material_size CHECK (file_size > 0),
    KEY idx_study_materials_active_category (active, category),
    CONSTRAINT fk_study_materials_uploader FOREIGN KEY (uploaded_by) REFERENCES platform_accounts (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
