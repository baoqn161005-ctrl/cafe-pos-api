package com.cafepos.demo.exception;

// File: exception/ForbiddenException.java (mã 403 - sai quyền thao tác)
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}
