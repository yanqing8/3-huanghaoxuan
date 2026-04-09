-- LibOrder MySQL schema (run once; Spring can use flyway later)
CREATE DATABASE IF NOT EXISTS liborder DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE liborder;

CREATE TABLE IF NOT EXISTS ax_setup (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    setup_id VARCHAR(64) NOT NULL,
    setup_name VARCHAR(255) DEFAULT NULL,
    setup_about TEXT,
    setup_about_pic JSON,
    setup_service_pic JSON,
    setup_office_pic JSON,
    setup_address VARCHAR(500) DEFAULT NULL,
    setup_phone VARCHAR(64) DEFAULT NULL,
    setup_add_time BIGINT NOT NULL DEFAULT 0,
    setup_edit_time BIGINT NOT NULL DEFAULT 0,
    setup_add_ip VARCHAR(64) DEFAULT NULL,
    setup_edit_ip VARCHAR(64) DEFAULT NULL,
    KEY idx_pid (pid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_admin (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    admin_id VARCHAR(64) NOT NULL,
    admin_name VARCHAR(100) NOT NULL,
    admin_phone VARCHAR(32) NOT NULL,
    admin_status INT NOT NULL DEFAULT 1,
    admin_login_cnt INT NOT NULL DEFAULT 0,
    admin_login_time BIGINT NOT NULL DEFAULT 0,
    admin_type INT NOT NULL DEFAULT 0,
    admin_token VARCHAR(128) DEFAULT NULL,
    admin_token_time BIGINT NOT NULL DEFAULT 0,
    admin_add_time BIGINT NOT NULL DEFAULT 0,
    admin_edit_time BIGINT NOT NULL DEFAULT 0,
    admin_add_ip VARCHAR(64) DEFAULT NULL,
    admin_edit_ip VARCHAR(64) DEFAULT NULL,
    KEY idx_pid (pid),
    KEY idx_token (admin_token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_user (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    user_id VARCHAR(64) NOT NULL,
    user_mini_openid VARCHAR(128) NOT NULL,
    user_status INT NOT NULL DEFAULT 1,
    user_name VARCHAR(100) DEFAULT NULL,
    user_mobile VARCHAR(32) DEFAULT NULL,
    user_work VARCHAR(200) DEFAULT NULL,
    user_city VARCHAR(200) DEFAULT NULL,
    user_trade VARCHAR(200) DEFAULT NULL,
    user_login_cnt INT NOT NULL DEFAULT 0,
    user_login_time BIGINT DEFAULT NULL,
    user_add_time BIGINT NOT NULL DEFAULT 0,
    user_add_ip VARCHAR(64) DEFAULT NULL,
    user_edit_time BIGINT NOT NULL DEFAULT 0,
    user_edit_ip VARCHAR(64) DEFAULT NULL,
    UNIQUE KEY uk_openid_pid (user_mini_openid, pid),
    KEY idx_pid (pid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_news (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    news_id VARCHAR(64) NOT NULL,
    news_admin_id VARCHAR(64) NOT NULL,
    news_type INT NOT NULL DEFAULT 0,
    news_title VARCHAR(500) DEFAULT NULL,
    news_desc VARCHAR(1000) DEFAULT NULL,
    news_url VARCHAR(1000) DEFAULT NULL,
    news_status INT NOT NULL DEFAULT 1,
    news_cate_id VARCHAR(32) NOT NULL,
    news_cate_name VARCHAR(200) NOT NULL,
    news_order INT NOT NULL DEFAULT 9999,
    news_home INT NOT NULL DEFAULT 9999,
    news_content JSON,
    news_view_cnt INT NOT NULL DEFAULT 0,
    news_fav_cnt INT NOT NULL DEFAULT 0,
    news_comment_cnt INT NOT NULL DEFAULT 0,
    news_like_cnt INT NOT NULL DEFAULT 0,
    news_pic JSON,
    news_add_time BIGINT NOT NULL DEFAULT 0,
    news_edit_time BIGINT NOT NULL DEFAULT 0,
    news_add_ip VARCHAR(64) DEFAULT NULL,
    news_edit_ip VARCHAR(64) DEFAULT NULL,
    KEY idx_pid_status (pid, news_status),
    KEY idx_pid_cate (pid, news_cate_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_meet (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    meet_id VARCHAR(64) NOT NULL,
    meet_admin_id VARCHAR(64) NOT NULL,
    meet_title VARCHAR(500) NOT NULL,
    meet_content JSON,
    meet_days JSON,
    meet_type_id VARCHAR(32) NOT NULL,
    meet_type_name VARCHAR(200) NOT NULL,
    meet_is_show_limit INT NOT NULL DEFAULT 1,
    meet_style_set JSON,
    meet_form_set JSON,
    meet_status INT NOT NULL DEFAULT 1,
    meet_order INT NOT NULL DEFAULT 9999,
    meet_view_cnt INT NOT NULL DEFAULT 0,
    meet_add_time BIGINT NOT NULL DEFAULT 0,
    meet_edit_time BIGINT NOT NULL DEFAULT 0,
    meet_add_ip VARCHAR(64) DEFAULT NULL,
    meet_edit_ip VARCHAR(64) DEFAULT NULL,
    KEY idx_pid_status (pid, meet_status),
    KEY idx_pid_type (pid, meet_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_day (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    day_id VARCHAR(64) NOT NULL,
    day_meet_id VARCHAR(64) NOT NULL,
    day_str VARCHAR(32) NOT NULL,
    day_desc VARCHAR(500) NOT NULL,
    times_json JSON NOT NULL,
    day_add_time BIGINT NOT NULL DEFAULT 0,
    day_edit_time BIGINT NOT NULL DEFAULT 0,
    day_add_ip VARCHAR(64) DEFAULT NULL,
    day_edit_ip VARCHAR(64) DEFAULT NULL,
    KEY idx_meet_day (day_meet_id, day_str),
    KEY idx_pid_day (pid, day_str)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_join (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    join_id VARCHAR(64) NOT NULL,
    join_edit_admin_id VARCHAR(64) DEFAULT NULL,
    join_edit_admin_name VARCHAR(100) DEFAULT NULL,
    join_edit_admin_time BIGINT NOT NULL DEFAULT 0,
    join_edit_admin_status INT DEFAULT NULL,
    join_is_admin INT NOT NULL DEFAULT 0,
    join_code VARCHAR(32) NOT NULL,
    join_is_checkin INT NOT NULL DEFAULT 0,
    join_user_id VARCHAR(128) NOT NULL,
    join_meet_id VARCHAR(64) NOT NULL,
    join_meet_title VARCHAR(500) NOT NULL,
    join_meet_day VARCHAR(32) NOT NULL,
    join_meet_time_start VARCHAR(32) NOT NULL,
    join_meet_time_end VARCHAR(32) NOT NULL,
    join_meet_time_mark VARCHAR(64) NOT NULL,
    join_start_time BIGINT NOT NULL,
    join_forms JSON,
    join_status INT NOT NULL DEFAULT 1,
    join_reason VARCHAR(500) DEFAULT NULL,
    join_add_time BIGINT NOT NULL DEFAULT 0,
    join_edit_time BIGINT NOT NULL DEFAULT 0,
    join_add_ip VARCHAR(64) DEFAULT NULL,
    join_edit_ip VARCHAR(64) DEFAULT NULL,
    KEY idx_user (join_user_id, pid),
    KEY idx_meet_mark (join_meet_id, join_meet_time_mark),
    KEY idx_meet_day_user (join_meet_day, join_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_log (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    log_id VARCHAR(64) NOT NULL,
    log_content VARCHAR(2000) NOT NULL,
    log_admin_id VARCHAR(64) NOT NULL,
    log_admin_name VARCHAR(100) NOT NULL,
    log_type INT NOT NULL,
    log_add_time BIGINT NOT NULL DEFAULT 0,
    KEY idx_pid_time (pid, log_add_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_meet_temp (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    temp_name VARCHAR(100) NOT NULL,
    temp_times JSON NOT NULL,
    temp_add_time BIGINT NOT NULL DEFAULT 0,
    temp_edit_time BIGINT NOT NULL DEFAULT 0,
    KEY idx_pid (pid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_study_room (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    room_admin_id VARCHAR(64) NOT NULL,
    room_title VARCHAR(500) NOT NULL,
    room_desc VARCHAR(1000) DEFAULT NULL,
    room_content JSON,
    room_style JSON,
    room_days JSON,
    room_form_set JSON,
    room_status INT NOT NULL DEFAULT 1,
    room_order INT NOT NULL DEFAULT 9999,
    room_add_time BIGINT NOT NULL DEFAULT 0,
    room_edit_time BIGINT NOT NULL DEFAULT 0,
    KEY idx_pid_status (pid, room_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_study_seat (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    seat_room_id VARCHAR(64) NOT NULL,
    seat_label VARCHAR(64) NOT NULL,
    seat_sort INT NOT NULL DEFAULT 0,
    seat_enabled INT NOT NULL DEFAULT 1,
    seat_add_time BIGINT NOT NULL DEFAULT 0,
    seat_edit_time BIGINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_room_label (seat_room_id, seat_label),
    KEY idx_room (seat_room_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_study_day (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    study_day_room_id VARCHAR(64) NOT NULL,
    study_day_str VARCHAR(32) NOT NULL,
    study_day_desc VARCHAR(500) NOT NULL DEFAULT '',
    study_times_json JSON NOT NULL,
    study_day_add_time BIGINT NOT NULL DEFAULT 0,
    study_day_edit_time BIGINT NOT NULL DEFAULT 0,
    KEY idx_room_day (study_day_room_id, study_day_str)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ax_study_booking (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    pid VARCHAR(32) NOT NULL DEFAULT 'A00',
    book_user_id VARCHAR(128) NOT NULL,
    book_room_id VARCHAR(64) NOT NULL,
    book_room_title VARCHAR(500) NOT NULL,
    book_seat_id VARCHAR(64) NOT NULL,
    book_seat_label VARCHAR(64) NOT NULL,
    book_day VARCHAR(32) NOT NULL,
    book_time_start VARCHAR(32) NOT NULL,
    book_time_end VARCHAR(32) NOT NULL,
    book_time_mark VARCHAR(64) NOT NULL,
    book_start_time BIGINT NOT NULL DEFAULT 0,
    book_forms JSON,
    book_status INT NOT NULL DEFAULT 1,
    book_code VARCHAR(32) NOT NULL,
    book_add_time BIGINT NOT NULL DEFAULT 0,
    book_edit_time BIGINT NOT NULL DEFAULT 0,
    KEY idx_study_user (book_user_id, pid),
    KEY idx_study_slot (book_room_id, book_time_mark, book_seat_id),
    KEY idx_study_day (book_day, book_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
