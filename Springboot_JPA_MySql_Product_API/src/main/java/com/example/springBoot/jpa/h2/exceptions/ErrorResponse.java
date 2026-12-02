package com.example.springBoot.jpa.h2.exceptions;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse<T>(
	@JsonProperty("StatusCode")
    int statusCode,
    
    @JsonProperty("Message")
    String message,
    
    @JsonProperty("Errors")
	@Schema(description = "For 4xx Responses: the validation message "
			+ "is an Object that maps each invalid field name to a list of messages. And for "
			+ "other 4xx errors it is a text with the detail. Except for 401 and 403")
    T errors,
    
    @JsonProperty("Timestamp")
    LocalDateTime timestamp
) {
    // Convenient overloaded constructor for 404/500 (where there is no error map)
    public ErrorResponse(int statusCode, String message, LocalDateTime timestamp) {
        this(statusCode, message, null, timestamp);
    }
}
