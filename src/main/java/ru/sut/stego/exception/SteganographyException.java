package ru.sut.stego.exception;


public class SteganographyException extends Exception {


    public SteganographyException(String message) {
        super(message);
    }


    public SteganographyException(String message, Throwable cause) {
        super(message, cause);
    }
}