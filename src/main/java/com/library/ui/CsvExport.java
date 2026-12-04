package com.library.ui;

import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

/**
 * Tablo içeriğini kullanıcının seçtiği dosyaya CSV olarak kaydeder (UTF-8, BOM'lu; Excel Türkçe
 * karakterleri doğru gösterir).
 */
final class CsvExport {

    private static final String BOM = "﻿";

    private CsvExport() {
    }

    static void save(Window owner, String baseName, List<String> headers, List<List<String>> rows) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("CSV olarak kaydet");
        chooser.setInitialFileName(baseName + "-" + LocalDate.now() + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV dosyası (*.csv)", "*.csv"));
        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return;
        }
        try {
            Files.writeString(file.toPath(), BOM + CsvWriter.toCsv(headers, rows), StandardCharsets.UTF_8);
            Toast.show(owner.getScene(), rows.size() + " satır kaydedildi: " + file.getName());
        } catch (IOException e) {
            Dialogs.error("Dosya kaydedilemedi: " + e.getMessage());
        }
    }
}
