package com.example.springBoot.jpa.h2.docs;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.example.springBoot.jpa.h2.exceptions.ErrorResponse;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.TYPE, ElementType.METHOD })
@ApiResponses(value = {
		@ApiResponse(responseCode = "401", description = "Authentication Required", 
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
		@ApiResponse(responseCode = "500", description = "Internal Server Error", 
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))) })
public @interface CommonErrorResponses {

}

/**
 Springdoc builds the default success response (the 200 and its schema, taken from the return type) 
 only when the method has no 'explicit responses'.
 A class-level @ApiResponses counts as 'explicit responses' for every method, so 
 the defaults are dropped.
*/
