package com.dto.request;

/**
 * Body of POST /api/admin/destinations and PUT /api/admin/destinations/{id}.
 * Text values are trimmed. altitude / bestTime / budgetLevel follow patch semantics:
 * on update they change whenever the key is present (even as null), otherwise only
 * non-null values are applied. latitude / longitude ignore non-numeric input.
 */
public class AdminDestinationRequest {

    private String name, country, city, description, imageUrl, searchKeywords, altitude, bestTime, budgetLevel;
    private String latitude, longitude;
    private boolean altitudeSent, bestTimeSent, budgetLevelSent;

    public void setName(String v)           { name = v; }
    public void setCountry(String v)        { country = v; }
    public void setCity(String v)           { city = v; }
    public void setDescription(String v)    { description = v; }
    public void setImageUrl(String v)       { imageUrl = v; }
    public void setSearchKeywords(String v) { searchKeywords = v; }
    public void setLatitude(String v)       { latitude = v; }
    public void setLongitude(String v)      { longitude = v; }
    public void setAltitude(String v)       { altitude = v;    altitudeSent = true; }
    public void setBestTime(String v)       { bestTime = v;    bestTimeSent = true; }
    public void setBudgetLevel(String v)    { budgetLevel = v; budgetLevelSent = true; }

    public String name()           { return trim(name); }
    public String country()        { return trim(country); }
    public String city()           { return trim(city); }
    public String description()    { return trim(description); }
    public String imageUrl()       { return trim(imageUrl); }
    public String searchKeywords() { return trim(searchKeywords); }
    public String altitude()       { return trim(altitude); }
    public String bestTime()       { return trim(bestTime); }
    public String budgetLevel()    { return trim(budgetLevel); }
    public Double latitude()       { return number(latitude); }
    public Double longitude()      { return number(longitude); }
    public boolean altitudeSent()    { return altitudeSent; }
    public boolean bestTimeSent()    { return bestTimeSent; }
    public boolean budgetLevelSent() { return budgetLevelSent; }

    private static String trim(String v) { return v != null ? v.trim() : null; }
    private static Double number(String v) {
        if (v == null) return null;
        try { return Double.parseDouble(v); } catch (NumberFormatException e) { return null; }
    }
}
