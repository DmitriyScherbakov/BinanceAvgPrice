package com.scherbakovdmitriy.binanceavgprice.web;

import com.scherbakovdmitriy.binanceavgprice.exception.NoPriceDataException;
import com.scherbakovdmitriy.binanceavgprice.web.dto.ApiErrorResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;


@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NoPriceDataException.class)
    public ResponseEntity<ApiErrorResponse> notFound(NoPriceDataException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiErrorResponse(ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(new ApiErrorResponse(ex.getMessage()));
    }

    
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> typeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = "???????? ???????? " + ex.getName() + ": ????? ISO-8601 UTC, ???????? 2026-01-01T10:00:00Z";
        return ResponseEntity.badRequest().body(new ApiErrorResponse(message));
    }
}

