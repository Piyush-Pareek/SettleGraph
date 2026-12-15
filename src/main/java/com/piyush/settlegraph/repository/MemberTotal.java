package com.piyush.settlegraph.repository;

/** Projection row for "sum of paise per member" aggregate queries. */
public record MemberTotal(Long memberId, Long totalPaise) {
}
