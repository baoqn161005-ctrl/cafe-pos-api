package com.cafepos.demo.exception;

// File: exception/ConflictException.java (mã 409 - ca đã đóng / món ngừng bán / mở trùng ca)
public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
