package com.demirelenes.bankingapp;

import com.demirelenes.bankingapp.account.controller.AccountController;
import com.demirelenes.bankingapp.account.controller.dto.BalanceDTO;
import com.demirelenes.bankingapp.account.entity.Account;
import com.demirelenes.bankingapp.account.repository.AccountRepository;
import com.demirelenes.bankingapp.currency.model.CurrencyType;
import com.demirelenes.bankingapp.currency.service.CurrencyService;
import com.demirelenes.bankingapp.currency.service.parser.XMLParser;
import com.demirelenes.bankingapp.currency.service.reader.XMLCurrencyReader;
import com.demirelenes.bankingapp.customer.entity.Customer;
import com.demirelenes.bankingapp.customer.repository.CustomerRepository;
import com.demirelenes.bankingapp.transaction.controller.dto.TransferDTO;
import com.demirelenes.bankingapp.transaction.entity.Transfer;
import com.demirelenes.bankingapp.transaction.service.ITransactionService;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import com.demirelenes.bankingapp.exception.BalanceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import java.math.BigDecimal;

import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:regression;MODE=PostgreSQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "exchange.rates.api.url=file:src/test/resources/rates.xml"
})
class TransactionRegressionTest {
    @Autowired AccountController controller;
    @Autowired AccountRepository accounts;
    @Autowired CustomerRepository customers;
    @Autowired ITransactionService transactions;
    @Autowired Validator validator;

    private Account account(CurrencyType type) {
        Customer owner = new Customer();
        owner.setFirstName("Test");
        owner.setLastName("Owner");
        Account account = new Account();
        account.setCustomer(customers.save(owner));
        account.setBalance(new BigDecimal("400.00"));
        account.setType(type);
        return accounts.save(account);
    }

    @Test void independentPatchAndStaleUpdate() {
        Account original = account(CurrencyType.TRY);
        BalanceDTO change = new BalanceDTO();
        change.setAmount(BigDecimal.TEN);
        controller.updateBalanceOfAccount(original.getId(), change);
        original.setBalance(BigDecimal.ONE);
        assertThrows(OptimisticLockingFailureException.class, () -> accounts.saveAndFlush(original));
        assertEquals(new BigDecimal("410.00"), accounts.findById(original.getId()).orElseThrow().getBalance());
    }

    @Test void transferUpdatesBothBalancesOrNeither() throws Exception {
        var from = account(CurrencyType.TRY);
        var to = account(CurrencyType.TRY);
        Transfer transfer = new Transfer();
        transfer.setAmount(new BigDecimal("30.15"));
        transactions.makeTransfer(transfer, from.getId(), to.getId());
        Transfer tooMuch = new Transfer();
        tooMuch.setAmount(new BigDecimal("400.00"));
        assertThrows(BalanceException.class,
                () -> transactions.makeTransfer(tooMuch, from.getId(), to.getId()));
        assertEquals(new BigDecimal("369.85"), accounts.findById(from.getId()).orElseThrow().getBalance());
        assertEquals(new BigDecimal("430.15"), accounts.findById(to.getId()).orElseThrow().getBalance());
    }

    @Test void validatesAmounts() {
        TransferDTO dto = new TransferDTO();
        dto.setSourceAccountId(1L);
        dto.setDestinationAccountId(2L);
        assertFalse(validator.validate(dto).isEmpty());
        dto.setAmount(new BigDecimal("0.001"));
        assertFalse(validator.validate(dto).isEmpty());
    }

    @Test void convertsTransferAndRejectsZeroCredit() throws Exception {
        var from = account(CurrencyType.TRY);
        var to = account(CurrencyType.USD);
        Transfer tiny = new Transfer();
        tiny.setAmount(new BigDecimal("0.01"));
        assertThrows(IllegalArgumentException.class,
                () -> transactions.makeTransfer(tiny, from.getId(), to.getId()));
        Transfer full = new Transfer();
        full.setAmount(new BigDecimal("400.00"));
        transactions.makeTransfer(full, from.getId(), to.getId());
        assertEquals(new BigDecimal("0.00"), accounts.findById(from.getId()).orElseThrow().getBalance());
        assertEquals(new BigDecimal("410.00"), accounts.findById(to.getId()).orElseThrow().getBalance());
    }

    @Test void handlesReciprocalAndMultiUnitRates() throws Exception {
        Path xml = Path.of("src/test/resources/rates.xml");
        var rates = new CurrencyService(xml.toUri().toString(), new XMLCurrencyReader(), new XMLParser());
        assertEquals(0, rates.getExchangeRate(CurrencyType.TRY, CurrencyType.USD)
                .multiply(new BigDecimal("400")).compareTo(BigDecimal.TEN));
        assertEquals(0, rates.getExchangeRate(CurrencyType.JPY, CurrencyType.TRY)
                .multiply(new BigDecimal("100")).compareTo(new BigDecimal("25")));
    }
}
