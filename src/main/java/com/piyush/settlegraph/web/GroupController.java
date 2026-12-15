package com.piyush.settlegraph.web;

import com.piyush.settlegraph.dto.Requests;
import com.piyush.settlegraph.dto.Responses.*;
import com.piyush.settlegraph.service.LedgerService;
import com.piyush.settlegraph.service.SettlementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/groups")
public class GroupController {

    private final LedgerService ledger;
    private final SettlementService settlementService;

    public GroupController(LedgerService ledger, SettlementService settlementService) {
        this.ledger = ledger;
        this.settlementService = settlementService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupView createGroup(@Valid @RequestBody Requests.CreateGroup req) {
        return ledger.createGroup(req);
    }

    @GetMapping
    public List<GroupView> listGroups() {
        return ledger.listGroups();
    }

    @GetMapping("/{id}")
    public GroupView getGroup(@PathVariable Long id) {
        return ledger.getGroup(id);
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public MemberView addMember(@PathVariable Long id, @Valid @RequestBody Requests.AddMember req) {
        return ledger.addMember(id, req);
    }

    @PostMapping("/{id}/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseView addExpense(@PathVariable Long id, @Valid @RequestBody Requests.AddExpense req) {
        return ledger.addExpense(id, req);
    }

    @GetMapping("/{id}/expenses")
    public List<ExpenseView> listExpenses(@PathVariable Long id) {
        return ledger.listExpenses(id);
    }

    @GetMapping("/{id}/balances")
    public List<BalanceView> balances(@PathVariable Long id) {
        return ledger.balances(id);
    }

    /** Dry run: shows the payments the settle step would make, saves nothing. */
    @GetMapping("/{id}/settle/preview")
    public SettleView previewSettle(@PathVariable Long id) {
        return settlementService.preview(id);
    }

    @PostMapping("/{id}/settle")
    public SettleView settle(@PathVariable Long id) {
        return settlementService.settle(id);
    }
}
