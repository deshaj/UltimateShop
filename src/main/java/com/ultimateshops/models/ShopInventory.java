package com.ultimateshops.models;

import lombok.Data;
import java.util.HashMap;
import java.util.Map;

@Data
public class ShopInventory {
    private String id;
    private String title;
    private int size;
    private Map<Integer, ShopItem> items = new HashMap<>();
}