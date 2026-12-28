CREATE TABLE libraries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    contact_number VARCHAR(15),
    description VARCHAR(500),
    library_name VARCHAR(150) NOT NULL,
    pincode VARCHAR(10),
    state VARCHAR(100) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE students (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    email VARCHAR(254) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    password VARCHAR(60) NOT NULL,
    phone_number VARCHAR(15) NOT NULL,
    city VARCHAR(100),
    exam VARCHAR(20),
    PRIMARY KEY (id),
    CONSTRAINT uk_students_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE mock_tests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    active BIT(1) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    slug VARCHAR(100) NOT NULL,
    time_limit_minutes INT NOT NULL,
    title VARCHAR(150) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_mock_tests_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE mock_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    display_order INT NOT NULL,
    `text` TEXT NOT NULL,
    mock_test_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_mock_question_test_order UNIQUE (mock_test_id, display_order),
    CONSTRAINT fk_mock_questions_test FOREIGN KEY (mock_test_id) REFERENCES mock_tests (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE mock_question_options (
    id BIGINT NOT NULL AUTO_INCREMENT,
    is_correct BIT(1) NOT NULL,
    display_order INT NOT NULL,
    `text` VARCHAR(255) NOT NULL,
    question_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_mock_option_question_order UNIQUE (question_id, display_order),
    CONSTRAINT fk_mock_options_question FOREIGN KEY (question_id) REFERENCES mock_questions (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE mock_test_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    correct_answers INT NOT NULL,
    percentage INT NOT NULL,
    score INT NOT NULL,
    submitted_at DATETIME(6) NOT NULL,
    total_questions INT NOT NULL,
    unanswered INT NOT NULL,
    wrong_answers INT NOT NULL,
    mock_test_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_mock_attempts_test (mock_test_id),
    KEY idx_mock_attempts_student (student_id),
    CONSTRAINT fk_mock_attempts_test FOREIGN KEY (mock_test_id) REFERENCES mock_tests (id),
    CONSTRAINT fk_mock_attempts_student FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE mock_test_attempt_answers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    is_correct BIT(1) NOT NULL,
    attempt_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    selected_option_id BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT uk_mock_attempt_question UNIQUE (attempt_id, question_id),
    KEY idx_mock_answer_question (question_id),
    KEY idx_mock_answer_selected_option (selected_option_id),
    CONSTRAINT fk_mock_answers_attempt FOREIGN KEY (attempt_id) REFERENCES mock_test_attempts (id),
    CONSTRAINT fk_mock_answers_option FOREIGN KEY (selected_option_id) REFERENCES mock_question_options (id),
    CONSTRAINT fk_mock_answers_question FOREIGN KEY (question_id) REFERENCES mock_questions (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE password_reset_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    used_at DATETIME(6),
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_password_reset_token_hash UNIQUE (token_hash),
    KEY idx_password_reset_student (student_id),
    CONSTRAINT fk_password_reset_student FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE seat_bookings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    booking_date DATE NOT NULL,
    created_at DATETIME(6),
    seat_number VARCHAR(255) NOT NULL,
    status VARCHAR(255) NOT NULL,
    time_slot VARCHAR(255) NOT NULL,
    library_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_seat_booking_slot UNIQUE (library_id, booking_date, time_slot, seat_number),
    KEY idx_seat_booking_student (student_id),
    CONSTRAINT fk_seat_booking_library FOREIGN KEY (library_id) REFERENCES libraries (id),
    CONSTRAINT fk_seat_booking_student FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE study_tasks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    completed BIT(1) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    task_date DATE NOT NULL,
    hours DECIMAL(4,2) NOT NULL,
    subject VARCHAR(100),
    title VARCHAR(100) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    student_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_study_tasks_student_date (student_id, task_date),
    CONSTRAINT fk_study_tasks_student FOREIGN KEY (student_id) REFERENCES students (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
