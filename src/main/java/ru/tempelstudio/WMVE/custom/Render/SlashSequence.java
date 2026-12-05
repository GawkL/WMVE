package ru.tempelstudio.WMVE.custom.Render;

import ru.tempelstudio.WMVE.custom.particles.SlashMark;

import java.util.ArrayList;
import java.util.List;

public class SlashSequence {
    private final List<SlashMark> marks = new ArrayList<>();

    public void add(SlashMark mark) {
        marks.add(mark);
    }

    public List<SlashMark> getMarks() {
        return marks;
    }

}
