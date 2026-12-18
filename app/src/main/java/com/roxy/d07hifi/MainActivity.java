package com.roxy.d07hifi;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioMixerAttributes;
import android.media.AudioTrack;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Locale;

/**
 * D07 Audio Engine - Android USB audio routing and WAV diagnostic player.
 * This app controls only audio created by this app. It cannot capture or reroute
 * other apps' audio (for example YouTube, Spotify or games).
 */
public class MainActivity extends Activity {
    private static final int PICK_WAV = 4101;
    private static final int BG = Color.rgb(11, 16, 24);
    private static final int PANEL = Color.rgb(21, 30, 43);
    private static final int TEXT = Color.rgb(238, 244, 250);
    private static final int MUTED = Color.rgb(155, 171, 190);
    private static final int ACCENT = Color.rgb(99, 230, 196);
    private static final int WARN = Color.rgb(255, 190, 100);

    private AudioManager audioManager;
    private AudioDeviceInfo usbOutput;
    private TextView deviceValue, routeValue, mixerValue, fileValue, logValue;
    private Button playButton, stopButton;
    private volatile boolean stopRequested = false;
    private volatile AudioTrack activeTrack;
    private Thread playbackThread;
    private Uri selectedUri;
    private AudioAttributes mediaAttributes;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        mediaAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build();
        buildUi();
        refreshDevices();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));
        root.setBackgroundColor(BG);
        scroll.addView(root);

        TextView eyebrow = text("USB DAC • ANDROID AUDIO", 11, ACCENT, true);
        eyebrow.setLetterSpacing(0.14f);
        root.addView(eyebrow);
        TextView title = text("D07 Audio Engine", 29, TEXT, true);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(-1, -2);
        titleLp.topMargin = dp(5);
        root.addView(title, titleLp);
        TextView subtitle = text("USB output diagnostics and high-quality local WAV playback", 14, MUTED, false);
        root.addView(subtitle);

        LinearLayout statusCard = card(root, "DEVICE STATUS");
        deviceValue = addValue(statusCard, "USB audio output", "Checking connected devices…");
        routeValue = addValue(statusCard, "Playback route", "Not verified");
        mixerValue = addValue(statusCard, "Mixer mode", "Not requested");
        Button refresh = button("Refresh USB DAC", true);
        refresh.setOnClickListener(v -> refreshDevices());
        statusCard.addView(refresh, fullWidth());

        LinearLayout playerCard = card(root, "LOCAL TEST PLAYBACK");
        fileValue = addValue(playerCard, "Selected file", "No WAV file selected");
        Button choose = button("Choose WAV file", false);
        choose.setOnClickListener(v -> chooseWav());
        playerCard.addView(choose, fullWidth());
        TextView note = text("Supported test input: uncompressed PCM WAV, stereo or mono, 16/24/32-bit. The DAC and Android audio HAL must support the selected format.", 12, MUTED, false);
        LinearLayout.LayoutParams noteLp = fullWidth(); noteLp.topMargin = dp(10);
        playerCard.addView(note, noteLp);
        playButton = button("Play through USB DAC", true);
        playButton.setEnabled(false);
        playButton.setOnClickListener(v -> startPlayback());
        LinearLayout.LayoutParams playLp = fullWidth(); playLp.topMargin = dp(12);
        playerCard.addView(playButton, playLp);
        stopButton = button("Stop playback", false);
        stopButton.setEnabled(false);
        stopButton.setOnClickListener(v -> stopPlayback("Playback stopped."));
        LinearLayout.LayoutParams stopLp = fullWidth(); stopLp.topMargin = dp(8);
        playerCard.addView(stopButton, stopLp);

        LinearLayout infoCard = card(root, "WHAT THIS APP CAN DO");
        TextView info = text(
                "• Routes this app's WAV playback to a detected USB audio output.\n" +
                "• On Android 14+, requests the platform's optional BIT_PERFECT mixer mode only when the USB device advertises a matching mode.\n" +
                "• Reports when the phone does not expose bit-perfect support.\n\n" +
                "It does not intercept YouTube, Spotify, BGMI, notifications, or other apps. Android does not provide ordinary apps with system-wide audio capture/rerouting access.",
                13, TEXT, false);
        infoCard.addView(info);

        LinearLayout logCard = card(root, "DIAGNOSTICS");
        logValue = text("Ready. Connect the Audiocular D07, then refresh.", 12, MUTED, false);
        logValue.setTypeface(Typeface.MONOSPACE);
        logCard.addView(logValue);

        TextView footer = text("D07 Audio Engine • local playback only • no audio enhancement or forced upsampling", 11, MUTED, false);
        LinearLayout.LayoutParams footLp = fullWidth(); footLp.topMargin = dp(18);
        root.addView(footer, footLp);

        setContentView(scroll);
    }

    private LinearLayout card(LinearLayout parent, String heading) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(PANEL); bg.setCornerRadius(dp(18));
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(17);
        parent.addView(card, lp);
        TextView h = text(heading, 11, ACCENT, true);
        h.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams hLp = fullWidth(); hLp.bottomMargin = dp(12);
        card.addView(h, hLp);
        return card;
    }

    private TextView addValue(LinearLayout parent, String label, String value) {
        TextView lbl = text(label, 11, MUTED, false);
        parent.addView(lbl, fullWidth());
        TextView val = text(value, 14, TEXT, true);
        LinearLayout.LayoutParams lp = fullWidth(); lp.bottomMargin = dp(10);
        parent.addView(val, lp);
        return val;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setLineSpacing(dp(3), 1.0f);
        return t;
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false); b.setTextSize(14);
        b.setTextColor(primary ? BG : TEXT);
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(13));
        shape.setColor(primary ? ACCENT : Color.rgb(44, 58, 76));
        b.setBackground(shape);
        b.setPadding(dp(12), dp(10), dp(12), dp(10));
        return b;
    }

    private LinearLayout.LayoutParams fullWidth() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void refreshDevices() {
        usbOutput = null;
        AudioDeviceInfo[] outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
        StringBuilder found = new StringBuilder();
        for (AudioDeviceInfo d : outputs) {
            if (d.getType() == AudioDeviceInfo.TYPE_USB_DEVICE || d.getType() == AudioDeviceInfo.TYPE_USB_HEADSET) {
                if (usbOutput == null) usbOutput = d;
                if (found.length() > 0) found.append("\n");
                found.append(d.getProductName()).append(" (id ").append(d.getId()).append(")");
            }
        }
        if (usbOutput == null) {
            deviceValue.setText("No USB audio output detected");
            routeValue.setText("Connect the D07 and refresh");
            mixerValue.setText(Build.VERSION.SDK_INT >= 34 ? "Android 14+ API available; no DAC to configure" : "Android 14+ required for platform bit-perfect request");
            appendLog("No USB audio output exposed by Android. Check the USB-C connection, OTG support and DAC power.");
        } else {
            deviceValue.setText(found.toString());
            routeValue.setText("Detected by Android audio framework; routing will be checked during playback");
            mixerValue.setText(Build.VERSION.SDK_INT >= 34 ? "Bit-perfect preference can be tested for this app" : "Platform bit-perfect preference requires Android 14+");
            appendLog("USB output detected: " + found.toString().replace("\n", "; "));
        }
        playButton.setEnabled(selectedUri != null && usbOutput != null && (playbackThread == null || !playbackThread.isAlive()));
    }

    private void chooseWav() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/wav");
        try { startActivityForResult(intent, PICK_WAV); }
        catch (Exception e) {
            intent.setType("audio/*");
            startActivityForResult(intent, PICK_WAV);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_WAV && resultCode == RESULT_OK && data != null && data.getData() != null) {
            selectedUri = data.getData();
            fileValue.setText(selectedUri.getLastPathSegment() == null ? selectedUri.toString() : selectedUri.getLastPathSegment());
            playButton.setEnabled(usbOutput != null);
            appendLog("WAV selected. Press Play to inspect its PCM format and route it to the USB DAC.");
        }
    }

    private void startPlayback() {
        if (selectedUri == null || usbOutput == null) {
            appendLog("Select a WAV file and connect a USB audio output first.");
            return;
        }
        if (playbackThread != null && playbackThread.isAlive()) return;
        stopRequested = false;
        playButton.setEnabled(false);
        stopButton.setEnabled(true);
        playbackThread = new Thread(() -> playWav(selectedUri), "D07-WAV-Playback");
        playbackThread.start();
    }

    private void playWav(Uri uri) {
        AudioTrack track = null;
        boolean mixerSet = false;
        try {
            byte[] all = readUri(uri);
            WavInfo wav = parseWav(all);
            if (wav.channels != 1 && wav.channels != 2) throw new IllegalArgumentException("Only mono or stereo WAV files are supported.");
            if (wav.formatCode != 1) throw new IllegalArgumentException("Only integer PCM WAV is supported. Float WAV is not supported in this build.");

            final int encoding;
            if (wav.bits == 16) encoding = AudioFormat.ENCODING_PCM_16BIT;
            else if (wav.bits == 24 && Build.VERSION.SDK_INT >= 31) encoding = AudioFormat.ENCODING_PCM_24BIT_PACKED;
            else if (wav.bits == 32 && Build.VERSION.SDK_INT >= 31) encoding = AudioFormat.ENCODING_PCM_32BIT;
            else throw new IllegalArgumentException("This Android version cannot play this WAV bit depth without conversion. File: " + wav.bits + "-bit.");

            int channelMask = wav.channels == 1 ? AudioFormat.CHANNEL_OUT_MONO : AudioFormat.CHANNEL_OUT_STEREO;
            AudioFormat format = new AudioFormat.Builder()
                    .setEncoding(encoding)
                    .setSampleRate(wav.sampleRate)
                    .setChannelMask(channelMask)
                    .build();

            String fileDesc = String.format(Locale.US, "%d Hz • %d-bit PCM • %s", wav.sampleRate, wav.bits, wav.channels == 2 ? "stereo" : "mono");
            runOnUiThread(() -> fileValue.setText(fileDesc));

            if (Build.VERSION.SDK_INT >= 34) {
                mixerSet = requestBitPerfectMixer(usbOutput, format);
            }

            int minBytes = AudioTrack.getMinBufferSize(wav.sampleRate, channelMask, encoding);
            if (minBytes <= 0) throw new IllegalStateException("Android AudioTrack rejected this sample rate / format (code " + minBytes + ").");
            int bytesPerFrame = wav.channels * (wav.bits / 8);
            int bufferBytes = Math.max(minBytes * 4, 32768);
            bufferBytes = ((bufferBytes + bytesPerFrame - 1) / bytesPerFrame) * bytesPerFrame;
            track = new AudioTrack.Builder()
                    .setAudioAttributes(mediaAttributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
            if (!track.setPreferredDevice(usbOutput)) {
                throw new IllegalStateException("Android rejected routing this playback track to the USB DAC.");
            }
            activeTrack = track;
            track.play();

            AudioDeviceInfo routed = track.getRoutedDevice();
            String routedName = routed == null ? "Route pending / not reported" : routed.getProductName().toString();
            String mixerStatus = mixerSet ? "BIT_PERFECT preference accepted by Android HAL" : "Bit-perfect mode not confirmed; normal Android mixer path";
            final String routedFinal = routedName;
            runOnUiThread(() -> {
                routeValue.setText(routedFinal);
                mixerValue.setText(mixerStatus);
            });
            appendLog("Playing " + fileDesc + ". " + mixerStatus + ". Route: " + routedName);

            int chunk = Math.max(bytesPerFrame, (bufferBytes / bytesPerFrame) * bytesPerFrame);
            int pos = wav.dataOffset;
            int end = Math.min(all.length, wav.dataOffset + wav.dataLength);
            while (!stopRequested && pos < end) {
                int count = Math.min(chunk, end - pos);
                count -= count % bytesPerFrame;
                if (count <= 0) break;
                int written = track.write(all, pos, count, AudioTrack.WRITE_BLOCKING);
                if (written < 0) throw new IllegalStateException("AudioTrack write failed: " + written);
                pos += written;
            }
            if (!stopRequested) {
                track.stop();
                appendLog("WAV playback finished.");
            }
        } catch (Exception e) {
            appendLog("Playback error: " + e.getMessage());
        } finally {
            if (track != null) {
                try { if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) track.stop(); } catch (Exception ignored) {}
                try { track.release(); } catch (Exception ignored) {}
            }
            activeTrack = null;
            if (Build.VERSION.SDK_INT >= 34 && usbOutput != null) {
                try { audioManager.clearPreferredMixerAttributes(mediaAttributes, usbOutput); } catch (Exception ignored) {}
            }
            runOnUiThread(() -> {
                stopButton.setEnabled(false);
                playButton.setEnabled(selectedUri != null && usbOutput != null);
                if (routeValue.getText().toString().isEmpty()) routeValue.setText("Not verified");
            });
        }
    }

    private boolean requestBitPerfectMixer(AudioDeviceInfo device, AudioFormat target) {
        try {
            List<AudioMixerAttributes> supported = audioManager.getSupportedMixerAttributes(device);
            if (supported == null) return false;
            for (AudioMixerAttributes candidate : supported) {
                if (candidate.getMixerBehavior() != AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT) continue;
                AudioFormat f = candidate.getFormat();
                boolean same = f.getSampleRate() == target.getSampleRate()
                        && f.getEncoding() == target.getEncoding()
                        && f.getChannelMask() == target.getChannelMask();
                if (same) {
                    AudioMixerAttributes wanted = new AudioMixerAttributes.Builder(target)
                            .setMixerBehavior(AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT)
                            .build();
                    return audioManager.setPreferredMixerAttributes(mediaAttributes, device, wanted);
                }
            }
        } catch (Exception e) {
            appendLog("Bit-perfect preference unavailable: " + e.getMessage());
        }
        return false;
    }

    private byte[] readUri(Uri uri) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (in == null) throw new IllegalStateException("Cannot open the selected file.");
            byte[] buffer = new byte[64 * 1024];
            int read;
            long total = 0;
            while ((read = in.read(buffer)) != -1) {
                total += read;
                if (total > 512L * 1024L * 1024L) throw new IllegalArgumentException("WAV file exceeds the 512 MB safety limit.");
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    private WavInfo parseWav(byte[] data) {
        if (data.length < 44 || !ascii(data, 0, "RIFF") || !ascii(data, 8, "WAVE"))
            throw new IllegalArgumentException("Selected file is not a valid RIFF/WAVE file.");
        int pos = 12, fmtCode = 0, channels = 0, sampleRate = 0, bits = 0, dataOffset = -1, dataLength = 0;
        while (pos + 8 <= data.length) {
            String id = new String(data, pos, 4);
            long sizeLong = u32(data, pos + 4);
            if (sizeLong > Integer.MAX_VALUE) break;
            int size = (int) sizeLong;
            int body = pos + 8;
            if (body + size > data.length) size = data.length - body;
            if ("fmt ".equals(id) && size >= 16) {
                fmtCode = u16(data, body);
                channels = u16(data, body + 2);
                sampleRate = (int) u32(data, body + 4);
                bits = u16(data, body + 14);
                if (fmtCode == 0xFFFE && size >= 40) fmtCode = u16(data, body + 24);
            } else if ("data".equals(id)) {
                dataOffset = body; dataLength = size; break;
            }
            pos = body + size + (size & 1);
        }
        if (dataOffset < 0 || fmtCode == 0 || channels == 0 || sampleRate == 0 || bits == 0)
            throw new IllegalArgumentException("WAV header is incomplete or unsupported.");
        if (bits != 16 && bits != 24 && bits != 32)
            throw new IllegalArgumentException("Supported bit depths are 16, 24 and 32-bit PCM.");
        WavInfo info = new WavInfo();
        info.formatCode = fmtCode; info.channels = channels; info.sampleRate = sampleRate;
        info.bits = bits; info.dataOffset = dataOffset; info.dataLength = dataLength;
        return info;
    }

    private boolean ascii(byte[] b, int off, String s) {
        if (off + s.length() > b.length) return false;
        for (int i = 0; i < s.length(); i++) if (b[off + i] != (byte) s.charAt(i)) return false;
        return true;
    }
    private int u16(byte[] b, int p) { return (b[p] & 255) | ((b[p + 1] & 255) << 8); }
    private long u32(byte[] b, int p) { return ((long)b[p] & 255) | (((long)b[p + 1] & 255) << 8) | (((long)b[p + 2] & 255) << 16) | (((long)b[p + 3] & 255) << 24); }

    private void stopPlayback(String message) {
        stopRequested = true;
        AudioTrack t = activeTrack;
        if (t != null) {
            try { t.pause(); t.flush(); } catch (Exception ignored) {}
        }
        appendLog(message);
        stopButton.setEnabled(false);
    }

    private void appendLog(String message) {
        runOnUiThread(() -> {
            if (logValue == null) return;
            String old = logValue.getText().toString();
            String next = message + "\n" + old;
            if (next.length() > 1800) next = next.substring(0, 1800);
            logValue.setText(next);
        });
    }

    @Override
    protected void onDestroy() {
        stopRequested = true;
        AudioTrack t = activeTrack;
        if (t != null) { try { t.stop(); } catch (Exception ignored) {} try { t.release(); } catch (Exception ignored) {} }
        super.onDestroy();
    }

    private static class WavInfo {
        int formatCode, channels, sampleRate, bits, dataOffset, dataLength;
    }
}
