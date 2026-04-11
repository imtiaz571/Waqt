package com.namazwaqt.live.model.quran;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class Surah {
    @SerializedName("number")
    private int number;

    @SerializedName("name")
    private String name;

    @SerializedName("englishName")
    private String englishName;

    @SerializedName("englishNameTranslation")
    private String englishNameTranslation;

    @SerializedName("numberOfAyahs")
    private int numberOfAyahs;

    @SerializedName("revelationType")
    private String revelationType;

    @SerializedName("ayahs")
    private List<Ayah> ayahs;

    public int getNumber() { return number; }
    public String getName() { return name; }
    public String getEnglishName() { return englishName; }
    public String getEnglishNameTranslation() { return englishNameTranslation; }
    public int getNumberOfAyahs() { return numberOfAyahs; }
    public String getRevelationType() { return revelationType; }
    public List<Ayah> getAyahs() { return ayahs; }
}
