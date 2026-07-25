package com.example.cs_360assignmen_inv.data;

import java.util.ArrayList;
import java.util.List;

/**
 * InventorySort implements a custom MergeSort for stable O(n log n) sorting.
 * This satisfies the 'Algorithms & Data Structures' requirement for stable result ordering.
 */
public class InventorySort {

    /**
     * Sorts a list of InventoryItems by name using MergeSort.
     */
    public static List<InventoryItem> sortByName(List<InventoryItem> items) {
        if (items.size() <= 1) return items;

        int mid = items.size() / 2;
        List<InventoryItem> left = sortByName(new ArrayList<>(items.subList(0, mid)));
        List<InventoryItem> right = sortByName(new ArrayList<>(items.subList(mid, items.size())));

        return merge(left, right);
    }

    private static List<InventoryItem> merge(List<InventoryItem> left, List<InventoryItem> right) {
        List<InventoryItem> merged = new ArrayList<>();
        int i = 0, j = 0;

        while (i < left.size() && j < right.size()) {
            if (left.get(i).itemName.compareToIgnoreCase(right.get(j).itemName) <= 0) {
                merged.add(left.get(i));
                i++;
            } else {
                merged.add(right.get(j));
                j++;
            }
        }

        while (i < left.size()) merged.add(left.get(i++));
        while (j < right.size()) merged.add(right.get(j++));

        return merged;
    }
}
