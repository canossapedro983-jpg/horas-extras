package br.horasextras.app;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
  static final String URL_ONLINE = "https://canossapedro983-jpg.github.io/horas-extras/";
  static final String URL_OFFLINE = "file:///android_asset/offline.html";
  private WebView web;
  private ValueCallback<Uri[]> arquivoCb;
  private ConnectivityManager cm;
  private volatile boolean offline = false;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
    if (Build.VERSION.SDK_INT >= 21) getWindow().setStatusBarColor(0xFF1F6FEB);
    web = new WebView(this);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setDatabaseEnabled(true);
    s.setAllowFileAccess(true);
    s.setCacheMode(WebSettings.LOAD_NO_CACHE);
    CookieManager.getInstance().setAcceptCookie(true);
    web.addJavascriptInterface(new Ponte(), "Android");
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
        Uri u = req.getUrl();
        String url = u.toString();
        if (url.startsWith(URL_ONLINE) || url.startsWith("file:///android_asset/")) return false;
        // links externos (GitHub, e-mail etc.) abrem fora do app
        try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
        return true;
      }
      @Override public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
        if (req.isForMainFrame() && !offline) abrirOffline();
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (arquivoCb != null) arquivoCb.onReceiveValue(null);
        arquivoCb = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(Intent.createChooser(i, "Escolha o backup"), 1);
        return true;
      }
    });
    setContentView(web);
    if (!tratarRetornoLogin(getIntent())) { if (temInternet()) abrirOnline(); else abrirOffline(); }
  }

  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); tratarRetornoLogin(i); }

  // volta do login com Google: br.horasextras.app://login#access_token=...
  private boolean tratarRetornoLogin(Intent i) {
    Uri d = i == null ? null : i.getData();
    if (d == null || !"br.horasextras.app".equals(d.getScheme())) return false;
    String frag = d.getEncodedFragment(), q = d.getEncodedQuery();
    String url = URL_ONLINE + "?app=" + System.currentTimeMillis() + (q != null ? "&" + q : "") + (frag != null ? "#" + frag : "");
    offline = false; web.loadUrl(url);
    return true;
  }

  private boolean temInternet() {
    try {
      Network n = cm.getActiveNetwork();
      if (n == null) return false;
      NetworkCapabilities c = cm.getNetworkCapabilities(n);
      return c != null && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    } catch (Exception e) { return true; }
  }
  private void abrirOnline() { offline = false; web.loadUrl(URL_ONLINE + "?app=" + System.currentTimeMillis()); }
  private void abrirOffline() { offline = true; web.loadUrl(URL_OFFLINE); }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req == 1 && arquivoCb != null) {
      Uri[] r = null;
      if (res == RESULT_OK && data != null && data.getData() != null) r = new Uri[]{ data.getData() };
      arquivoCb.onReceiveValue(r);
      arquivoCb = null;
    }
  }

  @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

  @Override protected void onPause() { super.onPause(); try { CookieManager.getInstance().flush(); } catch (Exception e) { } }

  class Ponte {
    // sessão de login guardada no app (sobrevive a fechar o app)
    @JavascriptInterface public String versao() { return "1.3"; }
    @JavascriptInterface public String lerSessao(String k) { return getSharedPreferences("sessao", MODE_PRIVATE).getString(k, null); }
    @JavascriptInterface public void guardarSessao(String k, String v) { getSharedPreferences("sessao", MODE_PRIVATE).edit().putString(k, v).commit(); }
    @JavascriptInterface public void apagarSessao(String k) { getSharedPreferences("sessao", MODE_PRIVATE).edit().remove(k).commit(); }
    @JavascriptInterface public void abrirExterno(String url) {
      runOnUiThread(() -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) { } });
    }
    @JavascriptInterface public void tentarDeNovo() { runOnUiThread(() -> { if (temInternet()) abrirOnline(); else Toast.makeText(MainActivity.this, "Ainda sem internet", Toast.LENGTH_SHORT).show(); }); }

    @JavascriptInterface public boolean salvar(String nome, String texto) {
      String mime = nome.endsWith(".json") ? "application/json" : "text/csv";
      boolean ok = gravar(nome.replaceAll("[\\\\/:*?\"<>|]", "_"), texto.getBytes(StandardCharsets.UTF_8), mime);
      final String msg = ok ? "Salvo em Downloads: " + nome : "Não foi possível salvar";
      runOnUiThread(() -> Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show());
      return ok;
    }

    boolean gravar(String nome, byte[] bytes, String mime) {
      try {
        OutputStream out;
        if (Build.VERSION.SDK_INT >= 29) {
          ContentValues cv = new ContentValues();
          cv.put(MediaStore.Downloads.DISPLAY_NAME, nome);
          cv.put(MediaStore.Downloads.MIME_TYPE, mime);
          Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
          out = getContentResolver().openOutputStream(u);
        } else {
          File d = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
          out = new FileOutputStream(new File(d, nome));
        }
        out.write(bytes); out.close();
        return true;
      } catch (Exception e) { return false; }
    }
  }
}
