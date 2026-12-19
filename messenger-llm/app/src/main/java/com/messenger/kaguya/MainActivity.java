package com.messenger.kaguya;

import android.app.Activity;
import android.content.res.AssetFileDescriptor;
import android.os.Bundle;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public class MainActivity extends Activity {
  static final int PORT = 8179;
  WebView wv; Process srv; volatile boolean ready;
  final ExecutorService ex = Executors.newSingleThreadExecutor();

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    wv = new WebView(this);
    setContentView(wv);
    WebSettings s = wv.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
    wv.setWebChromeClient(new WebChromeClient());
    wv.addJavascriptInterface(new Bridge(), "Android");
    wv.loadUrl("file:///android_asset/www/index.html");
    new Thread(this::boot).start();
  }

  void js(final String c) { runOnUiThread(() -> wv.evaluateJavascript(c, null)); }

  boolean up() {
    try {
      HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:" + PORT + "/health").openConnection();
      c.setConnectTimeout(800); c.setReadTimeout(1500);
      return c.getResponseCode() == 200;
    } catch (Exception e) { return false; }
  }

  boolean alive(Process p) { try { p.exitValue(); return false; } catch (IllegalThreadStateException e) { return true; } }

  void boot() {
    try {
      if (!up()) {
        File m = new File(getFilesDir(), "model.gguf");
        long len;
        try (AssetFileDescriptor f = getAssets().openFd("model.gguf")) { len = f.getLength(); }
        if (!m.exists() || m.length() != len) {
          File t = new File(getFilesDir(), "model.tmp");
          try (InputStream in = getAssets().open("model.gguf"); OutputStream out = new FileOutputStream(t)) {
            byte[] buf = new byte[1 << 20]; long done = 0; int n, last = -1;
            while ((n = in.read(buf)) > 0) {
              out.write(buf, 0, n); done += n;
              int p = (int) (done * 100 / len);
              if (p != last && p % 5 == 0) { last = p; js("window.__st&&__st('Menyiapkan model " + p + "%')"); }
            }
          }
          t.renameTo(m);
        }
        String exe = getApplicationInfo().nativeLibraryDir + "/libllama_server.so";
        int th = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
        ProcessBuilder pb = new ProcessBuilder(exe, "-m", m.getAbsolutePath(), "--host", "127.0.0.1", "--port", "" + PORT, "-c", "2048", "-t", "" + th, "-np", "1");
        pb.redirectErrorStream(true);
        final Process p = pb.start();
        srv = p;
        new Thread(() -> {
          try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String l; while ((l = r.readLine()) != null) Log.d("llama", l);
          } catch (Exception e) { }
        }).start();
        js("window.__st&&__st('Memuat LLM…')");
        while (!up()) {
          if (!alive(p)) { js("window.__st&&__st('LLM gagal start')"); return; }
          Thread.sleep(1500);
        }
      }
      ready = true;
      js("window.__llmReady&&__llmReady()");
    } catch (Exception e) { Log.e("boot", "" + e); js("window.__st&&__st('LLM error')"); }
  }

  String post(String body) throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:" + PORT + "/v1/chat/completions").openConnection();
    c.setRequestMethod("POST"); c.setDoOutput(true);
    c.setRequestProperty("Content-Type", "application/json");
    c.setConnectTimeout(5000); c.setReadTimeout(300000);
    c.getOutputStream().write(body.getBytes("UTF-8"));
    BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
    StringBuilder sb = new StringBuilder(); String l;
    while ((l = r.readLine()) != null) sb.append(l);
    return new JSONObject(sb.toString()).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
  }

  class Bridge {
    @JavascriptInterface public boolean ready() { return ready; }
    @JavascriptInterface public void ask(final int id, final String body) {
      ex.execute(() -> {
        String out = "";
        try { out = post(body); } catch (Exception e) { Log.e("llm", "" + e); }
        js("window.__llm(" + id + "," + JSONObject.quote(out) + ")");
      });
    }
  }

  @Override public void onBackPressed() {
    wv.evaluateJavascript("(function(){var c=document.getElementById('chat');if(c&&!c.classList.contains('hide')){document.getElementById('bk').click();return 1}return 0})()", v -> { if (!"1".equals(v)) finish(); });
  }

  @Override protected void onDestroy() { if (srv != null) srv.destroy(); super.onDestroy(); }
}
