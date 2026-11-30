package com.fitg.nutrition.exception;

public class FoodEntryNotFoundException extends RuntimeException{
    public FoodEntryNotFoundException () { super ("Food entry not found"); }
}


