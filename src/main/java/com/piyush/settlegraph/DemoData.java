package com.piyush.settlegraph;

import com.piyush.settlegraph.dto.Requests;
import com.piyush.settlegraph.service.LedgerService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** In the "demo" profile only: starts the live demo with one filled-in group so visitors see it working. */
@Component
@Profile("demo")
public class DemoData implements CommandLineRunner {

    private final LedgerService ledger;

    public DemoData(LedgerService ledger) {
        this.ledger = ledger;
    }

    @Override
    public void run(String... args) {
        Long trip = ledger.createGroup(new Requests.CreateGroup("Goa trip")).id();
        Long rahul = ledger.addMember(trip, new Requests.AddMember("Rahul")).id();
        Long amit = ledger.addMember(trip, new Requests.AddMember("Amit")).id();
        Long neha = ledger.addMember(trip, new Requests.AddMember("Neha")).id();
        Long priya = ledger.addMember(trip, new Requests.AddMember("Priya")).id();

        ledger.addExpense(trip, new Requests.AddExpense("Hotel", new BigDecimal("6000"), rahul, null, null));
        ledger.addExpense(trip, new Requests.AddExpense("Scooter rental", new BigDecimal("1600"), amit, null, null));
        ledger.addExpense(trip, new Requests.AddExpense("Dinner at the beach", new BigDecimal("2400"), neha, null, null));
        ledger.addExpense(trip, new Requests.AddExpense("Cab to airport", new BigDecimal("900"), priya,
                List.of(amit, neha, priya), null));
    }
}
