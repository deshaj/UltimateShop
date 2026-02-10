package com.ultimateshops.models;

import com.ultimateshops.enums.ItemType;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class ShopItem {
    private int slot;
    private ItemType type;
    private String material;
    private int amount = 1;
    private String name;
    private List<String> lore = new ArrayList<>();
    private String sectionId;
    private List<String> commands = new ArrayList<>();
    private double buyPrice = -1;
    private double sellPrice = -1;
}