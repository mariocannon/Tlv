package nz.verity.encoder;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.TagLostException;
import android.nfc.tech.IsoDep;
import android.nfc.tech.MifareUltralight;
import android.nfc.tech.NfcA;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import nz.cardforge.desfire.DesfireException;
import nz.cardforge.desfire.Hex;
import nz.cardforge.ntag.Ntag21xEncoder;
import nz.cardforge.ntag.Ntag424Encoder;
import nz.cardforge.ntag.Ntag424Session;
import nz.cardforge.ntag.UltralightEncoder;

/**
 * Verity Encoder: one screen for staff to encode, check and reset Verity product tags.
 * Tag keys come from the Verity server one tag at a time, after sign-in, and are wiped from memory after use.
 */
public class MainActivity extends Activity implements NfcAdapter.ReaderCallback {

    private enum Mode { ENCODE, CHECK, RESET }

    private static final class Batch {
        String id, brand, product, code;
        int encoded, planned;
        boolean verified;
    }

    private NfcAdapter nfc;
    private VerityApi api;
    private SharedPreferences prefs;
    private final AtomicBoolean busy = new AtomicBoolean(false);
    private volatile Mode mode = Mode.ENCODE;
    private volatile boolean armed = false;
    private volatile Batch batch;
    private final List<Batch> batches = new ArrayList<>();
    private String lastUrl;

