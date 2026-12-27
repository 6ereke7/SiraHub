package com.sirahub.model;

import java.util.List;

/** One page of a member's notifications. */
public class NotificationPage {

    private final List<Notification> items;
    private final int page;
    private final int pages;
    private final int total;

    public NotificationPage(List<Notification> items, int page, int pages, int total) {
        this.items = items;
        this.page = page;
        this.pages = pages;
        this.total = total;
    }

    public List<Notification> getItems() {
        return items;
    }

    public int getPage() {
        return page;
    }

    public int getPages() {
        return pages;
    }

    public int getTotal() {
        return total;
    }

    public boolean isUnread() {
        return items.stream().anyMatch(n -> !n.isRead());
    }
}
