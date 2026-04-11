package com.namazwaqt.live.model.quran;

import com.google.gson.annotations.SerializedName;

public class Ayah {
    @SerializedName("number")
    private int number;

    @SerializedName("text")
    private String text;

    @SerializedName("numberInSurah")
    private int numberInSurah;

    @SerializedName("juz")
    private int juz;

    @SerializedName("page")
    private int page;

    @SerializedName("sajda")
    private boolean sajda;

    public int getNumber() { return number; }
    public String getText() { return text; }
    public int getNumberInSurah() { return numberInSurah; }
    public int getJuz() { return juz; }
    public int getPage() { return page; }
    public boolean isSajda() { return sajda; }
}
