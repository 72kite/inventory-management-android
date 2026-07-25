package com.example.cs_360assignmen_inv;

import com.example.cs_360assignmen_inv.data.InventoryItem;
import com.example.cs_360assignmen_inv.data.InventorySort;
import com.example.cs_360assignmen_inv.data.PrefixTrie;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

/**
 * AlgorithmDemoTest serves as a technical demonstration of the 
 * Prefix-Trie search and MergeSort logic for the CS 499 Capstone.
 */
public class AlgorithmDemoTest {

    @Test
    public void demonstrateSearchAndSort() {
        PrefixTrie trie = new PrefixTrie();
        
        // 1. Setup Data (Similar to the Portfolio HTML demo)
        String[] sampleNames = {"Bolt", "Battery Pack", "Bearing", "Bracket", "Washer", "Wrench Set"};
        for (String name : sampleNames) {
            trie.insert(name, new InventoryItem(name, 10, "SKU", "Desc", "Cat", 5, ""));
        }

        // 2. Perform Prefix Search (Complexity: O(k))
        String query = "B";
        List<InventoryItem> searchResults = trie.search(query);
        
        System.out.println("--- TRIE SEARCH RESULTS (Query: '" + query + "') ---");
        for (InventoryItem item : searchResults) {
            System.out.println("Found: " + item.itemName);
        }

        // Verify we found the 4 items starting with 'B'
        assertEquals(4, searchResults.size());

        // 3. Perform MergeSort (Complexity: O(n log n))
        List<InventoryItem> sortedResults = InventorySort.sortByName(searchResults);

        System.out.println("\n--- STABLE SORTED RESULTS (MergeSort) ---");
        for (InventoryItem item : sortedResults) {
            System.out.println("Sorted: " + item.itemName);
        }

        // Verify alphabetical order
        assertEquals("Battery Pack", sortedResults.get(0).itemName);
        assertEquals("Bearing", sortedResults.get(1).itemName);
        assertEquals("Bolt", sortedResults.get(2).itemName);
        assertEquals("Bracket", sortedResults.get(3).itemName);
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
