package com.example.cs_360assignmen_inv.algo;

import com.example.cs_360assignmen_inv.InventoryItem;

import java.util.ArrayList;
import java.util.Comparator;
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
            if (left.get(i).getName().compareToIgnoreCase(right.get(j).getName()) <= 0) {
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

    /** Sorts by quantity ascending (fewest units first) using the same MergeSort strategy. */
    public static List<InventoryItem> sortByQuantityAscending(List<InventoryItem> items) {
        return mergeSort(items, Comparator.comparingInt(InventoryItem::getQuantity));
    }

    /** Sorts by quantity descending (most units first). */
    public static List<InventoryItem> sortByQuantityDescending(List<InventoryItem> items) {
        return mergeSort(items, Comparator.comparingInt(InventoryItem::getQuantity).reversed());
    }

    /** Sorts by category, case-insensitively; items with no category sort first. */
    public static List<InventoryItem> sortByCategory(List<InventoryItem> items) {
        return mergeSort(items, Comparator.comparing(
                item -> item.getCategory() == null ? "" : item.getCategory().toLowerCase()));
    }

    /**
     * Generic MergeSort core backing the typed sort entry points above.
     * {@link #sortByName} keeps its own copy above rather than delegating here,
     * since it predates this generic core and existing tests target it directly.
     */
    private static <T> List<T> mergeSort(List<T> items, Comparator<T> comparator) {
        if (items.size() <= 1) return items;

        int mid = items.size() / 2;
        List<T> left = mergeSort(new ArrayList<>(items.subList(0, mid)), comparator);
        List<T> right = mergeSort(new ArrayList<>(items.subList(mid, items.size())), comparator);

        return merge(left, right, comparator);
    }

    private static <T> List<T> merge(List<T> left, List<T> right, Comparator<T> comparator) {
        List<T> merged = new ArrayList<>();
        int i = 0, j = 0;

        while (i < left.size() && j < right.size()) {
            if (comparator.compare(left.get(i), right.get(j)) <= 0) {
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
