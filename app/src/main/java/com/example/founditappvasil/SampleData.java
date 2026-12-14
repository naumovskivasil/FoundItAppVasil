package com.example.founditappvasil;

import java.util.ArrayList;
import java.util.List;

public class SampleData {
    private static final List<Item> ITEMS = new ArrayList<>();

    static{
        ITEMS.add(new Item( "Црн паричник",
                "Изгубено",
                "Центар, кај плоштад",
                "10.11.2026",
                "Мал кожен црн паричник",
                "071-333-333"));
        ITEMS.add(new Item("Клучеви со привезок",
                "Изгубено",
                "Градски парк",
                "17.11.2026",
                "Црвен привезок со два клуча.",
                "077-777-777"));
        ITEMS.add(new Item("Син ранец",
                "Најдено",
                "кај Хотел Карпош",
                "20.11.2026",
                "Најден син ранец со тетратки и лаптоп.",
                "070-733-333"));
        ITEMS.add(new Item("Очила за сонце",
                "Најдено",
                "Порта Влае",
                "14.11.2026",
                "Ray Ban машки очила за сонце.",
                "073-922-292"));
    }
    public static List<Item> getAllItems() {
        return new ArrayList<>(ITEMS);
    }

    public static List<Item> getItemsByCategory(String category) {
        if ("СИТЕ".equals(category)) return getAllItems();
        List<Item> filtered = new ArrayList<>();
        for (Item item : getAllItems()) {
            if (item.getCategory().equals(category)) {
                filtered.add(item);
            }
        }
        return filtered;
    }
    public static void addItem(Item item) {
        if (item != null) {
            ITEMS.add(0, item);
        }
    }
}
