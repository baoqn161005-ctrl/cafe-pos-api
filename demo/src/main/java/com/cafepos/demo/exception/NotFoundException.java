package com.cafepos.demo.exception;

// File: exception/NotFoundException.java (mã 404 - không tìm thấy)
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) { super(message); }
}