    // Views
    private FrameLayout frame;
    private View signInView, mainView;
    private EditText emailIn, passwordIn;
    private TextView signInError, signInButton, who;
    private final TextView[] segs = new TextView[3];
    private LinearLayout batchCard, armRow, resultCard;
    private TextView batchTitle, batchSub, batchWarn, batchCount;
    private View barFill, barRest;
    private TapView tap;
    private TextView tapTitle, tapSub, nfcSettings;
    private Switch armSwitch;
    private View resultAccent;
    private TextView resultTitle, resultBody, detailsToggle, logView;
    private TextView openLink;

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Ui.PAPER);
        getWindow().setNavigationBarColor(Ui.PAPER);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        nfc = NfcAdapter.getDefaultAdapter(this);
        prefs = getSharedPreferences("verity", MODE_PRIVATE);
        api = new VerityApi(prefs);
        frame = new FrameLayout(this);
        frame.setBackgroundColor(Ui.PAPER);
        signInView = buildSignIn();
        mainView = buildMain();
        frame.addView(signInView);
        frame.addView(mainView);
        setContentView(frame);
        showSignedIn(api.isSignedIn());
        setMode(Mode.ENCODE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (nfc == null) { setTap(TapView.State.OFF, "No NFC on this phone", "Verity Encoder needs a phone with NFC."); return; }
        if (!nfc.isEnabled()) {
            setTap(TapView.State.OFF, "NFC is off", "Turn on NFC to encode tags.");
            nfcSettings.setVisibility(View.VISIBLE);
            return;
        }
        nfcSettings.setVisibility(View.GONE);
        if (tap.state() == TapView.State.OFF) setReady();
        Bundle opts = new Bundle();
        opts.putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, 1000);
        nfc.enableReaderMode(this, this, NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK, opts);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (nfc != null) nfc.disableReaderMode(this);
    }

    // ------------------------------------------------------------------ NFC

    @Override
    public void onTagDiscovered(Tag tag) {
        if (!busy.compareAndSet(false, true)) return;
        IsoDep iso = null;
        Ntag424Encoder.TagKeys keys = null;
        try {
            if (!api.isSignedIn()) return;
            final Mode m = mode;
            if (m == Mode.ENCODE && !encodePreflight()) return;
            if (m == Mode.RESET && !armed) { fail(TapView.State.WARN, "Turn on \"Arm wipe\" first", "Reset only wipes a tag once you've armed it."); return; }
            byte[] id = tag.getId();
            if (id.length != 7) { fail(TapView.State.WARN, "Not a Verity tag", "Use NTAG 424 DNA tags (NTAG21x or Ultralight for testing)."); return; }
            String uid = Hex.encode(id);
            working("Keep the tag still…");
            clearLog();
            iso = IsoDep.get(tag);
            if (iso == null) {
                NfcA a = NfcA.get(tag);
                if (a == null) { fail(TapView.State.WARN, "Unsupported tag", "Use NTAG 424 DNA tags (NTAG21x or Ultralight for testing)."); return; }
                handleNfcA(tag, a, uid, m);
                return;
            }
            iso.connect();
            iso.setTimeout(3000);
            Ntag424Encoder enc = new Ntag424Encoder(new Ntag424Session(iso::transceive));
            log("NTAG 424 DNA " + uid);
            switch (m) {
                case ENCODE: {
                    Batch b = batch;
                    log("Fetching this tag's keys from Verity");
                    JSONObject r = api.encoder(new JSONObject().put("action", "tag_keys").put("batch_id", b.id).put("uid", uid));
                    keys = keysFrom(r.getJSONObject("keys"));
                    log("Writing URL, SUN settings and 5 AES keys");
                    enc.encode(keys, r.getString("url"));
                    api.encoder(new JSONObject().put("action", "register").put("batch_id", b.id).put("uid", uid));
                    log("Registered with Verity");
                    String url = enc.readUrl();
                    log("Read back " + url);
                    lastUrl = url;
                    showResult(api.verifyAsStaff(url), "Encoded and verified", "NTAG 424 DNA", true);
                    break;
                }
                case CHECK: {
                    String url = enc.readUrl();
                    log("Tag link " + url);
                    lastUrl = url;
                    showResult(api.verifyAsStaff(url), null, "NTAG 424 DNA", false);
                    break;
                }
                case RESET: {
                    if (enc.isFactory()) { done("Already blank", "This tag still has factory keys. It's ready to encode."); disarm(); return; }
                    log("Fetching this tag's current keys");
                    JSONObject r = api.encoder(new JSONObject().put("action", "reset_keys").put("uid", uid));
                    keys = keysFrom(r.getJSONObject("keys"));
                    enc.reset(keys);
                    api.encoder(new JSONObject().put("action", "mark_reset").put("uid", uid));
                    done("Wiped", "Back to factory keys. It's no longer a Verity tag and can be encoded again.");
                    disarm();
                    break;
                }
            }
        } catch (VerityApi.ApiException e) {
            fail(TapView.State.FAIL, e.code == 403 ? "Brand check needed" : "Verity said no", e.getMessage());
            if (e.code == 401) ui(() -> showSignedIn(false));
        } catch (TagLostException e) {
            fail(TapView.State.FAIL, "Tag moved away", "Hold it still and try again. If Encode now fails, Reset the tag first.");
        } catch (IOException e) {
            fail(TapView.State.FAIL, "Connection problem", String.valueOf(e.getMessage()));
        } catch (DesfireException e) {
            boolean notBlank = e.isAuthFailure() && mode == Mode.ENCODE;
            fail(TapView.State.FAIL, notBlank ? "Tag isn't blank" : "Tag refused", notBlank ? "Its factory key was refused. If it's one of ours, Reset it first." : e.getMessage());
            log("Failed: " + e.getMessage());
        } catch (Exception e) {
            fail(TapView.State.FAIL, "Something went wrong", e.getClass().getSimpleName() + ": " + e.getMessage());
            log("Failed: " + e);
        } finally {
            if (keys != null) for (byte[] k : keys.k) Arrays.fill(k, (byte) 0);
            try { if (iso != null) iso.close(); } catch (IOException ignored) { }
            busy.set(false);
        }
    }

    /** Stops before touching the tag when there's no batch or the brand hasn't passed its check. */
    private boolean encodePreflight() {
        Batch b = batch;
        if (b == null) { fail(TapView.State.WARN, "Pick a batch first", "Choose which batch these tags belong to."); return false; }
        if (!b.verified) { fail(TapView.State.WARN, "Brand check needed", b.brand + " hasn't passed its brand check. Approve it on the dashboard first."); return false; }
        return true;
    }

    /** NTAG213/215/216 (counter mirror) or MIFARE Ultralight family (static link): test tags only. */
    private void handleNfcA(Tag tag, NfcA a, String uid, Mode m) throws Exception {
        try {
            MifareUltralight mu = MifareUltralight.get(tag);
            boolean isC = mu != null && mu.getType() == MifareUltralight.TYPE_ULTRALIGHT_C;
            a.connect();
            a.setTimeout(1000);
            if (isC) { handleStatic(a, uid, m, UltralightEncoder.ULTRALIGHT_C); return; }
            // Read the capability container first: GET_VERSION makes an original Ultralight drop off on some phones.
            byte[] cc = a.transceive(new byte[] { 0x30, 0x03 });
            log("CC " + (cc != null && cc.length >= 4 ? Hex.encode(Arrays.copyOf(cc, 4)) : "none"));
            int size = cc != null && cc.length >= 4 && cc[0] == (byte) 0xE1 ? cc[2] & 0xFF : -1;
            switch (size) {
                case 0x12: case 0x3E: case 0x6D: {
                    byte[] ver = null;
                    try { ver = a.transceive(new byte[] { 0x60 }); } catch (IOException noVersion) { ver = null; }
                    if (ver != null && ver.length >= 8 && ver[2] == 0x04) { handleNtag21x(a, uid, m); return; }
                    try { a.close(); } catch (IOException ignored) { }
                    a.connect();
                    a.setTimeout(1000);
                    handleStatic(a, uid, m, UltralightEncoder.fromCc(size));
                    return;
                }
                case 0x10: handleStatic(a, uid, m, UltralightEncoder.UL_EV1_128); return;
                case 0x06: handleStatic(a, uid, m, UltralightEncoder.ULTRALIGHT); return;
                default: break;
            }
            byte[] v = null;
            try { v = a.transceive(new byte[] { 0x60 }); } catch (IOException noVersion) { v = null; }
            if (v != null && v.length >= 8 && v[2] == 0x04) { handleNtag21x(a, uid, m); return; }
            if (v != null && v.length >= 8 && v[1] == 0x04 && v[2] == 0x03) { handleStatic(a, uid, m, UltralightEncoder.fromVersion(v)); return; }
            try { a.close(); } catch (IOException ignored) { }
            a.connect();
            a.setTimeout(1000);
            handleStatic(a, uid, m, UltralightEncoder.ULTRALIGHT);
        } finally {
            try { a.close(); } catch (IOException ignored) { }
        }
    }

    private void handleNtag21x(NfcA a, String uid, Mode m) throws Exception {
        Ntag21xEncoder enc = new Ntag21xEncoder(a::transceive);
        Ntag21xEncoder.Model model = enc.identify();
        log(model.name + " " + uid + " (test tag, no signature)");
        switch (m) {
            case ENCODE: {
                JSONObject r = api.encoder(new JSONObject().put("action", "register_21x").put("batch_id", batch.id).put("uid", uid));
                try {
                    enc.encode(r.getString("url"));
                } catch (DesfireException notReal) {
                    if (notReal.getMessage() != null && notReal.getMessage().contains("password")) throw notReal;
                    log("Mirror refused (" + notReal.getMessage() + "), using a static test link");
                    handleStatic(a, uid, m, new UltralightEncoder.Model(model.name + "-compatible", model.userBytes(), 0));
                    return;
                }
                String url = enc.readUrl();
                log("Read back " + url);
                if (url.contains("u=00000000000000x")) {
                    log("This chip doesn't fill in the counter mirror, using a static test link");
                    handleStatic(a, uid, m, new UltralightEncoder.Model(model.name + "-compatible", model.userBytes(), 0));
                    return;
                }
                lastUrl = url;
                showResult(api.verifyAsStaff(url), "Test tag encoded", model.name + " test tag", true);
                break;
            }
            case CHECK: {
                String url = enc.readUrl();
                lastUrl = url;
                showResult(api.verifyAsStaff(url), null, model.name + " test tag", false);
                break;
            }
            case RESET: {
                enc.reset();
                try { api.encoder(new JSONObject().put("action", "mark_reset").put("uid", uid)); } catch (VerityApi.ApiException ignored) { }
                done("Wiped", "Link cleared and counter mirror off. Encode it again any time.");
                disarm();
                break;
            }
        }
    }

    private void handleStatic(NfcA a, String uid, Mode m, UltralightEncoder.Model model) throws Exception {
        UltralightEncoder enc = new UltralightEncoder(a::transceive);
        log(model.name + " " + uid + " (test tag, static link)");
        switch (m) {
            case ENCODE: {
                JSONObject r = api.encoder(new JSONObject().put("action", "register_static").put("batch_id", batch.id).put("uid", uid));
                enc.encode(model, r.getString("url"));
                String url = enc.readUrl();
                log("Read back " + url);
                lastUrl = url;
                showResult(api.verifyAsStaff(url), "Test tag encoded", model.name + " (static, can't catch copies)", true);
                break;
            }
            case CHECK: {
                String url = enc.readUrl();
                lastUrl = url;
                showResult(api.verifyAsStaff(url), null, model.name + " (static test tag)", false);
                break;
            }
            case RESET: {
                enc.reset();
                try { api.encoder(new JSONObject().put("action", "mark_reset").put("uid", uid)); } catch (VerityApi.ApiException ignored) { }
                done("Wiped", "Link cleared. Encode it again any time.");
                disarm();
                break;
            }
        }
    }

    private static Ntag424Encoder.TagKeys keysFrom(JSONObject k) throws Exception {
        return new Ntag424Encoder.TagKeys(Hex.decode(k.getString("k0")), Hex.decode(k.getString("k1")),
                Hex.decode(k.getString("k2")), Hex.decode(k.getString("k3")), Hex.decode(k.getString("k4")));
    }

    // ------------------------------------------------------------------ results

    private void showResult(JSONObject v, String okTitle, String chip, boolean encoded) {
        String verdict = v.optString("verdict");
        JSONObject product = v.optJSONObject("product");
        JSONObject brand = v.optJSONObject("brand");
        JSONObject tech = v.optJSONObject("tech");
        if (tech != null) log("Server: " + tech.optString("reason"));
        boolean good = "GENUINE".equals(verdict);
        TapView.State st = good ? TapView.State.OK
                : ("REPLAYED".equals(verdict) || "FORGED".equals(verdict)) ? TapView.State.FAIL : TapView.State.WARN;
        String title = good ? (okTitle != null ? okTitle : "Genuine") : verdictTitle(verdict);
        StringBuilder body = new StringBuilder();
        if (product != null) body.append(product.optString("name"));
        if (brand != null && !brand.optString("name").isEmpty()) body.append(body.length() > 0 ? "\n" : "").append(brand.optString("name"));
        body.append(body.length() > 0 ? "\n" : "").append(chip);
        if (tech != null && tech.has("ctr")) body.append("\nTap counter ").append(tech.optInt("ctr"));
        if (!good) body.append("\n").append(verdictHelp(verdict));
        final String b = body.toString();
        ui(() -> {
            if (encoded && good && batch != null) { batch.encoded++; renderBatch(); }
            setTap(st, title, good && encoded && batch != null
                    ? "Tag " + batch.encoded + (batch.planned > 0 ? " of " + batch.planned : "") + " in " + batch.code + ". Tap the next one."
                    : (good ? "Checked just now." : "See below."));
            showResultCard(st, title, b);
        });
        haptic(good);
    }

    private static String verdictTitle(String v) {
        switch (v) {
            case "REPLAYED": return "Copied link";
            case "FORGED": return "Signature doesn't match";
            case "UNKNOWN_TAG": return "Not registered";
            case "CANCELLED_TAG": return "Cancelled or reset";
            case "BROKEN_LINK": return "No Verity link";
            default: return v.isEmpty() ? "No answer" : v;
        }
    }

    private static String verdictHelp(String v) {
        switch (v) {
            case "REPLAYED": return "This tag's last link was already used. A real tag reading twice in a row can do this; tap again.";
            case "FORGED": return "The tag's signature doesn't match its keys: a fake, or a tag from another brand.";
            case "UNKNOWN_TAG": return "Verity doesn't know this tag. Encode it into a batch first.";
            case "CANCELLED_TAG": return "This tag was cancelled or wiped. Encode it again to reuse it.";
            case "BROKEN_LINK": return "The tag has no Verity link on it.";
            default: return "";
        }
    }

    // ------------------------------------------------------------------ state helpers (any thread)

    private void ui(Runnable r) { runOnUiThread(r); }

    private void working(String sub) { ui(() -> { setTap(TapView.State.WORKING, "Working", sub); resultCard.setVisibility(View.GONE); }); }

    private void done(String title, String sub) {
        ui(() -> { setTap(TapView.State.OK, title, sub); showResultCard(TapView.State.OK, title, sub); });
        haptic(true);
    }

    private void fail(TapView.State st, String title, String sub) {
        ui(() -> { setTap(st, title, sub); showResultCard(st, title, sub); });
        haptic(false);
    }

    private void disarm() { armed = false; ui(() -> armSwitch.setChecked(false)); }

    private void haptic(boolean ok) {
        Vibrator v = getSystemService(Vibrator.class);
        if (v == null || !v.hasVibrator()) return;
        v.vibrate(ok ? VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
                : VibrationEffect.createWaveform(new long[] { 0, 70, 90, 70 }, -1));
    }

    private void clearLog() { ui(() -> logView.setText("")); }

    private void log(String s) { ui(() -> logView.append("• " + s + "\n")); }

    private void setTap(TapView.State st, String title, String sub) {
        tap.setState(st);
        tapTitle.setText(title);
        tapSub.setText(sub);
    }

    private void setReady() {
        switch (mode) {
            case ENCODE: setTap(TapView.State.READY, "Ready to encode", "Hold a blank tag to the back of the phone."); break;
            case CHECK: setTap(TapView.State.READY, "Ready to check", "Hold any Verity tag to the back of the phone."); break;
            case RESET: setTap(TapView.State.READY, armed ? "Armed: next tag will be wiped" : "Arm, then tap to wipe",
                    armed ? "Hold the tag to the back of the phone." : "Reset wipes a tag back to factory keys for reuse."); break;
        }
    }

    private void showResultCard(TapView.State st, String title, String body) {
        int color = st == TapView.State.OK ? Ui.BUSH : st == TapView.State.FAIL ? Ui.SEAL : Ui.AMBER;
        resultAccent.setBackground(Ui.round(this, color, 3, 0));
        resultTitle.setText(title);
        resultTitle.setTextColor(color);
        resultBody.setText(body);
        openLink.setVisibility(lastUrl != null ? View.VISIBLE : View.GONE);
        resultCard.setVisibility(View.VISIBLE);
    }

    // ------------------------------------------------------------------ batches

    private void loadBatches() {
        new Thread(() -> {
            try {
                JSONArray arr = api.encoder(new JSONObject().put("action", "list_batches")).getJSONArray("batches");
                List<Batch> list = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    if ("selftest".equals(o.optString("slug"))) continue;
                    Batch b = new Batch();
                    b.id = o.getString("id");
                    b.brand = o.optString("brand");
                    b.product = o.optString("product");
                    b.code = o.optString("code");
                    b.encoded = o.optInt("encoded");
                    b.planned = o.optInt("planned");
                    b.verified = o.optBoolean("verified", false);
                    list.add(b);
                }
                ui(() -> {
                    batches.clear();
                    batches.addAll(list);
                    String keep = prefs.getString("batch", null);
                    Batch pick = null;
                    for (Batch b : batches) if (b.id.equals(keep)) pick = b;
                    if (pick == null && !batches.isEmpty()) pick = batches.get(0);
                    batch = pick;
                    renderBatch();
                });
            } catch (VerityApi.ApiException e) {
                ui(() -> { batchSub.setText(e.getMessage()); if (e.code == 401) showSignedIn(false); });
            } catch (Exception e) {
                ui(() -> batchSub.setText("Couldn't load batches. Check your connection."));
            }
        }).start();
    }

    private void renderBatch() {
        Batch b = batch;
        if (b == null) {
            batchTitle.setText("No batches yet");
            batchSub.setText("Add a product and batch on the dashboard, then tap Change to refresh.");
            batchWarn.setVisibility(View.GONE);
            batchCount.setText("");
            setBar(0, 1);
            return;
        }
        batchTitle.setText(b.product);
        batchSub.setText(b.brand + "  ·  " + b.code);
        batchCount.setText(b.encoded + (b.planned > 0 ? " of " + b.planned : "") + " encoded");
        setBar(b.encoded, Math.max(b.planned, b.encoded));
        batchWarn.setVisibility(b.verified ? View.GONE : View.VISIBLE);
    }

    private void setBar(int done, int total) {
        int t = Math.max(total, 1), d = Math.min(done, t);
        barFill.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, d));
        barRest.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, t - d));
    }

    private void chooseBatch() {
        if (batches.isEmpty()) { loadBatches(); return; }
        String[] labels = new String[batches.size()];
        for (int i = 0; i < labels.length; i++) {
            Batch b = batches.get(i);
            labels[i] = b.product + "\n" + b.brand + " · " + b.code + " · " + b.encoded + (b.planned > 0 ? "/" + b.planned : "")
                    + (b.verified ? "" : " · brand check needed");
        }
        new AlertDialog.Builder(this)
                .setTitle("Encode into which batch?")
                .setItems(labels, (d, i) -> {
                    batch = batches.get(i);
                    prefs.edit().putString("batch", batch.id).apply();
                    renderBatch();
                    if (mode == Mode.ENCODE) setReady();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ------------------------------------------------------------------ sign in

    private void showSignedIn(boolean in) {
        signInView.setVisibility(in ? View.GONE : View.VISIBLE);
        mainView.setVisibility(in ? View.VISIBLE : View.GONE);
        if (in) {
            who.setText(api.email());
            loadBatches();
        }
    }

    private void signIn() {
        String email = emailIn.getText().toString().trim(), pw = passwordIn.getText().toString();
        if (email.isEmpty() || pw.isEmpty()) { signInError.setText("Enter your Verity staff email and password."); return; }
        signInError.setText("");
        signInButton.setText("Signing in…");
        signInButton.setEnabled(false);
        new Thread(() -> {
            try {
                api.signIn(email, pw);
                ui(() -> { passwordIn.setText(""); signInButton.setText("Sign in"); signInButton.setEnabled(true); showSignedIn(true); });
            } catch (Exception e) {
                String msg = e instanceof VerityApi.ApiException && ((VerityApi.ApiException) e).code == 400
                        ? "That email and password don't match a Verity staff account." : "Couldn't sign in: " + e.getMessage();
                ui(() -> { signInError.setText(msg); signInButton.setText("Sign in"); signInButton.setEnabled(true); });
            }
        }).start();
    }

    // ------------------------------------------------------------------ layout

    private int dp(float v) { return Ui.dp(this, v); }

    private View buildSignIn() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_VERTICAL);
        col.setPadding(dp(24), dp(48), dp(24), dp(32));
        sv.addView(col);

        col.addView(wordmark());
        TextView lead = Ui.text(this, "Sign in with your Verity staff account to encode product tags.", 16, Ui.MUTED, false);
        col.addView(lead, Ui.wrap(dp(10)));

        LinearLayout card = Ui.card(this);
        ((LinearLayout.LayoutParams) card.getLayoutParams()).topMargin = dp(24);
        col.addView(card);
        emailIn = Ui.input(this, "Email", Ui.email());
        passwordIn = Ui.input(this, "Password", Ui.password());
        card.addView(emailIn);
        card.addView(passwordIn);
        signInError = Ui.text(this, "", 14, Ui.SEAL, false);
        card.addView(signInError);
        signInButton = Ui.button(this, "Sign in", true, v -> signIn());
        card.addView(signInButton, Ui.wrap(dp(6)));
        TextView note = Ui.text(this, "No account? Create one on the Verity dashboard, then ask for staff access.", 13, Ui.MUTED, false);
        col.addView(note, Ui.wrap(dp(4)));
        return sv;
    }

    private View wordmark() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.BOTTOM);
        row.addView(Ui.text(this, "Verity", 28, Ui.INK, true));
        TextView e = Ui.text(this, "  Encoder", 18, Ui.MUTED, false);
        e.setPadding(0, 0, 0, dp(3));
        row.addView(e);
        return row;
    }

    private View buildMain() {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(16), dp(16), dp(28));
        sv.addView(col);

        // Header
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(4), 0, dp(4), dp(14));
        View wm = wordmark();
        head.addView(wm, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout acct = new LinearLayout(this);
        acct.setOrientation(LinearLayout.VERTICAL);
        acct.setGravity(Gravity.END);
        who = Ui.text(this, "", 12, Ui.MUTED, false);
        who.setGravity(Gravity.END);
        acct.addView(who);
        TextView out = Ui.text(this, "Sign out", 14, Ui.BUSH, true);
        out.setGravity(Gravity.END);
        out.setPadding(0, dp(6), 0, dp(6));
        out.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage("Sign out of Verity Encoder?")
                .setPositiveButton("Sign out", (d, i) -> { api.signOut(); batches.clear(); batch = null; showSignedIn(false); })
                .setNegativeButton("Cancel", null).show());
        acct.addView(out);
        head.addView(acct);
        col.addView(head);

        // Mode switch
        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(Ui.round(this, Ui.TRACK, 26, 0));
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        String[] names = { "Encode", "Check", "Reset" };
        for (int i = 0; i < 3; i++) {
            TextView t = Ui.text(this, names[i], 15, Ui.INK, true);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(dp(44));
            t.setClickable(true);
            final Mode md = Mode.values()[i];
            t.setOnClickListener(v -> setMode(md));
            seg.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            segs[i] = t;
        }
        LinearLayout.LayoutParams segLp = Ui.wrap(0);
        segLp.bottomMargin = dp(12);
        col.addView(seg, segLp);

        // Batch
        batchCard = Ui.card(this);
        LinearLayout brow = new LinearLayout(this);
        brow.setOrientation(LinearLayout.HORIZONTAL);
        brow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout btext = new LinearLayout(this);
        btext.setOrientation(LinearLayout.VERTICAL);
        btext.addView(Ui.text(this, "Batch", 13, Ui.MUTED, false));
        batchTitle = Ui.text(this, "Loading batches…", 18, Ui.INK, true);
        btext.addView(batchTitle);
        batchSub = Ui.text(this, "", 14, Ui.MUTED, false);
        btext.addView(batchSub);
        brow.addView(btext, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView change = Ui.text(this, "Change", 15, Ui.BUSH, true);
        change.setPadding(dp(14), dp(10), dp(4), dp(10));
        change.setOnClickListener(v -> chooseBatch());
        brow.addView(change);
        batchCard.addView(brow);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackground(Ui.round(this, Ui.TRACK, 4, 0));
        bar.setClipToOutline(true);
        barFill = new View(this);
        barFill.setBackground(Ui.round(this, Ui.BUSH, 4, 0));
        barRest = new View(this);
        bar.addView(barFill);
        bar.addView(barRest);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8));
        barLp.topMargin = dp(14);
        batchCard.addView(bar, barLp);
        batchCount = Ui.text(this, "", 13, Ui.MUTED, false);
        batchCard.addView(batchCount, Ui.wrap(dp(6)));
        batchWarn = Ui.text(this, "Brand check needed before this brand can have tags. Approve it on the dashboard.", 14, Ui.AMBER, true);
        batchWarn.setBackground(Ui.round(this, Ui.alpha(Ui.AMBER, 28), 12, 0));
        batchWarn.setPadding(dp(12), dp(10), dp(12), dp(10));
        batchWarn.setVisibility(View.GONE);
        batchCard.addView(batchWarn, Ui.wrap(dp(10)));
        col.addView(batchCard);

        // Tap target
        LinearLayout tapCard = Ui.card(this);
        tapCard.setGravity(Gravity.CENTER_HORIZONTAL);
        tap = new TapView(this);
        tapCard.addView(tap, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(220)));
        tapTitle = Ui.text(this, "", 21, Ui.INK, true);
        tapTitle.setGravity(Gravity.CENTER);
        tapCard.addView(tapTitle, Ui.wrap(dp(4)));
        tapSub = Ui.text(this, "", 15, Ui.MUTED, false);
        tapSub.setGravity(Gravity.CENTER);
        tapCard.addView(tapSub, Ui.wrap(dp(4)));
        nfcSettings = Ui.button(this, "Open NFC settings", false, v -> startActivity(new Intent(Settings.ACTION_NFC_SETTINGS)));
        nfcSettings.setVisibility(View.GONE);
        tapCard.addView(nfcSettings, Ui.wrap(dp(14)));
        armRow = new LinearLayout(this);
        armRow.setOrientation(LinearLayout.HORIZONTAL);
        armRow.setGravity(Gravity.CENTER_VERTICAL);
        armRow.setBackground(Ui.round(this, Ui.alpha(Ui.SEAL, 18), 14, 0));
        armRow.setPadding(dp(14), dp(8), dp(10), dp(8));
        TextView armText = Ui.text(this, "Arm wipe\nThe next tag you tap is wiped.", 14, Ui.INK, false);
        armRow.addView(armText, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        armSwitch = new Switch(this);
        armSwitch.setOnCheckedChangeListener((b, on) -> { armed = on; if (mode == Mode.RESET && !busy.get()) setReady(); });
        armRow.addView(armSwitch);
        tapCard.addView(armRow, Ui.wrap(dp(16)));
        col.addView(tapCard);

        // Result
        resultCard = Ui.card(this);
        LinearLayout rrow = new LinearLayout(this);
        rrow.setOrientation(LinearLayout.HORIZONTAL);
        resultAccent = new View(this);
        LinearLayout.LayoutParams accLp = new LinearLayout.LayoutParams(dp(5), LinearLayout.LayoutParams.MATCH_PARENT);
        accLp.rightMargin = dp(14);
        rrow.addView(resultAccent, accLp);
        LinearLayout rtext = new LinearLayout(this);
        rtext.setOrientation(LinearLayout.VERTICAL);
        resultTitle = Ui.text(this, "", 18, Ui.INK, true);
        rtext.addView(resultTitle);
        resultBody = Ui.text(this, "", 15, Ui.INK, false);
        rtext.addView(resultBody, Ui.wrap(dp(4)));
        rrow.addView(rtext, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        resultCard.addView(rrow);
        LinearLayout acts = new LinearLayout(this);
        acts.setOrientation(LinearLayout.HORIZONTAL);
        openLink = Ui.button(this, "Open as shopper", false, v -> { if (lastUrl != null) startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(lastUrl))); });
        acts.addView(openLink, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        acts.setPadding(0, dp(14), 0, 0);
        resultCard.addView(acts);
        detailsToggle = Ui.text(this, "Show details", 14, Ui.BUSH, true);
        detailsToggle.setPadding(0, dp(12), 0, dp(4));
        detailsToggle.setOnClickListener(v -> {
            boolean show = logView.getVisibility() != View.VISIBLE;
            logView.setVisibility(show ? View.VISIBLE : View.GONE);
            detailsToggle.setText(show ? "Hide details" : "Show details");
        });
        resultCard.addView(detailsToggle);
        logView = Ui.text(this, "", 12, Ui.MUTED, false);
        logView.setTypeface(android.graphics.Typeface.MONOSPACE);
        logView.setTextIsSelectable(true);
        logView.setVisibility(View.GONE);
        logView.setOnLongClickListener(v -> {
            ClipboardManager cm = getSystemService(ClipboardManager.class);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Verity details", logView.getText()));
            return false;
        });
        resultCard.addView(logView);
        resultCard.setVisibility(View.GONE);
        col.addView(resultCard);
        return sv;
    }

    private void setMode(Mode m) {
        mode = m;
        for (int i = 0; i < segs.length; i++) {
            boolean on = Mode.values()[i] == m;
            segs[i].setBackground(on ? Ui.round(this, Ui.INK, 22, 0) : null);
            segs[i].setTextColor(on ? Ui.WHITE : Ui.INK);
            segs[i].setSelected(on);
        }
        batchCard.setVisibility(m == Mode.ENCODE ? View.VISIBLE : View.GONE);
        armRow.setVisibility(m == Mode.RESET ? View.VISIBLE : View.GONE);
        if (m != Mode.RESET && armed) { armed = false; armSwitch.setChecked(false); }
        resultCard.setVisibility(View.GONE);
        if (tap.state() != TapView.State.OFF) setReady();
    }
}
