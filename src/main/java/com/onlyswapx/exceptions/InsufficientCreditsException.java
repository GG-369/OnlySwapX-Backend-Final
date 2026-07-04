package com.onlyswapx.exceptions;

public class InsufficientCreditsException extends RuntimeException {
    public InsufficientCreditsException(int required, int available) {
        super("Insufficient credits: required " + required + ", available " + available);
    }
}
