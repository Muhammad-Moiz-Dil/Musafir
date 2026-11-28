package com.dto.response;

/**
 * A live-weather card. Polymorphic: a successful card or one of two error shapes.
 * (Jackson serializes the concrete record, so each variant keeps its own JSON fields.)
 */
public sealed interface WeatherCardView
        permits WeatherCardView.Card, WeatherCardView.DestinationError, WeatherCardView.LookupError {

    /** Current conditions. destinationId / city are null for cities that are not Tripify destinations. */
    record Card(Integer destinationId, String destinationName, String city,
                double temp, double feelsLike, int humidity, double windSpeed,
                String condition, String description, String icon, String iconUrl,
                boolean isAlert, boolean error) implements WeatherCardView {}

    /** Weather could not be fetched for a known destination. */
    record DestinationError(Integer destinationId, String destinationName, String city, boolean error)
            implements WeatherCardView {}

    /** Weather lookup by name failed. */
    record LookupError(String destinationName, boolean error) implements WeatherCardView {}
}
