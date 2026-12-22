package com.fitg.activity.exception;

public class ActivityNotFoundException extends RuntimeException{

    public ActivityNotFoundException() {
         super ("Activity Not found");
    }
}
