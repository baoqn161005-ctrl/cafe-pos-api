package com.cafepos.demo.exception;

// File: exception/BadRequestException.java (mã 400 - nhập sai / vô lý)
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) { super(message); }
}
