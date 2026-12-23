package com.gatepass.dto;

import com.gatepass.catalog.AirportCatalog;

public record AirportResponse(String code, String city, String name) {
    public static AirportResponse from(AirportCatalog.Airport a) {
        return new AirportResponse(a.code(), a.city(), a.name());
    }
}
