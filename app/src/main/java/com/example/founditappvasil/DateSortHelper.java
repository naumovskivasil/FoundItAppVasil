package com.example.founditappvasil;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DateSortHelper {

    public enum Order {
        DESC,
        ASC
    }

    private static final String[] DATE_FORMATS = {
            "dd/MM/yyyy",
            "d/M/yyyy",
            "dd.MM.yyyy",
            "d.M.yyyy",
            "dd-MM-yyyy",
            "d-M-yyyy",
            "yyyy-MM-dd",
            "yyyy/MM/dd"
    };

    private DateSortHelper() {
    }

    public static void sortByDate(List<Item> items, Order order) {
        if (items == null || items.size() <= 1) return;

        final boolean ascending = (order == Order.ASC);
        items.sort((a, b) -> {
            Long da = parseDateMillis(a != null ? a.getDate() : null);
            Long db = parseDateMillis(b != null ? b.getDate() : null);

            int cmp;
            if (da != null && db != null) {
                cmp = Long.compare(da, db);
            } else if (da != null) {
                cmp = 1;
            } else if (db != null) {
                cmp = -1;
            } else {
                String sa = (a != null && a.getDate() != null) ? a.getDate().trim() : "";
                String sb = (b != null && b.getDate() != null) ? b.getDate().trim() : "";
                cmp = sa.compareToIgnoreCase(sb);
            }

            if (cmp == 0) {
                long idA = a != null ? a.getId() : 0L;
                long idB = b != null ? b.getId() : 0L;
                cmp = Long.compare(idA, idB);
            }

            return ascending ? cmp : -cmp;
        });
    }

    private static Long parseDateMillis(String rawDate) {
        if (rawDate == null) return null;
        String clean = rawDate.trim();
        if (clean.isEmpty()) return null;

        String firstToken = clean.split("\\s+")[0].trim();

        for (String pattern : DATE_FORMATS) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.ROOT);
                sdf.setLenient(false);
                Date parsed = sdf.parse(firstToken);
                if (parsed != null) {
                    return parsed.getTime();
                }
            } catch (ParseException ignored) {
            }
        }
        return null;
    }
}