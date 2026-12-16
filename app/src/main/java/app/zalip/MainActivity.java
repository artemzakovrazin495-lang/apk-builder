package app.zalip;
import android.app.Activity;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.WindowManager;
import android.webkit.*;
import java.io.OutputStream;

public class MainActivity extends Activity {
  Uri uri; OutputStream out;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    WebView w = new WebView(this);
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setMediaPlaybackRequiresUserGesture(false);
    w.setWebChromeClient(new WebChromeClient());
    w.addJavascriptInterface(this, "Android");
    setContentView(w);
    w.loadUrl("file:///android_asset/index.html");
  }
  @JavascriptInterface public boolean start(String name, String mime) {
    try {
      ContentValues v = new ContentValues();
      v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
      v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
      v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/Zalipalki");
      uri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
      out = getContentResolver().openOutputStream(uri);
      return true;
    } catch (Exception e) { return false; }
  }
  @JavascriptInterface public boolean chunk(String s) {
    try { out.write(Base64.decode(s, Base64.DEFAULT)); return true; } catch (Exception e) { return false; }
  }
  @JavascriptInterface public boolean finishFile() {
    try { out.close(); return true; } catch (Exception e) { return false; }
  }
}
