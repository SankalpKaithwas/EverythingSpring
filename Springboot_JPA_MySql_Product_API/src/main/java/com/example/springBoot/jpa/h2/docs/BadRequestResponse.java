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
@Target({ ElementType.METHOD })
@ApiResponses(value = {
		@ApiResponse(responseCode = "400", description = "Bad Request: validation "
				+ "failed, malformed body or invalid parameter", 
				content = @Content(schema = @Schema(implementation = ErrorResponse.class))) })
public @interface BadRequestResponse {

}
