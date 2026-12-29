package com.adp.bizora.investment.infrastructure.persistence.migration;

import com.adp.bizora.investment.domain.EmailAddress;
import com.adp.bizora.investment.domain.IdentityNumber;
import com.adp.bizora.investment.domain.Investor;
import com.adp.bizora.investment.domain.InvestmentException;
import com.adp.bizora.investment.domain.PhoneNumber;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Copies the investors and transactions recorded before investments existed (kept by V2 as
 * {@code legacy_investor} and {@code legacy_investment_transaction}) into the investment tables.
 * <p>
 * Each investor with at least one deposit becomes one investment: their first deposit is the initial
 * amount, and later deposits and withdrawals become its movements. The old records had no identity
 * number or currency, so the identity number is {@code LEGACY-<old id>} and the amounts are in
 * {@code bizora.currency.code}, the currency they were recorded in. Phone numbers and email addresses
 * are copied only when they are valid. The legacy tables are left unchanged, so nothing is lost.
 * <p>
 * Spring registers this migration with Flyway because it is a bean, which lets it read the settings.
 */
@Component
public class V3__Carry_over_legacy_investors extends BaseJavaMigration {

    static final String LEGACY_ID_PREFIX = "LEGACY-";

    private final String currency;
    private final String phoneRegion;

    public V3__Carry_over_legacy_investors(@Value("${bizora.currency.code:IDR}") String currency,
                                           @Value("${bizora.phone-region:ID}") String phoneRegion) {
        this.currency = Currency.getInstance(currency).getCurrencyCode();
        this.phoneRegion = phoneRegion;
    }

    private record LegacyInvestor(long id, String name, String phone, String email, OffsetDateTime createdAt) {
    }

    private record LegacyTransaction(String type, BigDecimal amount, LocalDate date, String note,
                                     OffsetDateTime createdAt) {

        boolean isDeposit() {
            return "DEPOSIT".equals(type);
        }
    }

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        Map<LegacyInvestor, List<LegacyTransaction>> investors = read(connection);
        try (PreparedStatement investment = connection.prepareStatement("""
                INSERT INTO investment (id, identity_number, investor_name, email, phone_number, phone_type,
                                        currency, initial_amount, opened_on, created_at, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)""");
             PreparedStatement movement = connection.prepareStatement("""
                     INSERT INTO investment_movement (id, investment_id, type, amount, currency, movement_date,
                                                      note, recorded_at)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?)""")) {
            for (Map.Entry<LegacyInvestor, List<LegacyTransaction>> entry : investors.entrySet()) {
                carryOver(entry.getKey(), entry.getValue(), investment, movement);
            }
            investment.executeBatch();
            movement.executeBatch();
        }
    }

    private static Map<LegacyInvestor, List<LegacyTransaction>> read(Connection connection) throws SQLException {
        Map<Long, LegacyInvestor> byId = new LinkedHashMap<>();
        Map<LegacyInvestor, List<LegacyTransaction>> investors = new LinkedHashMap<>();
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT id, name, phone, email, created_at FROM legacy_investor ORDER BY id");
             ResultSet rows = select.executeQuery()) {
            while (rows.next()) {
                LegacyInvestor investor = new LegacyInvestor(rows.getLong("id"), rows.getString("name"),
                        rows.getString("phone"), rows.getString("email"),
                        rows.getObject("created_at", OffsetDateTime.class));
                byId.put(investor.id(), investor);
                investors.put(investor, new ArrayList<>());
            }
        }
        try (PreparedStatement select = connection.prepareStatement("""
                SELECT investor_id, type, amount, transaction_date, note, created_at
                FROM legacy_investment_transaction
                ORDER BY investor_id, transaction_date, created_at, id""");
             ResultSet rows = select.executeQuery()) {
            while (rows.next()) {
                investors.get(byId.get(rows.getLong("investor_id"))).add(new LegacyTransaction(
                        rows.getString("type"), rows.getBigDecimal("amount"),
                        rows.getObject("transaction_date", LocalDate.class), rows.getString("note"),
                        rows.getObject("created_at", OffsetDateTime.class)));
            }
        }
        return investors;
    }

    private void carryOver(LegacyInvestor legacy, List<LegacyTransaction> transactions,
                           PreparedStatement investment, PreparedStatement movement) throws SQLException {
        LegacyTransaction first = transactions.stream().filter(LegacyTransaction::isDeposit).findFirst().orElse(null);
        if (first == null) {
            // Without money there is no investment to open; the investor stays in legacy_investor.
            return;
        }
        Investor investor = investor(legacy);
        UUID id = UUID.randomUUID();
        PhoneNumber phone = investor.phone();
        investment.setObject(1, id);
        investment.setString(2, investor.identityNumber().value());
        investment.setString(3, investor.name());
        investment.setString(4, investor.email() == null ? null : investor.email().value());
        investment.setString(5, phone == null ? null : phone.number());
        investment.setString(6, phone == null ? null : phone.type().name());
        investment.setString(7, currency);
        investment.setBigDecimal(8, first.amount());
        investment.setObject(9, first.date());
        investment.setObject(10, legacy.createdAt());
        investment.addBatch();

        for (LegacyTransaction transaction : transactions) {
            if (transaction == first) {
                continue;
            }
            movement.setObject(1, UUID.randomUUID());
            movement.setObject(2, id);
            movement.setString(3, transaction.isDeposit() ? "TOP_UP" : "WITHDRAWAL");
            movement.setBigDecimal(4, transaction.amount());
            movement.setString(5, currency);
            movement.setObject(6, transaction.date());
            movement.setString(7, transaction.note());
            movement.setObject(8, transaction.createdAt());
            movement.addBatch();
        }
    }

    /** The investor's details, checked by the domain so the investment loads like any other. */
    private Investor investor(LegacyInvestor legacy) {
        String name = legacy.name() == null || legacy.name().isBlank() ? "Investor " + legacy.id() : legacy.name();
        name = name.strip().replaceAll("\\s+", " ");
        if (name.length() > Investor.MAX_NAME_LENGTH) {
            name = name.substring(0, Investor.MAX_NAME_LENGTH).strip();
        }
        return new Investor(new IdentityNumber(LEGACY_ID_PREFIX + legacy.id()), name, email(legacy.email()),
                phone(legacy.phone()));
    }

    private static EmailAddress email(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return new EmailAddress(text);
        } catch (InvestmentException invalid) {
            return null;
        }
    }

    private PhoneNumber phone(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return PhoneNumber.parse(text, phoneRegion);
        } catch (InvestmentException invalid) {
            return null;
        }
    }
}
