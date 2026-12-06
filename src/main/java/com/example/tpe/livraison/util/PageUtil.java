package com.example.tpe.livraison.util;

public final class PageUtil {

    private PageUtil() {
    }

    public static int normalizePage(int page) {
        return Math.max(page, 0);
    }

    public static int normalizeSize(int size) {
        return Math.min(Math.max(size, 1), 1000);
    }

    public static int totalPages(long total, int size) {
        if (total == 0 || size <= 0) {
            return 0;
        }
        return (int) Math.ceil((double) total / size);
    }
}
