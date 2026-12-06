package com.example.tpe.livraison.util;

public final class PricingUtil {

    private PricingUtil() {
    }

    public static String formatAr(double value) {
        return String.format("%,.0f Ar", value);
    }
}
