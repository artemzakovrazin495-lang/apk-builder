package ru.karman.app;

import android.content.Context;
import android.webkit.CookieManager;
import android.webkit.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Запоминает каждый загруженный файл и отдаёт его из памяти телефона. */
class Offline extends WebViewClient {
    private final File dir;
    private final boolean cacheFirst;

    Offline(Context context, boolean cacheFirst) {
        this.dir = new File(context.getFilesDir(), "offline");
        this.cacheFirst = cacheFirst;
        dir.mkdirs();
    }

    @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) {
        return !r.getUrl().toString().startsWith("http");
    }

    @Override public WebResourceResponse shouldInterceptRequest(WebView w, WebResourceRequest r) {
        String url = r.getUrl().toString().split("#")[0];
        if (!r.getMethod().equals("GET") || !url.startsWith("http")) return null;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8));
            String key = new java.math.BigInteger(1, hash).toString(16);
            File body = new File(dir, key);
            File type = new File(dir, key + ".type");
            if (!cacheFirst || !type.exists()) {
                try {
                    download(url, r.getRequestHeaders(), body, type);
                } catch (IOException offline) {
                    if (!type.exists()) return null;
                }
            }
            if (!type.exists()) return null;
            List<String> meta = Files.readAllLines(type.toPath());
            String[] content = meta.get(0).split(";");
            String charset = null;
            for (String part : content) {
                if (part.trim().startsWith("charset=")) charset = part.trim().substring(8);
            }
            Map<String, String> headers = new HashMap<>();
            if (meta.size() > 1) headers.put("Access-Control-Allow-Origin", meta.get(1));
            return new WebResourceResponse(content[0].trim(), charset, 200, "OK", headers,
                    new FileInputStream(body));
        } catch (Exception e) {
            return null;
        }
    }

    private void download(String url, Map<String, String> request, File body, File type) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(30000);
        for (Map.Entry<String, String> h : request.entrySet()) {
            String k = h.getKey().toLowerCase(Locale.ROOT);
            if (!k.equals("range") && !k.equals("accept-encoding") && !k.startsWith("if-"))
                c.setRequestProperty(h.getKey(), h.getValue());
        }
        String cookie = CookieManager.getInstance().getCookie(url);
        if (cookie != null) c.setRequestProperty("Cookie", cookie);
        try {
            if (c.getResponseCode() != 200) return;
            File temp = File.createTempFile("part", null, dir);
            try (InputStream in = c.getInputStream()) {
                Files.copy(in, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.move(temp.toPath(), body.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } finally {
                temp.delete();
            }
            String mime = c.getContentType() == null ? "application/octet-stream" : c.getContentType();
            String cors = c.getHeaderField("Access-Control-Allow-Origin");
            Files.write(type.toPath(), (mime + "\n" + (cors == null ? "" : cors + "\n"))
                    .getBytes(StandardCharsets.UTF_8));
        } finally {
            c.disconnect();
        }
    }
}
