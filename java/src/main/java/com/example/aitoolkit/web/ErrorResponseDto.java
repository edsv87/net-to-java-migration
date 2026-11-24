package com.example.aitoolkit.web;

/** The error format of the package endpoints: a short text and optional details (F-011). */
public record ErrorResponseDto(String error, String details) {}
