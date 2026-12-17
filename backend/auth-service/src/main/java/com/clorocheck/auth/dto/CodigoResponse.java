package com.clorocheck.auth.dto;

/** expiraEn is the expiration timestamp in epoch milliseconds. */
public record CodigoResponse(String codigo, long expiraEn) {
}
