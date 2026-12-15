package com.piyush.settlegraph.dto;

import java.math.BigDecimal;
import java.util.List;

/** Response bodies for the REST API. Amounts are in rupees with 2 decimals. */
public final class Responses {

    private Responses() {
    }

    public record MemberView(Long id, String name) {
    }

    public record GroupView(Long id, String name, List<MemberView> members) {
    }

    public record SplitView(Long memberId, String memberName, BigDecimal share) {
    }

    public record ExpenseView(Long id, String description, BigDecimal amount,
                              MemberView paidBy, List<SplitView> splits) {
    }

    /** net &gt; 0: the group owes this member; net &lt; 0: this member owes the group. */
    public record BalanceView(Long memberId, String name, BigDecimal net, String status) {
    }

    public record PaymentView(Long fromId, String fromName, Long toId, String toName, BigDecimal amount) {
    }

    public record SettleView(int paymentCount, List<PaymentView> payments) {
    }
}
