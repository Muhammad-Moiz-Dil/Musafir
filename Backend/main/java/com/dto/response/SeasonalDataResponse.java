package com.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** {"destination": "...", "months": [...]} — destination is omitted on the admin endpoint. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SeasonalDataResponse(String destination, List<SeasonalMonthResponse> months) {}
