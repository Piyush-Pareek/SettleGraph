package com.piyush.settlegraph.service;

import java.math.BigDecimal;

/** Converts between rupees (API) and paise (storage and maths). */
public final class Money {

    private Money() {
    }

    public static long toPaise(BigDecimal rupees) {
        try {
            return rupees.movePointRight(2).longValueExact();
        } catch (ArithmeticException e) {
            throw new BadRequestException("Amounts can have at most 2 decimal places: " + rupees);
        }
    }

    public static BigDecimal toRupees(long paise) {
        return BigDecimal.valueOf(paise, 2);
    }
}
