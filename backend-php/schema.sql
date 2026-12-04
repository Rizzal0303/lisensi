CREATE DATABASE IF NOT EXISTS gobilling_license
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE gobilling_license;

CREATE TABLE IF NOT EXISTS licenses (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  license_key VARCHAR(32) NOT NULL UNIQUE,
  client_name VARCHAR(120) NOT NULL,
  hwid TEXT NOT NULL,
  status ENUM('active', 'inactive', 'expired') NOT NULL DEFAULT 'active',
  expires_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Jika tabel sudah dibuat sebelumnya dengan VARCHAR(128), jalankan:
-- ALTER TABLE licenses MODIFY hwid TEXT NOT NULL;
