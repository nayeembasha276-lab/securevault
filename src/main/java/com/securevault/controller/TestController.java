package com.securevault.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(
        name = "Testing",
        description = "APIs for testing JWT authentication"
)
@SecurityRequirement(name = "bearerAuth")
@RestController
public class TestController {

    @Operation(
            summary = "Test JWT authentication",
            description = "Verifies that the JWT authentication mechanism is working."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "JWT authentication is working"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid JWT token")
    })
    @GetMapping("/api/test")
    public String test() {
        return "JWT Authentication is working!";
    }
}