package com.piyush.settlegraph.service;

import com.piyush.settlegraph.dto.Requests;
import com.piyush.settlegraph.dto.Responses.*;
import com.piyush.settlegraph.model.Expense;
import com.piyush.settlegraph.model.ExpenseSplit;
import com.piyush.settlegraph.model.Group;
import com.piyush.settlegraph.model.Member;
import com.piyush.settlegraph.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Groups, members, expenses and balances. */
@Service
public class LedgerService {

    private final GroupRepository groups;
    private final MemberRepository members;
    private final ExpenseRepository expenses;
    private final ExpenseSplitRepository splits;
    private final SettlementRepository settlements;

    public LedgerService(GroupRepository groups, MemberRepository members, ExpenseRepository expenses,
                         ExpenseSplitRepository splits, SettlementRepository settlements) {
        this.groups = groups;
        this.members = members;
        this.expenses = expenses;
        this.splits = splits;
        this.settlements = settlements;
    }

    // ---------- groups & members ----------

    @Transactional
    public GroupView createGroup(Requests.CreateGroup req) {
        Group g = groups.save(new Group(req.name().trim()));
        return new GroupView(g.getId(), g.getName(), List.of());
    }

    @Transactional(readOnly = true)
    public List<GroupView> listGroups() {
        return groups.findAll().stream()
                .map(g -> new GroupView(g.getId(), g.getName(),
                        members.findByGroupIdOrderById(g.getId()).stream().map(LedgerService::view).toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public GroupView getGroup(Long groupId) {
        Group g = requireGroup(groupId);
        List<MemberView> list = members.findByGroupIdOrderById(groupId).stream()
                .map(LedgerService::view).toList();
        return new GroupView(g.getId(), g.getName(), list);
    }

    @Transactional
    public MemberView addMember(Long groupId, Requests.AddMember req) {
        Group g = requireGroup(groupId);
        String name = req.name().trim();
        if (members.existsByGroupIdAndNameIgnoreCase(groupId, name)) {
            throw new BadRequestException("Member '" + name + "' already exists in this group");
        }
        return view(members.save(new Member(name, g)));
    }

    // ---------- expenses ----------

    /** Expense row and its split rows are saved together, or not at all. */
    @Transactional
    public ExpenseView addExpense(Long groupId, Requests.AddExpense req) {
        Group g = requireGroup(groupId);
        Map<Long, Member> groupMembers = memberMap(groupId);

        Member payer = groupMembers.get(req.paidBy());
        if (payer == null) {
            throw new BadRequestException("paidBy " + req.paidBy() + " is not a member of group " + groupId);
        }
        long amountPaise = Money.toPaise(req.amount());
        Map<Long, Long> shares = computeShares(req, amountPaise, groupMembers);

        Expense expense = expenses.save(new Expense(g, payer, amountPaise, req.description().trim()));
        List<SplitView> splitViews = new ArrayList<>();
        shares.forEach((memberId, share) -> {
            Member m = groupMembers.get(memberId);
            splits.save(new ExpenseSplit(expense, m, share));
            splitViews.add(new SplitView(m.getId(), m.getName(), Money.toRupees(share)));
        });

        return new ExpenseView(expense.getId(), expense.getDescription(), Money.toRupees(amountPaise),
                view(payer), splitViews);
    }

    @Transactional(readOnly = true)
    public List<ExpenseView> listExpenses(Long groupId) {
        requireGroup(groupId);
        return expenses.findByGroupIdOrderById(groupId).stream()
                .map(e -> new ExpenseView(e.getId(), e.getDescription(), Money.toRupees(e.getAmountPaise()),
                        view(e.getPaidBy()), List.of()))
                .toList();
    }

    /**
     * Works out each member's share in paise.
     * Equal split: the remainder paise go one each to the first members (by id), so
     * 100.00 / 3 becomes 33.34, 33.33, 33.33 and the shares always add up exactly.
     */
    private Map<Long, Long> computeShares(Requests.AddExpense req, long amountPaise, Map<Long, Member> groupMembers) {
        boolean hasExact = req.exactSplits() != null && !req.exactSplits().isEmpty();
        boolean hasEqual = req.splitBetween() != null && !req.splitBetween().isEmpty();
        if (hasExact && hasEqual) {
            throw new BadRequestException("Use either splitBetween or exactSplits, not both");
        }

        Map<Long, Long> shares = new TreeMap<>();
        if (hasExact) {
            long sum = 0;
            for (Map.Entry<Long, BigDecimal> e : req.exactSplits().entrySet()) {
                requireMember(groupMembers, e.getKey());
                long share = Money.toPaise(e.getValue());
                if (share < 0) throw new BadRequestException("Shares cannot be negative");
                shares.put(e.getKey(), share);
                sum += share;
            }
            if (sum != amountPaise) {
                throw new BadRequestException("exactSplits add up to " + Money.toRupees(sum)
                        + " but amount is " + Money.toRupees(amountPaise));
            }
            return shares;
        }

        List<Long> ids = hasEqual
                ? req.splitBetween().stream().distinct().sorted().toList()
                : groupMembers.keySet().stream().sorted().toList();
        if (ids.isEmpty()) throw new BadRequestException("Group has no members to split between");
        ids.forEach(id -> requireMember(groupMembers, id));

        long base = amountPaise / ids.size();
        long remainder = amountPaise % ids.size();
        for (int i = 0; i < ids.size(); i++) {
            shares.put(ids.get(i), base + (i < remainder ? 1 : 0));
        }
        return shares;
    }

    // ---------- balances ----------

    /**
     * net = paid for expenses - share of expenses + settlement money sent - settlement money received.
     * Positive: others owe this member. Negative: this member owes others. Always sums to zero.
     */
    @Transactional(readOnly = true)
    public Map<Long, Long> netBalances(Long groupId) {
        Map<Long, Long> net = new TreeMap<>();
        members.findByGroupIdOrderById(groupId).forEach(m -> net.put(m.getId(), 0L));

        expenses.totalPaidPerMember(groupId).forEach(t -> net.merge(t.memberId(), t.totalPaise(), Long::sum));
        splits.totalOwedPerMember(groupId).forEach(t -> net.merge(t.memberId(), -t.totalPaise(), Long::sum));
        settlements.totalSentPerMember(groupId).forEach(t -> net.merge(t.memberId(), t.totalPaise(), Long::sum));
        settlements.totalReceivedPerMember(groupId).forEach(t -> net.merge(t.memberId(), -t.totalPaise(), Long::sum));
        return net;
    }

    @Transactional(readOnly = true)
    public List<BalanceView> balances(Long groupId) {
        requireGroup(groupId);
        Map<Long, Member> groupMembers = memberMap(groupId);
        return netBalances(groupId).entrySet().stream()
                .map(e -> {
                    long v = e.getValue();
                    String status = v > 0 ? "gets back" : v < 0 ? "owes" : "settled";
                    return new BalanceView(e.getKey(), groupMembers.get(e.getKey()).getName(),
                            Money.toRupees(v), status);
                })
                .toList();
    }

    // ---------- helpers ----------

    Group requireGroup(Long groupId) {
        return groups.findById(groupId)
                .orElseThrow(() -> new NotFoundException("Group " + groupId + " not found"));
    }

    Map<Long, Member> memberMap(Long groupId) {
        return members.findByGroupIdOrderById(groupId).stream()
                .collect(Collectors.toMap(Member::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    private static void requireMember(Map<Long, Member> groupMembers, Long id) {
        if (!groupMembers.containsKey(id)) {
            throw new BadRequestException("Member " + id + " is not in this group");
        }
    }

    static MemberView view(Member m) {
        return new MemberView(m.getId(), m.getName());
    }
}
