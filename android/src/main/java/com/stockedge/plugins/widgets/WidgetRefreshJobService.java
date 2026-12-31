package com.stockedge.plugins.widgets;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Downloads the widget data in the background and redraws the widgets afterwards. */
public class WidgetRefreshJobService extends JobService {

    static final int JOB_FII_DII = 71001;
    static final int JOB_TRENDING_STOCKS = 71002;
    // The automatic updates have their own ids, so that they and a tap do not replace each other.
    static final int JOB_FII_DII_AUTOMATIC = 71003;
    static final int JOB_TRENDING_STOCKS_AUTOMATIC = 71004;

    private static final String TAG = "StockEdgeWidget";
    private static final int TIMEOUT_MS = 15000;

    // Job id to the run that is in progress. A stopped or replaced run is no longer in here.
    private final Map<Integer, JobParameters> runningJobs = new ConcurrentHashMap<>();

    /** For the next automatic update. It waits for a network connection. */
    static void scheduleAt(Context context, int jobId, long time) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        long delay = time - System.currentTimeMillis();
        // Without data, for example after a change of language, the user is waiting for it.
        if (delay <= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            && scheduler.schedule(newJob(context, jobId)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setExpedited(true).build())
                == JobScheduler.RESULT_SUCCESS) {
            return;
        }
        scheduler.schedule(newJob(context, jobId)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setMinimumLatency(Math.max(0, delay))
            .build());
    }

    static boolean isScheduled(Context context, int jobId) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        return scheduler == null || scheduler.getPendingJob(jobId) != null;
    }

    static void cancel(Context context, int jobId) {
        context.getSystemService(JobScheduler.class).cancel(jobId);
    }

    /** For a tap: it runs at once, and reports a failure when offline. */
    static void scheduleNow(Context context, int jobId) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        // Android refuses an expedited job when the app has used up its quota. A normal job may
        // start a little later, but the tap is not lost.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S
            || scheduler.schedule(newJob(context, jobId).setExpedited(true).build())
                != JobScheduler.RESULT_SUCCESS) {
            scheduler.schedule(newJob(context, jobId).setOverrideDeadline(0).build());
        }
    }

    private static JobInfo.Builder newJob(Context context, int jobId) {
        return new JobInfo.Builder(
            jobId, new ComponentName(context, WidgetRefreshJobService.class));
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        runningJobs.put(params.getJobId(), params);
        new Thread(() -> {
            Context context = getApplicationContext();
            boolean isFiiDii = params.getJobId() == JOB_FII_DII
                || params.getJobId() == JOB_FII_DII_AUTOMATIC;
            Set<String> urls = isFiiDii
                ? FiiDiiWidgetProvider.requiredUrls(context)
                : TrendingStocksWidgetProvider.requiredUrls(context);

            Set<String> failedUrls = ConcurrentHashMap.newKeySet();
            for (String url : urls) {
                try {
                    WidgetStore.putResponse(context, url, download(url));
                } catch (IOException e) {
                    Log.w(TAG, "Widget refresh failed: " + e.getMessage());
                    failedUrls.add(url);
                }
            }

            if (!runningJobs.remove(params.getJobId(), params)) {
                return;
            }
            if (isFiiDii) {
                FiiDiiWidgetProvider.renderAll(context, failedUrls);
            } else {
                TrendingStocksWidgetProvider.renderAll(context, failedUrls);
            }
            jobFinished(params, false);
            // Not before the job has finished: this replaces a job with the same id.
            if (isFiiDii) {
                FiiDiiWidgetProvider.scheduleNext(context, urls);
            } else {
                TrendingStocksWidgetProvider.scheduleNext(context, urls);
            }
        }, TAG).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        runningJobs.remove(params.getJobId());
        return true;
    }

    private static String download(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("Accept", "application/json");
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + status);
            }
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }
}
