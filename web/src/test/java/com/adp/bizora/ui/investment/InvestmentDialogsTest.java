package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.Activity;
import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.application.InvestmentSummary;
import com.adp.bizora.investment.application.OpenInvestment;
import com.adp.bizora.investment.domain.InsufficientBalanceException;
import com.adp.bizora.investment.domain.InvestmentException;
import com.adp.bizora.investment.domain.PhoneType;
import com.adp.bizora.ui.component.MoneyFormat;
import com.vaadin.flow.component.UI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import javax.money.Monetary;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static com.adp.bizora.ui.investment.TestInvestments.idr;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvestmentDialogsTest {

    private static final InvestmentSummary SARI = TestInvestments.investment("Sari", "1500000", "500000");

    private final InvestmentService service = mock(InvestmentService.class);
    private final MoneyFormat money = new MoneyFormat("IDR", "Rp", "id-ID", 0);
    private final AtomicInteger saved = new AtomicInteger();

    @BeforeEach
    void setUp() {
        UI.setCurrent(new UI());
        when(service.investments()).thenReturn(List.of(SARI));
    }

    @AfterEach
    void tearDown() {
        UI.setCurrent(null);
    }

    @Test
    void addsMoneyToThePreselectedInvestment() {
        LocalDate today = LocalDate.now();
        when(service.topUp(SARI.id(), idr("10000000"), today, "")).thenReturn(
                TestInvestments.activity(SARI, Activity.Type.TOP_UP, "10000000", today));
        MoneyDialog dialog = new MoneyDialog(service, money, false, SARI.id(), saved::incrementAndGet);

        assertThat(dialog.investment.getValue()).isEqualTo(SARI);
        dialog.amount.setValue("10.000.000");
        dialog.save();

        verify(service).topUp(SARI.id(), idr("10000000"), today, "");
        assertThat(saved).hasValue(1);
    }

    @Test
    void showsHowMuchCanBeWithdrawnWhenAskingForTooMuch() {
        when(service.withdraw(any(), any(), any(), any()))
                .thenThrow(new InsufficientBalanceException(idr("1000000")));
        MoneyDialog dialog = new MoneyDialog(service, money, true, SARI.id(), saved::incrementAndGet);

        assertThat(dialog.amount.getHelperText()).isEqualTo("Available to withdraw: Rp 1.000.000");
        dialog.amount.setValue("2.000.000");
        dialog.save();

        assertThat(dialog.amount.isInvalid()).isTrue();
        assertThat(dialog.amount.getErrorMessage()).isEqualTo("Only Rp 1.000.000 is available to withdraw.");
        assertThat(saved).hasValue(0);
    }

    @Test
    void asksForAnInvestmentAndAValidAmountBeforeSaving() {
        MoneyDialog dialog = new MoneyDialog(service, money, false, null, saved::incrementAndGet);

        dialog.amount.setValue("5.000");
        dialog.save();
        assertThat(dialog.investment.isInvalid()).isTrue();
        assertThat(dialog.investment.getErrorMessage()).isEqualTo("Please choose an investment.");

        dialog.investment.setValue(SARI);
        dialog.amount.setValue("12,5");
        dialog.save();
        assertThat(dialog.amount.getErrorMessage()).isEqualTo("Please enter a whole amount, without decimals.");
        verify(service, never()).topUp(any(), any(), any(), any());
    }

    @Test
    void opensAnInvestmentInTheChosenCurrencyAndShowsThePhoneType() {
        when(service.phoneType("0812 3456 7890")).thenReturn(Optional.of(PhoneType.MOBILE));
        when(service.open(any())).thenReturn(SARI);
        NewInvestmentDialog dialog = new NewInvestmentDialog(service, money, opened -> saved.incrementAndGet());

        dialog.identityNumber.setValue("3174012345670001");
        dialog.name.setValue("Sari");
        dialog.phone.setValue("0812 3456 7890");
        assertThat(dialog.phone.getHelperText()).isEqualTo("Mobile number");
        dialog.currency.setValue(Monetary.getCurrency("USD"));
        dialog.amount.setValue("2.500,50");
        dialog.save();

        ArgumentCaptor<OpenInvestment> request = ArgumentCaptor.forClass(OpenInvestment.class);
        verify(service).open(request.capture());
        assertThat(request.getValue().initialAmount().getCurrency().getCurrencyCode()).isEqualTo("USD");
        assertThat(request.getValue().initialAmount().getNumber().doubleValueExact()).isEqualTo(2500.5);
        assertThat(saved).hasValue(1);
    }

    @Test
    void highlightsTheFieldAProblemRelatesTo() {
        when(service.open(any())).thenThrow(new InvestmentException(InvestmentException.Field.IDENTITY_NUMBER,
                "An identity number has 4 to 40 characters."));
        NewInvestmentDialog dialog = new NewInvestmentDialog(service, money, opened -> saved.incrementAndGet());

        dialog.identityNumber.setValue("12");
        dialog.name.setValue("Budi");
        dialog.amount.setValue("1.000");
        dialog.save();

        assertThat(dialog.identityNumber.isInvalid()).isTrue();
        assertThat(dialog.identityNumber.getErrorMessage()).isEqualTo("An identity number has 4 to 40 characters.");
        assertThat(dialog.name.isInvalid()).isFalse();
        assertThat(saved).hasValue(0);
    }
}
