package shop.photosaver;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int MAX_IMAGES = 150;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final LinkedHashMap<String, Boolean> photos = new LinkedHashMap<>();
    private EditText linkInput;
    private WebView webView;
    private LinearLayout rows;
    private TextView status;
    private ProgressBar progress;
    private Button downloadButton;
    private String currentPage = "";
    private boolean renderingRows = false;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        configureWebView();
        acceptSharedLink(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        acceptSharedLink(intent);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        if (webView != null) webView.destroy();
        super.onDestroy();
    }

    private void buildUi() {
        int pad = dp(14);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, dp(10), pad, dp(8));
        root.setBackgroundColor(0xFFF6F7F9);

        TextView heading = new TextView(this);
        heading.setText("TikTok Shop · 저장할 상품 사진");
        heading.setTextSize(21);
        heading.setTextColor(0xFF17191D);
        heading.setTypeface(null, 1);
        root.addView(heading, new LinearLayout.LayoutParams(-1, -2));

        TextView note = new TextView(this);
        note.setText("상품 링크를 붙여넣거나 TikTok에서 공유하세요. 페이지를 아래로 내려 사진을 불러온 뒤 스캔합니다.");
        note.setTextSize(13);
        note.setTextColor(0xFF555B66);
        note.setPadding(0, dp(5), 0, dp(8));
        root.addView(note);

        linkInput = new EditText(this);
        linkInput.setSingleLine(true);
        linkInput.setTextSize(14);
        linkInput.setHint("https://www.tiktok.com/...");
        linkInput.setInputType( Uri.parse("https://example.com").getScheme() == null ? 1 : 17);
        root.addView(linkInput, new LinearLayout.LayoutParams(-1, dp(48)));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button open = new Button(this);
        open.setText("링크 열기");
        open.setOnClickListener(v -> openLink());
        actions.addView(open, new LinearLayout.LayoutParams(0, dp(46), 1));

        Button scan = new Button(this);
        scan.setText("사진 스캔");
        scan.setOnClickListener(v -> scanPage());
        LinearLayout.LayoutParams scanLp = new LinearLayout.LayoutParams(0, dp(46), 1);
        scanLp.leftMargin = dp(8);
        actions.addView(scan, scanLp);
        root.addView(actions);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));

        webView = new WebView(this);
        webView.setBackgroundColor(0xFFE8EAED);
        LinearLayout.LayoutParams webLp = new LinearLayout.LayoutParams(-1, dp(270));
        webLp.topMargin = dp(6);
        root.addView(webView, webLp);

        LinearLayout listHeader = new LinearLayout(this);
        listHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView listTitle = new TextView(this);
        listTitle.setText("찾은 사진");
        listTitle.setTextSize(17);
        listTitle.setTextColor(0xFF17191D);
        listTitle.setTypeface(null, 1);
        listHeader.addView(listTitle, new LinearLayout.LayoutParams(0, -2, 1));

        Button allButton = new Button(this);
        allButton.setText("전체 선택");
        allButton.setOnClickListener(v -> setAllSelected(true));
        listHeader.addView(allButton);
        root.addView(listHeader, new LinearLayout.LayoutParams(-1, dp(48)));

        status = new TextView(this);
        status.setText("TikTok 상품 링크를 열면 사진 후보가 여기에 표시됩니다.");
        status.setTextSize(12);
        status.setTextColor(0xFF626874);
        root.addView(status, new LinearLayout.LayoutParams(-1, -2));

        ScrollView listScroll = new ScrollView(this);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        listScroll.addView(rows);
        root.addView(listScroll, new LinearLayout.LayoutParams(-1, 0, 1));

        downloadButton = new Button(this);
        downloadButton.setText("선택한 사진 저장");
        downloadButton.setEnabled(false);
        downloadButton.setOnClickListener(v -> downloadSelected());
        root.addView(downloadButton, new LinearLayout.LayoutParams(-1, dp(50)));

        setContentView(root);
    }

    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setUserAgentString(settings.getUserAgentString()
                + " Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36");
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);
        webView.addJavascriptInterface(new PageBridge(), "PhotoBridge");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                currentPage = url;
                progress.setVisibility(View.VISIBLE);
                status.setText("페이지를 여는 중입니다. TikTok 로그인 또는 CAPTCHA가 나오면 직접 완료하세요.");
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                currentPage = url;
                progress.setVisibility(View.GONE);
                status.setText("페이지에서 사진을 불러오세요. 아래로 스크롤한 뒤 ‘사진 스캔’을 누르세요.");
                injectScanner();
            }
        });
    }

    private void acceptSharedLink(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
        CharSequence text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (text == null) text = intent.getStringExtra(Intent.EXTRA_TITLE);
        if (text != null) {
            String value = text.toString().trim();
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("https?://[^\\s]+").matcher(value);
            if (matcher.find()) value = matcher.group();
            linkInput.setText(value);
            openLink();
        }
    }

    private void openLink() {
        String value = linkInput.getText().toString().trim();
        Uri uri = Uri.parse(value);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || !(host.equals("tiktok.com") || host.endsWith(".tiktok.com"))) {
            status.setText("TikTok 링크를 입력하세요. 예: https://www.tiktok.com/...");
            return;
        }
        photos.clear();
        rows.removeAllViews();
        downloadButton.setEnabled(false);
        currentPage = value;
        webView.loadUrl(value);
    }

    private void scanPage() {
        if (currentPage.isEmpty()) {
            status.setText("먼저 TikTok 상품 링크를 여세요.");
            return;
        }
        injectScanner();
        status.setText("사진 후보를 스캔하고 있습니다… 페이지를 스크롤해 추가 사진을 불러오세요.");
    }

    private void injectScanner() {
        if (webView == null) return;
        String js = "(function(){"
                + "try{"
                + "var add=function(out,v){if(!v)return;v=String(v).trim();"
                + "if(v.startsWith('//'))v=location.protocol+v;"
                + "if(/^https?:\\/\\//i.test(v)&&!v.startsWith('data:'))out.add(v);};"
                + "var scan=function(){var out=new Set();"
                + "document.querySelectorAll('img').forEach(function(i){"
                + "add(out,i.currentSrc);add(out,i.src);add(out,i.getAttribute('data-src'));"
                + "var ss=i.getAttribute('srcset');if(ss)ss.split(',').forEach(function(x){add(out,x.trim().split(/\\s+/)[0]);});"
                + "});"
                + "document.querySelectorAll('meta[property=\"og:image\"],meta[name=\"twitter:image\"]').forEach(function(m){add(out,m.content);});"
                + "document.querySelectorAll('[style*=\"url(\"]').forEach(function(e){"
                + "var s=e.getAttribute('style')||'';var m=s.match(/url\\([\\\"']?([^\\\"')]+)[\\\"']?\\)/);if(m)add(out,m[1]);});"
                + "var arr=Array.from(out).slice(0," + MAX_IMAGES + ");"
                + "if(window.PhotoBridge)window.PhotoBridge.onImages(JSON.stringify(arr));};"
                + "scan();if(!window.__photoSaverObserver){window.__photoSaverObserver=new MutationObserver(scan);"
                + "window.__photoSaverObserver.observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['src','srcset','style']});"
                + "window.addEventListener('scroll',function(){setTimeout(scan,500);},{passive:true});}"
                + "}catch(e){}})();";
        webView.evaluateJavascript(js, null);
    }

    private class PageBridge {
        @JavascriptInterface
        public void onImages(String json) {
            try {
                JSONArray arr = new JSONArray(json);
                ArrayList<String> found = new ArrayList<>();
                for (int i = 0; i < arr.length() && found.size() < MAX_IMAGES; i++) {
                    String value = arr.optString(i, "");
                    Uri uri = Uri.parse(value);
                    if (("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))
                            && uri.getHost() != null
                            && !value.contains("data:image")) found.add(value);
                }
                runOnUiThread(() -> addPhotos(found));
            } catch (Exception ignored) { }
        }
    }

    private void addPhotos(ArrayList<String> found) {
        if (isFinishing()) return;
        boolean changed = false;
        for (String url : found) {
            if (photos.size() >= MAX_IMAGES) break;
            if (!photos.containsKey(url)) {
                photos.put(url, true);
                changed = true;
            }
        }
        if (changed) renderRows();
        if (photos.isEmpty()) {
            status.setText("사진 후보를 아직 찾지 못했습니다. TikTok 페이지가 완전히 열린 뒤 스크롤하고 다시 스캔하세요.");
        } else {
            status.setText(photos.size() + "개 사진 후보를 찾았습니다. 필요 없는 후보는 선택 해제하세요.");
            downloadButton.setEnabled(true);
        }
    }

    private void renderRows() {
        if (renderingRows) return;
        renderingRows = true;
        rows.removeAllViews();
        int index = 0;
        for (Map.Entry<String, Boolean> entry : photos.entrySet()) {
            String imageUrl = entry.getKey();
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), dp(4), dp(4), dp(4));
            row.setBackgroundColor(index % 2 == 0 ? 0xFFFFFFFF : 0xFFF0F2F5);

            CheckBox check = new CheckBox(this);
            check.setChecked(Boolean.TRUE.equals(entry.getValue()));
            check.setOnCheckedChangeListener((button, checked) -> {
                photos.put(imageUrl, checked);
                updateDownloadButton();
            });
            row.addView(check, new LinearLayout.LayoutParams(dp(42), dp(64)));

            ImageView preview = new ImageView(this);
            preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            preview.setBackgroundColor(0xFFE1E4E8);
            preview.setTag(imageUrl);
            row.addView(preview, new LinearLayout.LayoutParams(dp(68), dp(64)));

            TextView label = new TextView(this);
            label.setText("사진 " + (++index) + "\n" + Uri.parse(imageUrl).getHost());
            label.setTextSize(12);
            label.setTextColor(0xFF30343B);
            label.setPadding(dp(9), 0, 0, 0);
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));

            rows.addView(row, new LinearLayout.LayoutParams(-1, dp(72)));
            loadThumbnail(imageUrl, preview);
        }
        renderingRows = false;
    }

    private void loadThumbnail(String imageUrl, ImageView target) {
        executor.execute(() -> {
            try {
                HttpURLConnection connection = openImageConnection(imageUrl);
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(15000);
                connection.connect();
                try (InputStream in = new BufferedInputStream(connection.getInputStream())) {
                    Bitmap bitmap = BitmapFactory.decodeStream(in);
                    runOnUiThread(() -> {
                        if (imageUrl.equals(target.getTag()) && bitmap != null) target.setImageBitmap(bitmap);
                    });
                } finally {
                    connection.disconnect();
                }
            } catch (Exception ignored) { }
        });
    }

    private void setAllSelected(boolean selected) {
        for (String key : new ArrayList<>(photos.keySet())) photos.put(key, selected);
        renderRows();
        updateDownloadButton();
    }

    private void updateDownloadButton() {
        int count = 0;
        for (Boolean selected : photos.values()) if (Boolean.TRUE.equals(selected)) count++;
        downloadButton.setEnabled(count > 0);
        downloadButton.setText(count > 0 ? "선택한 사진 저장 (" + count + ")" : "선택한 사진 저장");
    }

    private void downloadSelected() {
        ArrayList<String> selected = new ArrayList<>();
        for (Map.Entry<String, Boolean> entry : photos.entrySet())
            if (Boolean.TRUE.equals(entry.getValue())) selected.add(entry.getKey());
        if (selected.isEmpty()) return;
        downloadButton.setEnabled(false);
        progress.setVisibility(View.VISIBLE);
        status.setText(selected.size() + "개 사진을 저장하는 중입니다…");
        executor.execute(() -> {
            int saved = 0;
            for (int i = 0; i < selected.size(); i++) {
                try {
                    saveImage(selected.get(i), i + 1);
                    saved++;
                } catch (Exception ignored) { }
                final int done = i + 1;
                runOnUiThread(() -> status.setText("저장 중: " + done + "/" + selected.size()));
            }
            int finalSaved = saved;
            runOnUiThread(() -> {
                progress.setVisibility(View.GONE);
                downloadButton.setEnabled(true);
                status.setText(finalSaved + "/" + selected.size()
                        + "개 저장 완료 · 갤러리의 Pictures/TikTokProductPhotos 폴더를 확인하세요.");
            });
        });
    }

    private void saveImage(String imageUrl, int number) throws Exception {
        HttpURLConnection connection = openImageConnection(imageUrl);
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(30000);
        connection.connect();
        String type = connection.getContentType();
        String ext = extensionFor(imageUrl, type);
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String name = "product_" + stamp + "_" + String.format(Locale.US, "%03d", number) + ext;
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        values.put(MediaStore.Images.Media.MIME_TYPE, mimeFor(ext, type));
        values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/TikTokProductPhotos");
        if (Build.VERSION.SDK_INT >= 29) values.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri item = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (item == null) throw new IllegalStateException("Could not create media item");
        try (InputStream in = new BufferedInputStream(connection.getInputStream());
             OutputStream out = getContentResolver().openOutputStream(item)) {
            if (out == null) throw new IllegalStateException("Could not open output");
            byte[] buffer = new byte[32 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
        } catch (Exception e) {
            getContentResolver().delete(item, null, null);
            throw e;
        } finally {
            connection.disconnect();
        }
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues ready = new ContentValues();
            ready.put(MediaStore.Images.Media.IS_PENDING, 0);
            getContentResolver().update(item, ready, null, null);
        }
    }

    private HttpURLConnection openImageConnection(String imageUrl) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(imageUrl).openConnection();
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", webView.getSettings().getUserAgentString());
        connection.setRequestProperty("Referer", currentPage);
        String cookie = CookieManager.getInstance().getCookie(currentPage);
        if (cookie != null && !cookie.isEmpty()) connection.setRequestProperty("Cookie", cookie);
        connection.setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8");
        return connection;
    }

    private String extensionFor(String url, String contentType) {
        String path = Uri.parse(url).getPath();
        if (path != null) {
            String lower = path.toLowerCase(Locale.ROOT);
            for (String ext : new String[]{".jpg", ".jpeg", ".png", ".webp", ".gif"}) {
                if (lower.endsWith(ext)) return ext.equals(".jpeg") ? ".jpg" : ext;
            }
        }
        String mime = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (mime.contains("png")) return ".png";
        if (mime.contains("webp")) return ".webp";
        if (mime.contains("gif")) return ".gif";
        return ".jpg";
    }

    private String mimeFor(String ext, String contentType) {
        if (ext.equals(".png")) return "image/png";
        if (ext.equals(".webp")) return "image/webp";
        if (ext.equals(".gif")) return "image/gif";
        return "image/jpeg";
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
