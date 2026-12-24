package com.astra.studio.access;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Plain file reading (Astra ships its files unlocked). */
public final class Vault {
   private Vault() {
   }

   public static InputStream wrap(InputStream raw) throws IOException {
      return raw;
   }

   public static InputStream open(Path p) throws IOException {
      return Files.newInputStream(p);
   }

   public static byte[] readAllBytes(Path p) throws IOException {
      return Files.readAllBytes(p);
   }

   public static String readString(Path p) throws IOException {
      return new String(readAllBytes(p), StandardCharsets.UTF_8);
   }

   public static BufferedReader reader(Path p) throws IOException {
      return new BufferedReader(new InputStreamReader(open(p), StandardCharsets.UTF_8));
   }
}
