package com.stump.songcraft_instruments.particle;

public class ColorSet {

    private String name;
    private int[] colors;

    public ColorSet() {}
    public ColorSet(String name, int[] colors) {
        this.name = name;
        this.colors = colors;
    }

    public String getName() {
        return name;
    }

    public int[] getColors() {
        return colors;
    }
}