package com.mamnon.config;

import org.hibernate.boot.model.naming.Identifier;
import org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl;
import org.hibernate.engine.jdbc.env.spi.JdbcEnvironment;

/**
 * Ánh xạ tên field Java (camelCase) sang tên cột SQL Server (PascalCase):
 * {@code maVaiTro -> MaVaiTro}, {@code chiSoBMI -> ChiSoBMI}.
 * Tên bảng lấy nguyên tên lớp entity (TaiKhoan, TreEm, ...).
 */
public class PascalCaseNamingStrategy extends PhysicalNamingStrategyStandardImpl {

    @Override
    public Identifier toPhysicalColumnName(Identifier name, JdbcEnvironment context) {
        if (name == null || name.getText().isEmpty()) {
            return name;
        }
        String text = name.getText();
        String pascal = Character.toUpperCase(text.charAt(0)) + text.substring(1);
        return Identifier.toIdentifier(pascal, name.isQuoted());
    }
}
