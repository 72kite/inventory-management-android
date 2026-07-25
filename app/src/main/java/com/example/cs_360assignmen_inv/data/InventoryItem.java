package com.example.cs_360assignmen_inv.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "inventory")
public class InventoryItem {
    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "item_name")
    public String itemName;

    @ColumnInfo(name = "quantity")
    public int quantity;

    @ColumnInfo(name = "sku")
    public String sku;

    @ColumnInfo(name = "description")
    public String description;

    @ColumnInfo(name = "category")
    public String category;

    @ColumnInfo(name = "min_stock")
    public int minStock;

    @ColumnInfo(name = "image_path")
    public String imagePath;

    public InventoryItem(String itemName, int quantity, String sku, String description, String category, int minStock, String imagePath) {
        this.itemName = itemName;
        this.quantity = quantity;
        this.sku = sku;
        this.description = description;
        this.category = category;
        this.minStock = minStock;
        this.imagePath = imagePath;
    }
}
