package com.lcorp.android.util;

import android.content.Context;

import com.lcorp.android.R;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

public final class RequestText {
    private static final Locale APP_LOCALE = Locale.forLanguageTag("ru-RU");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", APP_LOCALE);

    private RequestText() {
    }

    public static int statusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "CREATED" -> R.string.status_created;
            case "APPROVED" -> R.string.status_approved;
            case "IN_TRANSIT" -> R.string.status_in_transit;
            case "DELIVERED" -> R.string.status_delivered;
            case "CANCELLED" -> R.string.status_cancelled;
            default -> R.string.unknown_value;
        };
    }

    public static int weightCategoryLabel(String category) {
        return switch (category == null ? "" : category) {
            case "LIGHT" -> R.string.weight_light;
            case "MEDIUM" -> R.string.weight_medium;
            case "HEAVY" -> R.string.weight_heavy;
            default -> R.string.unknown_value;
        };
    }

    public static String count(long count) {
        return NumberFormat.getIntegerInstance(APP_LOCALE).format(count);
    }

    public static String weight(Context context, BigDecimal value) {
        return value == null ? context.getString(R.string.unknown_value)
                : context.getString(R.string.weight_kg, number(value, 0, 3));
    }

    public static String price(Context context, BigDecimal value) {
        return value == null ? context.getString(R.string.unknown_value) : number(value, 2, 2);
    }

    public static String date(Context context, String value) {
        if (value == null) {
            return context.getString(R.string.unknown_value);
        }
        try {
            return DATE.format(LocalDateTime.parse(value));
        } catch (DateTimeParseException ignored) {
            return value;
        }
    }

    public static String eventTime(Context context, String value) {
        if (value == null) {
            return context.getString(R.string.unknown_value);
        }
        try {
            return DATE.withZone(ZoneId.systemDefault()).format(Instant.parse(value));
        } catch (DateTimeParseException ignored) {
            return value;
        }
    }

    private static String number(BigDecimal value, int minFraction, int maxFraction) {
        NumberFormat format = NumberFormat.getNumberInstance(APP_LOCALE);
        format.setMinimumFractionDigits(minFraction);
        format.setMaximumFractionDigits(maxFraction);
        return format.format(value);
    }
}
