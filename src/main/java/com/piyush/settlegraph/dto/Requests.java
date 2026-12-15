package com.piyush.settlegraph.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Request bodies for the REST API. */
public final class Requests {

    private Requests() {
    }

    public record CreateGroup(@NotBlank @Size(max = 100) String name) {
    }

    public record AddMember(@NotBlank @Size(max = 100) String name) {
    }

    /**
     * Add an expense. Use one of:
     * <ul>
     *   <li>{@code splitBetween}: member ids to split equally (leave out both fields = all members)</li>
     *   <li>{@code exactSplits}: memberId -> exact share; shares must add up to {@code amount}</li>
     * </ul>
     */
    public record AddExpense(
            @NotBlank @Size(max = 200) String description,
            @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @NotNull Long paidBy,
            List<Long> splitBetween,
            Map<Long, BigDecimal> exactSplits) {
    }
}
