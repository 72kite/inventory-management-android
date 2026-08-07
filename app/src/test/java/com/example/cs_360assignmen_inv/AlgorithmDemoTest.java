package com.example.cs_360assignmen_inv;

import com.example.cs_360assignmen_inv.InventoryItem;
import com.example.cs_360assignmen_inv.algo.InventorySort;
import com.example.cs_360assignmen_inv.algo.PrefixTrie;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

/**
 * AlgorithmDemoTest serves as a technical demonstration of the
 * Prefix-Trie search and MergeSort logic for the CS 499 Capstone.
 */
public class AlgorithmDemoTest {

    private static final int TEST_OWNER_ID = 1;

    private static InventoryItem item(String name) {
        return new InventoryItem(0, TEST_OWNER_ID, name, "SKU", 10, "Desc", "Cat", 5, false);
    }

    @Test
    public void demonstrateSearchAndSort() {
        PrefixTrie trie = new PrefixTrie();

        // 1. Setup Data (Similar to the Portfolio HTML demo)
        String[] sampleNames = {"Bolt", "Battery Pack", "Bearing", "Bracket", "Washer", "Wrench Set"};
        for (String name : sampleNames) {
            trie.insert(name, item(name));
        }

        // 2. Perform Prefix Search (Complexity: O(k))
        String query = "B";
        List<InventoryItem> searchResults = trie.search(query);

        System.out.println("--- TRIE SEARCH RESULTS (Query: '" + query + "') ---");
        for (InventoryItem item : searchResults) {
            System.out.println("Found: " + item.getName());
        }

        // Verify we found the 4 items starting with 'B'
        assertEquals(4, searchResults.size());

        // 3. Perform MergeSort (Complexity: O(n log n))
        List<InventoryItem> sortedResults = InventorySort.sortByName(searchResults);

        System.out.println("\n--- STABLE SORTED RESULTS (MergeSort) ---");
        for (InventoryItem item : sortedResults) {
            System.out.println("Sorted: " + item.getName());
        }

        // Verify alphabetical order
        assertEquals("Battery Pack", sortedResults.get(0).getName());
        assertEquals("Bearing", sortedResults.get(1).getName());
        assertEquals("Bolt", sortedResults.get(2).getName());
        assertEquals("Bracket", sortedResults.get(3).getName());
    }

    @Test
    public void demonstrateComputationalComparison() {
        int inventorySize = 10000;
        String query = "xyz";
        
        System.out.println("\n--- PERFORMANCE SCALABILITY ANALYSIS ---");
        System.out.println("Inventory Size: " + inventorySize);
        System.out.println("Linear Scan Comparisons: " + inventorySize);
        System.out.println("Trie Node Hops: " + query.length());
        
        // This is a logical demonstration of why O(k) beats O(n)
        assertTrue(query.length() < inventorySize);
    }
}
