package com.astra;

import java.net.Socket;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Base64;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509ExtendedTrustManager;
import javax.net.ssl.X509TrustManager;

/**
 * PREPARED, OFF: HTTPS to Astra's own server with a self-signed certificate, trusted only by its pinned public key
 * (SHA-256 of the certificate's SubjectPublicKeyInfo, base64). No public domain or certificate authority needed.
 * Nothing uses this yet: Backend.URL stays http until PIN is filled in (tools/make_backend_tls.py prints it) and
 * the switch is turned on. Other hosts keep Java's normal certificate check.
 */
public final class BackendTls {
   /** Public key hash of the server's certificate. Empty = HTTPS not set up. */
   static final String PIN = "";

   private BackendTls() {
   }

   /** Off by default: only with a pin and -Dastra.backend.tls=true. */
   public static boolean enabled() {
      return !PIN.isEmpty() && Boolean.getBoolean("astra.backend.tls");
   }

   /** An SSLContext that accepts `host` only with the pinned key and every other host the normal way. */
   public static SSLContext context(String host, String pin) throws Exception {
      TrustManagerFactory f = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
      f.init((KeyStore)null);
      X509TrustManager normal = null;
      for (TrustManager tm : f.getTrustManagers()) {
         if (tm instanceof X509TrustManager x) {
            normal = x;
         }
      }

      SSLContext ctx = SSLContext.getInstance("TLS");
      ctx.init(null, new TrustManager[]{new Pinned(host, pin, (X509ExtendedTrustManager)normal)}, null);
      return ctx;
   }

   public static String pinOf(X509Certificate cert) throws Exception {
      return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(cert.getPublicKey().getEncoded()));
   }

   private static final class Pinned extends X509ExtendedTrustManager {
      private final String host;
      private final String pin;
      private final X509ExtendedTrustManager normal;

      Pinned(String host, String pin, X509ExtendedTrustManager normal) {
         this.host = host;
         this.pin = pin;
         this.normal = normal;
      }

      private boolean ours(String peer) {
         return peer != null && peer.equalsIgnoreCase(host);
      }

      private void pinned(X509Certificate[] chain) throws CertificateException {
         try {
            if (chain == null || chain.length == 0 || !MessageDigest.isEqual(pinOf(chain[0]).getBytes(), pin.getBytes())) {
               throw new CertificateException("Astra server certificate doesn't match the pinned key");
            }

            chain[0].checkValidity();
         } catch (CertificateException e) {
            throw e;
         } catch (Exception e) {
            throw new CertificateException(e);
         }
      }

      @Override
      public void checkServerTrusted(X509Certificate[] chain, String auth, SSLEngine engine) throws CertificateException {
         if (ours(engine == null ? null : engine.getPeerHost())) {
            pinned(chain);
         } else {
            normal.checkServerTrusted(chain, auth, engine);
         }
      }

      @Override
      public void checkServerTrusted(X509Certificate[] chain, String auth, Socket socket) throws CertificateException {
         String peer = socket instanceof javax.net.ssl.SSLSocket s && s.getHandshakeSession() != null ? s.getHandshakeSession().getPeerHost() : null;
         if (ours(peer)) {
            pinned(chain);
         } else {
            normal.checkServerTrusted(chain, auth, socket);
         }
      }

      @Override
      public void checkServerTrusted(X509Certificate[] chain, String auth) throws CertificateException {
         normal.checkServerTrusted(chain, auth);
      }

      @Override
      public void checkClientTrusted(X509Certificate[] chain, String auth, SSLEngine engine) throws CertificateException {
         normal.checkClientTrusted(chain, auth, engine);
      }

      @Override
      public void checkClientTrusted(X509Certificate[] chain, String auth, Socket socket) throws CertificateException {
         normal.checkClientTrusted(chain, auth, socket);
      }

      @Override
      public void checkClientTrusted(X509Certificate[] chain, String auth) throws CertificateException {
         normal.checkClientTrusted(chain, auth);
      }

      @Override
      public X509Certificate[] getAcceptedIssuers() {
         return normal.getAcceptedIssuers();
      }
   }
}
