package com.piyush.settlegraph.service;

import com.piyush.settlegraph.dto.Requests;
import com.piyush.settlegraph.model.Settlement;
import com.piyush.settlegraph.repository.SettlementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

/**
 * Proves the @Transactional guarantee: if the 2nd payment fails to save,
 * the 1st payment (already saved) is rolled back too.
 */
@SpringBootTest
class SettlementRollbackTest {

    @Autowired
    LedgerService ledger;

    @Autowired
    SettlementService settlementService;

    @SpyBean
    SettlementRepository settlementRepository;

    @Test
    void failureHalfwayThroughSettleSavesNothing() {
        Long g = ledger.createGroup(new Requests.CreateGroup("Rollback test")).id();
        Long rahul = ledger.addMember(g, new Requests.AddMember("Rahul")).id();
        ledger.addMember(g, new Requests.AddMember("Amit"));
        ledger.addMember(g, new Requests.AddMember("Neha"));
        // Rahul paid 900 for all 3 -> settling needs 2 payments
        ledger.addExpense(g, new Requests.AddExpense("Dinner", new BigDecimal("900"), rahul, null, null));

        // First save works for real, second save blows up
        doAnswer(inv -> inv.callRealMethod())
                .doThrow(new RuntimeException("Simulated DB failure"))
                .when(settlementRepository).save(any(Settlement.class));

        assertThrows(RuntimeException.class, () -> settlementService.settle(g));

        reset(settlementRepository);
        assertEquals(0, settlementRepository.countByGroupId(g), "no payment should be half-saved");
        // Balances unchanged, so a retry still produces both payments
        assertEquals(List.of(60000L, -30000L, -30000L), List.copyOf(ledger.netBalances(g).values()));
        assertEquals(2, settlementService.settle(g).paymentCount());
    }
}
