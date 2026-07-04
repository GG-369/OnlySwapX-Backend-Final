package com.onlyswapx.exchange.domain;

import org.springframework.context.ApplicationEvent;

public class ExchangeAcceptedEvent extends ApplicationEvent {
    private final ExchangeRequest exchange;

    public ExchangeAcceptedEvent(Object source, ExchangeRequest exchange) {
        super(source);
        this.exchange = exchange;
    }

    public ExchangeRequest getExchange() {
        return exchange;
    }
}
