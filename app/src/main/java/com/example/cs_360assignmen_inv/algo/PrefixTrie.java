package com.example.cs_360assignmen_inv.algo;

import com.example.cs_360assignmen_inv.InventoryItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * PrefixTrie implements a Trie (Prefix-Tree) for efficient O(k) searching.
 * This demonstrates advanced Algorithm & Data Structure implementation (Outcome 3).
 */
public class PrefixTrie {
    private final Node root;

    public PrefixTrie() {
        root = new Node();
    }

    /**
     * Inserts an item into the Trie based on its name.
     * Time Complexity: O(k) where k is the length of the itemName.
     */
    public void insert(String itemName, InventoryItem item) {
        if (itemName == null || itemName.isEmpty()) return;
        
        Node current = root;
        for (char ch : itemName.toLowerCase().toCharArray()) {
            current = current.children.computeIfAbsent(ch, c -> new Node());
        }
        current.items.add(item);
    }

    /**
     * Searches for all items matching a given prefix.
     * Time Complexity: O(k + m) where k is prefix length and m is results found.
     */
    public List<InventoryItem> search(String prefix) {
        List<InventoryItem> results = new ArrayList<>();
        if (prefix == null) return results;

        Node current = root;
        for (char ch : prefix.toLowerCase().toCharArray()) {
            current = current.children.get(ch);
            if (current == null) return results; // No match found
        }

        // Collect all items from this node and its descendants
        collectAll(current, results);
        return results;
    }

    private void collectAll(Node node, List<InventoryItem> results) {
        results.addAll(node.items);
        for (Node child : node.children.values()) {
            collectAll(child, results);
        }
    }

    public void clear() {
        root.children.clear();
        root.items.clear();
    }

    private static class Node {
        private final Map<Character, Node> children = new HashMap<>();
        private final List<InventoryItem> items = new ArrayList<>();
    }
}
