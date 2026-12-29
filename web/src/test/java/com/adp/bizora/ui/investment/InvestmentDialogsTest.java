package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.InsufficientBalanceException;
import com.adp.bizora.investment.InvestmentException;
import com.adp.bizora.investment.InvestmentService;
import com.adp.bizora.investment.InvestorSummary;
import com.adp.bizora.investment.TransactionRecord;
import com.adp.bizora.investment.TransactionType;
import com.adp.bizora.ui.component.MoneyFormat;
import com.vaadin.flow.component.UI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvestmentDialogsTest {

    private static final InvestorSummary SARI = new InvestorSummary(1, "Sari", null, null, null,
            new BigDecimal("1500000"), new BigDecimal("500000"), LocalDate.now());

    private final InvestmentService service = mock(InvestmentService.class);
    private final MoneyFormat money = new MoneyFormat("Rp", "id-ID", 0);
    private final AtomicInteger saved = new AtomicInteger();

    @BeforeEach
    void setUp() {
        UI.setCurrent(new UI());
        when(service.investors()).thenReturn(List.of(SARI));
    }

    @AfterEach
    void tearDown() {
        UI.setCurrent(null);
    }

    @Test
    void addsMoneyForThePreselectedInvestor() {
        LocalDate today = LocalDate.now();
        when(service.addMoney(1L, new BigDecimal("10000000"), today, "")).thenReturn(
                new TransactionRecord(7, 1, "Sari", TransactionType.DEPOSIT, new BigDecimal("10000000"), today, null));
        MoneyDialog dialog = new MoneyDialog(service, money, TransactionType.DEPOSIT, 1L, saved::incrementAndGet);

        assertThat(dialog.investor.getValue()).isEqualTo(SARI);
        dialog.amount.setValue("10.000.000");
        dialog.save();

        verify(service).addMoney(1L, new BigDecimal("10000000"), today, "");
        assertThat(saved).hasValue(1);
    }

    @Test
    void showsHowMuchCanBeWithdrawnWhenAskingForTooMuch() {
        when(service.withdraw(anyLong(), any(), any(), any()))
                .thenThrow(new InsufficientBalanceException(new BigDecimal("1000000")));
        MoneyDialog dialog = new MoneyDialog(service, money, TransactionType.WITHDRAWAL, 1L, saved::incrementAndGet);

        assertThat(dialog.amount.getHelperText()).isEqualTo("Available to withdraw: Rp 1.000.000");
        dialog.amount.setValue("2.000.000");
        dialog.save();

        assertThat(dialog.amount.isInvalid()).isTrue();
        assertThat(dialog.amount.getErrorMessage()).isEqualTo("Only Rp 1.000.000 is available to withdraw.");
        assertThat(saved).hasValue(0);
    }

    @Test
    void asksForAnInvestorAndAValidAmountBeforeSaving() {
        MoneyDialog dialog = new MoneyDialog(service, money, TransactionType.DEPOSIT, null, saved::incrementAndGet);

        dialog.amount.setValue("5.000");
        dialog.save();
        assertThat(dialog.investor.isInvalid()).isTrue();
        assertThat(dialog.investor.getErrorMessage()).isEqualTo("Please choose an investor.");

        dialog.investor.setValue(SARI);
        dialog.amount.setValue("12,5");
        dialog.save();
        assertThat(dialog.amount.getErrorMessage()).isEqualTo("Please enter a whole amount, without decimals.");
        verify(service, never()).addMoney(anyLong(), any(), any(), any());
    }

    @Test
    void highlightsTheFieldAnInvestorProblemRelatesTo() {
        when(service.addInvestor(any())).thenThrow(
                new InvestmentException(InvestmentException.Field.EMAIL, "Please enter a valid email address."));
        InvestorDialog dialog = new InvestorDialog(service, added -> saved.incrementAndGet());

        dialog.name.setValue("Budi");
        dialog.email.setValue("budi-at-example");
        dialog.save();

        assertThat(dialog.email.isInvalid()).isTrue();
        assertThat(dialog.email.getErrorMessage()).isEqualTo("Please enter a valid email address.");
        assertThat(dialog.name.isInvalid()).isFalse();
        assertThat(saved).hasValue(0);
    }
}
