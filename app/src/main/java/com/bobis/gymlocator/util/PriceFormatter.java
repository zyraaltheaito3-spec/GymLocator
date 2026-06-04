package com.bobis.gymlocator.util;

import java.text.NumberFormat;
import java.util.Locale;

public final class PriceFormatter {
    private static final NumberFormat PHP = NumberFormat.getNumberInstance(new Locale("en", "PH"));

    public static String peso(double amount) {
        if (amount <= 0) return "—";
        return "₱" + PHP.format(Math.round(amount));
    }

    private PriceFormatter() {}
}
