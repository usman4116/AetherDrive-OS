package os.aether;

import android.content.Context;
import android.security.KeyChain;
import java.io.*;
import java.net.Socket;
import java.security.*;
import java.security.cert.*;
import javax.net.ssl.*;

/** Session-scoped Android KeyChain identity. Only the selected projection CA is trusted. */
final class Identity extends X509ExtendedKeyManager {
  private final String name;
  private final X509Certificate[] chain;
  private final PrivateKey key;

  Identity(Context c, String alias) throws Exception {
    name = alias;
    chain = KeyChain.getCertificateChain(c, alias);
    key = KeyChain.getPrivateKey(c, alias);
    if (chain == null || chain.length == 0 || key == null) throw new GeneralSecurityException();
    for (X509Certificate cert : chain) cert.checkValidity();
  }

  SSLContext create(byte[] bytes) throws Exception {
    X509Certificate authority =
        (X509Certificate)
            CertificateFactory.getInstance("X.509")
                .generateCertificate(new ByteArrayInputStream(bytes));
    authority.checkValidity();
    if (authority.getBasicConstraints() < 0)
      throw new GeneralSecurityException("Projection CA required");
    KeyStore store = KeyStore.getInstance(KeyStore.getDefaultType());
    store.load(null, null);
    store.setCertificateEntry("projection", authority);
    TrustManagerFactory trust =
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
    trust.init(store);
    SSLContext tls = SSLContext.getInstance("TLSv1.2");
    tls.init(new KeyManager[] {this}, trust.getTrustManagers(), null);
    return tls;
  }

  public String[] getClientAliases(String type, Principal[] issuers) {
    if (!key.getAlgorithm().equalsIgnoreCase(type)) return null;
    if (issuers == null || issuers.length == 0) return new String[] {name};
    for (Principal p : issuers)
      for (X509Certificate c : chain)
        if (c.getIssuerX500Principal().equals(p)) return new String[] {name};
    return null;
  }

  public String chooseClientAlias(String[] types, Principal[] issuers, Socket socket) {
    if (types != null)
      for (String type : types) if (getClientAliases(type, issuers) != null) return name;
    return null;
  }

  public String chooseEngineClientAlias(String[] t, Principal[] p, SSLEngine e) {
    return chooseClientAlias(t, p, null);
  }

  public String[] getServerAliases(String t, Principal[] p) {
    return null;
  }

  public String chooseServerAlias(String t, Principal[] p, Socket s) {
    return null;
  }

  public PrivateKey getPrivateKey(String alias) {
    return name.equals(alias) ? key : null;
  }

  public X509Certificate[] getCertificateChain(String alias) {
    return name.equals(alias) ? chain.clone() : null;
  }
}
