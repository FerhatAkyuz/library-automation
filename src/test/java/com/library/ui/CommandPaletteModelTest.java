package com.library.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CommandPaletteModelTest {

    private static final List<CommandPaletteModel.Item> ITEMS = List.of(
            new CommandPaletteModel.Item("nav:loans", "Ödünç / İade", "Ekrana git"),
            new CommandPaletteModel.Item("nav:catalog", "Katalog", "Ekrana git"),
            new CommandPaletteModel.Item("book:1", "Suç ve Ceza", "Dostoyevski"),
            new CommandPaletteModel.Item("book:2", "Ceza Hukuku", "Anonim"),
            new CommandPaletteModel.Item("theme", "Koyu temayı değiştir", ""));

    @Test
    void emptyQueryReturnsFirstItemsUpToLimit() {
        assertThat(CommandPaletteModel.filter(ITEMS, "  ", 2)).extracting(CommandPaletteModel.Item::id)
                .containsExactly("nav:loans", "nav:catalog");
        assertThat(CommandPaletteModel.filter(ITEMS, null, 10)).hasSize(5);
    }

    @Test
    void ranksPrefixBeforeWordStartBeforeContains() {
        List<CommandPaletteModel.Item> result = CommandPaletteModel.filter(ITEMS, "ceza", 10);

        assertThat(result).extracting(CommandPaletteModel.Item::id).containsExactly("book:2", "book:1");
    }

    @Test
    void matchesTurkishCapitalsAndSubtitle() {
        assertThat(CommandPaletteModel.filter(ITEMS, "ÖDÜNÇ", 5)).extracting(CommandPaletteModel.Item::id)
                .containsExactly("nav:loans");
        assertThat(CommandPaletteModel.filter(ITEMS, "dostoyevski", 5)).extracting(CommandPaletteModel.Item::id)
                .containsExactly("book:1");
    }

    @Test
    void noMatchGivesEmptyList() {
        assertThat(CommandPaletteModel.filter(ITEMS, "zzzz", 5)).isEmpty();
    }
}
