package com.sirahub.model;

import java.util.List;

/** One page of the updates a member can read: their own and those of their connections. */
public class PostPage {

    private final List<Post> posts;
    private final int page;
    private final int pages;
    private final int total;

    public PostPage(List<Post> posts, int page, int pages, int total) {
        this.posts = posts;
        this.page = page;
        this.pages = pages;
        this.total = total;
    }

    public List<Post> getPosts() {
        return posts;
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
}
