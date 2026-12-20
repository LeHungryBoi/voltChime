package gay.fatty.ttshelper;

import android.app.Activity;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One-off helper app: synthesizes the English VoltChime battery lines with the phone's default
 * TTS engine (e.g. Xiaomi's com.xiaomi.mibrain.speech) into WAV files under
 * /sdcard/Android/data/gay.fatty.ttshelper/files/out, ready for `adb pull`.
 */
public class MainActivity extends Activity {
    private static final String TAG = "TtsHelper";
    private TextToSpeech tts;
    private final List<String[]> jobs = new ArrayList<>();
    private int index = 0;
    private File outDir;
    private File logFile;
    private final StringBuilder report = new StringBuilder();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        outDir = new File(getExternalFilesDir(null), "out");
        deleteRecursively(outDir);
        outDir.mkdirs();
        logFile = new File(outDir, "log.txt");

        jobs.add(new String[]{"0", "Battery at zero percent."});
        jobs.add(new String[]{"10", "Battery at ten percent."});
        jobs.add(new String[]{"20", "Battery at twenty percent."});
        jobs.add(new String[]{"30", "Battery at thirty percent."});
        jobs.add(new String[]{"40", "Battery at forty percent."});
        jobs.add(new String[]{"50", "Battery at fifty percent."});
        jobs.add(new String[]{"60", "Battery at sixty percent."});
        jobs.add(new String[]{"70", "Battery at seventy percent."});
        jobs.add(new String[]{"80", "Battery at eighty percent."});
        jobs.add(new String[]{"90", "Battery at ninety percent."});
        jobs.add(new String[]{"100", "Battery at one hundred percent."});
        jobs.add(new String[]{"100_charging", "Battery fully charged, one hundred percent."});

        log("start");
        try {
            tts = new TextToSpeech(this, status -> {
                log("onInit status=" + status);
                if (status != TextToSpeech.SUCCESS || tts == null) {
                    log("TTS init failed");
                    return;
                }
                new Thread(this::runJobs).start();
            });
        } catch (Exception e) {
            log("ctor error " + e);
        }
    }

    private void runJobs() {
        try {
            log("engines=" + tts.getEngines());
            log("defaultEngine=" + tts.getDefaultEngine());
            for (Voice v : tts.getVoices()) {
                log("voice=" + v.getName() + " locale=" + v.getLocale().toLanguageTag()
                        + " quality=" + v.getQuality() + " latency=" + v.getLatency()
                        + " features=" + v.getFeatures());
            }
            log("setLanguage(en-US)=" + tts.setLanguage(Locale.US));
            log("currentVoice=" + tts.getVoice());
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) {
                    log("onStart " + utteranceId);
                }

                @Override
                public void onDone(String utteranceId) {
                    log("onDone " + utteranceId);
                    nextJob();
                }

                @Override
                public void onError(String utteranceId) {
                    log("onError " + utteranceId);
                    nextJob();
                }

                @Override
                public void onError(String utteranceId, int errorCode) {
                    log("onError " + utteranceId + " code=" + errorCode);
                    nextJob();
                }
            });
            nextJob();
        } catch (Exception e) {
            log("runJobs error " + e);
        }
    }

    private synchronized void nextJob() {
        if (index >= jobs.size()) {
            log("all done");
            runOnUiThread(() -> {
                if (tts != null) tts.shutdown();
            });
            return;
        }
        String[] job = jobs.get(index++);
        File f = new File(outDir, job[0] + ".wav");
        Bundle params = new Bundle();
        int ret = tts.synthesizeToFile(job[1], params, f, job[0]);
        log("synth " + job[0] + " ret=" + ret + " text=" + job[1]);
        if (ret != TextToSpeech.SUCCESS) {
            nextJob();
        }
    }

    private synchronized void log(String s) {
        Log.i(TAG, s);
        report.append(s).append('\n');
        try (FileOutputStream fos = new FileOutputStream(logFile)) {
            fos.write(report.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }

    private static void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRecursively(k);
        f.delete();
    }
}
