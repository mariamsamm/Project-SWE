package com.eventsapp.organizer.dto;

import com.eventsapp.organizer.model.Category;

public record CategoryResponse(Integer id, String name) {

    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName());
    }
}
