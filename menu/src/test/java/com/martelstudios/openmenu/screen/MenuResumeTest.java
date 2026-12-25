package com.martelstudios.openmenu.screen;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MenuResumeTest {

    private final List<String> opened = new ArrayList<>();

    private List<String> resume(String last, boolean allowed) {
        opened.clear();
        MenuLauncher.resume(last, tab -> allowed && opened.add(tab), () -> opened.add("the menu"));
        return opened;
    }

    @Test
    void reopensTheLastTab() {
        assertEquals(List.of("openquests:journal"), resume("openquests:journal", true));
    }

    @Test
    void fallsBackOnTheMenu() {
        assertEquals(List.of("the menu"), resume(null, true));
        assertEquals(List.of("the menu"), resume(MenuMemory.MENU, true));
        assertEquals(List.of("the menu"), resume("openquests:journal", false));
    }
}
