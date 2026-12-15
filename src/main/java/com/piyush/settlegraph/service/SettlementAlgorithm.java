package com.piyush.settlegraph.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Greedy debt simplification with two max-heaps.
 *
 * <p>Input: each member's net balance in paise. Positive = the group owes them (creditor),
 * negative = they owe the group (debtor). The balances must add up to zero.
 *
 * <p>Each round takes the biggest debtor and the biggest creditor, has the debtor pay
 * min(debt, credit), and pushes back whoever still has a non-zero balance. Every round
 * zeroes at least one person, so there are at most N - 1 payments, and each round costs
 * O(log N) heap work: O(N log N) overall.
 *
 * <p>Note: this greedy is not guaranteed to find the absolute minimum number of payments.
 * That problem is NP-hard (it needs splitting people into zero-sum subgroups). The greedy
 * is the standard practical choice and never exceeds N - 1 payments.
 *
 * <p>Plain Java with no Spring dependency, so it can be unit-tested on its own.
 */
public final class SettlementAlgorithm {

    /** One suggested payment: {@code fromId} pays {@code toId} the given paise. */
    public record Payment(long fromId, long toId, long amountPaise) {
    }

    private record Entry(long memberId, long amount) {
    }

    private SettlementAlgorithm() {
    }

    public static List<Payment> settle(Map<Long, Long> netBalances) {
        long total = 0;
        for (long v : netBalances.values()) {
            total += v;
        }
        if (total != 0) {
            throw new IllegalArgumentException("Net balances must sum to zero, got " + total);
        }

        // Max-heaps by amount; ties broken by member id so the output is deterministic.
        Comparator<Entry> biggestFirst = Comparator.comparingLong(Entry::amount).reversed()
                .thenComparingLong(Entry::memberId);
        PriorityQueue<Entry> debtors = new PriorityQueue<>(biggestFirst);   // amount = how much they owe
        PriorityQueue<Entry> creditors = new PriorityQueue<>(biggestFirst); // amount = how much they get

        netBalances.forEach((id, net) -> {
            if (net < 0) debtors.add(new Entry(id, -net));
            else if (net > 0) creditors.add(new Entry(id, net));
        });

        List<Payment> payments = new ArrayList<>();
        while (!debtors.isEmpty() && !creditors.isEmpty()) {
            Entry debtor = debtors.poll();
            Entry creditor = creditors.poll();
            long pay = Math.min(debtor.amount(), creditor.amount());
            payments.add(new Payment(debtor.memberId(), creditor.memberId(), pay));

            if (debtor.amount() > pay) debtors.add(new Entry(debtor.memberId(), debtor.amount() - pay));
            if (creditor.amount() > pay) creditors.add(new Entry(creditor.memberId(), creditor.amount() - pay));
        }
        return payments;
    }
}
