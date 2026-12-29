package com.adp.bizora.investment.infrastructure.persistence.migration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class V3CarryOverLegacyInvestorsTest {

    private static final String URL = "jdbc:h2:mem:legacy;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

    @Test
    void keepsLegacyRecordsAndCarriesInvestorsOverAsInvestments() throws SQLException {
        Flyway.configure().dataSource(URL, "sa", "").target("1").load().migrate();
        try (Connection connection = DriverManager.getConnection(URL, "sa", "");
             Statement sql = connection.createStatement()) {
            sql.execute("""
                    INSERT INTO investor (id, name, phone, email, note, created_at) VALUES
                      (1, 'Sari', '0812 3456 7890', 'sari@example.com', 'Family', TIMESTAMP WITH TIME ZONE '2026-01-01 09:00:00+07'),
                      (2, 'Budi', 'call the office', 'not an email', NULL, TIMESTAMP WITH TIME ZONE '2026-02-01 09:00:00+07'),
                      (3, 'Nobody yet', NULL, NULL, NULL, TIMESTAMP WITH TIME ZONE '2026-03-01 09:00:00+07')""");
            sql.execute("""
                    INSERT INTO investment_transaction (investor_id, type, amount, transaction_date, note, created_at) VALUES
                      (1, 'WITHDRAWAL', 300000, DATE '2026-01-20', 'School fees', TIMESTAMP WITH TIME ZONE '2026-01-20 10:00:00+07'),
                      (1, 'DEPOSIT', 1000000, DATE '2026-01-05', 'First', TIMESTAMP WITH TIME ZONE '2026-01-05 10:00:00+07'),
                      (1, 'DEPOSIT', 500000, DATE '2026-01-10', NULL, TIMESTAMP WITH TIME ZONE '2026-01-10 10:00:00+07'),
                      (2, 'DEPOSIT', 2000000, DATE '2026-02-02', NULL, TIMESTAMP WITH TIME ZONE '2026-02-02 10:00:00+07')""");
        }

        Flyway.configure().dataSource(URL, "sa", "")
                .javaMigrations(new V3__Carry_over_legacy_investors("IDR", "ID"))
                .load().migrate();

        try (Connection connection = DriverManager.getConnection(URL, "sa", "");
             Statement sql = connection.createStatement()) {
            assertThat(rows(sql, "SELECT COUNT(*) FROM legacy_investor")).containsExactly("3");
            assertThat(rows(sql, "SELECT COUNT(*) FROM legacy_investment_transaction")).containsExactly("4");
            assertThat(rows(sql, """
                    SELECT identity_number || '|' || investor_name || '|' || COALESCE(email, '-') || '|'
                           || COALESCE(phone_number, '-') || '|' || COALESCE(phone_type, '-') || '|' || currency
                           || '|' || CAST(initial_amount AS VARCHAR) || '|' || CAST(opened_on AS VARCHAR)
                    FROM investment ORDER BY identity_number""")).containsExactly(
                    "LEGACY-1|Sari|sari@example.com|+6281234567890|MOBILE|IDR|1000000.00|2026-01-05",
                    "LEGACY-2|Budi|-|-|-|IDR|2000000.00|2026-02-02");
            assertThat(rows(sql, """
                    SELECT m.type || '|' || CAST(m.amount AS VARCHAR) || '|' || COALESCE(m.note, '-')
                    FROM investment_movement m JOIN investment i ON i.id = m.investment_id
                    ORDER BY m.movement_date""")).containsExactly(
                    "TOP_UP|500000.00|-",
                    "WITHDRAWAL|300000.00|School fees");
        }
    }

    private static List<String> rows(Statement sql, String query) throws SQLException {
        List<String> values = new ArrayList<>();
        try (ResultSet result = sql.executeQuery(query)) {
            while (result.next()) {
                values.add(result.getString(1));
            }
        }
        return values;
    }
}
