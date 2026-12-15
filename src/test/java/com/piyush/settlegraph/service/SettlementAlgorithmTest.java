package com.piyush.settlegraph.service;

import com.piyush.settlegraph.service.SettlementAlgorithm.Payment;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SettlementAlgorithmTest {

    /** Applies the payments to the balances; every balance must end at exactly zero. */
    private static void assertSettlesEveryone(Map<Long, Long> net, List<Payment> payments) {
        Map<Long, Long> after = new HashMap<>(net);
        for (Payment p : payments) {
            assertTrue(p.amountPaise() > 0, "payments must be positive");
            after.merge(p.fromId(), p.amountPaise(), Long::sum);
            after.merge(p.toId(), -p.amountPaise(), Long::sum);
        }
        after.values().forEach(v -> assertEquals(0L, v));
    }

    @Test
    void dinnerExample_rahulPaid900ForThree() {
        // Rahul (1) paid 900 split between 3: Rahul +600, Amit -300, Neha -300 (in paise)
        Map<Long, Long> net = Map.of(1L, 60000L, 2L, -30000L, 3L, -30000L);
        List<Payment> payments = SettlementAlgorithm.settle(net);

        assertEquals(2, payments.size());
        assertTrue(payments.contains(new Payment(2, 1, 30000)));
        assertTrue(payments.contains(new Payment(3, 1, 30000)));
        assertSettlesEveryone(net, payments);
    }

    @Test
    void chainOfDebtsCollapsesToOnePayment() {
        // A owes B 100, B owes C 100 -> net: A -100, B 0, C +100 -> just A pays C
        Map<Long, Long> net = Map.of(1L, -10000L, 2L, 0L, 3L, 10000L);
        List<Payment> payments = SettlementAlgorithm.settle(net);

        assertEquals(List.of(new Payment(1, 3, 10000)), payments);
    }

    @Test
    void biggestDebtorPaysBiggestCreditorFirst() {
        Map<Long, Long> net = Map.of(1L, -500L, 2L, -100L, 3L, 400L, 4L, 200L);
        List<Payment> payments = SettlementAlgorithm.settle(net);

        assertEquals(new Payment(1, 3, 400), payments.get(0));
        assertSettlesEveryone(net, payments);
    }

    @Test
    void everyoneAlreadySettled() {
        assertTrue(SettlementAlgorithm.settle(Map.of(1L, 0L, 2L, 0L)).isEmpty());
        assertTrue(SettlementAlgorithm.settle(Map.of()).isEmpty());
    }

    @Test
    void rejectsBalancesThatDoNotSumToZero() {
        assertThrows(IllegalArgumentException.class, () -> SettlementAlgorithm.settle(Map.of(1L, 100L, 2L, -50L)));
    }

    @Test
    void randomGroupsNeverNeedMoreThanNMinusOnePayments() {
        Random rnd = new Random(42);
        for (int round = 0; round < 500; round++) {
            int n = 2 + rnd.nextInt(30);
            Map<Long, Long> net = new HashMap<>();
            long sum = 0;
            for (long id = 1; id < n; id++) {
                long v = rnd.nextInt(200001) - 100000;
                net.put(id, v);
                sum += v;
            }
            net.put((long) n, -sum); // last person balances the books

            List<Payment> payments = SettlementAlgorithm.settle(net);
            assertTrue(payments.size() <= n - 1, "at most N-1 payments");
            assertSettlesEveryone(net, payments);
        }
    }
}
