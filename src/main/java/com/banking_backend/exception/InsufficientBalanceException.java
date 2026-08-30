package com.banking_backend.exception;

public class InsufficientBalanceException extends  RuntimeException{
    public InsufficientBalanceException(String message){
        super(message);
    }
}
