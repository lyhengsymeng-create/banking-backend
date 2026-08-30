package com.banking_backend.exception;

public class InvalidTransactionException extends  RuntimeException {
    public InvalidTransactionException( String message){
        super(message);
    }
}
