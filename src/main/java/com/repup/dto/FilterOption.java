package com.repup.dto;

/** One choice in a filter drop-down: the slug goes in the URL, the name is shown. */
public record FilterOption(String slug, String name) {
}
