package com.ultimateshops.models;

import lombok.Data;
import java.util.List;

@Data
public class Shop {
    private String id;
    private String displayName;
    private String inventoryId;
    private int size;
    private List<String> commands;
}