package com.piyush.settlegraph.service;

import com.piyush.settlegraph.dto.Responses.PaymentView;
import com.piyush.settlegraph.dto.Responses.SettleView;
import com.piyush.settlegraph.model.Group;
import com.piyush.settlegraph.model.Member;
import com.piyush.settlegraph.model.Settlement;
import com.piyush.settlegraph.repository.GroupRepository;
import com.piyush.settlegraph.repository.SettlementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SettlementService {

    private final GroupRepository groups;
    private final SettlementRepository settlements;
    private final LedgerService ledger;

    public SettlementService(GroupRepository groups, SettlementRepository settlements, LedgerService ledger) {
        this.groups = groups;
        this.settlements = settlements;
        this.ledger = ledger;
    }

    /**
     * Computes the payments and records all of them as one database transaction.
     * If saving any payment fails (DB error, crash halfway), Spring rolls back every
     * payment saved so far, so the ledger never ends up half-settled.
     */
    @Transactional
    public SettleView settle(Long groupId) {
        // Row lock on the group: concurrent settle calls for the same group wait here.
        Group group = groups.findByIdForUpdate(groupId)
                .orElseThrow(() -> new NotFoundException("Group " + groupId + " not found"));

        Map<Long, Member> groupMembers = ledger.memberMap(groupId);
        Map<Long, Long> net = ledger.netBalances(groupId);
        List<SettlementAlgorithm.Payment> plan = SettlementAlgorithm.settle(net);

        List<PaymentView> views = new ArrayList<>();
        for (SettlementAlgorithm.Payment p : plan) {
            Member from = groupMembers.get(p.fromId());
            Member to = groupMembers.get(p.toId());
            settlements.save(new Settlement(group, from, to, p.amountPaise()));
            views.add(new PaymentView(from.getId(), from.getName(), to.getId(), to.getName(),
                    Money.toRupees(p.amountPaise())));
        }
        return new SettleView(views.size(), views);
    }

    /** Preview the payments without saving anything. */
    @Transactional(readOnly = true)
    public SettleView preview(Long groupId) {
        ledger.requireGroup(groupId);
        Map<Long, Member> groupMembers = ledger.memberMap(groupId);
        List<PaymentView> views = SettlementAlgorithm.settle(ledger.netBalances(groupId)).stream()
                .map(p -> new PaymentView(p.fromId(), groupMembers.get(p.fromId()).getName(),
                        p.toId(), groupMembers.get(p.toId()).getName(), Money.toRupees(p.amountPaise())))
                .toList();
        return new SettleView(views.size(), views);
    }
}
