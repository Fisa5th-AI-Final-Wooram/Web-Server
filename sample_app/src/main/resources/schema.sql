-- users 테이블 생성 (회원 기본 정보)
CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '회원 PK',
    username VARCHAR(50) NOT NULL COMMENT '로그인 아이디',
    password VARCHAR(255) NOT NULL COMMENT '비밀번호',
    name VARCHAR(50) NOT NULL COMMENT '사용자 이름',
    email VARCHAR(100) COMMENT '이메일',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',
    
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_users_username (username),
    KEY idx_users_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- loan_user 테이블 생성
CREATE TABLE IF NOT EXISTS loan_user (
    -- 로그인 ID (사용자가 입력한 아이디)
    id   VARCHAR(50) NOT NULL COMMENT '사용자 로그인 ID (사용자 입력)',
    -- 이름 (users.name 과 매핑)
    name VARCHAR(50) NOT NULL COMMENT '사용자 이름',

    -- users.user_id 와 FK 연동
    user_id BIGINT UNSIGNED NOT NULL COMMENT '회원 PK (users.user_id FK)',

    -- 직업 및 사업자 정보
    job_type ENUM(
        '직장인',
        '전문직',
        '개인사업자',
        '공무원',
        '군인',
        '학생',
        '기타'
    ) COMMENT '직업',

    is_business_owner TINYINT(1) NOT NULL DEFAULT 0 COMMENT '개인 사업자 여부 (0: 아님, 1: 맞음)',

    -- 대출 희망 정보
    desired_loan_amount       DECIMAL(15,2) COMMENT '희망 대출 금액',
    desired_loan_term_months  INT          COMMENT '희망 대출 기간(개월)',
    loan_purpose ENUM(
        '의료비',
        '전세자금',
        '주택구입',
        '사업자금',
        '생활비',
        '학자금',
        '기타'
    ) COMMENT '대출 목적',

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 일시',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정 일시',

    -- 한 명당 하나의 대출 프로필 (테스트용이면 이렇게 써도 됨)
    PRIMARY KEY (user_id),

    -- 로그인 ID도 유일하게 관리하고 싶으면
    UNIQUE KEY uq_loan_user_login_id (id),

    KEY idx_loan_user_name (name),

    CONSTRAINT fk_loan_user_user
        FOREIGN KEY (user_id)
        REFERENCES users(user_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
