package com.schedule1.recomp;

import java.nio.file.*;
import java.util.zip.ZipFile;

public class SaveArchiveTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("backup");
        Path saves = root.resolve("Saves");
        Path slot = Files.createDirectories(saves.resolve("TempPlayer/SaveGame_1"));
        Path backup = root.resolve("previous.zip");
        Files.write(slot.resolve("Player.json"), new byte[]{42});
        SaveArchive.snapshot(saves.toFile(), backup.toFile());
        try (ZipFile file = new ZipFile(backup.toFile())) {
            assert file.getInputStream(file.getEntry("Saves/TempPlayer/SaveGame_1/Player.json")).read() == 42;
        }
        byte[] original = Files.readAllBytes(backup);
        Files.createSymbolicLink(slot.resolve("escape"), root);
        try {
            SaveArchive.snapshot(saves.toFile(), backup.toFile());
            throw new AssertionError();
        } catch (java.io.IOException expected) {}
        assert java.util.Arrays.equals(original, Files.readAllBytes(backup));
    }
}
