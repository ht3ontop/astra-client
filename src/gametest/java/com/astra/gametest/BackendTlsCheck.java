package com.astra.gametest;

import com.astra.BackendTls;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Plain-Java check for the prepared pinned HTTPS (run by tools/test_backend_tls.py): args port, pin. */
public final class BackendTlsCheck {
   private BackendTlsCheck() {
   }

   public static void main(String[] args) throws Exception {
      int port = Integer.parseInt(args[0]);
      String pin = args[1];
      boolean ok = get(port, pin) == 200;
      System.out.println("[astra-test] tls right pin: " + (ok ? "PASS" : "FAIL"));
      boolean refused;
      try {
         get(port, "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=");
         refused = false;
      } catch (Exception e) {
         refused = true;
      }

      System.out.println("[astra-test] tls wrong pin refused: " + (refused ? "PASS" : "FAIL"));
      System.out.println("[astra-test] tls switch off by default: " + (!BackendTls.enabled() ? "PASS" : "FAIL"));
      System.exit(ok && refused && !BackendTls.enabled() ? 0 : 1);
   }

   private static int get(int port, String pin) throws Exception {
      HttpClient c = HttpClient.newBuilder().sslContext(BackendTls.context("127.0.0.1", pin)).connectTimeout(Duration.ofSeconds(5)).build();
      return c.send(HttpRequest.newBuilder(URI.create("https://127.0.0.1:" + port + "/api/versions")).build(), HttpResponse.BodyHandlers.ofString()).statusCode();
   }
}
