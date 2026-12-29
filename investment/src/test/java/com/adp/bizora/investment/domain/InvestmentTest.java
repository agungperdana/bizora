package com.adp.bizora.investment.domain;

import com.adp.bizora.investment.domain.InvestmentException.Field;
import org.junit.jupiter.api.Test;

import javax.money.Monetary;
import javax.money.MonetaryAmount;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvestmentTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);
    private static final Clock CLOCK = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final Investor SARI = new Investor(new IdentityNumber("3174 0123 4567 0001"), " Sari  Wulandari ",
            new EmailAddress(" sari@example.com "), PhoneNumber.parse("0812-3456-7890", "ID"));

    private static MonetaryAmount idr(String amount) {
        return Money.of(new BigDecimal(amount), Monetary.getCurrency("IDR"));
    }

    private static Investment opened() {
        return Investment.open(InvestmentId.generate(), SARI, idr("10000000"), TODAY.minusDays(10), CLOCK);
    }

    @Test
    void keepsTheBalanceFromTheInitialAmountTopUpsAndWithdrawals() {
        Investment investment = opened();
        investment.topUp(idr("5000000"), TODAY.minusDays(2), " Bonus ", CLOCK);
        Movement withdrawal = investment.withdraw(idr("2500000"), TODAY, null, CLOCK);

        assertThat(investment.totalInvested()).isEqualTo(idr("15000000"));
        assertThat(investment.totalWithdrawn()).isEqualTo(idr("2500000"));
        assertThat(investment.balance()).isEqualTo(idr("12500000"));
        assertThat(investment.lastActivity()).isEqualTo(TODAY);
        assertThat(investment.movements()).extracting(Movement::type)
                .containsExactly(MovementType.TOP_UP, MovementType.WITHDRAWAL);
        assertThat(investment.movements().getFirst().note()).hasValue("Bonus");
        assertThat(withdrawal.amount().getCurrency().getCurrencyCode()).isEqualTo("IDR");
    }

    @Test
    void neverGoesBelowZero() {
        Investment investment = opened();

        assertThatThrownBy(() -> investment.withdraw(idr("10000000.01"), TODAY, null, CLOCK))
                .isInstanceOfSatisfying(InsufficientBalanceException.class,
                        e -> assertThat(e.available()).isEqualTo(idr("10000000")));
        investment.withdraw(idr("10000000"), TODAY, null, CLOCK);
        assertThat(investment.balance().isZero()).isTrue();
    }

    @Test
    void acceptsOnlyValidMoneyAndDates() {
        Investment investment = opened();
        MonetaryAmount dollars = Money.of(BigDecimal.TEN, Monetary.getCurrency("USD"));

        assertField(() -> investment.topUp(dollars, TODAY, null, CLOCK), Field.CURRENCY);
        assertField(() -> investment.topUp(idr("0"), TODAY, null, CLOCK), Field.AMOUNT);
        assertField(() -> investment.topUp(idr("1.005"), TODAY, null, CLOCK), Field.AMOUNT);
        assertField(() -> investment.topUp(idr("100000000000000000"), TODAY, null, CLOCK), Field.AMOUNT);
        assertField(() -> investment.topUp(idr("1"), TODAY.plusDays(1), null, CLOCK), Field.DATE);
        assertField(() -> investment.topUp(idr("1"), TODAY.minusDays(11), null, CLOCK), Field.DATE);
        assertField(() -> investment.topUp(idr("1"), TODAY, "x".repeat(501), CLOCK), Field.NOTE);
        assertField(() -> Investment.open(InvestmentId.generate(), SARI, null, TODAY, CLOCK), Field.AMOUNT);
        assertThat(investment.movements()).isEmpty();
    }

    @Test
    void normalizesAndChecksTheInvestorsDetails() {
        assertThat(SARI.name()).isEqualTo("Sari Wulandari");
        assertThat(SARI.identityNumber().value()).isEqualTo("3174012345670001");
        assertThat(SARI.email().value()).isEqualTo("sari@example.com");
        assertThat(new IdentityNumber("a1234567").value()).isEqualTo("A1234567");

        assertField(() -> new IdentityNumber(" "), Field.IDENTITY_NUMBER);
        assertField(() -> new IdentityNumber("12"), Field.IDENTITY_NUMBER);
        assertField(() -> new IdentityNumber("1234#5678"), Field.IDENTITY_NUMBER);
        assertField(() -> new EmailAddress("sari-at-example"), Field.EMAIL);
        assertField(() -> new Investor(SARI.identityNumber(), "  ", null, null), Field.NAME);
    }

    @Test
    void tellsMobileAndLandlineNumbersApart() {
        PhoneNumber mobile = PhoneNumber.parse("0812-3456-7890", "ID");
        PhoneNumber landline = PhoneNumber.parse("(021) 555-0100", "ID");

        assertThat(mobile.number()).isEqualTo("+6281234567890");
        assertThat(mobile.type()).isEqualTo(PhoneType.MOBILE);
        assertThat(mobile.display()).isEqualTo("+62 812-3456-7890");
        assertThat(landline.number()).isEqualTo("+62215550100");
        assertThat(landline.type()).isEqualTo(PhoneType.LANDLINE);
        assertThat(PhoneNumber.parse("+65 6123 4567", "ID").type()).isEqualTo(PhoneType.LANDLINE);
        assertField(() -> PhoneNumber.parse("12", "ID"), Field.PHONE);
        assertField(() -> PhoneNumber.parse("call me", "ID"), Field.PHONE);
    }

    private static void assertField(Runnable action, Field field) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(InvestmentException.class,
                e -> assertThat(e.field()).isEqualTo(field));
    }
}
