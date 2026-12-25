package com.schedule1.recomp;

import java.io.*;
import java.nio.file.*;
import java.util.zip.*;

final class SaveArchive {
    static void write(File saves, OutputStream output) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(output))) {
            if (!saves.isDirectory()) throw new FileNotFoundException();
            append(saves, "Saves/", zip);
        }
    }

    private static void append(File dir, String prefix, ZipOutputStream zip) throws IOException {
        File[] children = dir.listFiles();
        if (children == null) throw new IOException();
        for (File file : children) {
            if (Files.isSymbolicLink(file.toPath())) throw new IOException();
            String path = prefix + file.getName();
            if (file.isDirectory()) append(file, path + "/", zip);
            else if (file.isFile()) {
                zip.putNextEntry(new ZipEntry(path));
                Files.copy(file.toPath(), zip);
                zip.closeEntry();
            }
        }
    }

    static void snapshot(File saves, File target) throws IOException {
        if (!saves.exists()) return;
        File temp = File.createTempFile("snapshot", ".part", target.getParentFile());
        try {
            write(saves, new FileOutputStream(temp));
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { temp.delete(); }
    }
}
