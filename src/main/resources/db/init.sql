CREATE DATABASE IF NOT EXISTS demo_db DEFAULT CHARACTER SET utf8mb4;
USE demo_db;

-- ==================== 用户表 ====================
CREATE TABLE IF NOT EXISTS users (
                                     id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
                                     name        VARCHAR(50)  NOT NULL,
    age         INT,
    email       VARCHAR(100),
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ==================== 用户详情表（一对一） ====================
CREATE TABLE IF NOT EXISTS user_profiles (
                                             id          BIGINT AUTO_INCREMENT PRIMARY KEY,
                                             user_id     BIGINT       NOT NULL UNIQUE,
                                             phone       VARCHAR(20),
    address     VARCHAR(200),
    avatar      VARCHAR(255),
    bio         VARCHAR(500),
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ==================== 订单表（一对多） ====================
CREATE TABLE IF NOT EXISTS orders (
                                      id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
                                      user_id     BIGINT       NOT NULL,
                                      order_no    VARCHAR(32)  NOT NULL UNIQUE,
    product     VARCHAR(100) NOT NULL,
    amount      DECIMAL(10,2) NOT NULL,
    status      TINYINT      DEFAULT 0 COMMENT '0待支付 1已支付 2已取消',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ==================== 测试数据 ====================
INSERT INTO users (name, age, email) VALUES
                                         ('张三', 25, 'zhangsan@example.com'),
                                         ('李四', 30, 'lisi@example.com'),
                                         ('王五', 28, 'wangwu@example.com');

INSERT INTO user_profiles (user_id, phone, address, avatar, bio) VALUES
                                                                     (1, '13800000001', '南京市浦口区', '/avatars/1.png', 'Java 开发工程师'),
                                                                     (2, '13800000002', '南京市鼓楼区', '/avatars/2.png', '前端开发工程师'),
                                                                     (3, '13800000003', '南京市江宁区', '/avatars/3.png', '全栈开发工程师');

INSERT INTO orders (user_id, order_no, product, amount, status) VALUES
                                                                    (1, 'ORD20250701001', 'MacBook Pro', 14999.00, 1),
                                                                    (1, 'ORD20250701002', '机械键盘', 599.00, 0),
                                                                    (1, 'ORD20250701003', '显示器', 2299.00, 1),
                                                                    (2, 'ORD20250702001', 'iPad Air', 4999.00, 1),
                                                                    (2, 'ORD20250702002', 'AirPods Pro', 1899.00, 0);