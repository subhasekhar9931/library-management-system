package com.library.service;

/** Snapshot of how many copies of a title exist and what state they are in. */
public record InventorySummary(String isbn, String title, long total, long available, long borrowed,
                               long reserved, long inTransit) {
}
