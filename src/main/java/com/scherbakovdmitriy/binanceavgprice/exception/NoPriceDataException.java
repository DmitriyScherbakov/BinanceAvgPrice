package com.scherbakovdmitriy.binanceavgprice.exception;


public class NoPriceDataException extends RuntimeException {

    public NoPriceDataException(String message) {
        super(message);
    }
}

