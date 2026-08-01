package ru.jointmarket.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MyMenuHolder extends MenuHolder {
    private final int page;
    private final Map<Integer, UUID> listingIds = new HashMap<>();

    public MyMenuHolder(int page) {
        this.page = page;
    }

    public int getPage() {
        return page;
    }

    public Map<Integer, UUID> getListingIds() {
        return listingIds;
    }
}

