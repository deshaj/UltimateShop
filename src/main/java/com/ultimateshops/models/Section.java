package com.ultimateshops.models;

import lombok.Data;
import java.util.HashMap;
import java.util.Map;

@Data
public class Section {
    private String id;
    private String shopId;
    private String title;
    private int size;
    private boolean oneTime;
    private boolean backButtonEnabled;
    private int backButtonSlot;
    private Map<Integer, ShopItem> items = new HashMap<>();
}