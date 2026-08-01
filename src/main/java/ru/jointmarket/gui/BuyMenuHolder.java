package ru.jointmarket.gui;

import java.util.UUID;

public final class BuyMenuHolder extends MenuHolder {
    private final UUID listingId;
    private final int amount;
    private final int returnPage;

    public BuyMenuHolder(UUID listingId, int amount, int returnPage) {
        this.listingId = listingId;
        this.amount = amount;
        this.returnPage = returnPage;
    }

    public UUID getListingId() {
        return listingId;
    }

    public int getAmount() {
        return amount;
    }

    public int getReturnPage() {
        return returnPage;
    }
}

