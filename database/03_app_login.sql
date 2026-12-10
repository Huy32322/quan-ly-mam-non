-- ============================================================================
-- Tạo login SQL riêng cho ứng dụng Spring Boot (chỉ dùng trên máy phát triển).
--   sqlcmd -S localhost -E -f 65001 -i 03_app_login.sql
-- Đổi mật khẩu nếu muốn, nhớ đổi theo trong backend (biến môi trường DB_PASSWORD).
-- ============================================================================
USE master;
GO
IF NOT EXISTS (SELECT 1 FROM sys.server_principals WHERE name = 'mamnon_app')
    CREATE LOGIN mamnon_app WITH PASSWORD = 'MamNon@2026', CHECK_POLICY = OFF,
         DEFAULT_DATABASE = QuanLyTruongMamNonWeb;
GO
USE QuanLyTruongMamNonWeb;
GO
IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name = 'mamnon_app')
    CREATE USER mamnon_app FOR LOGIN mamnon_app;
ALTER ROLE db_datareader ADD MEMBER mamnon_app;
ALTER ROLE db_datawriter ADD MEMBER mamnon_app;
GO
